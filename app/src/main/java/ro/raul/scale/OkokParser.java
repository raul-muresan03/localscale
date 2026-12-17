package ro.raul.scale;

import java.util.Locale;

/**
 * Parser for Chipsea/OKOK BLE advertisements.
 *
 * The observed scale broadcasts an unencrypted OKOK V2 frame in the
 * manufacturer-specific data. Android exposes that field including the
 * first two company-id bytes; byte 0 is 0xc0, byte 1 is the sequence,
 * bytes 2-3 are weight, bytes 4-5 are impedance R1, bytes 6-7 are the
 * product id (0x0a11 on the tested scale), byte 8 is scaleProperty and
 * bytes 9-14 are the MAC on unencrypted frames.
 */
public final class OkokParser {
    private OkokParser() {
    }

    public static final class Reading {
        public String deviceMac = "";
        public int seq;
        public double weightKg;
        public double impedanceR1;
        public int scaleProperty;
        public int productId;
        public int cmdId;
        public boolean encrypted;
        public int rssi;
        public String frameMac = "";
    }

    public static Reading parseScanRecord(byte[] scanRecord, String fallbackMac, int rssi) {
        if (scanRecord == null) return null;
        int offset = 0;
        while (offset < scanRecord.length) {
            int len = scanRecord[offset] & 0xff;
            if (len <= 0 || offset + 1 + len > scanRecord.length) break;
            int type = scanRecord[offset + 1] & 0xff;
            if (type == 0xff) {
                int dataStart = offset + 2;
                int dataLen = len - 1;
                byte[] payload = new byte[dataLen];
                System.arraycopy(scanRecord, dataStart, payload, 0, dataLen);
                Reading r = parseManufacturerPayload(payload, fallbackMac, rssi);
                if (r != null) return r;
            }
            offset += 1 + len;
        }
        return null;
    }

    public static Reading parseManufacturerPayload(byte[] p, String fallbackMac, int rssi) {
        if (p == null || p.length < 15) return null;
        if ((p[0] & 0xff) != 0xc0) return null;

        Reading r = new Reading();
        r.deviceMac = fallbackMac == null ? "" : fallbackMac.toUpperCase(Locale.ROOT);
        r.rssi = rssi;
        r.seq = p[1] & 0xff;
        r.encrypted = (p[4] & 0x80) != 0;
        r.productId = ((p[6] & 0xff) << 8) | (p[7] & 0xff);
        r.scaleProperty = p[8] & 0xff;
        r.cmdId = r.scaleProperty & 1;
        r.frameMac = mac(p, 9);

        if (r.encrypted) {
            // Encrypted OKOK V2 frames need the per-scale server key.
            // The tested scale is unencrypted, so MVP ignores encrypted frames
            // rather than guessing a key.
            return null;
        }

        int weightRaw = ((p[2] & 0xff) << 8) | (p[3] & 0xff);
        int rRaw = ((p[4] & 0xff) << 8) | (p[5] & 0xff);
        r.weightKg = convertWeight(weightRaw, p[2] & 0xff, p[3] & 0xff, r.scaleProperty);
        r.impedanceR1 = rRaw / 10.0;
        return r;
    }

    static double convertWeight(int raw, int hi, int lo, int scaleProperty) {
        int digitCode = (scaleProperty >> 1) & 3; // bit-string positions 5..6 in the original app
        double value;
        if (digitCode == 1) {
            value = raw;
        } else if (digitCode == 2) {
            value = raw / 100.0;
        } else {
            value = raw / 10.0;
        }

        int unitCode = (scaleProperty >> 3) & 3; // bit-string positions 3..4
        switch (unitCode) {
            case 1: // JIN
                return value * 0.5;
            case 2: // LB
                return value * 0.45359237;
            case 3: // ST: hi byte = stones, lo byte = pounds * 10
                double pounds = hi * 14.0 + lo / 10.0;
                return pounds * 0.45359237;
            default: // KG
                return value;
        }
    }

    private static String mac(byte[] p, int offset) {
        if (p.length < offset + 6) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            if (i > 0) sb.append(':');
            sb.append(String.format(Locale.ROOT, "%02X", p[offset + i] & 0xff));
        }
        return sb.toString();
    }
}
