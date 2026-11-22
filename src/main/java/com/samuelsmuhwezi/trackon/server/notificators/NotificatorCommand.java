/*
 * Copyright 2023 - 2026 Anton Tananaev (anton@traccar.org)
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
package com.samuelsmuhwezi.trackon.server.notificators;

import com.samuelsmuhwezi.trackon.server.database.CommandsManager;
import com.samuelsmuhwezi.trackon.server.model.Command;
import com.samuelsmuhwezi.trackon.server.model.Event;
import com.samuelsmuhwezi.trackon.server.model.Notification;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.model.User;
import com.samuelsmuhwezi.trackon.server.notification.MessageException;
import com.samuelsmuhwezi.trackon.server.storage.Storage;
import com.samuelsmuhwezi.trackon.server.storage.query.Columns;
import com.samuelsmuhwezi.trackon.server.storage.query.Condition;
import com.samuelsmuhwezi.trackon.server.storage.query.Request;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.concurrent.CompletableFuture;

@Singleton
public class NotificatorCommand extends Notificator {

    private final Storage storage;
    private final CommandsManager commandsManager;

    @Inject
    public NotificatorCommand(Storage storage, CommandsManager commandsManager) {
        super(null);
        this.storage = storage;
        this.commandsManager = commandsManager;
    }

    @Override
    public CompletableFuture<Void> sendAsync(Notification notification, User user, Event event, Position position) {

        if (notification == null || notification.getCommandId() <= 0) {
            return CompletableFuture.failedFuture(new MessageException("Saved command not provided"));
        }

        try {
            Command command = storage.getObject(Command.class, new Request(
                    new Columns.All(), new Condition.Equals("id", notification.getCommandId())));
            command.setDeviceId(event.getDeviceId());
            commandsManager.sendCommand(command);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

}
