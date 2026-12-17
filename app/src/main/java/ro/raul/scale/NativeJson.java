package ro.raul.scale;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * OKOK/Chipsea native JSON shapes.
 *
 * Supported import shapes:
 *  - login response: {code,data:{role:[...],account,remind}}
 *  - one-role backup: {role:{...}, mdata_ex:{code,data:{role_id,lastsync,mdata:[...]}}}
 *  - combined export from this app: login shape plus data.roles_data[]
 *  - raw profile-info payload: {role_id,lastsync,mdata:[...]} (possibly under data)
 *
 * Export can reproduce the one-role and login shapes, and a combined file.
 */
public final class NativeJson {
    private NativeJson() {
    }

    public static final class ImportBundle {
        public final List<Profile> profiles = new ArrayList<>();
        public final List<Measurement> measurements = new ArrayList<>();
    }

    public static ImportBundle parseAny(String text) throws JSONException {
        JSONObject root = new JSONObject(text);
        ImportBundle out = new ImportBundle();

        if (root.has("role") && root.has("mdata_ex")) {
            addBundle(out, parseRoleBundle(root));
            return out;
        }

        JSONObject data = root.optJSONObject("data");
        if (data != null) {
            JSONArray roles = data.optJSONArray("role");
            if (roles != null) {
                for (int i = 0; i < roles.length(); i++) {
                    JSONObject ro = roles.optJSONObject(i);
                    if (ro != null) out.profiles.add(parseProfile(ro));
                }
            }
            JSONArray rolesData = data.optJSONArray("roles_data");
            if (rolesData != null) {
                for (int i = 0; i < rolesData.length(); i++) {
                    JSONObject b = rolesData.optJSONObject(i);
                    if (b != null && b.has("role")) addBundle(out, parseRoleBundle(b));
                }
                return out;
            }
            if (data.has("mdata")) {
                addBundle(out, parseRawProfileInfo(data));
                return out;
            }
            if (!out.profiles.isEmpty()) return out;
        }

        if (root.has("mdata")) {
            addBundle(out, parseRawProfileInfo(root));
            return out;
        }
        throw new JSONException("Format JSON nativ nerecunoscut");
    }

