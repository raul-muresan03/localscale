package ro.raul.scale;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int REQ_PERMISSIONS = 10;
    private static final int REQ_IMPORT = 100;
    private static final int REQ_EXPORT_ZIP = 101;
    private static final int REQ_EXPORT_JSON = 102;
    private static final int REQ_EXPORT_CSV = 103;
    private static final int MAX_IMPORT_BYTES = 25 * 1024 * 1024;

    private ScaleDb db;
    private SharedPreferences prefs;

    private Spinner profileSpinner;
    private ArrayAdapter<Profile> profileAdapter;
    private final List<Profile> profiles = new ArrayList<>();
    private Profile selectedProfile;

    private EditText macEdit;
    private TextView profileInfo;
    private TextView scanStatus;
    private TextView liveText;
    private TextView ioStatus;
    private TextView historyTitle;
    private Button scanButton;
    private ListView historyList;
    private ArrayAdapter<String> historyAdapter;
    private final List<Measurement> historyMeasurements = new ArrayList<>();

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner leScanner;
    private boolean scanning;
    private OkokParser.Reading lastReading;
    private String lastSavedKey = "";

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            if (result == null || result.getScanRecord() == null) return;
            BluetoothDevice device = result.getDevice();
            String address = device == null ? "" : device.getAddress();
            String wanted = macEdit == null ? "" : macEdit.getText().toString().trim().toUpperCase(Locale.US);
            if (!wanted.isEmpty() && address != null && !wanted.equalsIgnoreCase(address)) return;
            OkokParser.Reading reading = OkokParser.parseScanRecord(
                    result.getScanRecord().getBytes(), address, result.getRssi());
            if (reading == null) return;
            runOnUiThread(() -> updateReading(reading));
        }

        @Override
        public void onScanFailed(int errorCode) {
            runOnUiThread(() -> {
                scanning = false;
                updateScanButton();
                scanStatus.setText("Scanare eșuată, cod " + errorCode);
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new ScaleDb(this);
        prefs = getSharedPreferences("scale_prefs", MODE_PRIVATE);
        buildUi();
        refreshProfiles();
    }

    @Override
    protected void onDestroy() {
        stopScan();
        if (db != null) db.close();
        super.onDestroy();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView title = text("LocalScale", 24, true);
        root.addView(title);
        root.addView(text("Cântar OKOK/Chipsea prin BLE, fără cloud.", 14, false));

        profileSpinner = new Spinner(this);
        profileSpinner.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        profileSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                selectedProfile = position >= 0 && position < profiles.size() ? profiles.get(position) : null;
                refreshProfileInfo();
                refreshHistory();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedProfile = null;
                refreshProfileInfo();
                refreshHistory();
            }
        });
        root.addView(label("Profil"));
        root.addView(profileSpinner);

        LinearLayout profileButtons = horizontalRow();
        Button addProfile = button("Adaugă profil");
        addProfile.setLayoutParams(horizontalButtonParams());
        addProfile.setOnClickListener(v -> showAddProfileDialog());
        Button deleteProfile = button("Șterge profil");
        deleteProfile.setLayoutParams(horizontalButtonParams());
        deleteProfile.setOnClickListener(v -> confirmDeleteProfile());
        profileButtons.addView(addProfile);
        profileButtons.addView(deleteProfile);
        root.addView(profileButtons);

        profileInfo = text("", 14, false);
        root.addView(profileInfo);

        root.addView(space());
        root.addView(text("Măsurare", 18, true));
        macEdit = new EditText(this);
        macEdit.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        macEdit.setHint("MAC cântar (gol = orice OKOK)");
        macEdit.setSingleLine(true);
        macEdit.setText(prefs.getString("scale_mac", ""));
        macEdit.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) saveMacPreference();
        });
        root.addView(macEdit);

        scanStatus = text("Scanare oprită.", 14, false);
        root.addView(scanStatus);
        liveText = text("Nicio citire încă.", 20, true);
        root.addView(liveText);

        scanButton = button("Pornește scanarea BLE");
        scanButton.setOnClickListener(v -> {
            if (scanning) stopScan();
            else ensurePermissionsAndStartScan();
        });
        root.addView(scanButton);

        Button saveCurrent = button("Salvează măsurătoarea curentă");
        saveCurrent.setOnClickListener(v -> saveCurrentReading());
        root.addView(saveCurrent);

        Button addManual = button("Adaugă măsurătoare manual");
        addManual.setOnClickListener(v -> showManualMeasurementDialog());
        root.addView(addManual);

        root.addView(space());
        root.addView(text("Import / export", 18, true));
        ioStatus = text("Fișiere suportate: JSON nativ OKOK, ZIP nativ OKOK, CSV.", 14, false);
        root.addView(ioStatus);

        Button importButton = button("Import fișier JSON / ZIP / CSV");
        importButton.setOnClickListener(v -> startImport());
        root.addView(importButton);

        Button exportZip = button("Export ZIP nativ OKOK");
        exportZip.setOnClickListener(v -> startExport(REQ_EXPORT_ZIP, "application/zip", "scale-backup-native.zip"));
        root.addView(exportZip);

        Button exportJson = button("Export JSON nativ");
        exportJson.setOnClickListener(v -> startExport(REQ_EXPORT_JSON, "application/json", "scale-export-native.json"));
        root.addView(exportJson);

        Button exportCsv = button("Export CSV");
        exportCsv.setOnClickListener(v -> startExport(REQ_EXPORT_CSV, "text/csv", "scale-export.csv"));
        root.addView(exportCsv);

        root.addView(space());
        historyTitle = text("Istoric", 18, true);
        root.addView(historyTitle);
        historyList = new ListView(this);
        historyList.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        historyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        historyList.setAdapter(historyAdapter);
        historyList.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < historyMeasurements.size()) confirmDeleteMeasurement(historyMeasurements.get(position));
            return true;
        });
        root.addView(historyList);
        root.addView(text("Apasă lung pe o măsurătoare pentru ștergere.", 12, false));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout horizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private TextView text(String value, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private TextView label(String value) {
        TextView t = text(value, 14, true);
        t.setPadding(0, dp(10), 0, dp(2));
        return t;
    }

    private View space() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)));
        return v;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout.LayoutParams horizontalButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void setIoStatus(String message) {
        if (ioStatus != null) ioStatus.setText(message);
    }

    private void refreshProfiles() {
        long previousId = selectedProfile == null ? -1 : selectedProfile.localId;
        profiles.clear();
        profiles.addAll(db.allProfiles());
        if (profileAdapter == null) {
            profileAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, profiles);
            profileAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            profileSpinner.setAdapter(profileAdapter);
        } else {
            profileAdapter.notifyDataSetChanged();
        }
        int index = 0;
        for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).localId == previousId) index = i;
        }
        if (!profiles.isEmpty()) profileSpinner.setSelection(index);
        selectedProfile = profiles.isEmpty() ? null : profiles.get(index);
        refreshProfileInfo();
        refreshHistory();
    }

    private void refreshProfileInfo() {
        if (selectedProfile == null) {
            profileInfo.setText("Niciun profil. Adaugă unul sau importă backup-ul OKOK.");
            historyTitle.setText("Istoric");
            return;
        }
        int count = db.countMeasurements(selectedProfile.localId);
        Measurement latest = db.latestMeasurement(selectedProfile.localId);
        StringBuilder sb = new StringBuilder();
        sb.append(selectedProfile.nickname);
        if (selectedProfile.heightCm > 0) sb.append(" • ").append(selectedProfile.heightCm).append(" cm");
        if (selectedProfile.birthday != null && !selectedProfile.birthday.isEmpty()) sb.append(" • ").append(selectedProfile.birthday);
        if (selectedProfile.sex != null && !selectedProfile.sex.isEmpty()) sb.append(" • ").append(selectedProfile.sex);
        sb.append("\n").append(count).append(" măsurători");
        if (latest != null) sb.append(" • ultima: ").append(trimNum(latest.weight)).append(" kg la ").append(latest.weightTime);
        profileInfo.setText(sb.toString());
    }

    private void refreshHistory() {
        historyMeasurements.clear();
        if (historyAdapter != null) historyAdapter.clear();
        if (selectedProfile == null) {
            historyTitle.setText("Istoric");
            return;
        }
        historyTitle.setText("Istoric — " + selectedProfile.nickname);
        List<Measurement> list = db.measurementsForProfile(selectedProfile.localId, 500);
        historyMeasurements.addAll(list);
        for (Measurement m : list) historyAdapter.add(formatMeasurement(m));
        historyAdapter.notifyDataSetChanged();
    }

    private String formatMeasurement(Measurement m) {
        StringBuilder sb = new StringBuilder();
        sb.append(m.weightTime).append("  ").append(trimNum(m.weight)).append(" kg");
        if (m.bmi > 0) sb.append(" • BMI ").append(trimNum(m.bmi));
        if (m.axunge > 0) sb.append(" • grăsime ").append(trimNum(m.axunge)).append("%");
        if (m.water > 0) sb.append(" • apă ").append(trimNum(m.water)).append("%");
        if (m.muscle > 0) sb.append(" • mușchi ").append(trimNum(m.muscle)).append("%");
        if (m.r1 > 0) sb.append(" • R1 ").append(trimNum(m.r1));
        if (m.source != null && !m.source.isEmpty() && !"import".equals(m.source)) sb.append(" • ").append(m.source);
        return sb.toString();
    }

    private void showAddProfileDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        EditText nickname = field(box, "Nume profil", "ex. Raul");
        EditText height = field(box, "Înălțime cm", "ex. 185");
        EditText birthday = field(box, "Data nașterii (yyyy-mm-dd)", "ex. 2003-09-04");
        EditText sex = field(box, "Sex (M/F)", "M sau F");
        sex.setText("M");

        new AlertDialog.Builder(this)
                .setTitle("Adaugă profil")
                .setView(box)
                .setPositiveButton("Salvează", (dialog, which) -> {
                    String name = nickname.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("Numele este obligatoriu");
                        return;
                    }
                    Profile p = new Profile();
                    p.nickname = name;
                    p.heightCm = parseInt(height.getText().toString(), 0);
                    p.birthday = birthday.getText().toString().trim();
                    String sx = sex.getText().toString().trim();
                    if (sx.equalsIgnoreCase("F")) p.sex = "女";
                    else if (sx.equalsIgnoreCase("M")) p.sex = "男";
                    else p.sex = sx;
                    String now = nowText();
                    p.createTime = now;
                    p.modifyTime = now;
                    db.insertProfile(p);
                    refreshProfiles();
                    Profile created = db.profileByLocalId(p.localId);
                    if (created != null) {
                        selectedProfile = created;
                        refreshProfiles();
                    }
                    toast("Profil adăugat");
                })
                .setNegativeButton("Renunță", null)
                .show();
    }

    private void confirmDeleteProfile() {
        if (selectedProfile == null) {
            toast("Nu există profil selectat");
            return;
        }
        Profile p = selectedProfile;
        new AlertDialog.Builder(this)
                .setTitle("Șterge profil")
                .setMessage("Ștergi profilul " + p.nickname + " și toate măsurătorile lui?")
                .setPositiveButton("Șterge", (dialog, which) -> {
                    db.deleteProfile(p.localId);
                    selectedProfile = null;
                    refreshProfiles();
                    toast("Profil șters");
                })
                .setNegativeButton("Renunță", null)
                .show();
    }

    private void confirmDeleteMeasurement(Measurement m) {
        new AlertDialog.Builder(this)
                .setTitle("Șterge măsurătoarea")
                .setMessage(formatMeasurement(m))
                .setPositiveButton("Șterge", (dialog, which) -> {
                    db.deleteMeasurement(m.localId);
                    refreshProfiles();
                    refreshHistory();
                })
                .setNegativeButton("Renunță", null)
                .show();
    }

    private EditText field(LinearLayout parent, String label, String hint) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setPadding(0, dp(8), 0, dp(2));
        parent.addView(t);
        EditText e = new EditText(this);
        e.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        e.setHint(hint);
        e.setSingleLine(true);
        parent.addView(e);
        return e;
    }

    private void showManualMeasurementDialog() {
        if (selectedProfile == null) {
            toast("Adaugă mai întâi un profil");
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        EditText weight = field(box, "Greutate kg *", "ex. 97.7");
        weight.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText fat = numericField(box, "Grăsime %", "opțional");
        EditText water = numericField(box, "Apă %", "opțional");
        EditText muscle = numericField(box, "Mușchi %", "opțional");
        EditText impedance = numericField(box, "Impedanță R1", "opțional");

        new AlertDialog.Builder(this)
                .setTitle("Măsurătoare manuală — " + selectedProfile.nickname)
                .setView(box)
                .setPositiveButton("Salvează", (dialog, which) -> {
                    double w = parseDouble(weight.getText().toString(), 0);
                    if (w <= 0) {
                        toast("Greutatea este obligatorie");
                        return;
                    }
                    Measurement m = baseMeasurement(selectedProfile, nowText());
                    m.weight = w;
                    m.axunge = parseDouble(fat.getText().toString(), 0);
                    m.water = parseDouble(water.getText().toString(), 0);
                    m.muscle = parseDouble(muscle.getText().toString(), 0);
                    m.r1 = parseDouble(impedance.getText().toString(), 0);
                    m.source = "manual";
                    long id = db.insertMeasurement(m);
                    if (id > 0) {
                        lastSavedKey = "";
                        refreshProfiles();
                        toast("Măsurătoare salvată");
                    } else {
                        toast("Măsurătoarea există deja sau nu a putut fi salvată");
                    }
                })
                .setNegativeButton("Renunță", null)
                .show();
    }

    private EditText numericField(LinearLayout parent, String label, String hint) {
        EditText e = field(parent, label, hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        return e;
    }

    private Measurement baseMeasurement(Profile p, String time) {
        Measurement m = new Measurement();
        m.profileId = p.localId;
        m.nativeRoleId = p.nativeId;
        m.accountId = p.accountId;
        m.weightTime = time;
        m.uploadTime = "";
        m.height = p.heightCm;
        int code = p.sexCode();
        m.sex = code;
        m.age = computeAge(p.birthday, time);
        m.mtype = "weight";
        m.source = "manual";
        return m;
    }

    private void ensurePermissionsAndStartScan() {
        List<String> needed = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.BLUETOOTH_SCAN);
            }
        } else {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        }
        if (!needed.isEmpty()) {
            requestPermissions(needed.toArray(new String[0]), REQ_PERMISSIONS);
            scanStatus.setText("Aștept permisiunea Bluetooth/localizare...");
            return;
        }
        startScan();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMISSIONS) return;
        boolean granted = grantResults.length > 0;
        for (int r : grantResults) granted = granted && r == PackageManager.PERMISSION_GRANTED;
        if (granted) startScan();
        else scanStatus.setText("Permisiune refuzată. Scanarea nu poate porni.");
    }

    private void startScan() {
        saveMacPreference();
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            scanStatus.setText("Bluetooth indisponibil pe acest telefon.");
            return;
        }
        if (!bluetoothAdapter.isEnabled()) {
            scanStatus.setText("Pornește Bluetooth-ul telefonului și reîncearcă.");
            return;
        }
        leScanner = bluetoothAdapter.getBluetoothLeScanner();
        if (leScanner == null) {
            scanStatus.setText("BLE scanner indisponibil.");
            return;
        }
        try {
            ScanSettings settings = new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build();
            leScanner.startScan(null, settings, scanCallback);
            scanning = true;
            updateScanButton();
            String mac = macEdit.getText().toString().trim();
            scanStatus.setText(mac.isEmpty() ? "Scanează cântarul OKOK..." : "Scanează cântarul " + mac + "...");
            liveText.setText("Aștept datele cântarului...");
        } catch (SecurityException e) {
            scanStatus.setText("Permisiune Bluetooth refuzată de sistem: " + e.getMessage());
        } catch (Exception e) {
            scanStatus.setText("Eroare la pornirea scanării: " + e.getMessage());
        }
    }

    @SuppressLint("MissingPermission")
    private void stopScan() {
        try {
            if (leScanner != null && scanning) leScanner.stopScan(scanCallback);
        } catch (Exception ignored) {
        }
        scanning = false;
        updateScanButton();
        if (scanStatus != null) scanStatus.setText("Scanare oprită.");
    }

    private void updateScanButton() {
        if (scanButton != null) scanButton.setText(scanning ? "Oprește scanarea" : "Pornește scanarea BLE");
    }

    private void updateReading(OkokParser.Reading r) {
        lastReading = r;
        if (macEdit.getText().toString().trim().isEmpty() && r.deviceMac != null && !r.deviceMac.isEmpty()) {
            macEdit.setText(r.deviceMac);
            saveMacPreference();
        }
        if (r.weightKg <= 0) {
            liveText.setText("Cântar detectat (" + r.deviceMac + ")\nUrca-te pe cântar.");
            scanStatus.setText("Scanare activă • seq " + r.seq + " • RSSI " + r.rssi);
            return;
        }
        liveText.setText(String.format(Locale.US, "%.2f kg", r.weightKg) +
                "\nImpedanță R1: " + trimNum(r.impedanceR1) +
                "\nMAC: " + r.deviceMac + " • seq " + r.seq + " • produs " + r.productId);
        scanStatus.setText("Scanare activă • prop " + r.scaleProperty + " • RSSI " + r.rssi);
    }

    private void saveCurrentReading() {
        if (selectedProfile == null) {
            toast("Selectează mai întâi un profil");
            return;
        }
        if (lastReading == null || lastReading.weightKg <= 0) {
            toast("Nicio greutate validă încă. Pornește scanarea și urcă-te pe cântar.");
            return;
        }
        String key = lastReading.deviceMac + "|" + lastReading.seq + "|" + lastReading.weightKg;
        if (key.equals(lastSavedKey)) {
            toast("Această citire a fost deja salvată. Așteaptă altă citire.");
            return;
        }
        Measurement m = baseMeasurement(selectedProfile, nowText());
        m.weight = round1(lastReading.weightKg);
        m.r1 = lastReading.impedanceR1;
        m.scaleProperty = lastReading.scaleProperty;
        m.productId = lastReading.productId;
        m.seq = lastReading.seq;
        m.deviceMac = lastReading.deviceMac;
        m.scaleWeight = trimNum(m.weight);
        m.source = "ble";
        m.bmi = computeBmi(m.weight, selectedProfile.heightCm);
        long id = db.insertMeasurement(m);
        if (id > 0) {
            lastSavedKey = key;
            refreshProfiles();
            toast("Măsurătoare salvată: " + trimNum(m.weight) + " kg");
        } else {
            toast("Citirea nu a putut fi salvată (duplicat?).");
        }
    }

    private void saveMacPreference() {
        if (macEdit != null && prefs != null) {
            prefs.edit().putString("scale_mac", macEdit.getText().toString().trim().toUpperCase(Locale.US)).apply();
        }
    }

    private void startImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/csv", "application/zip", "application/octet-stream"});
        startActivityForResult(intent, REQ_IMPORT);
    }

    private void startExport(int requestCode, String mime, String suggestedName) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, suggestedName);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_IMPORT) {
            new Thread(() -> {
                try {
                    byte[] bytes = readUriBytes(uri);
                    ImportResult result = importBytes(bytes);
                    runOnUiThread(() -> {
                        refreshProfiles();
                        setIoStatus("Import finalizat: " + result.profiles + " profiluri, " +
                                result.inserted + " măsurători noi, " + result.skipped + " duplicate/sărite.");
                        toast("Import finalizat");
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> setIoStatus("Import eșuat: " + e.getMessage()));
                    e.printStackTrace();
                }
            }).start();
        } else if (requestCode == REQ_EXPORT_ZIP || requestCode == REQ_EXPORT_JSON || requestCode == REQ_EXPORT_CSV) {
            int type = requestCode;
            new Thread(() -> {
                try {
                    writeExport(uri, type);
                    runOnUiThread(() -> {
                        setIoStatus("Export finalizat.");
                        toast("Export finalizat");
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> setIoStatus("Export eșuat: " + e.getMessage()));
                    e.printStackTrace();
                }
            }).start();
        }
    }

    private byte[] readUriBytes(Uri uri) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("Nu pot deschide fișierul selectat");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buffer)) >= 0) {
            total += n;
            if (total > MAX_IMPORT_BYTES) {
                in.close();
                throw new IOException("Fișier prea mare pentru MVP (max 25 MB)");
            }
            out.write(buffer, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    private static final class ImportResult {
        int profiles;
        int inserted;
        int skipped;
    }

    private ImportResult importBytes(byte[] bytes) throws Exception {
        NativeJson.ImportBundle bundle = new NativeJson.ImportBundle();
        List<CsvCodec.Row> csvRows = null;

        if (isZip(bytes)) {
            ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8);
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zin.getNextEntry()) != null) {
                String name = entry.getName().toLowerCase(Locale.US);
                if (entry.isDirectory() || !(name.endsWith(".json") || name.endsWith(".csv"))) {
                    zin.closeEntry();
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                int n;
                while ((n = zin.read(buffer)) >= 0) out.write(buffer, 0, n);
                zin.closeEntry();
                String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
                if (name.endsWith(".csv")) addCsvRows(bundle, CsvCodec.parse(text));
                else mergeBundle(bundle, NativeJson.parseAny(text));
            }
            zin.close();
        } else {
            String text = new String(bytes, StandardCharsets.UTF_8);
            String trimmed = stripBom(text).trim();
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                mergeBundle(bundle, NativeJson.parseAny(trimmed));
            } else {
                csvRows = CsvCodec.parse(text);
                addCsvRows(bundle, csvRows);
            }
        }
        return importBundle(bundle);
    }

    private void mergeBundle(NativeJson.ImportBundle target, NativeJson.ImportBundle source) {
        target.profiles.addAll(source.profiles);
        target.measurements.addAll(source.measurements);
    }

    private void addCsvRows(NativeJson.ImportBundle bundle, List<CsvCodec.Row> rows) {
        for (CsvCodec.Row row : rows) {
            if (row.profile != null) {
                if (row.profile.nativeId == 0 && row.profile.localId > 0) {
                    row.profile.nativeId = row.profile.localId;
                }
                bundle.profiles.add(row.profile);
            }
            if (row.measurement != null) {
                if (row.measurement.nativeRoleId == 0 && row.profile != null && row.profile.nativeId > 0) {
                    row.measurement.nativeRoleId = row.profile.nativeId;
                }
                bundle.measurements.add(row.measurement);
            }
        }
    }

    private ImportResult importBundle(NativeJson.ImportBundle bundle) {
        ImportResult result = new ImportResult();
        SQLiteDatabase conn = db.getWritableDatabase();
        conn.beginTransaction();
        try {
            Map<Long, Long> nativeToLocal = new HashMap<>();
            java.util.Set<Long> importedLocalIds = new java.util.HashSet<>();
            for (Profile p : bundle.profiles) {
                if (p.nickname == null || p.nickname.isEmpty()) {
                    p.nickname = p.nativeId > 0 ? ("Import " + p.nativeId) : "Import";
                }
                long localId = db.upsertImportedProfile(p);
                importedLocalIds.add(localId);
                if (p.nativeId > 0) nativeToLocal.put(p.nativeId, localId);
            }
            result.profiles = importedLocalIds.size();

            for (Measurement m : bundle.measurements) {
                long localProfileId = 0;
                if (m.nativeRoleId > 0 && nativeToLocal.containsKey(m.nativeRoleId)) {
                    localProfileId = nativeToLocal.get(m.nativeRoleId);
                } else if (m.profileId > 0) {
                    localProfileId = m.profileId;
                } else if (bundle.profiles.size() == 1) {
                    Profile only = bundle.profiles.get(0);
                    localProfileId = only.localId;
                    if (m.nativeRoleId == 0) m.nativeRoleId = only.nativeId;
                }
                if (localProfileId <= 0) {
                    result.skipped++;
                    continue;
                }
                Profile owner = db.profileByLocalId(localProfileId);
                if (owner == null) {
                    result.skipped++;
                    continue;
                }
                m.profileId = localProfileId;
                if (m.nativeRoleId == 0) m.nativeRoleId = owner.nativeId;
                if (m.accountId == 0) m.accountId = owner.accountId;
                if (m.height == 0) m.height = owner.heightCm;
                if (m.sex == 0) m.sex = owner.sexCode();
                if (m.age == 0) m.age = computeAge(owner.birthday, m.weightTime);
                if (m.scaleWeight == null || m.scaleWeight.isEmpty()) m.scaleWeight = trimNum(m.weight);
                if (m.source == null || m.source.isEmpty()) m.source = "import";
                if (m.weight <= 0 || m.weightTime == null || m.weightTime.isEmpty()) {
                    result.skipped++;
                    continue;
                }
                if (db.insertMeasurementIfNew(m)) result.inserted++;
                else result.skipped++;
            }
            conn.setTransactionSuccessful();
            return result;
        } finally {
            conn.endTransaction();
        }
    }

    private void writeExport(Uri uri, int type) throws Exception {
        OutputStream out = getContentResolver().openOutputStream(uri, "wt");
        if (out == null) throw new IOException("Nu pot crea fișierul destinație");
        try {
            List<Profile> allProfiles = db.allProfiles();
            Map<Long, List<Measurement>> byProfile = groupMeasurementsAsc(allProfiles);
            if (type == REQ_EXPORT_ZIP) {
                ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8);
                putZipEntry(zip, "login.json", NativeJson.exportLogin(allProfiles).toString(2));
                for (Profile p : allProfiles) {
                    long id = p.nativeId > 0 ? p.nativeId : p.localId;
                    putZipEntry(zip, "role_" + id + ".json",
                            NativeJson.exportRoleBundle(p, byProfile.get(p.localId)).toString(2));
                }
                zip.close();
                return;
            } else if (type == REQ_EXPORT_JSON) {
                String text = NativeJson.exportCombined(allProfiles, byProfile).toString(2);
                out.write(text.getBytes(StandardCharsets.UTF_8));
            } else if (type == REQ_EXPORT_CSV) {
                List<CsvCodec.Row> rows = new ArrayList<>();
                for (Profile p : allProfiles) {
                    List<Measurement> ms = byProfile.get(p.localId);
                    if (ms == null) continue;
                    for (Measurement m : ms) {
                        CsvCodec.Row row = new CsvCodec.Row();
                        row.profile = p;
                        row.measurement = m;
                        rows.add(row);
                    }
                }
                out.write(CsvCodec.write(rows).getBytes(StandardCharsets.UTF_8));
            }
        } finally {
            out.close();
        }
    }

    private Map<Long, List<Measurement>> groupMeasurementsAsc(List<Profile> allProfiles) {
        Map<Long, List<Measurement>> map = new HashMap<>();
        for (Profile p : allProfiles) map.put(p.localId, new ArrayList<>());
        for (Measurement m : db.allMeasurementsAsc()) {
            List<Measurement> list = map.get(m.profileId);
            if (list != null) list.add(m);
        }
        return map;
    }

    private void putZipEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private boolean isZip(byte[] bytes) {
        return bytes.length >= 4 && bytes[0] == 'P' && bytes[1] == 'K' && bytes[2] == 3 && bytes[3] == 4;
    }

    private String stripBom(String s) {
        return s != null && s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    private double computeBmi(double weightKg, int heightCm) {
        if (heightCm <= 0 || weightKg <= 0) return 0;
        double meters = heightCm / 100.0;
        return round1(weightKg / (meters * meters));
    }

    private int computeAge(String birthday, String atTime) {
        try {
            if (birthday == null || birthday.length() < 10 || atTime == null || atTime.length() < 10) return 0;
            LocalDate birth = LocalDate.parse(birthday.substring(0, 10), DateTimeFormatter.ISO_LOCAL_DATE);
            LocalDate at = LocalDate.parse(atTime.substring(0, 10), DateTimeFormatter.ISO_LOCAL_DATE);
            return Period.between(birth, at).getYears();
        } catch (Exception e) {
            return 0;
        }
    }

    private String nowText() {
        return java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US));
    }

    private int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private double parseDouble(String s, double fallback) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return fallback;
        }
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private String trimNum(double v) {
        if (!Double.isFinite(v)) return "0";
        if (Math.abs(v - Math.rint(v)) < 0.0000001) return Long.toString(Math.round(v));
        String s = String.format(Locale.US, "%.4f", v);
        while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) s = s.substring(0, s.length() - 1);
        return s;
    }
}
