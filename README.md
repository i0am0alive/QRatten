# 📱 QRatten — QR-Based Attendance System

![Android](https://img.shields.io/badge/Platform-Android-green?logo=android)
![Java](https://img.shields.io/badge/Language-Java-orange?logo=java)
![SQLite](https://img.shields.io/badge/Database-SQLite-blue?logo=sqlite)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-yellow)
![Target SDK](https://img.shields.io/badge/Target%20SDK-34%20(Android%2014)-brightgreen)
![ZXing](https://img.shields.io/badge/QR%20Library-ZXing%204.3.0-purple)
![Google Sheets](https://img.shields.io/badge/Sync-Google%20Sheets-34A853?logo=google-sheets)
![Version](https://img.shields.io/badge/Version-1.0-blue)

> A smart Android application for **teachers and students** to manage attendance using QR codes — with real-time Google Sheets sync and offline support.

---

## 📖 Table of Contents

- [About the Project](#-about-the-project)
- [Features](#-features)
- [App Flow](#-app-flow)
- [Tech Stack](#-tech-stack)
- [Database Schema](#-database-schema)
- [Google Sheets Integration](#-google-sheets-integration)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Permissions](#-permissions)
- [How It Works](#-how-it-works)
- [Future Improvements](#-future-improvements)

---

## 🎯 About the Project

**QRatten** is an Android-based attendance management system built for educational institutions. Teachers can create classes and scan student QR codes to mark attendance. Students generate personalized QR codes for each class session. All data is stored locally in SQLite and synced to Google Sheets in real-time.

No expensive hardware. No third-party attendance software. Just scan and done. ✅

---

## ✨ Features

### 👨‍🏫 Teacher
- Register and login with unique Teacher ID
- Create classes with auto-generated unique class codes (e.g. `CSE3-48291`)
- View all created classes and their enrolled students
- Scan student QR codes using the device camera to mark attendance
- Attendance auto-exports as a **CSV file** to `Downloads/Attendance/`
- Google Sheets sync after every scan session

### 👨‍🎓 Student
- Register and login with Roll Number
- Join classes by entering a teacher-shared class code
- View all enrolled subjects on the dashboard
- Generate a unique QR code per class per date
- QR encodes: `Roll No | Class Code | Date`
- QR expires manually after attendance is marked

### ⚙️ System
- Offline support — attendance saved locally when no internet, auto-synced when connection restores
- Duplicate scan prevention
- Class code and date validation during QR scan
- Google Sheets real-time sync for class creation, student joining, and attendance

---

## 🔄 App Flow

```
App Launch
  └── Splash Screen (2s)
        └── Role Selection
              ├── 👨‍🏫 Teacher
              │     ├── Login / Register
              │     └── Dashboard
              │           ├── Create Class → Generates Code → Syncs to Sheet
              │           └── View Classes
              │                 └── Class Detail (Student List)
              │                       └── Scan Attendance (Camera QR Scanner)
              │                             └── Export CSV → Downloads/Attendance/
              │
              └── 👨‍🎓 Student
                    ├── Login / Register
                    └── Dashboard
                          ├── Join Class (Enter Code → Verified Online)
                          └── Select Class → Pick Date → Generate QR
                                └── Show QR Screen (Full Brightness)
```

---

## 🛠 Tech Stack

| Category | Technology |
|---|---|
| Language | Java |
| Platform | Android (Min SDK 24 / Target SDK 34) |
| Local Database | SQLite via SQLiteOpenHelper |
| QR Generation | ZXing `com.google.zxing:core:3.4.1` |
| QR Scanning | ZXing Android Embedded `com.journeyapps:zxing-android-embedded:4.3.0` |
| Cloud Sync | Google Apps Script (REST API via HTTP POST) |
| Cloud Storage | Google Sheets |
| UI Components | CardView, RecyclerView, FloatingActionButton, AlertDialog |
| Build System | Gradle (Kotlin DSL) |

---

## 🗄 Database Schema

### `students`
| Column | Type | Notes |
|---|---|---|
| `_id` | INTEGER | Auto increment PK |
| `roll_no` | TEXT | Unique |
| `name` | TEXT | |
| `dept` | TEXT | |
| `sem` | TEXT | |
| `email` | TEXT | Unique |
| `phone` | TEXT | |
| `password` | TEXT | |
| `class_code` | TEXT | Current class |

### `teachers`
| Column | Type | Notes |
|---|---|---|
| `teacher_id` | TEXT | Primary Key |
| `name` | TEXT | |
| `dept` | TEXT | |
| `email` | TEXT | Unique |
| `phone` | TEXT | |
| `password` | TEXT | |

### `classes`
| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER | Auto increment PK |
| `class_code` | TEXT | Unique |
| `class_name` | TEXT | |
| `dept` | TEXT | |
| `sem` | TEXT | |
| `teacher_id` | TEXT | FK → teachers |
| `created_at` | TEXT | Timestamp |

### `student_classes`
| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER | Auto increment PK |
| `roll_no` | TEXT | FK → students |
| `class_code` | TEXT | FK → classes |
| `subject_name` | TEXT | Named by student |
| `joined_at` | TEXT | Timestamp |

### `attendance_data`
| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER | Auto increment PK |
| `class_code` | TEXT | |
| `student_roll` | TEXT | |
| `status` | TEXT | Present / Absent |
| `date` | TEXT | Format: dd/MM/yyyy |
| `synced` | INTEGER | 0 = pending, 1 = synced |

---

## ☁️ Google Sheets Integration

The app communicates with a **Google Apps Script** deployed as a Web App via HTTP POST requests with JSON payloads.

### Supported Actions

| Action | Triggered When |
|---|---|
| `create_class` | Teacher creates a new class |
| `check_class` | Student enters a class code to join |
| `join_class` | Student successfully joins a class |
| `mark_attendance` | Attendance is saved after a scan session |

### Setting Up Your Own Google Sheet

1. Go to [script.google.com](https://script.google.com)
2. Create a new project and paste your Apps Script code
3. Deploy as **Web App** and set access to **Anyone**
4. Copy the deployment URL
5. Replace the `SHEET_URL` constant in `DatabaseHelper.java`, `JoinClassActivity.java` and `TeacherDashboardActivity.java`

---

## 📁 Project Structure

```
app/
└── src/
    └── main/
        ├── java/com/example/qrattain/
        │   ├── SplashActivity.java
        │   ├── RoleSelectionActivity.java
        │   ├── TeacherLoginActivity.java
        │   ├── TeacherRegistrationActivity.java
        │   ├── TeacherDashboardActivity.java
        │   ├── TeacherClassesActivity.java
        │   ├── ClassStudentActivity.java
        │   ├── ScanAttendanceActivity.java
        │   ├── GenerateQRActivity.java
        │   ├── StudentLoginActivity.java
        │   ├── StudentRegistrationActivity.java
        │   ├── StudentDashboardActivity.java
        │   ├── JoinClassActivity.java
        │   ├── StudentJoinedClassAdapter.java
        │   ├── JoinedClassModel.java
        │   ├── DatabaseHelper.java
        │   └── CaptureAct.java
        │
        ├── res/
        │   ├── layout/
        │   ├── drawable/
        │   ├── values/
        │   └── xml/
        │
        └── AndroidManifest.xml
```

---

## 🚀 Getting Started

### Prerequisites
- Android Studio (Ladybug or newer recommended)
- Android device or emulator running Android 7.0 (API 24) or higher
- Internet connection for Google Sheets sync

### Clone the Repository

```bash
git clone https://github.com/i0am0alive/QRatten.git
cd QRatten
```

### Open in Android Studio

1. Open **Android Studio**
2. Click **File → Open** and select the cloned folder
3. Wait for Gradle sync to complete
4. Click **Run** to build and install on your device or emulator

### Configure Google Sheets

Replace the `SHEET_URL` constant in these files with your own Apps Script URL:
- `DatabaseHelper.java`
- `JoinClassActivity.java`
- `TeacherDashboardActivity.java`

---

## 🔐 Permissions

| Permission | Purpose |
|---|---|
| `CAMERA` | Required to scan student QR codes |
| `INTERNET` | Required for Google Sheets sync |
| `ACCESS_NETWORK_STATE` | Check connectivity before syncing |
| `WRITE_EXTERNAL_STORAGE` | Save CSV files on Android 9 and below |
| `READ_EXTERNAL_STORAGE` | Read files on older Android versions |

---

## 💡 How It Works

### QR Code Format
Each student QR code encodes three values separated by `|`:
```
ROLL_NO|CLASS_CODE|DATE
```
Example:
```
21CE001|CSE3-48291|15/4/2025
```

When the teacher scans this:
1. App extracts Roll No, Class Code, and Date
2. Validates Class Code matches the active session
3. Validates Date matches the selected attendance date
4. Marks student as Present and prevents duplicate scans
5. On session finish — exports CSV and syncs to Google Sheet

### Offline Mode
Attendance is saved locally with `synced = 0`. When internet is restored, `syncPendingAttendance()` automatically pushes all pending records to Google Sheets.

---

## 🔮 Future Improvements

- [ ] Password hashing with BCrypt or SHA-256
- [ ] Firebase Authentication

- [ ] Attendance percentage view for students
- [ ] Admin panel for institution management
- [ ] Push notifications for attendance confirmation
- [ ] Dark mode support

---

## 👨‍💻 Author

**i0am0alive**
GitHub: [github.com/i0am0alive](https://github.com/i0am0alive)

---

## 📄 License

This project is open source and available under the [MIT License](LICENSE).

