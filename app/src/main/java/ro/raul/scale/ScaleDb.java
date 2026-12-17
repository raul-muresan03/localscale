package ro.raul.scale;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class ScaleDb extends SQLiteOpenHelper {
    private static final String DB = "scale.db";
    private static final int VERSION = 1;

    public ScaleDb(Context context) {
        super(context, DB, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE profiles (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "native_id INTEGER," +
                "account_id INTEGER NOT NULL DEFAULT 0," +
                "nickname TEXT NOT NULL," +
                "height_cm INTEGER NOT NULL DEFAULT 0," +
                "birthday TEXT NOT NULL DEFAULT ''," +
                "sex TEXT NOT NULL DEFAULT ''," +
                "create_time TEXT NOT NULL DEFAULT ''," +
                "modify_time TEXT NOT NULL DEFAULT ''," +
                "icon_image_path TEXT NOT NULL DEFAULT ''," +
                "current_state INTEGER NOT NULL DEFAULT 0," +
                "weight_goal REAL NOT NULL DEFAULT 0," +
                "weight_init REAL NOT NULL DEFAULT 0," +
                "role_type INTEGER NOT NULL DEFAULT 0," +
                "step_goal INTEGER NOT NULL DEFAULT 0," +
                "is_main INTEGER NOT NULL DEFAULT 0," +
                "weight_current REAL NOT NULL DEFAULT 0" +
                ")");
        db.execSQL("CREATE UNIQUE INDEX idx_profiles_native ON profiles(native_id) WHERE native_id IS NOT NULL AND native_id > 0");
        db.execSQL("CREATE TABLE measurements (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "native_id INTEGER," +
                "profile_id INTEGER NOT NULL," +
                "native_role_id INTEGER NOT NULL DEFAULT 0," +
                "account_id INTEGER NOT NULL DEFAULT 0," +
                "weight REAL NOT NULL," +
                "bmi REAL NOT NULL DEFAULT 0," +
                "axunge REAL NOT NULL DEFAULT 0," +
                "bone REAL NOT NULL DEFAULT 0," +
                "muscle REAL NOT NULL DEFAULT 0," +
                "water REAL NOT NULL DEFAULT 0," +
                "metabolism REAL NOT NULL DEFAULT 0," +
                "body_age INTEGER NOT NULL DEFAULT 0," +
                "viscera REAL NOT NULL DEFAULT 0," +
                "weight_time TEXT NOT NULL," +
                "upload_time TEXT NOT NULL DEFAULT ''," +
                "scaleweight TEXT NOT NULL DEFAULT ''," +
                "scaleproperty INTEGER NOT NULL DEFAULT 0," +
                "productid INTEGER NOT NULL DEFAULT 0," +
                "r1 REAL NOT NULL DEFAULT 0," +
                "score INTEGER NOT NULL DEFAULT 0," +
                "bw REAL NOT NULL DEFAULT 0," +
                "age INTEGER NOT NULL DEFAULT 0," +
                "sex INTEGER NOT NULL DEFAULT 0," +
                "height INTEGER NOT NULL DEFAULT 0," +
                "rn8 TEXT," +
                "mtype TEXT NOT NULL DEFAULT 'weight'," +
                "source TEXT NOT NULL DEFAULT 'import'," +
                "seq INTEGER NOT NULL DEFAULT 0," +
                "device_mac TEXT NOT NULL DEFAULT ''" +
                ")");
        db.execSQL("CREATE INDEX idx_measurements_profile_time ON measurements(profile_id, weight_time DESC)");
        db.execSQL("CREATE UNIQUE INDEX idx_measurements_native ON measurements(profile_id, native_id) WHERE native_id IS NOT NULL AND native_id > 0");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // MVP v1: no migrations yet.
    }

    public List<Profile> allProfiles() {
        List<Profile> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query("profiles", null, null, null, null, null, "nickname COLLATE NOCASE ASC, id ASC");
        while (c.moveToNext()) out.add(readProfile(c));
        c.close();
        return out;
    }

    public Profile profileByLocalId(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query("profiles", null, "id=?", new String[]{Long.toString(id)}, null, null, null);
        Profile p = null;
        if (c.moveToFirst()) p = readProfile(c);
        c.close();
        return p;
    }

    public Profile profileByNativeId(long nativeId) {
        if (nativeId <= 0) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query("profiles", null, "native_id=?", new String[]{Long.toString(nativeId)}, null, null, null);
        Profile p = null;
        if (c.moveToFirst()) p = readProfile(c);
        c.close();
        return p;
    }

    public long insertProfile(Profile p) {
        SQLiteDatabase db = getWritableDatabase();
        long id = db.insert("profiles", null, profileValues(p));
        p.localId = id;
        return id;
    }

    /** Import/upsert. Matches native id first, then nickname+birthday. Returns local id. */
    public long upsertImportedProfile(Profile incoming) {
        Profile existing = incoming.nativeId > 0 ? profileByNativeId(incoming.nativeId) : null;
        if (existing == null && incoming.nickname != null && !incoming.nickname.isEmpty()) {
            existing = findProfileByNicknameBirthday(incoming.nickname, incoming.birthday);
        }
        SQLiteDatabase db = getWritableDatabase();
        if (existing == null) {
            long id = db.insert("profiles", null, profileValues(incoming));
            incoming.localId = id;
            return id;
        }
        if (incoming.nativeId <= 0) incoming.nativeId = existing.nativeId;
        // Preserve any non-empty imported fields over local blanks; update identity fields.
        incoming.localId = existing.localId;
        db.update("profiles", profileValues(incoming), "id=?", new String[]{Long.toString(existing.localId)});
        return existing.localId;
    }

    private Profile findProfileByNicknameBirthday(String nickname, String birthday) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query("profiles", null, "nickname=? AND birthday=?",
                new String[]{nickname, birthday == null ? "" : birthday}, null, null, null);
        Profile p = null;
        if (c.moveToFirst()) p = readProfile(c);
        c.close();
        return p;
    }

    public void deleteProfile(long localId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("measurements", "profile_id=?", new String[]{Long.toString(localId)});
            db.delete("profiles", "id=?", new String[]{Long.toString(localId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Measurement> measurementsForProfile(long profileId, int limit) {
        List<Measurement> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String lim = limit > 0 ? Integer.toString(limit) : "100000";
        Cursor c = db.query("measurements", null, "profile_id=?",
                new String[]{Long.toString(profileId)}, null, null, "weight_time DESC, id DESC", lim);
        while (c.moveToNext()) out.add(readMeasurement(c));
        c.close();
        return out;
    }

    public List<Measurement> allMeasurementsAsc() {
        List<Measurement> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query("measurements", null, null, null, null, null, "profile_id ASC, weight_time ASC, id ASC");
        while (c.moveToNext()) out.add(readMeasurement(c));
        c.close();
        return out;
    }

    public Measurement latestMeasurement(long profileId) {
        List<Measurement> list = measurementsForProfile(profileId, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean measurementExists(Measurement m) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (m.nativeId > 0) {
            c = db.query("measurements", new String[]{"id"}, "profile_id=? AND native_id=?",
                    new String[]{Long.toString(m.profileId), Long.toString(m.nativeId)}, null, null, null);
        } else {
            c = db.query("measurements", new String[]{"id"}, "profile_id=? AND weight_time=? AND weight=?",
                    new String[]{Long.toString(m.profileId), m.weightTime, Double.toString(m.weight)}, null, null, null);
        }
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public long insertMeasurement(Measurement m) {
        SQLiteDatabase db = getWritableDatabase();
        long id = db.insertWithOnConflict("measurements", null, measurementValues(m), SQLiteDatabase.CONFLICT_IGNORE);
        if (id > 0) {
            m.localId = id;
            if (m.profileId > 0) {
                ContentValues v = new ContentValues();
                v.put("weight_current", m.weight);
                db.update("profiles", v, "id=?", new String[]{Long.toString(m.profileId)});
            }
        }
        return id;
    }

    public boolean insertMeasurementIfNew(Measurement m) {
        if (measurementExists(m)) return false;
        return insertMeasurement(m) > 0;
    }

    public void deleteMeasurement(long localId) {
        getWritableDatabase().delete("measurements", "id=?", new String[]{Long.toString(localId)});
    }

    public int countMeasurements(long profileId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM measurements WHERE profile_id=?", new String[]{Long.toString(profileId)});
        int n = 0;
        if (c.moveToFirst()) n = c.getInt(0);
        c.close();
        return n;
    }

    private ContentValues profileValues(Profile p) {
        ContentValues v = new ContentValues();
        if (p.nativeId > 0) v.put("native_id", p.nativeId); else v.putNull("native_id");
        v.put("account_id", p.accountId);
        v.put("nickname", p.nickname == null ? "" : p.nickname);
        v.put("height_cm", p.heightCm);
        v.put("birthday", p.birthday == null ? "" : p.birthday);
        v.put("sex", p.sex == null ? "" : p.sex);
        v.put("create_time", p.createTime == null ? "" : p.createTime);
        v.put("modify_time", p.modifyTime == null ? "" : p.modifyTime);
        v.put("icon_image_path", p.iconImagePath == null ? "" : p.iconImagePath);
        v.put("current_state", p.currentState);
        v.put("weight_goal", p.weightGoal);
        v.put("weight_init", p.weightInit);
        v.put("role_type", p.roleType);
        v.put("step_goal", p.stepGoal);
        v.put("is_main", p.isMain);
        v.put("weight_current", p.weightCurrent);
        return v;
    }

    private ContentValues measurementValues(Measurement m) {
        ContentValues v = new ContentValues();
        if (m.nativeId > 0) v.put("native_id", m.nativeId); else v.putNull("native_id");
        v.put("profile_id", m.profileId);
        v.put("native_role_id", m.nativeRoleId);
        v.put("account_id", m.accountId);
        v.put("weight", m.weight);
        v.put("bmi", m.bmi);
        v.put("axunge", m.axunge);
        v.put("bone", m.bone);
        v.put("muscle", m.muscle);
        v.put("water", m.water);
        v.put("metabolism", m.metabolism);
        v.put("body_age", m.bodyAge);
        v.put("viscera", m.viscera);
        v.put("weight_time", m.weightTime == null ? "" : m.weightTime);
        v.put("upload_time", m.uploadTime == null ? "" : m.uploadTime);
        v.put("scaleweight", m.scaleWeight == null ? "" : m.scaleWeight);
        v.put("scaleproperty", m.scaleProperty);
        v.put("productid", m.productId);
        v.put("r1", m.r1);
        v.put("score", m.score);
        v.put("bw", m.bw);
        v.put("age", m.age);
        v.put("sex", m.sex);
        v.put("height", m.height);
        if (m.rn8 == null) v.putNull("rn8"); else v.put("rn8", m.rn8);
        v.put("mtype", m.mtype == null || m.mtype.isEmpty() ? "weight" : m.mtype);
        v.put("source", m.source == null || m.source.isEmpty() ? "import" : m.source);
        v.put("seq", m.seq);
        v.put("device_mac", m.deviceMac == null ? "" : m.deviceMac);
        return v;
    }

    private Profile readProfile(Cursor c) {
        Profile p = new Profile();
        p.localId = c.getLong(c.getColumnIndexOrThrow("id"));
        int ni = c.getColumnIndexOrThrow("native_id");
        p.nativeId = c.isNull(ni) ? 0 : c.getLong(ni);
        p.accountId = c.getLong(c.getColumnIndexOrThrow("account_id"));
        p.nickname = str(c, "nickname");
        p.heightCm = c.getInt(c.getColumnIndexOrThrow("height_cm"));
        p.birthday = str(c, "birthday");
        p.sex = str(c, "sex");
        p.createTime = str(c, "create_time");
        p.modifyTime = str(c, "modify_time");
        p.iconImagePath = str(c, "icon_image_path");
        p.currentState = c.getInt(c.getColumnIndexOrThrow("current_state"));
        p.weightGoal = c.getDouble(c.getColumnIndexOrThrow("weight_goal"));
        p.weightInit = c.getDouble(c.getColumnIndexOrThrow("weight_init"));
        p.roleType = c.getInt(c.getColumnIndexOrThrow("role_type"));
        p.stepGoal = c.getInt(c.getColumnIndexOrThrow("step_goal"));
        p.isMain = c.getInt(c.getColumnIndexOrThrow("is_main"));
        p.weightCurrent = c.getDouble(c.getColumnIndexOrThrow("weight_current"));
        return p;
    }

    private Measurement readMeasurement(Cursor c) {
        Measurement m = new Measurement();
        m.localId = c.getLong(c.getColumnIndexOrThrow("id"));
        int ni = c.getColumnIndexOrThrow("native_id");
        m.nativeId = c.isNull(ni) ? 0 : c.getLong(ni);
        m.profileId = c.getLong(c.getColumnIndexOrThrow("profile_id"));
        m.nativeRoleId = c.getLong(c.getColumnIndexOrThrow("native_role_id"));
        m.accountId = c.getLong(c.getColumnIndexOrThrow("account_id"));
        m.weight = c.getDouble(c.getColumnIndexOrThrow("weight"));
        m.bmi = c.getDouble(c.getColumnIndexOrThrow("bmi"));
        m.axunge = c.getDouble(c.getColumnIndexOrThrow("axunge"));
        m.bone = c.getDouble(c.getColumnIndexOrThrow("bone"));
        m.muscle = c.getDouble(c.getColumnIndexOrThrow("muscle"));
        m.water = c.getDouble(c.getColumnIndexOrThrow("water"));
        m.metabolism = c.getDouble(c.getColumnIndexOrThrow("metabolism"));
        m.bodyAge = c.getInt(c.getColumnIndexOrThrow("body_age"));
        m.viscera = c.getDouble(c.getColumnIndexOrThrow("viscera"));
        m.weightTime = str(c, "weight_time");
        m.uploadTime = str(c, "upload_time");
        m.scaleWeight = str(c, "scaleweight");
        m.scaleProperty = c.getInt(c.getColumnIndexOrThrow("scaleproperty"));
        m.productId = c.getLong(c.getColumnIndexOrThrow("productid"));
        m.r1 = c.getDouble(c.getColumnIndexOrThrow("r1"));
        m.score = c.getInt(c.getColumnIndexOrThrow("score"));
        m.bw = c.getDouble(c.getColumnIndexOrThrow("bw"));
        m.age = c.getInt(c.getColumnIndexOrThrow("age"));
        m.sex = c.getInt(c.getColumnIndexOrThrow("sex"));
        m.height = c.getInt(c.getColumnIndexOrThrow("height"));
        int ri = c.getColumnIndexOrThrow("rn8");
        m.rn8 = c.isNull(ri) ? null : c.getString(ri);
        m.mtype = str(c, "mtype");
        m.source = str(c, "source");
        m.seq = c.getInt(c.getColumnIndexOrThrow("seq"));
        m.deviceMac = str(c, "device_mac");
        return m;
    }

    private static String str(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? "" : c.getString(i);
    }
}
