package com.example.qrattain;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class GenerateQRActivity extends AppCompatActivity {

    ImageView qrImageView;
    Button btnExpireQR;
    TextView tvInfo;
    String rollNo, classCode, date;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_qr);

        qrImageView = findViewById(R.id.qrImageView);
        btnExpireQR = findViewById(R.id.btnExpireQR);
        tvInfo = findViewById(R.id.tvInfo);

        // 🟢 Get data from Intent
        rollNo = getIntent().getStringExtra("roll_no");
        classCode = getIntent().getStringExtra("class_code");
        date = getIntent().getStringExtra("date");

        if (rollNo == null || classCode == null || date == null) {
            Toast.makeText(this, "❌ Invalid QR data received!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 🟣 Show info on screen
        tvInfo.setText("QR for: " + rollNo + "\nClass: " + classCode + "\nDate: " + date);

        // 💡 Auto set screen to full brightness
        try {
            WindowManager.LayoutParams layoutParams = getWindow().getAttributes();
            layoutParams.screenBrightness = 1F;
            getWindow().setAttributes(layoutParams);
        } catch (Exception e) {
            Toast.makeText(this, "⚠ Unable to adjust brightness", Toast.LENGTH_SHORT).show();
        }

        // 🧾 Generate the actual QR
        String qrData = rollNo + "|" + classCode + "|" + date;
        generateQRCode(qrData);

        // 🟥 Expire QR button → return to dashboard
        btnExpireQR.setOnClickListener(v -> {
            Toast.makeText(this, "✅ QR Expired Successfully!", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, StudentDashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    // 🧠 QR Generator Method
    private void generateQRCode(String data) {
        QRCodeWriter writer = new QRCodeWriter();
        try {
            int size = 700; // Bigger QR = better scan
            BitMatrix bitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, size, size);
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);

            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            qrImageView.setImageBitmap(bitmap);

        } catch (WriterException e) {
            Toast.makeText(this, "QR generation failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}