package com.example.qrattain;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import android.util.Log;
import java.util.ArrayList;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;


import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;

public class ClassStudentActivity extends AppCompatActivity {

    DatabaseHelper db;
    ListView listStudents;
    FloatingActionButton fabScan;
    CardView attendanceCard;
    Button btnPickDate, btnStartAttendance;
    TextView tvStudentsTitle;

    String classCode, className, selectedDate = "";

    // 🔹 Apna Google Apps Script URL yahan daalo (working one)
    private static final String SHEET_URL = "https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec";
    @Override
   
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_students);

        db = new DatabaseHelper(this);
        listStudents = findViewById(R.id.listStudents);
        fabScan = findViewById(R.id.fabScan);
        attendanceCard = findViewById(R.id.attendanceCard);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnStartAttendance = findViewById(R.id.btnStartAttendance);
        tvStudentsTitle = findViewById(R.id.tvStudentsTitle);

        // ✅ yahan pe add kar do refresh button ka ID bind
        Button btnRefresh = findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(v -> loadStudentsFromSheet()); // 👈 ye call karega Sheet se data fetch

        classCode = getIntent().getStringExtra("class_code");
        className = getIntent().getStringExtra("class_name");

        if (classCode == null || classCode.isEmpty()) {
            Toast.makeText(this, "Class code not found!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvStudentsTitle.setText("Students in " + className + " (" + classCode + ")");
        loadStudentsLocal();

        fabScan.setOnClickListener(v -> {
            attendanceCard.setVisibility(attendanceCard.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
        });

        btnPickDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(
                    this,
                    (view, y, m, d) -> {
                        selectedDate = d + "/" + (m + 1) + "/" + y;
                        btnPickDate.setText("Date: " + selectedDate);
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        btnStartAttendance.setOnClickListener(v -> {
            if (!selectedDate.isEmpty()) {
                Intent i = new Intent(this, ScanAttendanceActivity.class);
                i.putExtra("class_code", classCode);
                i.putExtra("class_name", className);
                i.putExtra("attendance_date", selectedDate);
                startActivity(i);
            } else {
                btnPickDate.setError("Please pick a date first");
                Toast.makeText(this, "Please select a date first!", Toast.LENGTH_SHORT).show();
            }
        });

        listStudents.setOnItemLongClickListener((parent, view, position, id) -> {
            Cursor c = (Cursor) parent.getItemAtPosition(position);
            if (c != null) {
                String name = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_NAME));
                String email = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_EMAIL));
                String roll = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_ROLL));

                new AlertDialog.Builder(this)
                        .setTitle("Student Details")
                        .setMessage("Name: " + name + "\nRoll No: " + roll + "\nEmail: " + email)
                        .setPositiveButton("OK", null)
                        .show();
            }
            return true;
        });
    }

    // 🔹 Local SQLite fetch
    private void loadStudentsLocal() {
        Cursor c = db.getStudentListByClass(classCode);
        if (c == null || c.getCount() == 0) {
            Toast.makeText(this, "No students found locally.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ import java.util.ArrayList; likhna mat bhoolna
        java.util.ArrayList<String> names = new java.util.ArrayList<>();
        java.util.ArrayList<String> rolls = new java.util.ArrayList<>();

        while (c.moveToNext()) {
            names.add(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_NAME)));
            rolls.add(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_ROLL)));
        }

        // ✅ Custom adapter with proper override
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.student_list_item, R.id.tvStudentName, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);

                TextView nameView = view.findViewById(R.id.tvStudentName);
                TextView rollView = view.findViewById(R.id.tvStudentRoll);

                nameView.setText(names.get(position));
                rollView.setText("Roll No: " + rolls.get(position));

                return view;
            }
        };

        listStudents.setAdapter(adapter);
    }

    // 🔹 Fetch student list from Google Sheet
    private void loadStudentsFromSheet() {
        new Thread(() -> {
            try {
                JSONObject payload = new JSONObject();
                payload.put("action", "get_students");
                payload.put("class_code", classCode);
                Log.d("DEBUG_PAYLOAD", "Sending Payload: " + payload.toString());

                HttpURLConnection conn = (HttpURLConnection) new URL(SHEET_URL).openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                // send payload
                try (OutputStreamWriter os = new OutputStreamWriter(conn.getOutputStream(), "UTF-8")) {
                    os.write(payload.toString());
                }

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    runOnUiThread(() ->
                            Toast.makeText(this, "Server error: " + responseCode, Toast.LENGTH_SHORT).show());
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                String rawResponse = sb.toString();
                runOnUiThread(() ->
                        Toast.makeText(this, "Response: " + rawResponse, Toast.LENGTH_LONG).show()
                );
                JSONObject resp = new JSONObject(rawResponse);
                JSONArray arr = resp.optJSONArray("students");

                runOnUiThread(() -> {
                    if (arr == null) {
                        Toast.makeText(this, "⚠ Invalid response: " + rawResponse, Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (arr.length() == 0) {
                        Toast.makeText(this, "⚠ No students found online for this class.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        db.ensureExtraTables();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject s = arr.getJSONObject(i);
                            String roll = s.optString("roll", "");
                            String name = s.optString("name", "");
                            db.insertStudent(name, roll, "", classCode);
                        }
                        Toast.makeText(this, "✅ Synced " + arr.length() + " students!", Toast.LENGTH_SHORT).show();
                        loadStudentsLocal();
                    } catch (Exception e) {
                        Toast.makeText(this, "Parse error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "❌ Sync failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_refresh, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_refresh) {
            loadStudentsFromSheet();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}