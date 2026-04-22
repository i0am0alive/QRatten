package com.example.qrattain;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class TeacherClassesActivity extends AppCompatActivity {

    DatabaseHelper db;
    String teacherId;
    ListView listClasses;
    ArrayList<String> classNames, classCodes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_classes);

        db = new DatabaseHelper(this);
        listClasses = findViewById(R.id.listClasses);

        teacherId = getIntent().getStringExtra("teacher_id");
        if (teacherId == null) teacherId = "";

        loadClasses();

        listClasses.setOnItemClickListener((parent, view, position, id) -> {
            String code = classCodes.get(position);
            String name = classNames.get(position);

            Intent i = new Intent(this, ClassStudentActivity.class);
            i.putExtra("class_code", code);
            i.putExtra("class_name", name);
            startActivity(i);
        });
    }

    private void loadClasses() {
        Cursor c = db.getClassesByTeacher(teacherId);
        classNames = new ArrayList<>();
        classCodes = new ArrayList<>();

        if (c.moveToFirst()) {
            do {
                String name = c.getString(c.getColumnIndexOrThrow("class_name"));
                String code = c.getString(c.getColumnIndexOrThrow("class_code"));

                classNames.add(name);   // ✅ sirf class name dikhayega
                classCodes.add(code);   // ✅ code background me store hoga
            } while (c.moveToNext());
        } else {
            Toast.makeText(this, "No classes created yet.", Toast.LENGTH_SHORT).show();
        }
        c.close();

        listClasses.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, classNames));
    }
}