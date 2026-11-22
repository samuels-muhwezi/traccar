/*
 * Copyright 2018 - 2026 Anton Tananaev (anton@traccar.org)
 * Copyright 2018 Andrey Kunitsyn (andrey@traccar.org)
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

import com.samuelsmuhwezi.trackon.server.model.Event;
import com.samuelsmuhwezi.trackon.server.model.Notification;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.model.User;
import com.samuelsmuhwezi.trackon.server.notification.NotificationFormatter;
import com.samuelsmuhwezi.trackon.server.notification.NotificationMessage;

import java.util.concurrent.CompletableFuture;

public abstract class Notificator {

    private final NotificationFormatter notificationFormatter;

    public Notificator(NotificationFormatter notificationFormatter) {
        this.notificationFormatter = notificationFormatter;
    }

    public CompletableFuture<Void> sendAsync(Notification notification, User user, Event event, Position position) {
        try {
            var message = notificationFormatter.formatMessage(notification, user, event, position);
            return sendAsync(user, message, event, position);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<Void> sendAsync(User user, NotificationMessage message, Event event, Position position) {
        throw new UnsupportedOperationException();
    }

}
