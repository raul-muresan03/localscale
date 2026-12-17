package ro.raul.scale;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** CSV format used by this app. One row = one measurement, profile columns repeated. */
public final class CsvCodec {
    public static final String[] HEADERS = {
            "profile_native_id", "profile_local_id", "profile_nickname", "profile_height_cm",
            "profile_birthday", "profile_sex", "account_id", "measurement_native_id",
            "weight_time", "weight_kg", "scale_weight", "bmi", "body_fat_pct", "bone_kg",
            "muscle_pct", "water_pct", "metabolism_kcal", "body_age", "visceral_fat",
            "impedance_r1", "score", "bw_kg", "age", "height_cm", "sex_code",
            "scale_property", "product_id", "rn8", "mtype", "upload_time"
    };

    private CsvCodec() {
    }

    public static final class Row {
        public Profile profile;
        public Measurement measurement;
    }

    public static String write(List<Row> rows) {
        StringWriter sw = new StringWriter();
        try {
            write(rows, sw);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return sw.toString();
    }

    public static void write(List<Row> rows, Writer out) throws IOException {
        out.write(String.join(",", HEADERS));
        out.write("\r\n");
        for (Row row : rows) {
            Profile p = row.profile;
            Measurement m = row.measurement;
            List<String> c = new ArrayList<>();
            c.add(Long.toString(p.nativeId));
            c.add(Long.toString(p.localId));
            c.add(p.nickname);
            c.add(Integer.toString(p.heightCm));
            c.add(p.birthday);
            c.add(p.sex);
            c.add(Long.toString(m.accountId != 0 ? m.accountId : p.accountId));
            c.add(Long.toString(m.nativeId));
            c.add(m.weightTime);
            c.add(num(m.weight));
            c.add(m.scaleWeight);
            c.add(num(m.bmi));
            c.add(num(m.axunge));
            c.add(num(m.bone));
            c.add(num(m.muscle));
            c.add(num(m.water));
            c.add(num(m.metabolism));
            c.add(Integer.toString(m.bodyAge));
            c.add(num(m.viscera));
            c.add(num(m.r1));
            c.add(Integer.toString(m.score));
            c.add(num(m.bw));
            c.add(Integer.toString(m.age));
            c.add(Integer.toString(m.height));
            c.add(Integer.toString(m.sex));
            c.add(Integer.toString(m.scaleProperty));
            c.add(Long.toString(m.productId));
            c.add(m.rn8 == null ? "" : m.rn8);
            c.add(m.mtype);
            c.add(m.uploadTime);
            out.write(join(c));
            out.write("\r\n");
        }
    }

    public static List<Row> parse(String text) throws IOException {
        if (text == null) throw new IOException("CSV gol");
        String cleaned = text.startsWith("\uFEFF") ? text.substring(1) : text;
        BufferedReader br = new BufferedReader(new StringReader(cleaned));
        String headerLine = br.readLine();
        if (headerLine == null) return new ArrayList<>();
        char delim = headerLine.indexOf(';') > headerLine.indexOf(',') && headerLine.contains(";") ? ';' : ',';
        List<String> headers = parseLine(headerLine, delim);
        Map<String, Integer> idx = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) idx.put(headers.get(i).trim(), i);

        List<Row> rows = new ArrayList<>();
        String line;
        // Read remaining physical lines; quoted embedded newlines are not expected in exports.
        while ((line = br.readLine()) != null) {
            if (line.trim().isEmpty()) continue;
            List<String> c = parseLine(line, delim);
            Row row = new Row();
            row.profile = new Profile();
            row.measurement = new Measurement();
            row.profile.nativeId = lng(get(c, idx, "profile_native_id"));
            row.profile.localId = lng(get(c, idx, "profile_local_id"));
            row.profile.nickname = get(c, idx, "profile_nickname");
            row.profile.heightCm = (int) lng(get(c, idx, "profile_height_cm"));
            row.profile.birthday = get(c, idx, "profile_birthday");
            row.profile.sex = get(c, idx, "profile_sex");
            row.profile.accountId = lng(get(c, idx, "account_id"));

            Measurement m = row.measurement;
            m.nativeId = lng(get(c, idx, "measurement_native_id"));
            m.nativeRoleId = row.profile.nativeId;
            m.accountId = row.profile.accountId;
            m.weightTime = get(c, idx, "weight_time");
            m.weight = dbl(get(c, idx, "weight_kg"));
            m.scaleWeight = get(c, idx, "scale_weight");
            m.bmi = dbl(get(c, idx, "bmi"));
            m.axunge = dbl(get(c, idx, "body_fat_pct"));
            m.bone = dbl(get(c, idx, "bone_kg"));
            m.muscle = dbl(get(c, idx, "muscle_pct"));
            m.water = dbl(get(c, idx, "water_pct"));
            m.metabolism = dbl(get(c, idx, "metabolism_kcal"));
            m.bodyAge = (int) lng(get(c, idx, "body_age"));
            m.viscera = dbl(get(c, idx, "visceral_fat"));
            m.r1 = dbl(get(c, idx, "impedance_r1"));
            m.score = (int) lng(get(c, idx, "score"));
            m.bw = dbl(get(c, idx, "bw_kg"));
            m.age = (int) lng(get(c, idx, "age"));
            m.height = (int) lng(get(c, idx, "height_cm"));
            m.sex = (int) lng(get(c, idx, "sex_code"));
            m.scaleProperty = (int) lng(get(c, idx, "scale_property"));
            m.productId = lng(get(c, idx, "product_id"));
            String rn8 = get(c, idx, "rn8");
            m.rn8 = rn8 == null || rn8.isEmpty() ? null : rn8;
            m.mtype = get(c, idx, "mtype");
            if (m.mtype == null || m.mtype.isEmpty()) m.mtype = "weight";
            m.uploadTime = get(c, idx, "upload_time");
            m.source = "import";
            if (m.weightTime != null && !m.weightTime.isEmpty() && m.weight > 0) rows.add(row);
        }
        return rows;
    }

    static String join(List<String> cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cols.get(i)));
        }
        return sb.toString();
    }

    static String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    static List<String> parseLine(String line, char delim) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cur.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == delim) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        out.add(cur.toString());
        return out;
    }

    private static String get(List<String> cols, Map<String, Integer> idx, String name) {
        Integer i = idx.get(name);
        if (i == null || i < 0 || i >= cols.size()) return "";
        String v = cols.get(i);
        return v == null ? "" : v.trim();
    }

    private static String num(double v) {
        if (v == 0) return "0";
        if (!Double.isFinite(v)) return "0";
        return Double.toString(v);
    }

    private static double dbl(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return 0;
        }
    }

    private static long lng(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            try {
                return Math.round(Double.parseDouble(s.trim().replace(',', '.')));
            } catch (Exception ignored) {
                return 0;
            }
        }
    }
}
