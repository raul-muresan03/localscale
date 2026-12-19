package ro.raul.scale

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.roundToLong

private enum class Tab { MEASURE, HISTORY, DATA }
private enum class ExportType { ZIP, JSON, CSV }

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C86),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F2EC),
    onPrimaryContainer = Color(0xFF064E4A),
    secondary = Color(0xFF4C635D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE8E3),
    onSecondaryContainer = Color(0xFF151D1A),
    tertiary = Color(0xFF8A6D1F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8B0),
    onTertiaryContainer = Color(0xFF3A2E00),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    surface = Color(0xFFF7F8FA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F4F4),
    surfaceContainer = Color(0xFFECEFF0),
    surfaceContainerHigh = Color(0xFFE4E8E9),
    surfaceContainerHighest = Color(0xFFDDE2E3),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFE8ECEF),
    onSurfaceVariant = Color(0xFF454A4A),
    outline = Color(0xFF727878),
    outlineVariant = Color(0xFFC2C8C7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD8CE),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504D),
    onPrimaryContainer = Color(0xFFB8F1EA),
    secondary = Color(0xFFB8CCC5),
    onSecondary = Color(0xFF22312C),
    secondaryContainer = Color(0xFF394A44),
    onSecondaryContainer = Color(0xFFD6E6DF),
    surface = Color(0xFF101413),
    surfaceContainerLowest = Color(0xFF0A0D0C),
    surfaceContainerLow = Color(0xFF151918),
    surfaceContainer = Color(0xFF1B201E),
    surfaceContainerHigh = Color(0xFF252B28),
    surfaceContainerHighest = Color(0xFF303834),
    onSurface = Color(0xFFE1E3E2),
    surfaceVariant = Color(0xFF1F2422),
    onSurfaceVariant = Color(0xFFC0C8C4),
    outline = Color(0xFF8A9290),
    outlineVariant = Color(0xFF454B49),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

class MainActivity : ComponentActivity() {
    private lateinit var db: ScaleDb
    private lateinit var prefs: SharedPreferences

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var leScanner: BluetoothLeScanner? = null