    public static ImportBundle parseRoleBundle(JSONObject root) throws JSONException {
        ImportBundle out = new ImportBundle();
        JSONObject roleObj = root.optJSONObject("role");
        Profile p = roleObj != null ? parseProfile(roleObj) : new Profile();
        JSONObject mdataEx = root.optJSONObject("mdata_ex");
        JSONObject payload = mdataEx != null ? mdataEx.optJSONObject("data") : null;
        if (payload == null) payload = root.optJSONObject("data");
        if (payload != null && payload.has("mdata")) {
            JSONArray arr = payload.optJSONArray("mdata");
            long roleId = payload.optLong("role_id", p.nativeId);
            if (p.nativeId == 0) p.nativeId = roleId;
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject mo = arr.optJSONObject(i);
                    if (mo == null) continue;
                    Measurement m = parseMeasurement(mo);
                    if (m.nativeRoleId == 0) m.nativeRoleId = roleId;
                    out.measurements.add(m);
                }
            }
        }
        out.profiles.add(p);
        return out;
    }

    private static ImportBundle parseRawProfileInfo(JSONObject payload) throws JSONException {
        ImportBundle out = new ImportBundle();
        long roleId = payload.optLong("role_id", 0);
        JSONArray arr = payload.optJSONArray("mdata");
        Profile p = new Profile();
        p.nativeId = roleId;
        p.nickname = roleId > 0 ? ("Import " + roleId) : "Import";
        if (arr != null && arr.length() > 0) {
            JSONObject first = arr.optJSONObject(0);
            if (first != null) {
                p.heightCm = first.optInt("height", 0);
                int sex = first.optInt("sex", 0);
                if (sex == 1) p.sex = "男";
                if (sex == 2) p.sex = "女";
                p.accountId = first.optLong("account_id", 0);
            }
        }
        out.profiles.add(p);
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject mo = arr.optJSONObject(i);
                if (mo == null) continue;
                Measurement m = parseMeasurement(mo);
                if (m.nativeRoleId == 0) m.nativeRoleId = roleId;
                out.measurements.add(m);
            }
        }
        return out;
    }

    private static void addBundle(ImportBundle target, ImportBundle src) {
        target.profiles.addAll(src.profiles);
        target.measurements.addAll(src.measurements);
    }

    public static Profile parseProfile(JSONObject o) {
        Profile p = new Profile();
        p.nativeId = o.optLong("id", 0);
        p.accountId = o.optLong("account_id", 0);
        p.nickname = str(o, "nickname");
        p.heightCm = o.optInt("height", 0);
        p.birthday = str(o, "birthday");
        p.sex = str(o, "sex");
        p.createTime = str(o, "create_time");
        p.modifyTime = str(o, "modify_time");
        p.iconImagePath = str(o, "icon_image_path");
        p.currentState = o.optInt("current_state", 0);
        p.weightGoal = o.optDouble("weight_goal", 0);
        p.weightInit = o.optDouble("weight_init", 0);
        p.roleType = o.optInt("role_type", 0);
        p.stepGoal = o.optInt("step_goal", 0);
        p.isMain = o.optInt("main", 0);
        p.weightCurrent = o.optDouble("weight_current", 0);
        return p;
    }

    public static Measurement parseMeasurement(JSONObject o) {
        Measurement m = new Measurement();
        m.nativeId = o.optLong("id", 0);
        m.nativeRoleId = o.optLong("role_id", 0);
        m.accountId = o.optLong("account_id", 0);
        m.weight = o.optDouble("weight", 0);
        m.bmi = o.optDouble("bmi", 0);
        m.axunge = o.optDouble("axunge", 0);
        m.bone = o.optDouble("bone", 0);
        m.muscle = o.optDouble("muscle", 0);
        m.water = o.optDouble("water", 0);
        m.metabolism = o.optDouble("metabolism", 0);
        m.bodyAge = o.optInt("body_age", 0);
        m.viscera = o.optDouble("viscera", 0);
        m.weightTime = str(o, "weight_time");
        m.uploadTime = str(o, "upload_time");
        m.scaleWeight = str(o, "scaleweight");
        m.scaleProperty = o.optInt("scaleproperty", 0);
        m.productId = o.optLong("productid", 0);
        m.r1 = o.optDouble("r1", 0);
        m.score = o.optInt("score", 0);
        m.bw = o.optDouble("bw", 0);
        m.age = o.optInt("age", 0);
        m.sex = o.optInt("sex", 0);
        m.height = o.optInt("height", 0);
        Object rn8 = o.opt("rn8");
        m.rn8 = rn8 == null || rn8 == JSONObject.NULL ? null : String.valueOf(rn8);
        m.mtype = str(o, "mtype");
        if (m.mtype.isEmpty()) m.mtype = "weight";
        m.source = "import";
        return m;
    }

    public static JSONObject exportRoleBundle(Profile p, List<Measurement> measurements) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("role", roleObject(p));
        JSONObject payload = new JSONObject();
        payload.put("lastsync", System.currentTimeMillis() / 1000L);
        payload.put("role_id", exportRoleId(p));
        JSONArray arr = new JSONArray();
        if (measurements != null) {
            for (Measurement m : measurements) arr.put(measurementObject(m, p));
        }
        payload.put("mdata", arr);
        JSONObject mdataEx = new JSONObject();
        mdataEx.put("code", 200);
        mdataEx.put("data", payload);
        root.put("mdata_ex", mdataEx);
        return root;
    }

    public static JSONObject exportLogin(List<Profile> profiles) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("code", 200);
        JSONObject data = new JSONObject();
        JSONArray roles = new JSONArray();
        if (profiles != null) for (Profile p : profiles) roles.put(roleObject(p));
        data.put("role", roles);
        data.put("account", new JSONObject());
        data.put("remind", new JSONArray());
        root.put("data", data);
        return root;
    }

    public static JSONObject exportCombined(List<Profile> profiles, Map<Long, List<Measurement>> byLocalProfileId) throws JSONException {
        JSONObject root = exportLogin(profiles);
        JSONObject data = root.getJSONObject("data");
        JSONArray bundles = new JSONArray();
        if (profiles != null) {
            for (Profile p : profiles) {
                List<Measurement> ms = byLocalProfileId == null ? null : byLocalProfileId.get(p.localId);
                bundles.put(exportRoleBundle(p, ms));
            }
        }
        data.put("roles_data", bundles);
        return root;
    }

    public static JSONObject roleObject(Profile p) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", exportRoleId(p));
        o.put("nickname", p.nickname == null ? "" : p.nickname);
        o.put("height", p.heightCm);
        o.put("birthday", p.birthday == null ? "" : p.birthday);
        o.put("sex", p.sex == null ? "" : p.sex);
        o.put("create_time", p.createTime == null ? "" : p.createTime);
        o.put("modify_time", p.modifyTime == null ? "" : p.modifyTime);
        o.put("icon_image_path", p.iconImagePath == null ? "" : p.iconImagePath);
        o.put("current_state", p.currentState);
        o.put("weight_goal", p.weightGoal);
        o.put("weight_init", p.weightInit);
        o.put("role_type", p.roleType);
        o.put("step_goal", p.stepGoal);
        o.put("main", p.isMain);
        o.put("weight_current", p.weightCurrent);
        o.put("account_id", p.accountId);
        return o;
    }

    public static JSONObject measurementObject(Measurement m, Profile fallbackProfile) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", m.nativeId);
        o.put("weight", m.weight);
        o.put("bmi", m.bmi);
        o.put("axunge", m.axunge);
        o.put("bone", m.bone);
        o.put("muscle", m.muscle);
        o.put("water", m.water);
        o.put("metabolism", m.metabolism);
        o.put("body_age", m.bodyAge);
        o.put("viscera", m.viscera);
        o.put("weight_time", m.weightTime == null ? "" : m.weightTime);
        o.put("account_id", m.accountId != 0 ? m.accountId : (fallbackProfile == null ? 0 : fallbackProfile.accountId));
        long roleId = m.nativeRoleId != 0 ? m.nativeRoleId : exportRoleId(fallbackProfile);
        o.put("role_id", roleId);
        o.put("upload_time", m.uploadTime == null ? "" : m.uploadTime);
        o.put("scaleweight", m.scaleWeight == null ? "" : m.scaleWeight);
        o.put("scaleproperty", m.scaleProperty);
        o.put("productid", m.productId);
        o.put("r1", m.r1);
        o.put("score", m.score);
        o.put("bw", m.bw);
        o.put("age", m.age);
        o.put("sex", m.sex);
        o.put("height", m.height != 0 ? m.height : (fallbackProfile == null ? 0 : fallbackProfile.heightCm));
        if (m.rn8 == null) o.put("rn8", JSONObject.NULL); else o.put("rn8", m.rn8);
        o.put("mtype", m.mtype == null || m.mtype.isEmpty() ? "weight" : m.mtype);
        return o;
    }

    private static long exportRoleId(Profile p) {
        if (p == null) return 0;
        return p.nativeId > 0 ? p.nativeId : p.localId;
    }

    private static String str(JSONObject o, String key) {
        Object v = o.opt(key);
        if (v == null || v == JSONObject.NULL) return "";
        return String.valueOf(v);
    }
}
