/*
 * Copyright 2024 - 2025 Anton Tananaev (anton@traccar.org)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.samuelsmuhwezi.trackon.server;

import com.google.inject.Injector;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import com.samuelsmuhwezi.trackon.server.config.Config;
import com.samuelsmuhwezi.trackon.server.database.BufferingManager;
import com.samuelsmuhwezi.trackon.server.database.NotificationManager;
import com.samuelsmuhwezi.trackon.server.handler.BasePositionHandler;
import com.samuelsmuhwezi.trackon.server.handler.BusinessHandler;
import com.samuelsmuhwezi.trackon.server.handler.ComputedAttributesHandler;
import com.samuelsmuhwezi.trackon.server.handler.CopyAttributesHandler;
import com.samuelsmuhwezi.trackon.server.handler.DatabaseHandler;
import com.samuelsmuhwezi.trackon.server.handler.DistanceHandler;
import com.samuelsmuhwezi.trackon.server.handler.DriverHandler;
import com.samuelsmuhwezi.trackon.server.handler.EngineHoursHandler;
import com.samuelsmuhwezi.trackon.server.handler.FilterHandler;
import com.samuelsmuhwezi.trackon.server.handler.GeocoderHandler;
import com.samuelsmuhwezi.trackon.server.handler.GeofenceHandler;
import com.samuelsmuhwezi.trackon.server.handler.GeolocationHandler;
import com.samuelsmuhwezi.trackon.server.handler.HemisphereHandler;
import com.samuelsmuhwezi.trackon.server.handler.MapMatcherHandler;
import com.samuelsmuhwezi.trackon.server.handler.MotionHandler;
import com.samuelsmuhwezi.trackon.server.handler.OutdatedHandler;
import com.samuelsmuhwezi.trackon.server.handler.PositionForwardingHandler;
import com.samuelsmuhwezi.trackon.server.handler.PostProcessHandler;
import com.samuelsmuhwezi.trackon.server.handler.SpeedLimitHandler;
import com.samuelsmuhwezi.trackon.server.handler.TimeHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.AlarmEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.BaseEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.BehaviorEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.CommandResultEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.DriverEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.FuelEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.GeofenceEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.IgnitionEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.MaintenanceEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.MediaEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.MotionEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.OverspeedEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.events.ProximityEventHandler;
import com.samuelsmuhwezi.trackon.server.handler.network.AcknowledgementHandler;
import com.samuelsmuhwezi.trackon.server.helper.PositionLogger;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.session.cache.CacheManager;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.stream.Stream;

@Singleton
@ChannelHandler.Sharable
public class ProcessingHandler extends ChannelInboundHandlerAdapter implements BufferingManager.Callback {

    private final CacheManager cacheManager;
    private final NotificationManager notificationManager;
    private final PositionLogger positionLogger;
    private final BufferingManager bufferingManager;
    private final List<BasePositionHandler> positionHandlers;
    private final List<BaseEventHandler> eventHandlers;
    private final PostProcessHandler postProcessHandler;

    private record QueuedPosition(ChannelHandlerContext ctx, Position position) {}

    private final Map<Long, Queue<QueuedPosition>> queues = new HashMap<>();

    private synchronized Queue<QueuedPosition> getQueue(long deviceId) {
        return queues.computeIfAbsent(deviceId, k -> new LinkedList<>());
    }

    @Inject
    public ProcessingHandler(
            Injector injector, Config config,
            CacheManager cacheManager, NotificationManager notificationManager, PositionLogger positionLogger) {
        this.cacheManager = cacheManager;
        this.notificationManager = notificationManager;
        this.positionLogger = positionLogger;
        bufferingManager = new BufferingManager(config, this);

        positionHandlers = Stream.of(
                ComputedAttributesHandler.Early.class,
                OutdatedHandler.class,
                TimeHandler.class,
                GeolocationHandler.class,
                HemisphereHandler.class,
                MapMatcherHandler.class,
                DistanceHandler.class,
                FilterHandler.class,
                GeofenceHandler.class,
                GeocoderHandler.class,
                SpeedLimitHandler.class,
                MotionHandler.class,
                BusinessHandler.class,
                ComputedAttributesHandler.Late.class,
                DriverHandler.class,
                CopyAttributesHandler.class,
                EngineHoursHandler.class,
                PositionForwardingHandler.class,
                DatabaseHandler.class)
                .map((clazz) -> (BasePositionHandler) injector.getInstance(clazz))
                .filter(Objects::nonNull)
                .toList();

        eventHandlers = Stream.of(
                MediaEventHandler.class,
                CommandResultEventHandler.class,
                OverspeedEventHandler.class,
                BehaviorEventHandler.class,
                FuelEventHandler.class,
                MotionEventHandler.class,
                GeofenceEventHandler.class,
                ProximityEventHandler.class,
                AlarmEventHandler.class,
                IgnitionEventHandler.class,
                MaintenanceEventHandler.class,
                DriverEventHandler.class)
                .map((clazz) -> (BaseEventHandler) injector.getInstance(clazz))
                .filter(Objects::nonNull)
                .toList();

        postProcessHandler = injector.getInstance(PostProcessHandler.class);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof Position position) {
            cacheManager.addDevice(position.getDeviceId(), null, position);
            bufferingManager.accept(ctx, position);
        } else {
            super.channelRead(ctx, msg);
        }
    }

    @Override
    public void onReleased(ChannelHandlerContext context, Position position) {
        Queue<QueuedPosition> queue = getQueue(position.getDeviceId());
        boolean queued;
        synchronized (queue) {
            queued = !queue.isEmpty();
            queue.offer(new QueuedPosition(context, position));
        }
        if (!queued) {
            processPositionHandlers(context, position);
        }
    }

    private void processPositionHandlers(ChannelHandlerContext ctx, Position position) {
        var iterator = positionHandlers.iterator();
        iterator.next().handlePosition(position, new BasePositionHandler.Callback() {
            @Override
            public void processed(boolean filtered) {
                Runnable continuation = () -> {
                    if (!filtered) {
                        if (iterator.hasNext()) {
                            iterator.next().handlePosition(position, this);
                        } else {
                            processEventHandlers(ctx, position);
                        }
                    } else {
                        finishedProcessing(ctx, position, true);
                    }
                };
                if (ctx.executor().inEventLoop()) {
                    continuation.run();
                } else {
                    ctx.executor().execute(continuation);
                }
            }
        });
    }

    private void processEventHandlers(ChannelHandlerContext ctx, Position position) {
        eventHandlers.forEach(handler -> handler.analyzePosition(
                position, (event) -> notificationManager.updateEvents(Map.of(event, position))));
        finishedProcessing(ctx, position, false);
    }

    private void finishedProcessing(ChannelHandlerContext ctx, Position position, boolean filtered) {
        if (!filtered) {
            postProcessHandler.handlePosition(position, ignore -> {
                positionLogger.log(ctx, position);
                ctx.writeAndFlush(new AcknowledgementHandler.EventHandled(position));
                processNextPosition(position.getDeviceId());
            });
        } else {
            ctx.writeAndFlush(new AcknowledgementHandler.EventHandled(position));
            processNextPosition(position.getDeviceId());
        }
        cacheManager.removeDevice(position.getDeviceId(), position);
    }

    private void processNextPosition(long deviceId) {
        Queue<QueuedPosition> queue = getQueue(deviceId);
        QueuedPosition next;
        synchronized (queue) {
            queue.poll(); // remove current position
            next = queue.peek();
        }
        if (next != null) {
            next.ctx().executor().execute(() -> processPositionHandlers(next.ctx(), next.position()));
        }
    }

}
