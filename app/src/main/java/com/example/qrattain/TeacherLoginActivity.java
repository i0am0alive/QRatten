package com.example.qrattain;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TeacherLoginActivity extends AppCompatActivity {

    EditText etTeacherId, etPassword;
    Button btnLogin;
    TextView tvRegisterHere;   // 👈 "New User? Register Now" text
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_login); // 👈 ye ab CardView style XML hoga

        db = new DatabaseHelper(this);

        etTeacherId = findViewById(R.id.etTeacherID);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegisterHere = findViewById(R.id.tvRegisterHere);

        // 🔹 Login button
        btnLogin.setOnClickListener(v -> {
            String tid = etTeacherId.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();

            if (tid.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter Teacher ID and Password", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean ok = db.checkTeacherLogin(tid, pass);
            if (ok) {
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();
                Intent i = new Intent(this, TeacherDashboardActivity.class);
                i.putExtra("teacher_id", tid);
                startActivity(i);
                finish();
            } else {
                Toast.makeText(this, "Invalid credentials!", Toast.LENGTH_SHORT).show();
            }
        });

        // 🔹 New User? Register Now text → open TeacherRegistrationActivity
        tvRegisterHere.setOnClickListener(v -> {
            startActivity(new Intent(this, TeacherRegistrationActivity.class));
            finish();
        });
    }
}