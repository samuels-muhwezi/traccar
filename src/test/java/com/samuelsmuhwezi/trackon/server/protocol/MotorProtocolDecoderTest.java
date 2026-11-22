package com.samuelsmuhwezi.trackon.server.protocol;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.ProtocolTest;

public class MotorProtocolDecoderTest extends ProtocolTest {

    @Test
    public void testDecode() throws Exception {

        var decoder = inject(new MotorProtocolDecoder(null));

        verifyDecode(decoder, text(
                "341200007E7E00007E7E020301803955352401161766210162090501010108191625132655351234567F12345F"),
                position());

    }

}
