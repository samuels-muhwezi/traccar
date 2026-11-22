package com.samuelsmuhwezi.trackon.server.protocol;

import org.junit.jupiter.api.Test;
import com.samuelsmuhwezi.trackon.server.ProtocolTest;

public class CautelaProtocolDecoderTest extends ProtocolTest {

    @Test
    public void testDecode() throws Exception {

        var decoder = inject(new CautelaProtocolDecoder(null));

        verifyDecode(decoder, text(
                "20,010907000000,14,02,18,16.816667,96.166667,1325,S,*2E"),
                position());

    }

}
