package com.example.qrattain;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TeacherRegistrationActivity extends AppCompatActivity {

    EditText etTeacherID, etName, etDept, etEmail, etPhone, etPassword, etConfirmPassword;
    Button btnRegister;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_registration);

        db = new DatabaseHelper(this);

        etTeacherID = findViewById(R.id.etTeacherID);
        etName = findViewById(R.id.etName);
        etDept = findViewById(R.id.etDept);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String tid = etTeacherID.getText().toString().trim();
            String name = etName.getText().toString().trim();
            String dept = etDept.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();
            String confirm = etConfirmPassword.getText().toString().trim();

            if (tid.isEmpty() || name.isEmpty() || dept.isEmpty() || email.isEmpty() || phone.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!pass.equals(confirm)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean inserted = db.registerTeacher(tid, name, dept, email, phone, pass);
            if (inserted) {
                Toast.makeText(this, "Teacher Registration successful! Now login.", Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, TeacherLoginActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Teacher ID already exists!", Toast.LENGTH_LONG).show();
            }
        });
    }
}