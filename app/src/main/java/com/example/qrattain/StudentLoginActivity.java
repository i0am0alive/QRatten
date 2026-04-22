package com.example.qrattain;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StudentLoginActivity extends AppCompatActivity {

    private static final String TAG = "StudentLogin";

    EditText etRoll, etPassword;
    Button btnLogin;
    TextView tvRegisterHere;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // CHANGE if your xml filename differs:
        setContentView(R.layout.activity_student_login); // or R.layout.activity_student_login

        db = new DatabaseHelper(this);

        etRoll = findViewById(R.id.etRoll);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegisterHere = findViewById(R.id.tvRegisterHere);

        btnLogin.setOnClickListener(v -> {
            String roll = etRoll.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();

            if (roll.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Enter Roll No and Password", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean ok = db.checkStudentLogin(roll, pass);
            Log.d(TAG, "Login attempt roll=" + roll + " success=" + ok);

            if (ok) {
                Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();
                Intent i = new Intent(this, StudentDashboardActivity.class);
                i.putExtra("roll_no", roll);
                startActivity(i);
                finish();
            } else {
                // Debug: check if record exists and what password stored (use Log only; don't show in UI)
                Cursor c = db.getStudentByRoll(roll);
                if (c != null && c.moveToFirst()) {
                    String storedPass = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_PASSWORD));
                    Log.d(TAG, "Stored password for roll " + roll + " = " + storedPass);
                    c.close();
                } else {
                    Log.d(TAG, "No record found for roll " + roll);
                }

                Toast.makeText(this, "Invalid credentials!", Toast.LENGTH_SHORT).show();
            }
        });

        tvRegisterHere.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentRegistrationActivity.class));
            finish();
        });
    }
}