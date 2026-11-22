package com.samuelsmuhwezi.trackon.server.protocol;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.ProtocolTest;

public class MaxPbFrameDecoderTest extends ProtocolTest {

    @Test
    public void testDecode() throws Exception {

        var channel = channel(new MaxPbFrameDecoder());

        verifyDecode(channel, binary("55aa55aa1100b0f3020000000880d0a54c10f9b7cfaf02"),
                binary("55aa55aa1100b0f3020000000880d0a54c10f9b7cfaf02"));

    }

}
