package com.example.qrattain;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StudentRegistrationActivity extends AppCompatActivity {

    private static final String TAG = "StudentReg";

    EditText etUsername, etRoll, etDept, etSem, etEmail, etPhone, etPassword, etConfirmPassword;
    Button btnRegister;
    TextView tvLoginHere;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_registration2);

        db = new DatabaseHelper(this);

        etUsername = findViewById(R.id.etUsername);
        etRoll = findViewById(R.id.etRoll);
        etDept = findViewById(R.id.etDept);
        etSem = findViewById(R.id.etSem);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        tvLoginHere = findViewById(R.id.tvLoginHere);

        btnRegister.setOnClickListener(v -> {
            String name = etUsername.getText().toString().trim();
            String roll = etRoll.getText().toString().trim();
            String dept = etDept.getText().toString().trim();
            String sem = etSem.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();
            String confirmPass = etConfirmPassword.getText().toString().trim();

            if (name.isEmpty() || roll.isEmpty() || dept.isEmpty() || sem.isEmpty()
                    || email.isEmpty() || phone.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!pass.equals(confirmPass)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean inserted = db.registerStudent(
                    roll,
                    name,
                    dept,
                    sem,
                    email,
                    phone,
                    pass,
                    null  
            );

            Log.d(TAG, "Attempt register: roll=" + roll + " inserted=" + inserted);

            if (inserted) {
                Toast.makeText(this, "Registration successful! Please login.", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, StudentLoginActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Registration failed! Roll number may already exist.", Toast.LENGTH_LONG).show();
            }
        });

        tvLoginHere.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentLoginActivity.class));
            finish();
        });
    }
}