    private val profilesState = mutableStateOf<List<Profile>>(emptyList())
    private val selectedProfileIdState = mutableStateOf<Long?>(null)
    private val measurementsState = mutableStateOf<List<Measurement>>(emptyList())
    private val readingState = mutableStateOf<OkokParser.Reading?>(null)
    private val scanningState = mutableStateOf(false)
    private val scanStatusState = mutableStateOf("Scanare oprită.")
    private val ioStatusState = mutableStateOf("Alege un fișier pentru import sau export.")
    private val ioBusyState = mutableStateOf(false)
    private val macState = mutableStateOf("")
    private var lastSavedKey = ""
    private var pendingExportType = ExportType.ZIP

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) startScan() else scanStatusState.value = "Permisiune refuzată. Scanarea nu poate porni."
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == RESULT_OK && uri != null) {
            ioBusyState.value = true
            Thread {
                try {
                    val bytes = readUriBytes(uri)
                    val importResult = importBytes(bytes)
                    runOnUiThread {
                        ioBusyState.value = false
                        refreshAll()
                        ioStatusState.value = "Import finalizat: ${importResult.profiles} profiluri, " +
                            "${importResult.inserted} măsurători noi, ${importResult.skipped} duplicate/sărite."
                        toast("Import finalizat")
                    }
                } catch (e: Exception) {
                    runOnUiThread { ioBusyState.value = false; ioStatusState.value = "Import eșuat: ${e.message}" }
                    e.printStackTrace()
                }
            }.start()
        }
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == RESULT_OK && uri != null) {
            val type = pendingExportType
            ioBusyState.value = true
            Thread {
                try {
                    writeExport(uri, type)
                    runOnUiThread {
                        ioBusyState.value = false
                        ioStatusState.value = "Export finalizat."
                        toast("Export finalizat")
                    }
                } catch (e: Exception) {
                    runOnUiThread { ioBusyState.value = false; ioStatusState.value = "Export eșuat: ${e.message}" }
                    e.printStackTrace()
                }
            }.start()
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            if (result?.scanRecord == null) return
            val device: BluetoothDevice? = result.device
            val address = device?.address ?: ""
            val wanted = macState.value.trim().uppercase(Locale.US)
            if (wanted.isNotEmpty() && address.isNotEmpty() && !wanted.equals(address, ignoreCase = true)) return
            val scanRecord = result.scanRecord ?: return
            val reading = OkokParser.parseScanRecord(scanRecord.bytes, address, result.rssi) ?: return
            runOnUiThread { updateReading(reading) }
        }

        override fun onScanFailed(errorCode: Int) {
            runOnUiThread {
                scanningState.value = false
                scanStatusState.value = "Scanare eșuată, cod $errorCode"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        db = ScaleDb(this)
        prefs = getSharedPreferences("scale_prefs", MODE_PRIVATE)
        macState.value = prefs.getString("scale_mac", "") ?: ""
        refreshAll()
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, shapes = AppShapes) {
                AppRoot()
            }
        }
    }

    override fun onDestroy() {
        stopScan()
        if (::db.isInitialized) db.close()
        super.onDestroy()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun selectedProfile(): Profile? {
        val id = selectedProfileIdState.value ?: return null
        return profilesState.value.firstOrNull { it.localId == id }
    }

    private fun refreshAll(preferredId: Long? = selectedProfileIdState.value) {
        val all = db.allProfiles()
        profilesState.value = all
        val storedId = prefs.getLong("selected_profile_id", -1L).takeIf { it > 0 }
        val chosen = all.firstOrNull { it.localId == preferredId }
            ?: all.firstOrNull { it.localId == storedId }
            ?: all.firstOrNull { it.isMain == 1 }
            ?: all.firstOrNull()
        selectedProfileIdState.value = chosen?.localId
        if (chosen != null) prefs.edit().putLong("selected_profile_id", chosen.localId).apply()
        measurementsState.value = chosen?.let { db.measurementsForProfile(it.localId, 500) } ?: emptyList()
    }

    private fun selectProfile(id: Long) {
        selectedProfileIdState.value = id
        prefs.edit().putLong("selected_profile_id", id).apply()
        val profile = profilesState.value.firstOrNull { it.localId == id }
        measurementsState.value = profile?.let { db.measurementsForProfile(it.localId, 500) } ?: emptyList()
    }

    private fun saveMacPreference() {
        prefs.edit().putString("scale_mac", macState.value.trim().uppercase(Locale.US)).apply()
    }

    private fun ensurePermissionsAndStartScan() {
        saveMacPreference()
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                needed += Manifest.permission.BLUETOOTH_SCAN
            }
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (needed.isEmpty()) startScan() else {
            scanStatusState.value = "Aștept permisiunea Bluetooth…"
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun startScan() {
        saveMacPreference()
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            scanStatusState.value = "Bluetooth indisponibil pe acest telefon."
            return
        }
        if (!adapter.isEnabled) {
            scanStatusState.value = "Pornește Bluetooth-ul telefonului și reîncearcă."
            return
        }
        leScanner = adapter.bluetoothLeScanner
        val scanner = leScanner
        if (scanner == null) {
            scanStatusState.value = "BLE scanner indisponibil."
            return
        }
        try {
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
            scanner.startScan(null, settings, scanCallback)
            scanningState.value = true
            val mac = macState.value.trim()
            scanStatusState.value = if (mac.isEmpty()) "Scanează cântarul OKOK…" else "Scanează cântarul $mac…"
            if (readingState.value == null) scanStatusState.value += " Urcă-te pe cântar."
        } catch (e: SecurityException) {
            scanStatusState.value = "Permisiune Bluetooth refuzată de sistem: ${e.message}"
        } catch (e: Exception) {
            scanStatusState.value = "Eroare la pornirea scanării: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScan() {
        try {
            if (leScanner != null && scanningState.value) leScanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }
        scanningState.value = false
        if (::prefs.isInitialized) scanStatusState.value = "Scanare oprită."
    }

    private fun updateReading(reading: OkokParser.Reading) {
        readingState.value = reading
        if (macState.value.isBlank() && reading.deviceMac.isNotEmpty()) {
            macState.value = reading.deviceMac
            saveMacPreference()
        }
        scanStatusState.value = if (reading.weightKg <= 0) {
            "Cântar detectat • seq ${reading.seq} • RSSI ${reading.rssi}"
        } else {
            "Scanare activă • produs ${reading.productId} • RSSI ${reading.rssi}"
        }
    }

    private fun baseMeasurement(profile: Profile, time: String): Measurement {
        val m = Measurement()
        m.profileId = profile.localId
        m.nativeRoleId = profile.nativeId
        m.accountId = profile.accountId
        m.weightTime = time
        m.uploadTime = ""
        m.height = profile.heightCm
        m.sex = profile.sexCode()
        m.age = computeAge(profile.birthday, time)
        m.mtype = "weight"
        m.source = "manual"
        return m
    }

    private fun saveCurrentReading() {
        val profile = selectedProfile() ?: run { toast("Selectează mai întâi un profil"); return }
        val reading = readingState.value
        if (reading == null || reading.weightKg <= 0) {
            toast("Nicio greutate validă încă. Pornește scanarea și urcă-te pe cântar.")
            return
        }
        val key = "${reading.deviceMac}|${reading.seq}|${reading.weightKg}"
        if (key == lastSavedKey) {
            toast("Această citire a fost deja salvată. Așteaptă altă citire.")
            return
        }
        val m = baseMeasurement(profile, nowText())
        m.weight = round1(reading.weightKg)
        m.r1 = reading.impedanceR1
        m.scaleProperty = reading.scaleProperty
        m.productId = reading.productId.toLong()
        m.seq = reading.seq
        m.deviceMac = reading.deviceMac
        m.scaleWeight = trimNum(m.weight)
        m.source = "ble"
        m.bmi = computeBmi(m.weight, profile.heightCm)
        if (db.insertMeasurement(m) > 0) {
            lastSavedKey = key
            refreshAll(profile.localId)
            toast("Măsurătoare salvată: ${trimNum(m.weight)} kg")
        } else {
            toast("Citirea nu a putut fi salvată (duplicat?).")
        }
    }

    private fun addProfileManually(name: String, heightCm: Int, birthday: String, sexText: String) {
        val p = Profile()
        p.nickname = name
        p.heightCm = heightCm
        p.birthday = birthday
        p.sex = if (sexText == "Femeie") "女" else "男"
        val now = nowText()
        p.createTime = now
        p.modifyTime = now
        val id = db.insertProfile(p)
        refreshAll(id)
        toast("Profil adăugat")
    }

    private fun deleteSelectedProfile() {
        val profile = selectedProfile() ?: return
        db.deleteProfile(profile.localId)
        selectedProfileIdState.value = null
        refreshAll()
        toast("Profil șters")
    }

    private fun deleteMeasurement(measurement: Measurement) {
        db.deleteMeasurement(measurement.localId)
        refreshAll()
    }

    private fun addManualMeasurement(weight: Double, fat: Double, water: Double, muscle: Double, impedance: Double) {
        val profile = selectedProfile() ?: return
        val m = baseMeasurement(profile, nowText())
        m.weight = weight
        m.axunge = fat
        m.water = water
        m.muscle = muscle
        m.r1 = impedance
        m.bmi = computeBmi(weight, profile.heightCm)
        m.scaleWeight = trimNum(weight)
        m.source = "manual"
        if (db.insertMeasurement(m) > 0) {
            lastSavedKey = ""
            refreshAll(profile.localId)
            toast("Măsurătoare salvată")
        } else toast("Măsurătoarea există deja sau nu a putut fi salvată")
    }

    private fun startImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/csv", "application/zip", "application/octet-stream"))
        }
        importLauncher.launch(intent)
    }

    private fun startExport(type: ExportType) {
        pendingExportType = type
        val (mime, name) = when (type) {
            ExportType.ZIP -> "application/zip" to "scale-backup-native.zip"
            ExportType.JSON -> "application/json" to "scale-export-native.json"
            ExportType.CSV -> "text/csv" to "scale-export.csv"
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = mime
            putExtra(Intent.EXTRA_TITLE, name)
        }
        exportLauncher.launch(intent)
    }

    private fun readUriBytes(uri: Uri): ByteArray {
        val input: InputStream = contentResolver.openInputStream(uri) ?: throw IOException("Nu pot deschide fișierul selectat")
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > 25 * 1024 * 1024) {
                input.close()
                throw IOException("Fișier prea mare pentru MVP (max 25 MB)")
            }
            out.write(buffer, 0, n)
        }
        input.close()
        return out.toByteArray()
    }

    private data class ImportResult(var profiles: Int = 0, var inserted: Int = 0, var skipped: Int = 0)

    private fun importBytes(bytes: ByteArray): ImportResult {
        val bundle = NativeJson.ImportBundle()
        if (isZip(bytes)) {
            ZipInputStream(ByteArrayInputStream(bytes), StandardCharsets.UTF_8).use { zin ->
                var entry = zin.nextEntry
                val buffer = ByteArray(8192)
                while (entry != null) {
                    val name = entry.name.lowercase(Locale.US)
                    if (!entry.isDirectory && (name.endsWith(".json") || name.endsWith(".csv"))) {
                        val out = ByteArrayOutputStream()
                        while (true) {
                            val n = zin.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                        }
                        val text = String(out.toByteArray(), StandardCharsets.UTF_8)
                        if (name.endsWith(".csv")) addCsvRows(bundle, CsvCodec.parse(text))
                        else mergeBundle(bundle, NativeJson.parseAny(text))
                    }
                    entry = zin.nextEntry
                }
            }
        } else {
            val text = String(bytes, StandardCharsets.UTF_8)
            val trimmed = stripBom(text).trim()
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                mergeBundle(bundle, NativeJson.parseAny(trimmed))
            } else {
                addCsvRows(bundle, CsvCodec.parse(text))
            }
        }
        return importBundle(bundle)
    }

    private fun mergeBundle(target: NativeJson.ImportBundle, source: NativeJson.ImportBundle) {
        target.profiles.addAll(source.profiles)
        target.measurements.addAll(source.measurements)
    }

    private fun addCsvRows(bundle: NativeJson.ImportBundle, rows: List<CsvCodec.Row>) {
        for (row in rows) {
            row.profile?.let { p ->
                if (p.nativeId == 0L && p.localId > 0) p.nativeId = p.localId
                bundle.profiles.add(p)
            }
            row.measurement?.let { m ->
                if (m.nativeRoleId == 0L && row.profile != null && row.profile.nativeId > 0) {
                    m.nativeRoleId = row.profile.nativeId
                }
                bundle.measurements.add(m)
            }
        }
    }

    private fun importBundle(bundle: NativeJson.ImportBundle): ImportResult {
        val result = ImportResult()
        val conn: SQLiteDatabase = db.writableDatabase
        conn.beginTransaction()
        try {
            val nativeToLocal = HashMap<Long, Long>()
            val importedLocalIds = HashSet<Long>()
            for (p in bundle.profiles) {
                if (p.nickname.isNullOrEmpty()) p.nickname = if (p.nativeId > 0) "Import ${p.nativeId}" else "Import"
                val localId = db.upsertImportedProfile(p)
                importedLocalIds.add(localId)
                if (p.nativeId > 0) nativeToLocal[p.nativeId] = localId
            }
            result.profiles = importedLocalIds.size
            for (m in bundle.measurements) {
                var localProfileId = 0L
                if (m.nativeRoleId > 0 && nativeToLocal.containsKey(m.nativeRoleId)) {
                    localProfileId = nativeToLocal[m.nativeRoleId] ?: 0L
                } else if (m.profileId > 0) {
                    localProfileId = m.profileId
                } else if (bundle.profiles.size == 1) {
                    localProfileId = bundle.profiles[0].localId
                    if (m.nativeRoleId == 0L) m.nativeRoleId = bundle.profiles[0].nativeId
                }
                if (localProfileId <= 0) { result.skipped++; continue }
                val owner = db.profileByLocalId(localProfileId) ?: run { result.skipped++; continue }
                m.profileId = localProfileId
                if (m.nativeRoleId == 0L) m.nativeRoleId = owner.nativeId
                if (m.accountId == 0L) m.accountId = owner.accountId
                if (m.height == 0) m.height = owner.heightCm
                if (m.sex == 0) m.sex = owner.sexCode()
                if (m.age == 0) m.age = computeAge(owner.birthday, m.weightTime)
                if (m.scaleWeight.isNullOrEmpty()) m.scaleWeight = trimNum(m.weight)
                if (m.source.isNullOrEmpty()) m.source = "import"
                if (m.weight <= 0 || m.weightTime.isNullOrEmpty()) { result.skipped++; continue }
                if (db.insertMeasurementIfNew(m)) result.inserted++ else result.skipped++
            }
            conn.setTransactionSuccessful()
            return result
        } finally {
            conn.endTransaction()
        }
    }

    private fun writeExport(uri: Uri, type: ExportType) {
        val out = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Nu pot crea fișierul destinație")
        out.use {
            val allProfiles = db.allProfiles()
            val byProfile = groupMeasurementsAsc(allProfiles)
            when (type) {
                ExportType.ZIP -> {
                    ZipOutputStream(it, StandardCharsets.UTF_8).use { zip ->
                        putZipEntry(zip, "login.json", NativeJson.exportLogin(allProfiles).toString(2))
                        for (p in allProfiles) {
                            val id = if (p.nativeId > 0) p.nativeId else p.localId
                            putZipEntry(zip, "role_$id.json", NativeJson.exportRoleBundle(p, byProfile[p.localId]).toString(2))
                        }
                    }
                }
                ExportType.JSON -> it.write(NativeJson.exportCombined(allProfiles, byProfile).toString(2).toByteArray(StandardCharsets.UTF_8))
                ExportType.CSV -> {
                    val rows = ArrayList<CsvCodec.Row>()
                    for (p in allProfiles) {
                        val ms = byProfile[p.localId] ?: continue
                        for (m in ms) {
                            val row = CsvCodec.Row()
                            row.profile = p
                            row.measurement = m
                            rows.add(row)
                        }
                    }
                    it.write(CsvCodec.write(rows).toByteArray(StandardCharsets.UTF_8))
                }
            }
        }
    }

    private fun groupMeasurementsAsc(allProfiles: List<Profile>): Map<Long, List<Measurement>> {
        val map = HashMap<Long, MutableList<Measurement>>()
        for (p in allProfiles) map[p.localId] = ArrayList()
        for (m in db.allMeasurementsAsc()) map[m.profileId]?.add(m)
        return map
    }

    private fun putZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() && bytes[2] == 3.toByte() && bytes[3] == 4.toByte()

    private fun stripBom(s: String): String = if (s.startsWith("\uFEFF")) s.substring(1) else s

    private fun computeBmi(weightKg: Double, heightCm: Int): Double {
        if (heightCm <= 0 || weightKg <= 0) return 0.0
        val meters = heightCm / 100.0
        return round1(weightKg / (meters * meters))
    }

    private fun computeAge(birthday: String?, atTime: String?): Int {
        return try {
            if (birthday.isNullOrEmpty() || birthday.length < 10 || atTime.isNullOrEmpty() || atTime.length < 10) 0
            else Period.between(LocalDate.parse(birthday.substring(0, 10)), LocalDate.parse(atTime.substring(0, 10))).years
        } catch (_: Exception) {
            0
        }
    }

    private fun nowText(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))

    private fun round1(v: Double): Double = (v * 10).roundToLong() / 10.0

    private fun trimNum(v: Double): String {
        if (!v.isFinite()) return "0"
        if (kotlin.math.abs(v - kotlin.math.round(v)) < 0.0000001) return v.roundToLong().toString()
        var s = String.format(Locale.US, "%.4f", v)
        while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) s = s.substring(0, s.length - 1)
        return s
    }

    // ---------- Compose UI ----------

    @Composable
    private fun AppRoot() {
        var tab by remember { mutableStateOf(Tab.MEASURE) }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = tab == Tab.MEASURE,
                        onClick = { tab = Tab.MEASURE },
                        icon = { Icon(painterResource(R.drawable.ic_scale), contentDescription = "Măsurare") },
                        label = { Text("Măsurare") }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.HISTORY,
                        onClick = { tab = Tab.HISTORY },
                        icon = { Icon(painterResource(R.drawable.ic_history), contentDescription = "Istoric") },
                        label = { Text("Istoric") }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.DATA,
                        onClick = { tab = Tab.DATA },
                        icon = { Icon(painterResource(R.drawable.ic_import_export), contentDescription = "Import/Export") },
                        label = { Text("Import/Export") }
                    )
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(padding)) {
                when (tab) {
                    Tab.MEASURE -> MeasureScreen()
                    Tab.HISTORY -> HistoryScreen()
                    Tab.DATA -> DataScreen()
                }
            }
        }
    }

    @Composable
    private fun MeasureScreen() {
        var showAddProfile by remember { mutableStateOf(false) }
        var showManual by remember { mutableStateOf(false) }
        var showDeleteProfile by remember { mutableStateOf(false) }
        var showAdvancedScale by remember { mutableStateOf(macState.value.isNotBlank()) }
        val profile = selectedProfile()
        val reading = readingState.value
        val scanning = scanningState.value

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LocalScale", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusChip(if (scanning) "Scanare activă" else "Scanare oprită", scanning)
                }
            }

            item {
                AppCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Greutate curentă", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontSize = 56.sp, fontWeight = FontWeight.Bold)) {
                                    append(if (reading == null) "—" else String.format(Locale.US, "%.2f", reading.weightKg))
                                }
                                withStyle(SpanStyle(fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" kg") }
                            },
                            textAlign = TextAlign.Center
                        )
                        Text(
                            if (reading == null) "Nicio citire încă. Pornește scanarea și urcă-te pe cântar." else if (reading.weightKg <= 0) "Cântar detectat. Urcă-te pe cântar." else "Citire live de pe cântar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(Space.sm))
                        Text(
                            if (reading == null) "Impedanță R1: —" else "Impedanță R1: ${trimNum(reading.impedanceR1)} Ω • seq ${reading.seq} • ${reading.rssi} dBm",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Button(
                        onClick = { if (scanning) stopScan() else ensurePermissionsAndStartScan() },
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null)
                        Spacer(Modifier.width(Space.sm))
                        Text(if (scanning) "Oprește scanarea" else "Pornește scanarea")
                    }
                    FilledTonalButton(
                        onClick = { saveCurrentReading() },
                        enabled = reading != null && reading.weightKg > 0 && profile != null,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Salvează măsurătoarea") }
                    TextButton(onClick = { showManual = true }, enabled = profile != null, modifier = Modifier.fillMaxWidth()) {
                        Text("Adaugă măsurătoare manual")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text("Profiluri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    ProfilesRow(onAdd = { showAddProfile = true })
                    if (profile == null) {
                        Text("Niciun profil. Adaugă unul sau importă backup-ul OKOK din fila Import/Export.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(profileDetailsLine(profile), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text("Cântar Bluetooth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(if (macState.value.isBlank()) "Orice cântar OKOK din apropiere" else "Cântarul ${macState.value.trim().uppercase(Locale.US)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Stocat doar pe telefon, fără cont sau cloud.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showAdvancedScale = !showAdvancedScale }) {
                            Text(if (showAdvancedScale) "Ascunde" else "Avansat")
                        }
                    }
                    if (showAdvancedScale) {
                        Spacer(Modifier.height(Space.md))
                        OutlinedTextField(
                            value = macState.value,
                            onValueChange = { macState.value = it; saveMacPreference() },
                            label = { Text("MAC cântar") },
                            placeholder = { Text("Gol = orice cântar OKOK") },
                            supportingText = { Text("Folosește doar dacă ai mai multe cântare în apropiere.") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (showAddProfile) {
            AddProfileDialog(onDismiss = { showAddProfile = false }) { name, height, birthday, female ->
                showAddProfile = false
                addProfileManually(name, height, birthday, if (female) "Femeie" else "Bărbat")
            }
        }
        if (showManual && profile != null) {
            ManualMeasurementDialog(onDismiss = { showManual = false }) { w, fat, water, muscle, impedance ->
                showManual = false
                addManualMeasurement(w, fat, water, muscle, impedance)
            }
        }
        if (showDeleteProfile && profile != null) {
            ConfirmDialog(
                title = "Șterge profilul?",
                text = "Profilul ${profile.nickname} și toate măsurătorile lui vor fi șterse.",
                confirmText = "Șterge",
                onDismiss = { showDeleteProfile = false },
                onConfirm = { showDeleteProfile = false; deleteSelectedProfile() }
            )
        }
    }

    @Composable
    private fun HistoryScreen() {
        var showAddProfile by remember { mutableStateOf(false) }
        var showDeleteProfile by remember { mutableStateOf(false) }
        var toDelete by remember { mutableStateOf<Measurement?>(null) }
        val profile = selectedProfile()
        val measurements = measurementsState.value

        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("Istoric măsurători", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            ProfilesRow(onAdd = { showAddProfile = true })
            Spacer(Modifier.height(12.dp))
            if (profile == null) {
                EmptyState("Niciun profil selectat.", "Adaugă un profil sau importă backup-ul OKOK din fila Import/Export.")
            } else {
                ProfileSummaryCard(profile = profile, measurements = measurements, onDeleteProfile = { showDeleteProfile = true })
                Spacer(Modifier.height(12.dp))
                WeightTrendChart(measurements)
                Spacer(Modifier.height(12.dp))
                if (measurements.isEmpty()) {
                    EmptyState("Nicio măsurătoare încă.", "Măsurătorile salvate pentru ${profile.nickname} vor apărea aici.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                        items(measurements, key = { it.localId }) { m ->
                            MeasurementCard(m) { toDelete = m }
                        }
                    }
                }
            }
        }

        if (showAddProfile) {
            AddProfileDialog(onDismiss = { showAddProfile = false }) { name, height, birthday, female ->
                showAddProfile = false
                addProfileManually(name, height, birthday, if (female) "Femeie" else "Bărbat")
            }
        }
        if (showDeleteProfile && profile != null) {
            ConfirmDialog(
                title = "Șterge profilul?",
                text = "Profilul ${profile.nickname} și toate măsurătorile lui vor fi șterse.",
                confirmText = "Șterge",
                onDismiss = { showDeleteProfile = false },
                onConfirm = { showDeleteProfile = false; deleteSelectedProfile() }
            )
        }
        toDelete?.let { m ->
            ConfirmDialog(
                title = "Șterge măsurătoarea?",
                text = formatMeasurementShort(m),
                confirmText = "Șterge",
                onDismiss = { toDelete = null },
                onConfirm = { toDelete = null; deleteMeasurement(m) }
            )
        }
    }

    @Composable
    private fun DataScreen() {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Text("Import / Export", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ioBusyState.value) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(Space.sm))
                        }
                        Text(ioStatusState.value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
            item {
                AppCard {
                    Text("Import", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Alege un fișier ZIP/JSON nativ OKOK sau CSV. Profilurile și măsurătorile se deduplică automat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { startImport() }, enabled = !ioBusyState.value, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Import fișier")
                    }
                }
            }
            item {
                AppCard {
                    Text("Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Text("Toate profilurile și măsurătorile, într-un singur fișier.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Space.md))
                    ExportButton("Export ZIP nativ OKOK") { startExport(ExportType.ZIP) }
                    Text("Backup complet, în formatul aplicației originale.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Space.sm))
                    ExportButton("Export JSON nativ") { startExport(ExportType.JSON) }
                    Text("Un singur fișier JSON cu toate profilurile.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Space.sm))
                    ExportButton("Export CSV") { startExport(ExportType.CSV) }
                    Text("Tabel pentru foi de calcul și analiză.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    @Composable
    private fun ExportButton(title: String, onClick: () -> Unit) {
        FilledTonalButton(onClick = onClick, enabled = !ioBusyState.value, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
        }
    }

    @Composable
    private fun AppCard(content: @Composable () -> Unit) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(Space.lg)) { content() }
        }
    }

    @Composable
    private fun StatusChip(text: String, active: Boolean) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    @Composable
    private fun InfoChip(text: String) {
        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun FlowRowChips(chips: List<String>) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            chips.forEach { chip -> InfoChip(chip) }
        }
    }

    @Composable
    private fun ProfilesRow(onAdd: () -> Unit) {
        val profiles = profilesState.value
        val selectedId = selectedProfileIdState.value
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(profiles, key = { it.localId }) { p ->
                val selected = p.localId == selectedId
                Surface(
                    onClick = { selectProfile(p.localId) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                        Text(p.nickname.ifBlank { "Profil ${p.localId}" }, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
            item {
                Surface(onClick = onAdd, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, contentDescription = "Adaugă profil", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }

    @Composable
    private fun ProfileSummaryCard(profile: Profile, measurements: List<Measurement>, onDeleteProfile: () -> Unit) {
        AppCard {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(profile.nickname, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(profileDetailsLine(profile), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDeleteProfile) {
                    Icon(Icons.Filled.Delete, contentDescription = "Șterge profilul", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(12.dp))
            val sortedByWeight = measurements.map { it.weight }.filter { it > 0 }
            StatRow(
                leftLabel = "Măsurători",
                leftValue = measurements.size.toString(),
                rightLabel = "Ultima",
                rightValue = measurements.firstOrNull()?.let { shortDate(it.weightTime) } ?: "—"
            )
            Spacer(Modifier.height(8.dp))
            StatRow(
                leftLabel = "Minimă",
                leftValue = sortedByWeight.minOrNull()?.let { trimNum(it) + " kg" } ?: "—",
                rightLabel = "Maximă",
                rightValue = sortedByWeight.maxOrNull()?.let { trimNum(it) + " kg" } ?: "—"
            )

        }
    }

    @Composable
    private fun StatRow(leftLabel: String, leftValue: String, rightLabel: String, rightValue: String) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(leftLabel, leftValue, Modifier.weight(1f))
            StatBox(rightLabel, rightValue, Modifier.weight(1f))
        }
    }

    @Composable
    private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = modifier) {
            Column(Modifier.padding(12.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    @Composable
    private fun WeightTrendChart(measurementsDesc: List<Measurement>) {
        val asc = measurementsDesc.sortedBy { it.weightTime }.filter { it.weight > 0 }
        if (asc.size < 2) return
        val weights = asc.map { it.weight }
        var minW = weights.min()
        var maxW = weights.max()
        if (maxW <= minW) maxW = minW + 1.0
        val delta = asc.last().weight - asc[asc.size - 2].weight
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tendință greutate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${humanDateTime(asc.first().weightTime)} - ${humanDateTime(asc.last().weightTime)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                InfoChip("${if (delta > 0) "+" else ""}${trimNum(delta)} kg față de ultima")
            }
            Spacer(Modifier.height(Space.sm))
            Box(Modifier.fillMaxWidth().height(150.dp)) {
                val lineColor = MaterialTheme.colorScheme.primary
                val gridColor = MaterialTheme.colorScheme.outlineVariant
                Canvas(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 10.dp)) {
                    val left = 0f
                    val right = size.width
                    val top = 0f
                    val bottom = size.height
                    drawLine(gridColor, Offset(left, top), Offset(right, top), strokeWidth = 1f)
                    drawLine(gridColor, Offset(left, bottom), Offset(right, bottom), strokeWidth = 1f)
                    val stepX = (right - left) / (asc.size - 1).coerceAtLeast(1)
                    val points = weights.mapIndexed { index, w ->
                        val y = bottom - (((w - minW) / (maxW - minW)).toFloat() * (bottom - top))
                        Offset(left + index * stepX, y)
                    }
                    val path = Path().apply {
                        points.forEachIndexed { index, point ->
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                    }
                    drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    points.lastOrNull()?.let { drawCircle(lineColor, radius = 5.dp.toPx(), center = it) }
                }
                Text("${trimNum(maxW)} kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.TopStart))
                Text("${trimNum(minW)} kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomStart))
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun MeasurementCard(m: Measurement, onDelete: () -> Unit) {
        var confirming by remember { mutableStateOf(false) }
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    confirming = true
                    false
                } else false
            }
        )
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            backgroundContent = {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Șterge", tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(humanDateTime(m.weightTime), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconButton(onClick = { confirming = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Șterge măsurătoarea", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${trimNum(m.weight)}", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text(" kg", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                        Spacer(Modifier.weight(1f))
                        if (m.bmi > 0) InfoChip("BMI ${trimNum(m.bmi)}")
                    }
                    val chips = buildList {
                        if (m.axunge > 0) add("Grăsime ${trimNum(m.axunge)}%")
                        if (m.water > 0) add("Apă ${trimNum(m.water)}%")
                        if (m.muscle > 0) add("Mușchi ${trimNum(m.muscle)}%")
                        if (m.bone > 0) add("Oase ${trimNum(m.bone)} kg")
                        if (m.metabolism > 0) add("Metabolism ${trimNum(m.metabolism)}")
                        if (m.bodyAge > 0) add("Vârstă corporală ${m.bodyAge}")
                        if (m.viscera > 0) add("Visceral ${trimNum(m.viscera)}")
                        if (m.r1 > 0) add("R1 ${trimNum(m.r1)} Ω")
                    }
                    if (chips.isNotEmpty()) {
                        Spacer(Modifier.height(Space.sm))
                        FlowRowChips(chips)
                    }
                }
            }
        }
        if (confirming) {
            ConfirmDialog(
                title = "Șterge măsurătoarea?",
                text = formatMeasurementShort(m),
                confirmText = "Șterge",
                onDismiss = { confirming = false },
                onConfirm = { confirming = false; onDelete() }
            )
        }
    }

    @Composable
    private fun EmptyState(title: String, subtitle: String) {
        AppCard {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun ConfirmDialog(title: String, text: String, confirmText: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Renunță") } }
        )
    }

    @Composable
    private fun AddProfileDialog(onDismiss: () -> Unit, onConfirm: (String, Int, String, Boolean) -> Unit) {
        var name by remember { mutableStateOf("") }
        var height by remember { mutableStateOf("") }
        var birthday by remember { mutableStateOf("") }
        var female by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Adaugă profil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DialogField(name, { name = it }, "Nume profil", "ex. Raul")
                    DialogField(height, { height = it }, "Înălțime (cm)", "ex. 185", numeric = true)
                    DialogField(birthday, { birthday = it }, "Zi de naștere", "yyyy-mm-dd")
                    Text("Sex", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !female, onClick = { female = false }, label = { Text("Bărbat") })
                        FilterChip(selected = female, onClick = { female = true }, label = { Text("Femeie") })
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isBlank()) error = "Numele este obligatoriu."
                    else onConfirm(name.trim(), height.toIntOrNull() ?: 0, birthday.trim(), female)
                }) { Text("Salvează") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Renunță") } }
        )
    }

    @Composable
    private fun ManualMeasurementDialog(onDismiss: () -> Unit, onConfirm: (Double, Double, Double, Double, Double) -> Unit) {
        var weight by remember { mutableStateOf("") }
        var fat by remember { mutableStateOf("") }
        var water by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf("") }
        var impedance by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Măsurătoare manuală") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DialogField(weight, { weight = it }, "Greutate (kg) *", "ex. 97.7", numeric = true)
                    DialogField(fat, { fat = it }, "Grăsime (%)", "opțional", numeric = true)
                    DialogField(water, { water = it }, "Apă (%)", "opțional", numeric = true)
                    DialogField(muscle, { muscle = it }, "Mușchi (%)", "opțional", numeric = true)
                    DialogField(impedance, { impedance = it }, "Impedanță R1 (Ω)", "opțional", numeric = true)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = parseDoubleOrNull(weight)
                    if (w == null || w <= 0) error = "Greutatea este obligatorie."
                    else onConfirm(w, parseDoubleOrNull(fat) ?: 0.0, parseDoubleOrNull(water) ?: 0.0, parseDoubleOrNull(muscle) ?: 0.0, parseDoubleOrNull(impedance) ?: 0.0)
                }) { Text("Salvează") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Renunță") } }
        )
    }

    @Composable
    private fun DialogField(value: String, onChange: (String) -> Unit, label: String, placeholder: String, numeric: Boolean = false) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
            modifier = Modifier.fillMaxWidth()
        )
    }

    private fun parseDoubleOrNull(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

    private fun profileDetailsLine(p: Profile): String {
        val parts = mutableListOf<String>()
        if (p.heightCm > 0) parts += "Înălțime ${p.heightCm} cm"
        if (!p.birthday.isNullOrEmpty()) parts += "Zi de naștere ${p.birthday}"
        val sexLabel = when (p.sexCode()) {
            1 -> "Bărbat"
            2 -> "Femeie"
            else -> if (!p.sex.isNullOrEmpty()) p.sex else null
        }
        if (!sexLabel.isNullOrEmpty()) parts += "Sex $sexLabel"
        return parts.joinToString(" | ")
    }

    private fun formatMeasurementShort(m: Measurement): String {
        val sb = StringBuilder("${humanDateTime(m.weightTime)} - ${trimNum(m.weight)} kg")
        if (m.bmi > 0) sb.append(" • BMI ${trimNum(m.bmi)}")
        if (m.axunge > 0) sb.append(" • grăsime ${trimNum(m.axunge)}%")
        if (m.water > 0) sb.append(" • apă ${trimNum(m.water)}%")
        if (m.muscle > 0) sb.append(" • mușchi ${trimNum(m.muscle)}%")
        if (m.r1 > 0) sb.append(" • R1 ${trimNum(m.r1)}")
        return sb.toString()
    }

    private fun shortDate(dateTime: String): String = if (dateTime.length >= 10) dateTime.substring(0, 10) else dateTime

    private fun humanDateTime(dateTime: String): String {
        return try {
            val parsed = LocalDateTime.parse(dateTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))
            parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("ro-RO")))
        } catch (_: Exception) {
            dateTime
        }
    }
}
