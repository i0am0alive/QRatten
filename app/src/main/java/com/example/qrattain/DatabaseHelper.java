package com.example.qrattain;
import android.os.StrictMode;
import java.net.HttpURLConnection;
import java.net.URL;
import android.util.Log;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.widget.Toast;
import java.io.File;
import java.io.FileWriter;
import java.util.Locale;
import java.util.Random;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;


public class DatabaseHelper extends SQLiteOpenHelper {

    // 🟢 Sheet URL
    private static final String SHEET_URL = "https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec";
    // 🟡 DB Name and Tables
    private static final String DB_NAME = "QRAttend.db";
    private static final int DB_VERSION = 3;

    // STUDENT TABLE
    public static final String TABLE_STUDENT = "students";
    public static final String S_COL_ID = "roll_no";
    public static final String S_COL_NAME = "name";
    public static final String S_COL_ROLL = "roll_no";
    public static final String S_COL_EMAIL = "email";
    public static final String S_COL_DEPT = "dept";
    public static final String S_COL_SEM = "sem";
    public static final String S_COL_PHONE = "phone";
    public static final String S_COL_PASSWORD = "password";
    public static final String S_COL_CLASS_CODE = "class_code";

    // TEACHER TABLE
    public static final String TABLE_TEACHER = "teachers";
    public static final String T_COL_ID = "teacher_id";
    public static final String T_COL_NAME = "name";
    public static final String T_COL_EMAIL = "email";
    public static final String T_COL_DEPT = "dept";
    public static final String T_COL_TID = "teacher_id";
    public static final String T_COL_PHONE = "phone";
    public static final String T_COL_PASSWORD = "password";

