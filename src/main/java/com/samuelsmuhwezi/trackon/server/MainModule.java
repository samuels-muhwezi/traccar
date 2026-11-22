/*
 * Copyright 2018 - 2025 Anton Tananaev (anton@traccar.org)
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsonp.JSONPModule;
import com.fasterxml.jackson.module.blackbird.BlackbirdModule;
import com.google.inject.AbstractModule;
import com.google.inject.Injector;
import com.google.inject.Provides;
import com.google.inject.Scopes;
import com.google.inject.name.Names;
import com.nimbusds.oauth2.sdk.GeneralException;
import io.netty.util.HashedWheelTimer;
import io.netty.util.Timer;
import org.apache.velocity.app.VelocityEngine;
import org.glassfish.jersey.client.ClientProperties;
import com.samuelsmuhwezi.trackon.server.api.security.LoginService;
import com.samuelsmuhwezi.trackon.server.broadcast.BroadcastService;
import com.samuelsmuhwezi.trackon.server.broadcast.MulticastBroadcastService;
import com.samuelsmuhwezi.trackon.server.broadcast.NullBroadcastService;
import com.samuelsmuhwezi.trackon.server.broadcast.RedisBroadcastService;
import com.samuelsmuhwezi.trackon.server.config.Config;
import com.samuelsmuhwezi.trackon.server.config.Keys;
import com.samuelsmuhwezi.trackon.server.database.LdapProvider;
import com.samuelsmuhwezi.trackon.server.database.OpenIdProvider;
import com.samuelsmuhwezi.trackon.server.database.StatisticsManager;
import com.samuelsmuhwezi.trackon.server.forward.EventForwarder;
import com.samuelsmuhwezi.trackon.server.forward.EventForwarderAmqp;
import com.samuelsmuhwezi.trackon.server.forward.EventForwarderJson;
import com.samuelsmuhwezi.trackon.server.forward.EventForwarderKafka;
import com.samuelsmuhwezi.trackon.server.forward.EventForwarderMqtt;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarder;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderAmqp;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderJson;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderKafka;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderMqtt;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderRedis;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderUrl;
import com.samuelsmuhwezi.trackon.server.forward.PositionForwarderWialon;
import com.samuelsmuhwezi.trackon.server.geocoder.AddressFormat;
import com.samuelsmuhwezi.trackon.server.geocoder.AutoNaviGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.BaiduGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.BanGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.BingMapsGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.FactualGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GeoapifyGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GeocodeFarmGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GeocodeJsonGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GeocodeXyzGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.Geocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GisgraphyGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.GoogleGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.HereGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.LocationIqGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.MapQuestGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.MapTilerGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.MapboxGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.MapmyIndiaGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.MyGeocodeGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.NominatimGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.OpenCageGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.PlusCodesGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.PositionStackGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.TencentGeocoder;
import com.samuelsmuhwezi.trackon.server.geocoder.TomTomGeocoder;
import com.samuelsmuhwezi.trackon.server.geolocation.GeolocationProvider;
import com.samuelsmuhwezi.trackon.server.geolocation.GoogleGeolocationProvider;
import com.samuelsmuhwezi.trackon.server.geolocation.OpenCellIdGeolocationProvider;
import com.samuelsmuhwezi.trackon.server.geolocation.UniversalGeolocationProvider;
import com.samuelsmuhwezi.trackon.server.geolocation.UnwiredGeolocationProvider;
import com.samuelsmuhwezi.trackon.server.handler.CopyAttributesHandler;
import com.samuelsmuhwezi.trackon.server.handler.FilterHandler;
import com.samuelsmuhwezi.trackon.server.handler.GeocoderHandler;
import com.samuelsmuhwezi.trackon.server.handler.GeolocationHandler;
import com.samuelsmuhwezi.trackon.server.handler.MapMatcherHandler;
import com.samuelsmuhwezi.trackon.server.handler.SpeedLimitHandler;
import com.samuelsmuhwezi.trackon.server.helper.LogAction;
import com.samuelsmuhwezi.trackon.server.helper.ObjectMapperContextResolver;
import com.samuelsmuhwezi.trackon.server.helper.WebHelper;
import com.samuelsmuhwezi.trackon.server.mail.LogMailManager;
import com.samuelsmuhwezi.trackon.server.mail.MailManager;
import com.samuelsmuhwezi.trackon.server.mail.SmtpMailManager;
import com.samuelsmuhwezi.trackon.server.mapmatcher.MapMatcher;
import com.samuelsmuhwezi.trackon.server.mapmatcher.TraccarMapMatcher;
import com.samuelsmuhwezi.trackon.server.session.cache.CacheManager;
import com.samuelsmuhwezi.trackon.server.sms.HttpSmsClient;
import com.samuelsmuhwezi.trackon.server.sms.SmsManager;
import com.samuelsmuhwezi.trackon.server.sms.SnsSmsClient;
import com.samuelsmuhwezi.trackon.server.speedlimit.OverpassSpeedLimitProvider;
import com.samuelsmuhwezi.trackon.server.speedlimit.SpeedLimitProvider;
import com.samuelsmuhwezi.trackon.server.storage.DatabaseStorage;
import com.samuelsmuhwezi.trackon.server.storage.MemoryStorage;
import com.samuelsmuhwezi.trackon.server.storage.Storage;
import com.samuelsmuhwezi.trackon.server.web.WebServer;

import jakarta.annotation.Nullable;
import jakarta.inject.Singleton;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainModule extends AbstractModule {

    private final String configFile;

    public MainModule(String configFile) {
        this.configFile = configFile;
    }

    @Override
    protected void configure() {
        bindConstant().annotatedWith(Names.named("configFile")).to(configFile);
        bind(Config.class).asEagerSingleton();
        bind(Timer.class).toProvider(() -> new HashedWheelTimer(
                Thread.ofPlatform().daemon().name("Timer").factory())).in(Scopes.SINGLETON);
    }

    @Singleton
    @Provides
    public static ExecutorService provideExecutorService() {
        return Executors.newCachedThreadPool();
    }

    @Singleton
    @Provides
    public static Storage provideStorage(Injector injector, Config config) {
        if (config.getBoolean(Keys.DATABASE_MEMORY)) {
            return injector.getInstance(MemoryStorage.class);
        } else {
            return injector.getInstance(DatabaseStorage.class);
        }
    }

    @Singleton
    @Provides
    public static ObjectMapper provideObjectMapper() {
        return new ObjectMapper()
                .registerModule(new JSONPModule())
                .registerModule(new BlackbirdModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Provides
    public static ClientBuilder provideClientBuilder(
            Config config, ObjectMapperContextResolver objectMapperContextResolver) {
        return ClientBuilder.newBuilder()
                .register(objectMapperContextResolver)
                .property(ClientProperties.CONNECT_TIMEOUT, config.getInteger(Keys.CLIENT_CONNECT_TIMEOUT))
                .property(ClientProperties.READ_TIMEOUT, config.getInteger(Keys.CLIENT_READ_TIMEOUT));
    }

    @Singleton
    @Provides
    public static Client provideClient(ClientBuilder clientBuilder) {
        return clientBuilder.build();
    }

    @Singleton
    @Provides
    public static SmsManager provideSmsManager(Config config, Client client) {
        if (config.hasKey(Keys.SMS_HTTP_URL)) {
            return new HttpSmsClient(config, client);
        } else if (config.hasKey(Keys.SMS_AWS_REGION)) {
            return new SnsSmsClient(config);
        }
        return null;
    }

    @Singleton
    @Provides
    public static MailManager provideMailManager(
            Config config, StatisticsManager statisticsManager, ExecutorService executorService) {
        if (config.getBoolean(Keys.MAIL_DEBUG)) {
            return new LogMailManager();
        } else {
            return new SmtpMailManager(config, statisticsManager, executorService);
        }
    }

    @Singleton
    @Provides
    public static LdapProvider provideLdapProvider(Config config) {
        if (config.hasKey(Keys.LDAP_URL)) {
            return new LdapProvider(config);
        }
        return null;
    }

    @Singleton
    @Provides
    public static OpenIdProvider provideOpenIDProvider(
            Config config, LoginService loginService, LogAction actionLogger)
            throws IOException, URISyntaxException, GeneralException {
        if (config.hasKey(Keys.OPENID_CLIENT_ID)) {
            return new OpenIdProvider(config, loginService, actionLogger);
        }
        return null;
    }

    @Provides
    public static WebServer provideWebServer(
            Injector injector, Config config) throws IOException {
        if (config.getInteger(Keys.WEB_PORT) > 0) {
            return new WebServer(injector, config);
        }
        return null;
    }

    @Singleton
    @Provides
    public static Geocoder provideGeocoder(Config config, Client client, StatisticsManager statisticsManager) {
        if (config.getBoolean(Keys.GEOCODER_ENABLE)) {
            String type = config.getString(Keys.GEOCODER_TYPE);
            String url = config.getString(Keys.GEOCODER_URL);
            String key = config.getString(Keys.GEOCODER_KEY);
            String language = config.getString(Keys.GEOCODER_LANGUAGE);
            String formatString = config.getString(Keys.GEOCODER_FORMAT);
            AddressFormat addressFormat = formatString != null ? new AddressFormat(formatString) : new AddressFormat();

            int cacheSize = config.getInteger(Keys.GEOCODER_CACHE_SIZE);
            Geocoder geocoder = switch (type) {
                case "pluscodes" -> new PlusCodesGeocoder();
                case "nominatim" -> new NominatimGeocoder(client, url, key, language, cacheSize, addressFormat);
                case "locationiq" -> new LocationIqGeocoder(client, url, key, language, cacheSize, addressFormat);
                case "gisgraphy" -> new GisgraphyGeocoder(client, url, cacheSize, addressFormat);
                case "mapquest" -> new MapQuestGeocoder(client, url, key, cacheSize, addressFormat);
                case "opencage" -> new OpenCageGeocoder(client, url, key, language, cacheSize, addressFormat);
                case "bingmaps" -> new BingMapsGeocoder(client, url, key, cacheSize, addressFormat);
                case "factual" -> new FactualGeocoder(client, url, key, cacheSize, addressFormat);
                case "geocodefarm" -> new GeocodeFarmGeocoder(client, key, language, cacheSize, addressFormat);
                case "geocodexyz" -> new GeocodeXyzGeocoder(client, key, cacheSize, addressFormat);
                case "ban" -> new BanGeocoder(client, cacheSize, addressFormat);
                case "here" -> new HereGeocoder(client, url, key, language, cacheSize, addressFormat);
                case "mapmyindia" -> new MapmyIndiaGeocoder(client, url, key, cacheSize, addressFormat);
                case "tomtom" -> new TomTomGeocoder(client, url, key, cacheSize, addressFormat);
                case "positionstack" -> new PositionStackGeocoder(client, key, cacheSize, addressFormat);
                case "mapbox" -> new MapboxGeocoder(client, key, cacheSize, addressFormat);
                case "maptiler" -> new MapTilerGeocoder(client, key, cacheSize, addressFormat);
                case "geoapify" -> new GeoapifyGeocoder(client, key, language, cacheSize, addressFormat);
                case "geocodejson" -> new GeocodeJsonGeocoder(client, url, key, language, cacheSize, addressFormat);
                case "autonavi" -> new AutoNaviGeocoder(client, key, cacheSize, addressFormat);
                case "baidu" -> new BaiduGeocoder(client, key, language, cacheSize, addressFormat);
                case "tencent" -> new TencentGeocoder(client, key, cacheSize, addressFormat);
                case "mygeocode" -> new MyGeocodeGeocoder(client, url, key, language, cacheSize, addressFormat);
                default -> new GoogleGeocoder(client, url, key, language, cacheSize, addressFormat);
            };
            geocoder.setStatisticsManager(statisticsManager);
            return geocoder;
        }
        return null;
    }

    @Singleton
    @Provides
    public static GeolocationProvider provideGeolocationProvider(Config config, Client client) {
        if (config.getBoolean(Keys.GEOLOCATION_ENABLE)) {
            String type = config.getString(Keys.GEOLOCATION_TYPE, "google");
            String url = config.getString(Keys.GEOLOCATION_URL);
            String key = config.getString(Keys.GEOLOCATION_KEY);
            return switch (type) {
                case "opencellid" -> new OpenCellIdGeolocationProvider(client, url, key);
                case "unwired" -> new UnwiredGeolocationProvider(client, url, key);
                case "universal" -> new UniversalGeolocationProvider(client, url, key);
                default -> new GoogleGeolocationProvider(client, key);
            };
        }
        return null;
    }

    @Singleton
    @Provides
    public static SpeedLimitProvider provideSpeedLimitProvider(Config config, Client client) {
        if (config.getBoolean(Keys.SPEED_LIMIT_ENABLE)) {
            String type = config.getString(Keys.SPEED_LIMIT_TYPE, "overpass");
            String url = config.getString(Keys.SPEED_LIMIT_URL);
            return switch (type) {
                case "overpass" -> new OverpassSpeedLimitProvider(config, client, url);
                default -> throw new IllegalArgumentException("Unknown speed limit provider");
            };
        }
        return null;
    }

    @Singleton
    @Provides
    public static GeolocationHandler provideGeolocationHandler(
            Config config, @Nullable GeolocationProvider geolocationProvider, CacheManager cacheManager,
            StatisticsManager statisticsManager) {
        if (geolocationProvider != null) {
            return new GeolocationHandler(config, geolocationProvider, cacheManager, statisticsManager);
        }
        return null;
    }

    @Singleton
    @Provides
    public static GeocoderHandler provideGeocoderHandler(
            Config config, @Nullable Geocoder geocoder, CacheManager cacheManager) {
        if (geocoder != null) {
            return new GeocoderHandler(config, geocoder, cacheManager);
        }
        return null;
    }

    @Singleton
    @Provides
    public static MapMatcher provideMapMatcher(Config config, Client client) {
        if (config.getBoolean(Keys.MAP_MATCHER_ENABLE)) {
            String type = config.getString(Keys.MAP_MATCHER_TYPE);
            String url = config.getString(Keys.MAP_MATCHER_URL);
            String key = config.getString(Keys.MAP_MATCHER_KEY);
            return switch (type) {
                case "traccar" -> new TraccarMapMatcher(client, url, key);
                default -> throw new IllegalArgumentException("Unknown map matcher provider");
            };
        }
        return null;
    }

    @Singleton
    @Provides
    public static MapMatcherHandler provideMapMatcherHandler(@Nullable MapMatcher mapMatcher) {
        if (mapMatcher != null) {
            return new MapMatcherHandler(mapMatcher);
        }
        return null;
    }

    @Singleton
    @Provides
    public static SpeedLimitHandler provideSpeedLimitHandler(@Nullable SpeedLimitProvider speedLimitProvider) {
        if (speedLimitProvider != null) {
            return new SpeedLimitHandler(speedLimitProvider);
        }
        return null;
    }

    @Singleton
    @Provides
    public static CopyAttributesHandler provideCopyAttributesHandler(Config config, CacheManager cacheManager) {
        if (config.getBoolean(Keys.PROCESSING_COPY_ATTRIBUTES_ENABLE)) {
            return new CopyAttributesHandler(cacheManager);
        }
        return null;
    }

    @Singleton
    @Provides
    public static FilterHandler provideFilterHandler(
            Config config, CacheManager cacheManager, StatisticsManager statisticsManager) {
        if (config.getBoolean(Keys.FILTER_ENABLE)) {
            return new FilterHandler(cacheManager, statisticsManager);
        }
        return null;
    }

    @Singleton
    @Provides
    public static BroadcastService provideBroadcastService(
            Config config, ExecutorService executorService, ObjectMapper objectMapper) throws IOException {
        if (config.hasKey(Keys.BROADCAST_TYPE)) {
            return switch (config.getString(Keys.BROADCAST_TYPE)) {
                case "multicast" -> new MulticastBroadcastService(config, executorService, objectMapper);
                case "redis" -> new RedisBroadcastService(config, executorService, objectMapper);
                default -> new NullBroadcastService();
            };
        }
        return new NullBroadcastService();
    }

    @Singleton
    @Provides
    public static EventForwarder provideEventForwarder(Config config, Client client, ObjectMapper objectMapper) {
        if (config.hasKey(Keys.EVENT_FORWARD_URL)) {
            String forwardType = config.getString(Keys.EVENT_FORWARD_TYPE);
            return switch (forwardType) {
                case "amqp" -> new EventForwarderAmqp(config, objectMapper);
                case "kafka" -> new EventForwarderKafka(config, objectMapper);
                case "mqtt" -> new EventForwarderMqtt(config, objectMapper);
                default -> new EventForwarderJson(config, client);
            };
        }
        return null;
    }

    @Singleton
    @Provides
    public static PositionForwarder providePositionForwarder(
            Config config, Client client, ExecutorService executorService,
            ObjectMapper objectMapper, CacheManager cacheManager) {
        if (config.hasKey(Keys.FORWARD_URL)) {
            return switch (config.getString(Keys.FORWARD_TYPE)) {
                case "json" -> new PositionForwarderJson(config, client, objectMapper, cacheManager);
                case "amqp" -> new PositionForwarderAmqp(config, objectMapper);
                case "kafka" -> new PositionForwarderKafka(config, objectMapper);
                case "mqtt" -> new PositionForwarderMqtt(config, objectMapper);
                case "redis" -> new PositionForwarderRedis(config, objectMapper);
                case "wialon" -> new PositionForwarderWialon(config, executorService, "1.0", false);
                default -> new PositionForwarderUrl(config, client, objectMapper);
            };
        }
        return null;
    }

    @Singleton
    @Provides
    public static VelocityEngine provideVelocityEngine(Config config) {
        Properties properties = new Properties();
        properties.setProperty("resource.loader.file.path", config.getString(Keys.TEMPLATES_ROOT) + "/");
        properties.setProperty("web.url", WebHelper.retrieveWebUrl(config));

        VelocityEngine velocityEngine = new VelocityEngine();
        velocityEngine.init(properties);
        return velocityEngine;
    }

}
