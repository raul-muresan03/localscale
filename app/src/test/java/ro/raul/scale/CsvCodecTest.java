package ro.raul.scale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class CsvCodecTest {
    @Test
    public void roundTripsProfileAndMeasurement() throws Exception {
        Profile p = new Profile();
        p.localId = 7;
        p.nativeId = 56717214;
        p.accountId = 32866551;
        p.nickname = "Raul, test";
        p.heightCm = 185;
        p.birthday = "2003-09-04";
        p.sex = "男";

        Measurement m = new Measurement();
        m.nativeId = 2615209568L;
        m.nativeRoleId = p.nativeId;
        m.accountId = p.accountId;
        m.weightTime = "2026-12-09 00:44:41";
        m.weight = 97.7;
        m.scaleWeight = "97.7";
        m.bmi = 28.5;
        m.axunge = 28.12;
        m.bone = 3.25;
        m.muscle = 68.55;
        m.water = 51.13;
        m.metabolism = 2052.0;
        m.bodyAge = 33;
        m.viscera = 16.0;
        m.r1 = 600.0;
        m.score = 52;
        m.bw = 73.5;
        m.age = 23;
        m.sex = 1;
        m.height = 185;
        m.scaleProperty = 37;
        m.productId = 2577;
        m.mtype = "weight";

        CsvCodec.Row row = new CsvCodec.Row();
        row.profile = p;
        row.measurement = m;

        String csv = CsvCodec.write(Collections.singletonList(row));
        assertTrue(csv.contains("profile_native_id"));
        assertTrue(csv.contains("\"Raul, test\""));

        List<CsvCodec.Row> parsed = CsvCodec.parse(csv);
        assertEquals(1, parsed.size());
        assertEquals(56717214, parsed.get(0).profile.nativeId);
        assertEquals("Raul, test", parsed.get(0).profile.nickname);
        assertEquals(2615209568L, parsed.get(0).measurement.nativeId);
        assertEquals(97.7, parsed.get(0).measurement.weight, 0.0001);
        assertEquals(28.12, parsed.get(0).measurement.axunge, 0.0001);
        assertEquals(600.0, parsed.get(0).measurement.r1, 0.0001);
    }
}
