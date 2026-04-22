package com.example.qrattain;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class JoinClassActivity extends AppCompatActivity {

    EditText etClassCode;
    Button btnJoin;
    DatabaseHelper db;
    String rollNo, studentName;

    // 🔗 Google Apps Script URL
    private static final String SCRIPT_URL = "https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join_class);

        db = new DatabaseHelper(this);
        etClassCode = findViewById(R.id.etClassCode);
        btnJoin = findViewById(R.id.btnJoinClass);

        rollNo = getIntent().getStringExtra("roll_no");
        studentName = getIntent().getStringExtra("name");

        btnJoin.setOnClickListener(v -> {
            String classCode = etClassCode.getText().toString().trim().toUpperCase();

            if (classCode.isEmpty()) {
                Toast.makeText(this, "Enter class code", Toast.LENGTH_SHORT).show();
                return;
            }

            checkClassCodeOnline(classCode, rollNo, studentName);
        });
    }

    // ✅ Check class existence
    // ✅ Check class existence (POST method)
    private void checkClassCodeOnline(String classCode, String rollNo, String name) {
        new AsyncTask<Void, Void, Boolean>() {
            @Override
            protected Boolean doInBackground(Void... voids) {
                HttpURLConnection conn = null;
                try {
                    Log.d("DEBUG_CLASSCODE", "🚀 Sending classCode: " + classCode);

                    // ✅ Build JSON payload
                    JSONObject payload = new JSONObject();
                    payload.put("action", "check_class");
                    payload.put("class_code", classCode);

                    // ✅ Open connection
                    URL url = new URL(SCRIPT_URL);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                    // ✅ Send data
                    OutputStream os = conn.getOutputStream();
                    os.write(payload.toString().getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int responseCode = conn.getResponseCode();
                    Log.d("DEBUG_CLASSCODE", "📡 Response Code: " + responseCode);

                    if (responseCode != 200) return false;

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder result = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) result.append(line);
                    reader.close();
                    conn.disconnect();

                    Log.d("DEBUG_CLASSCODE", "📩 Raw Response: " + result.toString());
                    JSONObject json = new JSONObject(result.toString());

                    return json.optBoolean("exists", false);

                } catch (Exception e) {
                    Log.e("DEBUG_CLASSCODE", "⚠️ Error: " + e.getMessage(), e);
                    return false;
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }

            @Override
            protected void onPostExecute(Boolean exists) {
                if (exists) {
                    boolean joined = db.joinClass(JoinClassActivity.this, rollNo, classCode);
                    if (joined) {
                        syncToGoogleSheet(classCode, rollNo);
                        Toast.makeText(JoinClassActivity.this, "Joined class successfully!", Toast.LENGTH_SHORT).show();

                        // 🟡 Ask for subject name immediately after join
                        EditText input = new EditText(JoinClassActivity.this);
                        input.setHint("Enter Subject Name");

                        new android.app.AlertDialog.Builder(JoinClassActivity.this)
                                .setTitle("Add Subject Name")
                                .setMessage("Enter subject name for this class:")
                                .setView(input)
                                .setCancelable(false)
                                .setPositiveButton("Save", (dialog, which) -> {
                                    String subjectName = input.getText().toString().trim();
                                    if (!subjectName.isEmpty()) {
                                        db.addStudentClass(rollNo, classCode, subjectName);
                                        Toast.makeText(JoinClassActivity.this, "Subject added: " + subjectName, Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(JoinClassActivity.this, "Subject name empty, saved as 'Unnamed'", Toast.LENGTH_SHORT).show();
                                        db.addStudentClass(rollNo, classCode, "Unnamed");
                                    }

                                    Intent intent = new Intent(JoinClassActivity.this, StudentDashboardActivity.class);
                                    intent.putExtra("roll_no", rollNo);
                                    startActivity(intent);
                                    finish();
                                })
                                .show();
                    }else {
                        Toast.makeText(JoinClassActivity.this, "Already joined this class.", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(JoinClassActivity.this, "Invalid class code!", Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }


    // ✅ Sync student info (Name + Email) to Google Sheet
    private void syncToGoogleSheet(String classCode, String roll) {
        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... voids) {
                HttpURLConnection conn = null;
                try {
                    // 🔍 Fetch student name + email from DB
                    String studentName = "";
                    String studentEmail = "";

                    try (android.database.sqlite.SQLiteDatabase dbRead = db.getReadableDatabase();
                         android.database.Cursor c = dbRead.rawQuery("SELECT name, email FROM students WHERE roll_no = ?", new String[]{roll})) {
                        if (c.moveToFirst()) {
                            studentName = c.getString(0);
                            studentEmail = c.getString(1);
                        }
                    }

                    if (studentName.isEmpty()) studentName = "Unknown";
                    if (studentEmail.isEmpty()) studentEmail = "unknown@example.com";

                    // ✅ Build JSON
                    JSONObject data = new JSONObject();
                    data.put("action", "join_class");
                    data.put("class_code", classCode);
                    data.put("student_roll", roll);
                    data.put("student_name", studentName);
                    data.put("student_email", studentEmail);
                    data.put("status", "Joined");
                    data.put("date", new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(new Date()));

                    Log.d("SYNC_DEBUG", "📤 Final Payload: " + data.toString());

                    // ✅ POST to Apps Script
                    URL url = new URL(SCRIPT_URL);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                    OutputStream os = conn.getOutputStream();
                    os.write(data.toString().getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int code = conn.getResponseCode();
                    Log.d("SYNC_DEBUG", "📡 Response Code: " + code);

                    return "Response: " + code;

                } catch (Exception e) {
                    Log.e("SYNC_DEBUG", "⚠ Error syncing: " + e.getMessage(), e);
                    return "Error: " + e.getMessage();
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }

            @Override
            protected void onPostExecute(String result) {
                Log.d("SYNC_DEBUG", "✅ Sync completed: " + result);
            }
        }.execute();
    }
}