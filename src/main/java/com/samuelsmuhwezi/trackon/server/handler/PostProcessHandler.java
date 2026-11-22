/*
 * Copyright 2024 - 2026 Anton Tananaev (anton@traccar.org)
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
package com.samuelsmuhwezi.trackon.server.handler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.samuelsmuhwezi.trackon.server.database.DeviceUpdateManager;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.session.ConnectionManager;
import com.samuelsmuhwezi.trackon.server.session.cache.CacheManager;
import com.samuelsmuhwezi.trackon.server.storage.StorageException;

import jakarta.inject.Inject;
import java.util.Map;

public class PostProcessHandler extends BasePositionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostProcessHandler.class);

    private final CacheManager cacheManager;
    private final DeviceUpdateManager deviceUpdateManager;
    private final ConnectionManager connectionManager;

    @Inject
    public PostProcessHandler(
            CacheManager cacheManager, DeviceUpdateManager deviceUpdateManager, ConnectionManager connectionManager) {
        this.cacheManager = cacheManager;
        this.deviceUpdateManager = deviceUpdateManager;
        this.connectionManager = connectionManager;
    }

    @Override
    public void onPosition(Position position, Callback callback) {
        try {
            Position lastPosition = cacheManager.getPosition(position.getDeviceId());
            if (lastPosition == null || !position.getFixTime().before(lastPosition.getFixTime())) {
                deviceUpdateManager.update(position.getDeviceId(), Map.of("positionId", position.getId()));

                cacheManager.updatePosition(position);
                connectionManager.updatePosition(true, position);
            }
        } catch (StorageException error) {
            LOGGER.warn("Failed to update device", error);
        }
        callback.processed(false);
    }

}
