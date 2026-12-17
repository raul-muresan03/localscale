package ro.raul.scale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OkokParserTest {
    private static byte[] hex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    @Test
    public void parsesObservedStandingFrame() {
        // c0 seq=36 weight=26bb r1=1770 product=0a11 prop=24 mac=a0779e1315fc
        OkokParser.Reading r = OkokParser.parseManufacturerPayload(
                hex("c03626bb17700a1124a0779e1315fc"), "A0:77:9E:13:15:FC", -64);
        assertNotNull(r);
        assertEquals(0x36, r.seq);
        assertEquals(99.15, r.weightKg, 0.0001);
        assertEquals(600.0, r.impedanceR1, 0.0001);
        assertEquals(0x0a11, r.productId);
        assertEquals(0x24, r.scaleProperty);
        assertEquals("A0:77:9E:13:15:FC", r.frameMac);
        assertEquals(0, r.cmdId);
    }

    @Test
    public void parsesIdleZeroFrame() {
        OkokParser.Reading r = OkokParser.parseManufacturerPayload(
                hex("c0c5000000000a1124a0779e1315fc"), "A0:77:9E:13:15:FC", -70);
        assertNotNull(r);
        assertEquals(0x00c5, r.seq);
        assertEquals(0.0, r.weightKg, 0.0001);
        assertEquals(0.0, r.impedanceR1, 0.0001);
    }

    @Test
    public void extractsManufacturerDataFromScanRecord() {
        byte[] scanRecord = hex("02010610ffc03626bb17700a1124a0779e1315fc");
        OkokParser.Reading r = OkokParser.parseScanRecord(scanRecord, "A0:77:9E:13:15:FC", -60);
        assertNotNull(r);
        assertEquals(99.15, r.weightKg, 0.0001);
        assertTrue(r.rssi == -60);
    }

    @Test
    public void rejectsOtherManufacturerData() {
        assertNull(OkokParser.parseManufacturerPayload(hex("0102030405060708090a0b0c0d0e0f"), "AA:BB:CC:DD:EE:FF", -1));
    }
}
