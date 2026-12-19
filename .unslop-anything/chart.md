# Chart

Stack: Kotlin + Jetpack Compose Material 3 (Android), SQLite via SQLiteOpenHelper, no analytics or ad SDKs
Platforms: Android phones
Visits: on

## Top tasks
1. Weigh yourself and save the reading (Measure tab)
2. Review weight history and body-composition measurements (History tab)
3. Import the OKOK backup or export all data (Import/Export tab)

## Users and context
Household members, one-handed, standing on the scale, needing a quick glanceable number and one-thumb actions.

## Brand
- Color: teal primary (#0E7C86) defined in MainActivity color schemes; light gray-green surfaces
- Type: platform default (Roboto) via Material typography
- Keep: teal accent and Romanian UI copy come from the user's own design screenshots

## Accepted
- dynamic-color: static brand scheme kept instead of Material You dynamic color, so the teal identity stays consistent across wallpapers (decided 2026-12-19)

## Off limits
- BLE protocol parsing, SQLite schema, and OKOK import/export formats: behavior and data flow do not change during design work
