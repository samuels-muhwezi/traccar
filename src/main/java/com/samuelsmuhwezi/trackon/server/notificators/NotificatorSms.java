/*
 * Copyright 2017 - 2024 Anton Tananaev (anton@traccar.org)
 * Copyright 2017 - 2018 Andrey Kunitsyn (andrey@traccar.org)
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

import com.samuelsmuhwezi.trackon.server.database.StatisticsManager;
import com.samuelsmuhwezi.trackon.server.model.Event;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.model.User;
import com.samuelsmuhwezi.trackon.server.notification.NotificationFormatter;
import com.samuelsmuhwezi.trackon.server.notification.NotificationMessage;
import com.samuelsmuhwezi.trackon.server.sms.SmsManager;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.concurrent.CompletableFuture;

@Singleton
public class NotificatorSms extends Notificator {

    private final SmsManager smsManager;
    private final StatisticsManager statisticsManager;

    @Inject
    public NotificatorSms(
            SmsManager smsManager, NotificationFormatter notificationFormatter, StatisticsManager statisticsManager) {
        super(notificationFormatter);
        this.smsManager = smsManager;
        this.statisticsManager = statisticsManager;
    }

    @Override
    public CompletableFuture<Void> sendAsync(User user, NotificationMessage message, Event event, Position position) {
        if (user.getPhone() == null) {
            return CompletableFuture.completedFuture(null);
        }
        statisticsManager.registerSms();
        return smsManager.sendMessage(user.getPhone(), message.digest(), false);
    }

}
