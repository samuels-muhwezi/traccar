package com.samuelsmuhwezi.trackon.server.session.cache;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.broadcast.BroadcastService;
import com.samuelsmuhwezi.trackon.server.config.Config;
import com.samuelsmuhwezi.trackon.server.model.Device;
import com.samuelsmuhwezi.trackon.server.model.Geofence;
import com.samuelsmuhwezi.trackon.server.model.Notification;
import com.samuelsmuhwezi.trackon.server.model.Permission;
import com.samuelsmuhwezi.trackon.server.model.Position;
import com.samuelsmuhwezi.trackon.server.model.Server;
import com.samuelsmuhwezi.trackon.server.model.User;
import com.samuelsmuhwezi.trackon.server.storage.Storage;
import com.samuelsmuhwezi.trackon.server.storage.query.Request;

import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CacheManagerTest {

    @Test
    public void testReplacePositionWithSameFixTime() throws Exception {

        Storage storage = mock(Storage.class);
        BroadcastService broadcastService = mock(BroadcastService.class);
        Device device = new Device();
        device.setId(1);
        when(storage.getObject(eq(Server.class), any(Request.class))).thenReturn(new Server());
        when(storage.getObject(eq(Device.class), any(Request.class))).thenReturn(device);
        doNothing().when(broadcastService).registerListener(any());

        CacheManager cacheManager = new CacheManager(new Config(), storage, broadcastService);

        long deviceId = 1;
        Object key = new Object();
        cacheManager.addDevice(deviceId, key);

        long fixTime = System.currentTimeMillis();

        Position first = new Position();
        first.setDeviceId(deviceId);
        first.setFixTime(new Date(fixTime));

        Position replacement = new Position();
        replacement.setDeviceId(deviceId);
        replacement.setFixTime(new Date(fixTime));

        cacheManager.updatePosition(first);
        cacheManager.updatePosition(replacement);

        assertSame(replacement, cacheManager.getPosition(deviceId));
    }

    @Test
    public void testAddDeviceLoadsOnlyItsOwnPermissions() throws Exception {

        Storage storage = mock(Storage.class);
        BroadcastService broadcastService = mock(BroadcastService.class);
        Device device = new Device();
        device.setId(1);
        User user = new User();
        user.setId(2);
        when(storage.getObject(eq(Server.class), any(Request.class))).thenReturn(new Server());
        when(storage.getObject(eq(Device.class), any(Request.class))).thenReturn(device);
        when(storage.getObject(eq(User.class), any(Request.class))).thenReturn(user);
        when(storage.getPermissions(User.class, 0, Device.class, 1))
                .thenReturn(List.of(new Permission(User.class, 2, Device.class, 1)));
        doNothing().when(broadcastService).registerListener(any());

        CacheManager cacheManager = new CacheManager(new Config(), storage, broadcastService);
        cacheManager.addDevice(1, new Object());

        assertEquals(Set.of(user), cacheManager.getDeviceObjects(1, User.class));
        verify(storage).getPermissions(User.class, 0, Device.class, 1);
        verify(storage).getPermissions(User.class, 2, Notification.class, 0);
        verify(storage).getPermissions(Device.class, 1, Geofence.class, 0);
        verify(storage, never()).getPermissions(any(), eq(0L), any(), eq(0L));
    }

}
