package com.example.qrattain;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class RoleSelectionActivity extends AppCompatActivity {

    CardView cardStudent, cardTeacher, cardAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        // CardView IDs bind karna
        cardStudent = findViewById(R.id.cardStudent);
        cardTeacher = findViewById(R.id.cardTeacher);


        // Student card click
        cardStudent.setOnClickListener(v -> {
            Intent intent = new Intent(RoleSelectionActivity.this, StudentLoginActivity.class);
            startActivity(intent);
        });

        // Teacher card click
        cardTeacher.setOnClickListener(v -> {
            Intent intent = new Intent(RoleSelectionActivity.this, TeacherLoginActivity.class);
            startActivity(intent);
        });


    }
}