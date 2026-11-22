package com.samuelsmuhwezi.trackon.server.protocol;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.ProtocolTest;
import com.samuelsmuhwezi.trackon.server.model.Command;

public class PretraceProtocolEncoderTest extends ProtocolTest {

    @Test
    public void testEncodePositionPeriodic() throws Exception {

        var channel = channel(inject(new PretraceProtocolEncoder(null)));

        Command command = new Command();
        command.setDeviceId(1);
        command.setType(Command.TYPE_POSITION_PERIODIC);
        command.set(Command.KEY_FREQUENCY, 300);

        verifyEncode(channel, command,
                text("(123456789012345D221300,300,,^69)"));

    }

    @Test
    public void testEncodeCustom() throws Exception {

        var channel = channel(inject(new PretraceProtocolEncoder(null)));

        Command command = new Command();
        command.setDeviceId(1);
        command.setType(Command.TYPE_CUSTOM);
        command.set(Command.KEY_DATA, "D21012");

        verifyEncode(channel, command,
                text("(123456789012345D21012^44)"));

    }

}
