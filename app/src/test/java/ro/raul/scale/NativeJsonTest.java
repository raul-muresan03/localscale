package ro.raul.scale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Collections;

public class NativeJsonTest {
    private static final String ROLE_JSON = "{" +
            "\"role\":{\"id\":56717214,\"nickname\":\"Raul\",\"height\":185,\"birthday\":\"2003-09-04\"," +
            "\"sex\":\"男\",\"create_time\":\"2024-05-16 15:21:07\",\"modify_time\":\"2026-12-09 06:44:44\"," +
            "\"icon_image_path\":\"\",\"current_state\":1,\"weight_goal\":76.0,\"weight_init\":83.0," +
            "\"role_type\":0,\"step_goal\":0,\"main\":1,\"weight_current\":97.7,\"account_id\":32866551}," +
            "\"mdata_ex\":{\"code\":200,\"data\":{\"lastsync\":1796769883,\"role_id\":56717214,\"mdata\":[{" +
            "\"id\":2615209568,\"weight\":97.7,\"bmi\":28.5,\"axunge\":28.12,\"bone\":3.25,\"muscle\":68.55," +
            "\"water\":51.13,\"metabolism\":2052.0,\"body_age\":33,\"viscera\":16.0," +
            "\"weight_time\":\"2026-12-09 00:44:41\",\"account_id\":32866551,\"role_id\":56717214," +
            "\"upload_time\":\"2026-12-09 06:44:44\",\"scaleweight\":\"97.7\",\"scaleproperty\":37," +
            "\"productid\":2577,\"r1\":600.0,\"score\":52,\"bw\":73.5,\"age\":23,\"sex\":1,\"height\":185," +
            "\"rn8\":null,\"mtype\":\"weight\"}]}}}";

    @Test
    public void parsesNativeRoleBackupAndRoundTrips() throws Exception {
        NativeJson.ImportBundle bundle = NativeJson.parseAny(ROLE_JSON);
        assertEquals(1, bundle.profiles.size());
        assertEquals(1, bundle.measurements.size());
        assertEquals(56717214, bundle.profiles.get(0).nativeId);
        assertEquals("Raul", bundle.profiles.get(0).nickname);

        Measurement m = bundle.measurements.get(0);
        assertEquals(2615209568L, m.nativeId);
        assertEquals(97.7, m.weight, 0.0001);
        assertEquals(28.12, m.axunge, 0.0001);
        assertEquals(600.0, m.r1, 0.0001);

        JSONObject exported = NativeJson.exportRoleBundle(bundle.profiles.get(0), bundle.measurements);
        JSONObject reparsedRoot = exported;
        NativeJson.ImportBundle again = NativeJson.parseAny(reparsedRoot.toString());
        assertEquals(1, again.measurements.size());
        assertEquals(2615209568L, again.measurements.get(0).nativeId);
        assertTrue(exported.has("role"));
        assertTrue(exported.has("mdata_ex"));
    }

    @Test
    public void parsesLoginShapeProfilesOnly() throws Exception {
        String login = "{\"code\":200,\"data\":{\"role\":[{\"id\":1,\"nickname\":\"A\"}],\"account\":{},\"remind\":[]}}";
        NativeJson.ImportBundle bundle = NativeJson.parseAny(login);
        assertEquals(1, bundle.profiles.size());
        assertEquals(0, bundle.measurements.size());
        assertEquals(Collections.emptyList().size(), bundle.measurements.size());
    }
}
