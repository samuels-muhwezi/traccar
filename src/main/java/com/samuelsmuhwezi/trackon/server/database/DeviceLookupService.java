/*
 * Copyright 2022 - 2026 Anton Tananaev (anton@traccar.org)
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
package com.samuelsmuhwezi.trackon.server.database;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
<<<<<<< HEAD:src/main/java/com/samuelsmuhwezi/trackon/server/database/DeviceLookupService.java
import com.samuelsmuhwezi.trackon.server.config.Config;
import com.samuelsmuhwezi.trackon.server.config.Keys;
import com.samuelsmuhwezi.trackon.server.model.Device;
import com.samuelsmuhwezi.trackon.server.storage.Storage;
import com.samuelsmuhwezi.trackon.server.storage.StorageException;
import com.samuelsmuhwezi.trackon.server.storage.query.Columns;
import com.samuelsmuhwezi.trackon.server.storage.query.Condition;
import com.samuelsmuhwezi.trackon.server.storage.query.Request;
=======
import org.traccar.model.Device;
import org.traccar.storage.Storage;
import org.traccar.storage.StorageException;
import org.traccar.storage.query.Columns;
import org.traccar.storage.query.Condition;
import org.traccar.storage.query.Request;
>>>>>>> 36cbe98c0fe2399525365ea8ab37033cdaafb153:src/main/java/org/traccar/database/DeviceLookupService.java

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

@Singleton
public class DeviceLookupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeviceLookupService.class);

    private static final int MAX_UNKNOWN_IDS = 10_000;

    private final Storage storage;
    private volatile Cache<String, Boolean> misses;

    @Inject
    public DeviceLookupService(Storage storage) {
        this.storage = storage;
        reset();
    }

    public void reset() {
        misses = CacheBuilder.newBuilder().maximumSize(MAX_UNKNOWN_IDS).build();
    }

    public Device lookup(String[] uniqueIds) {
        try {
            for (String uniqueId : uniqueIds) {
                var cache = misses;
                if (cache.getIfPresent(uniqueId) == null) {
                    Device device = storage.getObject(Device.class, new Request(
                            new Columns.All(), new Condition.Equals("uniqueId", uniqueId)));
                    if (device != null) {
                        return device;
                    }
                    cache.put(uniqueId, true);
                }
            }
        } catch (StorageException e) {
            LOGGER.warn("Find device error", e);
        }
        return null;
    }

}
