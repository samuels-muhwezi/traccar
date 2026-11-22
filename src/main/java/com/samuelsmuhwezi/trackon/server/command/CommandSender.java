package com.samuelsmuhwezi.trackon.server.command;

import com.samuelsmuhwezi.trackon.server.model.Command;
import com.samuelsmuhwezi.trackon.server.model.Device;

import java.util.Collection;

public interface CommandSender {
    Collection<String> getSupportedCommands();

    void sendCommand(Device device, Command command) throws Exception;
}