    // CLASS TABLE
    public static final String TABLE_CLASSES = "classes";
    public static final String C_COL_ID = "id";
    public static final String C_COL_NAME = "class_name";
    public static final String C_COL_CODE = "class_code";
    public static final String C_COL_TEACHER_ID = "teacher_id";
    private Context context;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.context = context;
    }

    // ---------- Student ----------
    public boolean registerTeacher(String tid, String name, String dept, String email, String phone, String pass) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM teachers WHERE teacher_id=? OR email=?", new String[]{tid, email});
        if (cursor.getCount() > 0) return false; // already exists

        ContentValues cv = new ContentValues();
        cv.put("teacher_id", tid);
        cv.put("name", name);
        cv.put("dept", dept);
        cv.put("email", email);
        cv.put("phone", phone);
        cv.put("password", pass);

        long result = db.insert("teachers", null, cv);
        return result != -1;
    }

    public boolean registerStudent(String roll, String name, String dept, String sem,
                                   String email, String phone, String pass, String extra) {
        SQLiteDatabase db = this.getWritableDatabase();

        // ✅ Correct duplicate check
        Cursor cursor = db.rawQuery("SELECT * FROM students WHERE roll_no=? OR email=?", new String[]{roll, email});
        boolean exists = cursor.getCount() > 0;
        cursor.close();

        if (exists) return false;

        // ✅ Correct column names
        ContentValues cv = new ContentValues();
        cv.put("roll_no", roll);
        cv.put("name", name);
        cv.put("dept", dept);
        cv.put("sem", sem);
        cv.put("email", email);
        cv.put("phone", phone);
        cv.put("password", pass);
        cv.put("class_code", extra);

        long result = db.insert("students", null, cv);
        db.close();

        return result != -1;
    }

    public boolean checkStudentLogin(String roll, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_STUDENT + " WHERE " + S_COL_ROLL + "=? AND " + S_COL_PASSWORD + "=?",
                new String[]{roll, password}
        );
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }


    @Override
    public void onCreate(SQLiteDatabase db) {

        // STUDENT TABLE
        db.execSQL("CREATE TABLE " + TABLE_STUDENT + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "roll_no TEXT UNIQUE, " +
                "name TEXT, " +
                "dept TEXT, " +
                "sem TEXT, " +
                "email TEXT UNIQUE, " +
                "phone TEXT, " +
                "password TEXT, " +
                "class_code TEXT)");
        // TEACHER TABLE
        db.execSQL("CREATE TABLE " + TABLE_TEACHER + " (" +
                "teacher_id TEXT PRIMARY KEY, " +
                "name TEXT, " +
                "dept TEXT, " +
                "email TEXT UNIQUE, " +
                "phone TEXT, " +
                "password TEXT)");

        // CLASS TABLE (NEW)
        db.execSQL("CREATE TABLE " + TABLE_CLASSES + " (" +
                C_COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "class_name TEXT, " +
                "class_code TEXT UNIQUE, " +
                "dept TEXT, " +
                "sem TEXT, " +
                "teacher_id TEXT, " +
                "created_at TEXT)");
        // STUDENT_CLASSES TABLE — for student's joined subjects
        db.execSQL("CREATE TABLE IF NOT EXISTS student_classes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "roll_no TEXT, " +
                "class_code TEXT, " +
                "subject_name TEXT, " +
                "joined_at TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STUDENT);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TEACHER);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CLASSES);

        onCreate(db);
    }

    // ✅ Sync data to Google Sheet
    private void syncToGoogleSheet(String classCode, String className, String teacherId,
                                   String studentRoll, String studentName, String status, String date) {
        new Thread(() -> {
            try {
                URL url = new URL("https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");

                JSONObject data = new JSONObject();
                data.put("class_code", classCode);
                data.put("class_name", className);
                data.put("teacher_id", teacherId);
                data.put("student_roll", studentRoll);
                data.put("student_name", studentName);
                data.put("status", status);
                data.put("date", date);

                OutputStream os = conn.getOutputStream();
                os.write(data.toString().getBytes());
                os.flush();
                os.close();

                conn.getResponseCode(); // trigger request
                conn.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // ✅ Insert Student
    public boolean insertStudent(String name, String roll, String email, String classCode) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(S_COL_NAME, name);
        cv.put(S_COL_ROLL, roll);
        cv.put(S_COL_EMAIL, email);
        cv.put(S_COL_CLASS_CODE, classCode);

        long result = db.insertWithOnConflict(TABLE_STUDENT, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return result != -1;
    }
    public boolean checkTeacherLogin(String teacherId, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_TEACHER + " WHERE " + T_COL_TID + "=? AND " + T_COL_PASSWORD + "=?",
                new String[]{teacherId, password}
        );
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    // ✅ Insert Teacher
    public boolean insertTeacher(String name, String email, String classCode) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(T_COL_NAME, name);
        cv.put(T_COL_EMAIL, email);
        long result = db.insert(TABLE_TEACHER, null, cv);

        if (result != -1) {
            syncToGoogleSheet("teacher_register", "", "", "", name, "Registered", classCode);
            return true;
        } else return false;
    }

    // ✅ Get Student by Roll
    public Cursor getStudentByRoll(String rollNo) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_STUDENT + " WHERE " + S_COL_ROLL + "=?", new String[]{rollNo});
    }

    // Ensure classes & attendance tables exist (safe to call multiple times)
    public void ensureExtraTables() {
        try (SQLiteDatabase db = this.getWritableDatabase()) {
            // ✅ Classes table (for teachers)
            db.execSQL("CREATE TABLE IF NOT EXISTS classes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "class_code TEXT UNIQUE, " +
                    "class_name TEXT, " +
                    "dept TEXT, " +
                    "sem TEXT, " +
                    "teacher_id TEXT, " +
                    "created_at TEXT)");

            // ✅ Attendance table
            db.execSQL("CREATE TABLE IF NOT EXISTS attendance_data (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "class_code TEXT, " +
                    "student_roll TEXT, " +
                    "student_name TEXT, " +
                    "status TEXT, " +
                    "date TEXT, " +
                    "synced INTEGER DEFAULT 0)");

            // ✅ New joined_classes table (for students’ joined classes list)
            db.execSQL("CREATE TABLE IF NOT EXISTS student_classes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "roll_no TEXT, " +
                    "class_code TEXT, " +
                    "subject_name TEXT, " +
                    "joined_at TEXT)");
        } catch (Exception e) {
            Log.e("DB_HELPER", "ensureExtraTables error: " + e.getMessage());
        }
    }
    // Get single teacher record by ID
    public Cursor getTeacherById(String teacherId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_TEACHER + " WHERE " + T_COL_ID + " = ?", new String[]{teacherId});
    }

    // ✅ Create class for teacher (generates code, inserts locally, returns code)
    public String createClassForTeacher(String teacherId, String className, String dept, String sem) {
        ensureExtraTables();
        if (sem == null || sem.isEmpty()) sem = "N/A";
        if (dept == null || dept.isEmpty()) dept = "General";

        String code = generateClassCode(dept, sem);

        try (SQLiteDatabase db = this.getWritableDatabase()) {
            ContentValues cv = new ContentValues();
            cv.put("class_code", code);
            cv.put("class_name", className);
            cv.put("dept", dept);
            cv.put("sem", sem);
            cv.put("teacher_id", teacherId);
            cv.put("created_at", String.valueOf(System.currentTimeMillis()));
            long res = db.insertWithOnConflict("classes", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            if (res == -1) return null;

            // ✅ Return generated code (Google sync handled in TeacherDashboard)
            return code;
        } catch (Exception e) {
            Log.e("DB_HELPER", "createClass error: " + e.getMessage());
            return null;
        }
    }

    // ✅ Join class (student enters code) — updates local student record
    // Returns true if join success (class exists locally or Google confirms)
    //--------------------------------------------------------------------------------------------------------
    public boolean joinClass(Context context, String roll, String classCode) {
        if (roll == null || roll.isEmpty() || classCode == null || classCode.isEmpty()) {
            Toast.makeText(context, "❌ Roll ya class code empty hai!", Toast.LENGTH_SHORT).show();
            return false;
        }

        ensureExtraTables();
        boolean classExistsLocal = false;

        // ✅ 1️⃣ Check locally if class exists
        try (SQLiteDatabase db = this.getReadableDatabase();
             Cursor c = db.rawQuery("SELECT 1 FROM classes WHERE class_code = ?", new String[]{classCode})) {
            if (c != null && c.moveToFirst()) classExistsLocal = true;
        } catch (Exception e) {
            Toast.makeText(context, "⚠ Local check error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }

        // ✅ 2️⃣ If not local, check online via Apps Script
        if (!classExistsLocal && isInternetAvailable()) {
            try {
                JSONObject p = new JSONObject();
                p.put("action", "checkClass");
                p.put("class_code", classCode);

                JSONObject resp = sendJsonToSheet(p);
                Log.d("JOIN_DEBUG", "🌐 Server response: " + resp);

                if (resp != null && resp.optBoolean("exists", false)) {
                    Log.d("JOIN_DEBUG", "✅ Online class verified, inserting locally...");
                    classExistsLocal = true;

                    // ⚡ Insert minimal info in local DB
                    ContentValues cv = new ContentValues();
                    cv.put("class_code", classCode);
                    cv.put("class_name", "Online Synced Class"); // placeholder name
                    cv.put("dept", "Unknown");
                    cv.put("sem", "N/A");
                    cv.put("teacher_id", "Online");
                    cv.put("created_at", String.valueOf(System.currentTimeMillis()));

                    try (SQLiteDatabase dbw = this.getWritableDatabase()) {
                        long result = dbw.insertWithOnConflict("classes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                        Log.d("JOIN_DEBUG", "✅ Local class insert result: " + result);
                    }

                    Toast.makeText(context, "✅ Class added from sheet!", Toast.LENGTH_SHORT).show();
                } else {
                    Log.d("JOIN_DEBUG", "❌ Sheet says class not found!");
                    Toast.makeText(context, "❌ Class not found online!", Toast.LENGTH_SHORT).show();
                    return false;
                }
            } catch (Exception e) {
                Toast.makeText(context, "⚠ Online sync failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return false;
            }
        }

        // ✅ 3️⃣ If still not found locally, stop
        if (!classExistsLocal) {
            Toast.makeText(context, "❌ Class not found locally even after sync!", Toast.LENGTH_SHORT).show();
            return false;
        }

        // ✅ 4️⃣ Check if already joined (to prevent duplicate)
        try (SQLiteDatabase db = this.getReadableDatabase();
             Cursor check = db.rawQuery("SELECT 1 FROM student_classes WHERE roll_no=? AND class_code=?", new String[]{roll, classCode})) {
            if (check != null && check.moveToFirst()) {
                Toast.makeText(context, "⚠ Already joined this class!", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (Exception e) {
            Log.e("DB_HELPER", "Duplicate check error: " + e.getMessage());
        }

        // ✅ 5️⃣ Update student's record
        try (SQLiteDatabase db = this.getWritableDatabase()) {
            ContentValues cv = new ContentValues();
            cv.put(S_COL_CLASS_CODE, classCode);
            int updated = db.update(TABLE_STUDENT, cv, S_COL_ROLL + "=?", new String[]{roll});

            if (updated > 0) {
                Toast.makeText(context, "🎉 Student joined class successfully!", Toast.LENGTH_SHORT).show();
                return true;
            } else {
                Toast.makeText(context, "⚠ Student not found or join failed!", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (Exception e) {
            Toast.makeText(context, "⚠ DB update error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    public Cursor getStudentListByClass(String classCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_STUDENT + " WHERE " + S_COL_CLASS_CODE + " = ?";
        return db.rawQuery(query, new String[]{classCode});
    }

    public Cursor getStudentsByClassCodeSorted(String classCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_STUDENT +
                        " WHERE " + S_COL_CLASS_CODE + " = ? ORDER BY " + S_COL_ROLL + " ASC",
                new String[]{classCode}
        );
    }

    // ✅ Get classes by teacher (local)
    public Cursor getClassesByTeacher(String teacherId) {
        ensureExtraTables();
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM classes WHERE teacher_id = ?", new String[]{teacherId});
    }

    // -----------------------------
    // Networking / Google Sheet helpers
    // -----------------------------

    // Check internet quickly
    private boolean isInternetAvailable() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            android.net.NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Exception e) {
            return false;
        }
    }

    public void debugAllStudents() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_STUDENT, null);

        if (cursor.moveToFirst()) {
            do {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(S_COL_NAME));
                String roll = cursor.getString(cursor.getColumnIndexOrThrow(S_COL_ROLL));
                String email = cursor.getString(cursor.getColumnIndexOrThrow(S_COL_EMAIL));
                Log.d("StudentDebug", "Name: " + name + ", Roll: " + roll + ", Email: " + email);
            } while (cursor.moveToNext());
        } else {
            Log.d("StudentDebug", "No student records found!");
        }

        cursor.close();
    }

    // Send JSON to sheet and return JSON response (or null)
    private JSONObject sendJsonToSheet(JSONObject payload) {
        HttpURLConnection conn = null;
        try {
            // ✅ Fix: allow network operation on background thread
            if (android.os.Build.VERSION.SDK_INT > 9) {
                StrictMode.ThreadPolicy policy =
                        new StrictMode.ThreadPolicy.Builder().permitAll().build();
                StrictMode.setThreadPolicy(policy);
            }

            // 🌍 Google Script URL
            URL url = new URL("https://script.google.com/macros/s/AKfycbzQg-RMUeB5Bf_WNlCARUbS8NzswALuG7pyiXTtZiNeL9yIFkzuuwZBVRg3Ip-RiSPoTg/exec");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

            // 🧾 Debug logs
            Log.d("DB_DEBUG", "📤 Sending raw JSON payload: " + payload.toString());

            // ✉️ Send JSON data
            OutputStream os = conn.getOutputStream();
            os.write(payload.toString().getBytes("UTF-8"));
            os.flush();
            os.close();

            int responseCode = conn.getResponseCode();
            Log.d("DB_DEBUG", "📡 Response Code: " + responseCode);

            // ✅ If response successful
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                String responseText = sb.toString();
                Log.d("DB_DEBUG", "🧾 Server Response: " + responseText);

                try {
                    return new JSONObject(responseText);
                } catch (Exception je) {
                    Log.w("DB_DEBUG", "⚠ Response not JSON: " + responseText);
                    JSONObject fallback = new JSONObject();
                    fallback.put("raw_response", responseText);
                    return fallback;
                }
            } else {
                Log.e("DB_DEBUG", "❌ Non-200 response: " + responseCode);
            }

        } catch (Exception e) {
            Log.e("DB_DEBUG", "⚠ Error sending to sheet: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
    // ✅ Add a subject name for a joined class
    public void addStudentClass(String rollNo, String classCode, String subjectName) {
        try (SQLiteDatabase db = this.getWritableDatabase()) {
            ContentValues cv = new ContentValues();
            cv.put("roll_no", rollNo);
            cv.put("class_code", classCode);
            cv.put("subject_name", subjectName);
            cv.put("joined_at", String.valueOf(System.currentTimeMillis()));
            db.insertWithOnConflict("student_classes", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        } catch (Exception e) {
            Log.e("DB_HELPER", "addStudentClass error: " + e.getMessage());
        }
    }

    // ✅ Get all joined classes for a student (for dashboard list)
    public Cursor getJoinedClassesForStudent(String rollNo) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM student_classes WHERE roll_no = ?", new String[]{rollNo});
    }

    // ✅ Delete specific class for student (optional)
    public void removeStudentClass(String rollNo, String classCode) {
        try (SQLiteDatabase db = this.getWritableDatabase()) {
            db.delete("student_classes", "roll_no=? AND class_code=?", new String[]{rollNo, classCode});
        } catch (Exception e) {
            Log.e("DB_HELPER", "removeStudentClass error: " + e.getMessage());
        }
    }
    // ✅ Mark attendance locally and send to Google Sheet
    public boolean markAttendance(String roll, String date, String status, String classCode) {
        ensureExtraTables();
        try (SQLiteDatabase db = this.getWritableDatabase()) {
            ContentValues cv = new ContentValues();
            cv.put("class_code", classCode);
            cv.put("student_roll", roll);
            cv.put("status", status);
            cv.put("date", date);
            cv.put("synced", 0);
            long res = db.insert("attendance_data", null, cv);
            if (res == -1) return false;

            // Best-effort sync online
            if (isInternetAvailable()) {
                JSONObject p = new JSONObject();
                try {
                    p.put("action", "mark_attendance");
                    p.put("class_code", classCode);
                    p.put("student_roll", roll);
                    p.put("status", status);
                    p.put("date", date);
                } catch (Exception ignored) {}
                sendJsonToSheet(p);
                // mark as synced
                ContentValues up = new ContentValues();
                up.put("synced", 1);
                db.update("attendance_data", up, "id=?", new String[]{String.valueOf(res)});
            }
            return true;
        } catch (Exception e) {
            Log.e("DB_HELPER", "markAttendance error: " + e.getMessage());
            return false;
        }
    }

    // ✅ Export attendance of a class to CSV file (for QRAttendanceActivity)
    public File exportAttendanceToCSV(Context context, String classCode) {
        ensureExtraTables();
        File csvFile = new File(context.getExternalFilesDir(null), classCode + "_attendance.csv");
        try (FileWriter fw = new FileWriter(csvFile);
             SQLiteDatabase db = this.getReadableDatabase();
             Cursor c = db.rawQuery("SELECT * FROM attendance_data WHERE class_code = ?", new String[]{classCode})) {
            fw.append("Roll,Name,Status,Date\n");
            if (c.moveToFirst()) {
                do {
                    String roll = c.getString(c.getColumnIndexOrThrow("student_roll"));
                    String name = "";
                    try (Cursor s = db.rawQuery("SELECT name FROM " + TABLE_STUDENT + " WHERE roll_no=?", new String[]{roll})) {
                        if (s.moveToFirst()) name = s.getString(0);
                    }
                    String status = c.getString(c.getColumnIndexOrThrow("status"));
                    String date = c.getString(c.getColumnIndexOrThrow("date"));
                    fw.append(roll).append(",").append(name).append(",").append(status).append(",").append(date).append("\n");
                } while (c.moveToNext());
            }
            fw.flush();
            return csvFile;
        } catch (Exception e) {
            Log.e("DB_HELPER", "exportCSV error: " + e.getMessage());
            return null;
        }
    }

    // ✅ Offline → online sync when internet comes back
    public void syncPendingAttendance() {
        if (!isInternetAvailable()) return;
        ensureExtraTables();
        try (SQLiteDatabase db = this.getReadableDatabase();
             Cursor c = db.rawQuery("SELECT * FROM attendance_data WHERE synced = 0", null)) {
            while (c.moveToNext()) {
                String roll = c.getString(c.getColumnIndexOrThrow("student_roll"));
                String classCode = c.getString(c.getColumnIndexOrThrow("class_code"));
                String status = c.getString(c.getColumnIndexOrThrow("status"));
                String date = c.getString(c.getColumnIndexOrThrow("date"));
                JSONObject p = new JSONObject();
                p.put("action", "mark_attendance");
                p.put("class_code", classCode);
                p.put("student_roll", roll);
                p.put("status", status);
                p.put("date", date);
                JSONObject resp = sendJsonToSheet(p);
                if (resp != null) {
                    ContentValues up = new ContentValues();
                    up.put("synced", 1);
                    db.update("attendance_data", up, "id=?", new String[]{c.getString(c.getColumnIndexOrThrow("id"))});
                }
            }
        } catch (Exception e) {
            Log.e("DB_HELPER", "syncPendingAttendance error: " + e.getMessage());
        }
    }

    // -----------------------------
    // Helper for class code generation (used earlier)
    // -----------------------------
    private String generateClassCode(String dept, String sem) {
        String d = (dept == null || dept.isEmpty()) ? "CLS" :
                dept.substring(0, Math.min(3, dept.length())).toUpperCase(Locale.ROOT);
        int num = new Random().nextInt(90000) + 10000;
        return d + (sem == null ? "" : sem.replaceAll("\\s+", "")) + "-" + num;
    }
    // ✅ Get all joined classes of a student (for RecyclerView)
    public List<JoinedClassModel> getStudentJoinedClasses(String rollNo) {
        List<JoinedClassModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor c = db.rawQuery("SELECT * FROM student_classes WHERE roll_no = ?", new String[]{rollNo})) {
            if (c != null && c.moveToFirst()) {
                do {
                    String code = c.getString(c.getColumnIndexOrThrow("class_code"));
                    String subject = c.getString(c.getColumnIndexOrThrow("subject_name"));
                    list.add(new JoinedClassModel(code, subject));
                } while (c.moveToNext());
            }
        } catch (Exception e) {
            Log.e("DB_HELPER", "getStudentJoinedClasses error: " + e.getMessage());
        }

        return list;
    }
}

