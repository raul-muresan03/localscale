# LocalScale

Local-first Android app for a Chipsea/OKOK BLE smart scale. It reads weight and impedance from BLE advertisements, stores everything on the phone, and can import/export data without the vendor cloud app.

## Features

- BLE scanning for OKOK V2 advertisements; no GATT connection required for the tested scale.
- Live weight and impedance readings.
- Multiple profiles with history.
- Manual measurement entry.
- Import:
  - Native OKOK JSON (`login.json`, `role_<id>.json`, `mdata_ex` payloads, combined exports)
  - Native OKOK ZIP backup (`login.json` + one `role_<id>.json` per profile)
  - CSV files exported by LocalScale
- Export:
  - Native OKOK ZIP backup
  - Combined native JSON
  - CSV (one row per measurement, profile columns repeated)
- Import deduplication by profile + native measurement id, or profile + timestamp + weight when no native id exists.

## BLE format observed

The tested scale broadcasts an unencrypted OKOK V2 frame in manufacturer data. The payload starts with `0xc0`:

- byte 1: sequence
- bytes 2-3: raw weight (scaled according to `scaleProperty`)
- bytes 4-5: impedance R1 (`raw / 10`)
- bytes 6-7: product id (`0x0a11` on the tested scale)
- byte 8: `scaleProperty` (unit, decimal digits, cmd id)
- bytes 9-14: MAC address on unencrypted frames

Encrypted OKOK V2 frames require a per-scale server key and are ignored by the MVP parser; the tested scale uses unencrypted frames.

## Tech stack

- Java 17, classic Android framework UI (no runtime dependencies)
- SQLite via `SQLiteOpenHelper`
- Android SDK 36, minSdk 26
- Gradle 9.6.0, Android Gradle Plugin 9.5.3

## Build

Requires Android SDK 36 and JDK 17+.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
./gradlew lintDebug testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Notes

- Imported body-composition metrics are preserved as-is.
- New BLE/manual measurements store weight, impedance, and BMI calculated from profile height. The proprietary Chipsea body-composition algorithm is not ported yet.
- UI is intentionally minimal and functional rather than polished.
- BLE scanning is foreground-only.
