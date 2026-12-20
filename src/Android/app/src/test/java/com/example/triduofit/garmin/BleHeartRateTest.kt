package com.example.triduofit.garmin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BleHeartRateTest {
    @Test fun readsUnsignedValuesAndLittleEndianWords() {
        assertEquals(172, decodeHeartRate(byteArrayOf(0, 172.toByte())))
        assertEquals(182, decodeHeartRate(byteArrayOf(7, 182.toByte(), 0)))
        assertNull(decodeHeartRate(byteArrayOf(1, 100, 1))) // 356, not 100.
    }

    @Test fun checksContactOnlyWhenSupported() {
        assertNull(decodeHeartRate(byteArrayOf(4, 115)))
        assertNull(decodeHeartRate(byteArrayOf(5, 115, 0)))
        assertEquals(115, decodeHeartRate(byteArrayOf(6, 115)))
        assertEquals(115, decodeHeartRate(byteArrayOf(0, 115)))
        assertEquals(115, decodeHeartRate(byteArrayOf(2, 115)))
    }

    @Test fun optionalEnergyAndRrIntervalsAreNotHeartRateSamples() {
        assertEquals(96, decodeHeartRate(byteArrayOf(0x08, 96, 17, 0)))
        assertEquals(97, decodeHeartRate(byteArrayOf(0x10, 97, 121, 2)))
        assertEquals(98, decodeHeartRate(byteArrayOf(0x1f, 98, 0, 18, 0, 116, 2, 115, 2)))
    }

    @Test fun rejectsZeroOrTruncatedPackets() {
        assertNull(decodeHeartRate(byteArrayOf()))
        assertNull(decodeHeartRate(byteArrayOf(0)))
        assertNull(decodeHeartRate(byteArrayOf(0, 0)))
        assertNull(decodeHeartRate(byteArrayOf(1, 0, 0)))
        assertNull(decodeHeartRate(byteArrayOf(1, 99)))
        assertNull(decodeHeartRate(byteArrayOf(0x08, 99, 1)))
        assertNull(decodeHeartRate(byteArrayOf(0x10, 99)))
        assertNull(decodeHeartRate(byteArrayOf(0x10, 99, 52, 2, 12)))
    }
}
