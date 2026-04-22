package com.example.qrattain;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TeacherDashboardActivity extends AppCompatActivity {

    TextView tvWelcome;
    Button btnCreateClass, btnViewClasses, btnLogout;
    String teacherId;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_dashboard);

        db = new DatabaseHelper(this);
        tvWelcome = findViewById(R.id.tvWelcomeTeacher);
        btnCreateClass = findViewById(R.id.btnCreateClass);
        btnViewClasses = findViewById(R.id.btnViewClasses);
        btnLogout = findViewById(R.id.btnLogout);

        teacherId = getIntent().getStringExtra("teacher_id");
        if (teacherId == null) teacherId = "";

        // 🟦 Welcome message with teacher name
        Cursor c = db.getTeacherById(teacherId);
        if (c != null && c.moveToFirst()) {
            String name = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.T_COL_NAME));
            tvWelcome.setText("Welcome, " + name);
            c.close();
        } else {
            tvWelcome.setText("Welcome, Teacher");
        }

        // 🟩 Create Class button
        btnCreateClass.setOnClickListener(v -> showCreateClassDialog());

        // 🟧 View Classes button
        btnViewClasses.setOnClickListener(v -> {
            Intent i = new Intent(this, TeacherClassesActivity.class);
            i.putExtra("teacher_id", teacherId);
            startActivity(i);
        });

        // 🟥 Logout button
        btnLogout.setOnClickListener(v -> {
            Intent intent = new Intent(this, TeacherLoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        });
    }

    private void showCreateClassDialog() {
        LayoutInflater inflater = LayoutInflater.from(this);
        View dialogView = inflater.inflate(R.layout.dialogue_create_class, null);
        final EditText etClassName = dialogView.findViewById(R.id.etClassName);
        final EditText etDept = dialogView.findViewById(R.id.etDept);

        // Pre-fill dept from teacher record if exists
        Cursor c = db.getTeacherById(teacherId);
        if (c != null && c.moveToFirst()) {
            try {
                String dept = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.T_COL_DEPT));
                if (etDept != null) etDept.setText(dept);
            } catch (Exception ignored) {}
            c.close();
        }

        new AlertDialog.Builder(this)
                .setTitle("Create Class")
                .setView(dialogView)
                .setPositiveButton("Create", (dialog, which) -> {
                    String className = etClassName.getText().toString().trim();
                    String dept = etDept.getText().toString().trim();

                    if (className.isEmpty()) {
                        Toast.makeText(this, "Enter class name", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String code = db.createClassForTeacher(teacherId, className, dept, null);
                    if (code != null) {
                        showCodeDialog(code);

                        // 🔹 Send data to Google Sheet
                        new Thread(() -> {
                            try {
                                String urlString = "https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec";
                                java.net.URL url = new java.net.URL(urlString);
                                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                                conn.setRequestMethod("POST");
                                conn.setDoOutput(true);
                                conn.setRequestProperty("Content-Type", "application/json");

                                // Prepare JSON payload
                                org.json.JSONObject payload = new org.json.JSONObject();
                                payload.put("action", "create_class");
                                payload.put("teacher_id", teacherId);
                                payload.put("class_name", className);
                                payload.put("dept", dept);
                                payload.put("sem", "");
                                payload.put("class_code", code);

                                java.io.OutputStream os = conn.getOutputStream();
                                os.write(payload.toString().getBytes("UTF-8"));
                                os.flush();
                                os.close();

                                int responseCode = conn.getResponseCode();
                                if (responseCode == 200) {
                                    runOnUiThread(() ->
                                            Toast.makeText(TeacherDashboardActivity.this, "✅ Class synced to Google Sheet", Toast.LENGTH_SHORT).show()
                                    );
                                } else {
                                    runOnUiThread(() ->
                                            Toast.makeText(TeacherDashboardActivity.this, "⚠ Sync failed! Code: " + responseCode, Toast.LENGTH_SHORT).show()
                                    );
                                }

                                conn.disconnect();

                            } catch (Exception e) {
                                e.printStackTrace();
                                runOnUiThread(() ->
                                        Toast.makeText(TeacherDashboardActivity.this, "❌ Error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                                );
                            }
                        }).start();

                    } else {
                        Toast.makeText(this, "Failed to create class. Try again.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // 🟦 Dialog showing generated class code
    private void showCodeDialog(String code) {
        new AlertDialog.Builder(this)
                .setTitle("Class Created!")
                .setMessage("Share this code with students:\n\n" + code)
                .setPositiveButton("Copy", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("Class Code", code.trim());
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, "Class Code Copied: " + code, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Close", null)
                .show();
    }
}