package com.samuelsmuhwezi.trackon.server.protocol;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.ProtocolTest;
import com.samuelsmuhwezi.trackon.server.model.Command;

public class HuaShengProtocolEncoderTest extends ProtocolTest {

    @Test
    public void testEncode() throws Exception {

        var channel = channel(inject(new HuaShengProtocolEncoder(null)));

        Command command;

        command = new Command();
        command.setDeviceId(1);
        command.setType(Command.TYPE_OUTPUT_CONTROL);
        command.set(Command.KEY_INDEX, 1);
        command.set(Command.KEY_DATA, "1");

        verifyEncode(channel, command,
                binary("c00000000daa1600000000000101c0"));

        command = new Command();
        command.setDeviceId(1);
        command.setType(Command.TYPE_POSITION_PERIODIC);
        command.set(Command.KEY_FREQUENCY, 60);

        verifyEncode(channel, command,
                binary("c000000012aa0400000000000100020006003cc0"));

    }

}
