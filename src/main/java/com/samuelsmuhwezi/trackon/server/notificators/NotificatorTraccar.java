/*
 * Copyright 2020 - 2026 Anton Tananaev (anton@traccar.org)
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

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.samuelsmuhwezi.trackon.server.config.Config;
import com.samuelsmuhwezi.trackon.server.config.Keys;
import com.samuelsmuhwezi.trackon.server.helper.WebHelper;
import com.samuelsmuhwezi.trackon.server.model.Event;
import com.samuelsmuhwezi.trackon.server.model.ObjectOperation;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.model.User;
import com.samuelsmuhwezi.trackon.server.notification.NotificationFormatter;
import com.samuelsmuhwezi.trackon.server.notification.NotificationMessage;
import com.samuelsmuhwezi.trackon.server.session.cache.CacheManager;
import com.samuelsmuhwezi.trackon.server.storage.Storage;
import com.samuelsmuhwezi.trackon.server.storage.query.Columns;
import com.samuelsmuhwezi.trackon.server.storage.query.Condition;
import com.samuelsmuhwezi.trackon.server.storage.query.Request;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.json.JsonObject;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.Entity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Singleton
public class NotificatorTraccar extends Notificator {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificatorTraccar.class);

    private final Client client;
    private final Storage storage;
    private final CacheManager cacheManager;

    private final String url;
    private final String key;

    public static class NotificationObject {
        @JsonProperty("title")
        private String title;
        @JsonProperty("body")
        private String body;
        @JsonProperty("sound")
        private String sound;
    }

    public static class Message {
        @JsonProperty("type")
        private String type;
        @JsonProperty("registration_ids")
        private String[] tokens;
        @JsonProperty("notification")
        private NotificationObject notification;
        @JsonProperty("priority")
        private boolean priority;
    }

    @Inject
    public NotificatorTraccar(
            Config config, NotificationFormatter notificationFormatter, Client client,
            Storage storage, CacheManager cacheManager) {
        super(notificationFormatter);
        this.client = client;
        this.storage = storage;
        this.cacheManager = cacheManager;
        this.url = "https://www.traccar.org/push/";
        this.key = config.getString(Keys.NOTIFICATOR_TRACCAR_KEY);
    }

    @Override
    public CompletableFuture<Void> sendAsync(
            User user, NotificationMessage shortMessage, Event event, Position position) {
        if (!user.hasAttribute("notificationTokens")) {
            return CompletableFuture.completedFuture(null);
        }

        NotificationObject item = new NotificationObject();
        item.title = shortMessage.subject();
        item.body = shortMessage.digest();
        item.sound = "default";

        String[] tokenArray = user.getString("notificationTokens").split("[, ]");
        List<String> registrationTokens = new ArrayList<>(Arrays.asList(tokenArray));

        Message message = new Message();
        message.type = "manager";
        message.tokens = tokenArray;
        message.notification = item;
        message.priority = shortMessage.priority();

        var request = client.target(url).request().header("Authorization", "key=" + key);
        return WebHelper.post(request, Entity.json(message), rawResponse -> {
            var json = rawResponse.readEntity(JsonObject.class);
            List<String> failedTokens = new LinkedList<>();
            var responses = json.getJsonArray("responses");
            for (int i = 0; i < responses.size(); i++) {
                var response = responses.getJsonObject(i);
                if (!response.getBoolean("success")) {
                    var error = response.getJsonObject("error");
                    String errorCode = error.getString("code");
                    if (errorCode.equals("messaging/invalid-argument")
                            || errorCode.equals("messaging/registration-token-not-registered")) {
                        failedTokens.add(registrationTokens.get(i));
                    }
                    LOGGER.warn("Push user {} error - {}", user.getId(), error.getString("message"));
                }
            }
            if (!failedTokens.isEmpty()) {
                registrationTokens.removeAll(failedTokens);
                if (registrationTokens.isEmpty()) {
                    user.removeAttribute("notificationTokens");
                } else {
                    user.set("notificationTokens", String.join(",", registrationTokens));
                }
                try {
                    storage.updateObject(user, new Request(
                            new Columns.Include("attributes"),
                            new Condition.Equals("id", user.getId())));
                    cacheManager.invalidateObject(true, User.class, user.getId(), ObjectOperation.UPDATE);
                } catch (Exception e) {
                    LOGGER.warn("Notification token cleanup error", e);
                }
            }
        });
    }

}
