package com.example.qrattain;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;

public class ScanAttendanceActivity extends AppCompatActivity {

    private static final String TAG = "ScanAttendanceActivity";
    private DecoratedBarcodeView barcodeView;
    private TextView tvStatus, tvCounter;
    private Button btnFinish;

    private DatabaseHelper dbHelper;
    private final HashSet<String> presentStudents = new HashSet<>();
    private boolean permissionDialogShown = false;

    private String classCode = "";
    private String className = "";
    private String attendanceDate = "";   // expected format: dd/MM/yyyy (from ClassStudentActivity)
    private int totalStudents = 0;

    // Launcher for requesting permissions (we'll request CAMERA and conditionally WRITE_EXTERNAL_STORAGE)
    private final ActivityResultLauncher<String[]> requestPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    (ActivityResultCallback<Map<String, Boolean>>) result -> {
                        boolean cameraOk = Boolean.TRUE.equals(result.get(Manifest.permission.CAMERA));
                        boolean storageOk = true; // assume true for API >=29
                        if (Build.VERSION.SDK_INT < 29) {
                            storageOk = Boolean.TRUE.equals(result.get(Manifest.permission.WRITE_EXTERNAL_STORAGE));
                        }
                        if (cameraOk && storageOk) {
                            startScanningSafely();
                        } else {
                            Toast.makeText(this, "Camera (and storage on older Android) required.", Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_attendance);

        dbHelper = new DatabaseHelper(this);
        barcodeView = findViewById(R.id.barcodeView);
        tvStatus = findViewById(R.id.tvStatus);
        tvCounter = findViewById(R.id.tvCounter);
        btnFinish = findViewById(R.id.btnFinish);

        Intent in = getIntent();
        if (in != null) {
            classCode = in.getStringExtra("class_code") != null ? in.getStringExtra("class_code") : "";
            className = in.getStringExtra("class_name") != null ? in.getStringExtra("class_name") : "";
            attendanceDate = in.getStringExtra("attendance_date") != null ? in.getStringExtra("attendance_date") : "";
        }

        if (classCode.isEmpty()) {
            Toast.makeText(this, "Class code missing!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (attendanceDate.isEmpty()) {
            attendanceDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        }

        totalStudents = fetchTotalStudentsForClass(classCode);
        updateCounterText();
        checkAndRequestPermissions();

        btnFinish.setOnClickListener(v -> {
            try { barcodeView.pause(); } catch (Exception ignored) {}
            saveCsvAndFinish();
        });
    }

    private void updateCounterText() {
        tvCounter.setText("Present: " + presentStudents.size() + " / " + totalStudents);
    }

    private int fetchTotalStudentsForClass(String code) {
        try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_STUDENT +
                        " WHERE TRIM(UPPER(" + DatabaseHelper.S_COL_CLASS_CODE + ")) = ?",
                new String[]{code.trim().toUpperCase()})) {
            if (c != null && c.moveToFirst()) return c.getInt(0);
        } catch (Exception e) {
            Log.e(TAG, "Error fetching total students: " + e.getMessage());
        }
        return 0;
    }

    private void checkAndRequestPermissions() {
        boolean cameraOk = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;

        boolean needStorage = Build.VERSION.SDK_INT < 29; // only need WRITE_EXTERNAL_STORAGE for older Android
        boolean storageOk = true;
        if (needStorage) {
            storageOk = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }

        if (cameraOk && storageOk) {
            startScanningSafely();
            return;
        }

        // Show explanation + request once
        if (!permissionDialogShown) {
            permissionDialogShown = true;
            new AlertDialog.Builder(this)
                    .setTitle("Permissions needed")
                    .setMessage("Camera is required to scan QR codes.\n" + (needStorage ? "Storage permission is required on older Android to save CSV to Downloads." : "Files will be saved to Downloads (no storage permission needed on this Android)."))
                    .setPositiveButton("Allow", (d, w) -> {
                        if (needStorage) {
                            requestPermLauncher.launch(new String[]{Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE});
                        } else {
                            requestPermLauncher.launch(new String[]{Manifest.permission.CAMERA});
                        }
                    })
                    .setNegativeButton("Cancel", (d, w) -> Toast.makeText(this, "Permissions denied.", Toast.LENGTH_LONG).show())
                    .setCancelable(false)
                    .show();
        } else {
            // fallback direct request
            if (needStorage) {
                requestPermLauncher.launch(new String[]{Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE});
            } else {
                requestPermLauncher.launch(new String[]{Manifest.permission.CAMERA});
            }
        }
    }

    private void startScanningSafely() {
        try {
            barcodeView.decodeContinuous(callback);
            barcodeView.resume();
        } catch (Exception e) {
            Log.e(TAG, "startScanning error: " + e.getMessage());
            Toast.makeText(this, "Scanner failed to start.", Toast.LENGTH_SHORT).show();
        }
    }

