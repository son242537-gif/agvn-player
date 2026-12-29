/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.Base64;

/** For {@link AgvnUpdatePatchTest}: a small zip as the installed APK, and the patch tools/agvn/ban-va.py made of it and another. */
final class AgvnPatchSample {
    static final byte[] INSTALLED = Base64.getDecoder().decode(""
            + "UEsDBBQAAAAAAAAAnV3LUhAoHgAAAB4AAAALAAAAY2xhc3Nlcy5kZXhtYSBjdSBtYSBjdSBtYSBjdSBtYSBjdSBtYSBjdSBQSwME"
            + "FAAAAAAAAACdXRuHp6ksAQAALAEAAAgAAABsaWIvYS5zbwAAAAAAAAEBAgIDAwQFBgcICQoLDA0PEBITFRYYGhweICIkJigqLS8y"
            + "NDc5PD9CRUhLTlFUV1teYmVpbHB0eHyAhIiMkJSZnaKmq6+0ub7DyM3S19zh5+zy9/0CCA4UGiAmLDI4PkVLUlhfZWxzeoGIj5ad"
            + "pKuzusLJ0djg6PD4AAgQGCAoMTlCSlNbZG12f4iRmqOstb/I0tvl7vgCDBYgKjQ+SFJdZ3J8h5Gcp7K9yNPe6fT/CxYiLTlEUFxo"
            + "dICMmKSwvMnV4u77BxQhLjtIVWJvfImXpLK/zdro9gQSIC48SlhmdYOSoK+9zNvq+QgXJjVEU2NygpGhsMDQ4PAAECAwQFBhcYKS"
            + "o7PE1eb3CBkqO0xdb4CSo7XG2Or8DiAyRFZoeo2fssTX6VBLAQIUABQAAAAAAAAAnV3LUhAoHgAAAB4AAAALAAAAAAAAAAAAAACA"
            + "AQAAAABjbGFzc2VzLmRleFBLAQIUABQAAAAAAAAAnV0bh6epLAEAACwBAAAIAAAAAAAAAAAAAACAAUcAAABsaWIvYS5zb1BLBQYA"
            + "AAAAAgACAG8AAACZAQAAAgBjdQ==");
    static final byte[] PATCH = Base64.getDecoder().decode(""
            + "QUdWTlZBMQr9N3pYWgAABObWtEYCACEBFgAAAHQv5aPgAQIAgF0AAIA9uCtKJJvs6GYnSsY+a7HIVvcng93i+UF09F7svjzJVDjv"
            + "vJCRv9OBPFxaKXuNg7DyYmF6uB+vQY7C1dYORL22L/jRFxqe1Jy5l0BEE+NxQy7lIEOxUjxmXyJTD7uhjIx9UweA9Iqh3whANdWR"
            + "Q+wwcaCD8dLZgktMQ+l7YwAAu7kO8DQb4zEAAZwBgwIAAO7m+WixxGf7AgAAAAAEWVo=");
    static final int NEW_SIZE = 570;
    static final String NEW_SHA = "9440a2f28728bdcbea588676eb1a7eff68ba7a323c6260a55a0e46cbbd5b2d55";

    /** What the player would see, in order: "d" downloading, "b" putting it together, "w" the whole APK instead. */
    static class Player implements AgvnUpdatePatch.Steps {
        String saw = "";

        @Override
        public void at(long have, long size) {
            if (!saw.endsWith("d")) saw += "d";
        }

        @Override
        public void building(long done, long size) {
            assertEquals(NEW_SIZE, size);
            if (!saw.endsWith("b")) saw += "b";
        }

        @Override
        public void wholeInstead(IOException why) {
            saw += "w";
        }
    }

    private AgvnPatchSample() {}
}
