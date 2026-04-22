package com.example.qrattain;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class StudentDashboardActivity extends AppCompatActivity {

    TextView tvWelcome, tvJoinedClassesTitle;
    Button btnJoinClass, btnLogout, btnPickDate, btnGenerateQR;
    FloatingActionButton fabGenerateQR;
    CardView qrCard;
    RecyclerView rvJoinedClasses;

    List<JoinedClassModel> joinedClasses = new ArrayList<>();
    StudentJoinedClassAdapter adapter;

    String rollNo, classCode = "", selectedDate = "";
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        db = new DatabaseHelper(this);

        tvWelcome = findViewById(R.id.tvWelcomeStudent);
        tvJoinedClassesTitle = findViewById(R.id.tvJoinedClassesTitle);
        btnJoinClass = findViewById(R.id.btnJoinClass);
        btnLogout = findViewById(R.id.btnLogout);
        fabGenerateQR = findViewById(R.id.fabGenerateQR);
        rvJoinedClasses = findViewById(R.id.rvJoinedClasses);

        rollNo = getIntent().getStringExtra("roll_no");
        if (rollNo == null || rollNo.isEmpty()) {
            startActivity(new Intent(this, StudentLoginActivity.class));
            finish();
            return;
        }

        rvJoinedClasses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentJoinedClassAdapter(this, joinedClasses, model -> {
            classCode = model.classCode;
            Toast.makeText(this, "Selected: " + model.subjectName, Toast.LENGTH_SHORT).show();
            fabGenerateQR.setVisibility(View.VISIBLE);
        });
        rvJoinedClasses.setAdapter(adapter);

        setStudentDetails();
        loadJoinedClasses();
        setupQRCard();

        btnJoinClass.setOnClickListener(v -> {
            Intent i = new Intent(this, JoinClassActivity.class);
            i.putExtra("roll_no", rollNo);
            startActivity(i);
        });

        btnLogout.setOnClickListener(v -> {
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, StudentLoginActivity.class));
            finish();
        });

        // Fab toggles bottom card with animation
        fabGenerateQR.setOnClickListener(v -> {
            if (qrCard.getVisibility() == View.GONE) {
                qrCard.setVisibility(View.VISIBLE);
                qrCard.animate().translationY(0).setDuration(400).start();
            } else {
                qrCard.animate().translationY(qrCard.getHeight()).setDuration(400)
                        .withEndAction(() -> qrCard.setVisibility(View.GONE))
                        .start();
            }
        });
    }

    private void setupQRCard() {
        qrCard = findViewById(R.id.qrCard);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnGenerateQR = findViewById(R.id.btnGenerateQR);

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

        btnGenerateQR.setOnClickListener(v -> {
            if (selectedDate.isEmpty()) {
                Toast.makeText(this, "Please select a date first!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (classCode.isEmpty()) {
                Toast.makeText(this, "Select a class first!", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent i = new Intent(this, GenerateQRActivity.class);
            i.putExtra("roll_no", rollNo);
            i.putExtra("class_code", classCode);
            i.putExtra("date", selectedDate);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        setStudentDetails();
        loadJoinedClasses();
        qrCard.setVisibility(View.GONE);
    }

    private void setStudentDetails() {
        Cursor c = db.getStudentByRoll(rollNo);
        if (c != null && c.moveToFirst()) {
            String name = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.S_COL_NAME));
            tvWelcome.setText("Welcome, " + name);
            c.close();
        } else {
            tvWelcome.setText("Welcome, Student");
        }
    }

    private void loadJoinedClasses() {
        joinedClasses = db.getStudentJoinedClasses(rollNo);
        adapter = new StudentJoinedClassAdapter(this, joinedClasses, model -> {
            classCode = model.classCode;
            Toast.makeText(this, "Selected: " + model.subjectName, Toast.LENGTH_SHORT).show();
            fabGenerateQR.setVisibility(View.VISIBLE);
        });
        rvJoinedClasses.setAdapter(adapter);
        tvJoinedClassesTitle.setVisibility(joinedClasses.isEmpty() ? View.GONE : View.VISIBLE);
    }
}