    // -----------------------
    // Main scanner callback
    // -----------------------
    private final BarcodeCallback callback = new BarcodeCallback() {
        @Override
        public void barcodeResult(BarcodeResult result) {
            if (result == null || result.getText() == null) return;

            String qr = result.getText().trim();
            if (qr.isEmpty()) return;

            // Try multiple separators: '|' then '_' then ',' then ':'
            String[] parts = null;
            if (qr.contains("|")) parts = qr.split("\\|");
            else if (qr.contains("")) parts = qr.split("");
            else if (qr.contains(",")) parts = qr.split(",");
            else if (qr.contains(":")) parts = qr.split(":");
            else parts = new String[]{qr}; // fallback single value (roll)

            String rollNo = "";
            String classFromQR = "";
            String dateFromQR = "";

            if (parts.length == 1) {
                rollNo = parts[0].trim();
            } else if (parts.length == 2) {
                // could be roll|class  OR roll|date
                rollNo = parts[0].trim();
                classFromQR = parts[1].trim();
            } else {
                // assume roll|class|date
                rollNo = parts[0].trim();
                classFromQR = parts[1].trim();
                dateFromQR = parts[2].trim();
            }

            // Normalize for comparison
            String normalizedClassFromQR = classFromQR.trim().toUpperCase();
            String normalizedClassExpected = classCode.trim().toUpperCase();

            // Validate class code if present in QR
            if (!normalizedClassFromQR.isEmpty() && !normalizedClassFromQR.equals(normalizedClassExpected)) {
                tvStatus.setText("Invalid QR (class mismatch)");
                tvStatus.setBackgroundColor(0xFFF44336); // red
                return;
            }

            // If QR contains date, validate it (compare after normalizing dd/MM/yyyy)
            if (!dateFromQR.isEmpty()) {
                // normalize both dates by removing spaces
                String normQRDate = dateFromQR.replaceAll("\\s+", "");
                String normPicked = attendanceDate.replaceAll("\\s+", "");
                if (!normQRDate.equals(normPicked)) {
                    tvStatus.setText("Invalid QR (date mismatch)");
                    tvStatus.setBackgroundColor(0xFFF44336); // red
                    return;
                }
            }

            if (rollNo.isEmpty()) {
                tvStatus.setText("Invalid QR content");
                tvStatus.setBackgroundColor(0xFFFF9800); // orange
                return;
            }

            // Prevent duplicates
            if (presentStudents.contains(rollNo)) {
                tvStatus.setText("Already marked: " + rollNo);
                tvStatus.setBackgroundColor(0xFFFF9800); // orange
                return;
            }

            // All checks passed → mark present
            presentStudents.add(rollNo);
            tvStatus.setText("Present marked: " + rollNo);
            tvStatus.setBackgroundColor(0xFF4CAF50); // green
            updateCounterText();
        }
    };

    // -----------------------
    // Save CSV & mark DB attendance
    // -----------------------
    private void saveCsvAndFinish() {
        // Use teacher-picked attendanceDate (dd/MM/yyyy). Convert to file-friendly shortDate.
        String shortDateNoSlash = attendanceDate.replaceAll("/", "");
        String filePart = className == null || className.isEmpty() ? classCode : className.replaceAll("\\s+", "_");
        String filename = shortDateNoSlash + "_" + filePart + ".csv";

        // Try MediaStore (recommended, Android 10+)
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Attendance");

                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri);
                         OutputStreamWriter w = new OutputStreamWriter(os)) {
                        writeCsv(w);
                    }
                    Toast.makeText(this, "Saved: Downloads/Attendance/" + filename, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
            } catch (Exception e) {
                Log.w(TAG, "MediaStore save failed: " + e.getMessage());
            }
        }

        // Fallback: app external files (always writable)
        try {
            File dir = new File(getExternalFilesDir(null), "Attendance");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, filename);
            try (FileOutputStream fos = new FileOutputStream(file);
                 OutputStreamWriter w = new OutputStreamWriter(fos)) {
                writeCsv(w);
            }
            Toast.makeText(this, "Saved (app files): " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to save CSV: " + e.getMessage(), Toast.LENGTH_LONG).show();
            Log.e(TAG, "Fallback save failed: " + e.getMessage());
        }
        finish();
    }

    private void writeCsv(OutputStreamWriter w) throws Exception {
        w.append("Roll No,Name,Status\n");

        // Prefer sorted method if present in DB helper
        Cursor cursor = null;
        try {
            try {
                // method exists: getStudentsByClassCodeSorted(classCode)
                cursor = dbHelper.getStudentsByClassCodeSorted(classCode);
            } catch (Exception ex) {
                // fallback
                cursor = dbHelper.getStudentListByClass(classCode);
            }

            if (cursor != null && cursor.moveToFirst()) {
                do {
                    String roll = safeGet(cursor, DatabaseHelper.S_COL_ROLL);
                    String name = safeGet(cursor, DatabaseHelper.S_COL_NAME);
                    String status = presentStudents.contains(roll) ? "Present" : "Absent";

                    // Mark attendance in local DB (use picked attendanceDate as stored format)
                    try {
                        dbHelper.markAttendance(roll, attendanceDate, status, classCode);
                    } catch (Exception e) {
                        Log.w(TAG, "markAttendance failed for " + roll + ": " + e.getMessage());
                    }

                    w.append(escapeCsv(roll)).append(",")
                            .append(escapeCsv(name)).append(",")
                            .append(escapeCsv(status)).append("\n");
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
        }
        w.flush();
    }

    private String safeGet(Cursor c, String col) {
        try {
            int idx = c.getColumnIndex(col);
            return (idx != -1) ? c.getString(idx) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            s = s.replace("\"", "\"\"");
            return "\"" + s + "\"";
        }
        return s;
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { barcodeView.resume(); } catch (Exception ignore) {}
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { barcodeView.pause(); } catch (Exception ignore) {}
    }
}
