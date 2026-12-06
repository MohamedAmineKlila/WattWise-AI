package com.wattwise.ai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.wattwise.ai.data.OcrParser;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.HomeRoom;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * AI SCANNER: reads an appliance label with ML Kit text recognition
 * (on-device, no internet needed) and suggests name / power / daily kWh.
 * The suggestions are NOT saved directly: the user reviews them in the
 * appliance form first (OCR is never 100% reliable).
 *
 * Two image sources: take a photo (camera permission requested at
 * runtime) or choose an image from the gallery.
 */
public class ScannerActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 301;
    private static final int REQUEST_TAKE_PHOTO = 302;
    private static final int REQUEST_PICK_IMAGE = 303;

    private WattWiseDb db;
    private Spinner spinnerRoom;
    private TextView txtStatus;
    private TextView txtRawText;
    private Button btnReview;

    private Uri photoUri;
    private OcrParser.ParseResult lastResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_scanner);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        spinnerRoom = findViewById(R.id.spinnerRoom);
        txtStatus = findViewById(R.id.txtStatus);
        txtRawText = findViewById(R.id.txtRawText);
        btnReview = findViewById(R.id.btnReview);

        setupRoomSpinner();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> takePhoto());
        findViewById(R.id.btnChooseImage).setOnClickListener(v -> pickImage());
        btnReview.setOnClickListener(v -> openReview());
    }

    /** Room selector: where the appliance will be saved after review. */
    private void setupRoomSpinner() {
        List<HomeRoom> rooms = db.getAllRooms();
        String[] names = new String[rooms.size()];
        for (int i = 0; i < rooms.size(); i++) {
            names[i] = rooms.get(i).getName();
        }
        spinnerRoom.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, names));
        spinnerRoom.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // selection is read when saving
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private long selectedRoomId() {
        List<HomeRoom> rooms = db.getAllRooms();
        int position = spinnerRoom.getSelectedItemPosition();
        if (rooms.isEmpty() || position < 0 || position >= rooms.size()) {
            return -1;
        }
        return rooms.get(position).getId();
    }

    // ------------------------------------------------------------------
    // Image sources
    // ------------------------------------------------------------------

    private void takePhoto() {
        if (roomsMissing()) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            // We declared CAMERA in the manifest, so we MUST ask at runtime.
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            return;
        }
        launchCamera();
    }

    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "ocr_images");
            if (!dir.exists()) dir.mkdirs();
            File photo = new File(dir, "label_" + System.currentTimeMillis() + ".jpg");
            photoUri = FileProvider.getUriForFile(this,
                getApplicationContext().getPackageName() + ".fileprovider", photo);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            startActivityForResult(intent, REQUEST_TAKE_PHOTO);
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.camera_failed, e.getMessage()),
                Toast.LENGTH_LONG).show();
        }
    }

    private void pickImage() {
        if (roomsMissing()) return;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_PICK_IMAGE);
    }

    private boolean roomsMissing() {
        if (db.getAllRooms().isEmpty()) {
            Toast.makeText(this, getString(R.string.no_rooms_error),
                Toast.LENGTH_SHORT).show();
            return true;
        }
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                // Honest message: manual entry and gallery still work.
                Toast.makeText(this, getString(R.string.camera_permission_denied),
                    Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQUEST_TAKE_PHOTO && photoUri != null) {
            recognize(photoUri);
        } else if (requestCode == REQUEST_PICK_IMAGE && data.getData() != null) {
            recognize(data.getData());
        }
    }

    // ------------------------------------------------------------------
    // ML Kit OCR
    // ------------------------------------------------------------------

    private void recognize(Uri imageUri) {
        txtStatus.setText(getString(R.string.reading_label));
        txtRawText.setText("");
        btnReview.setEnabled(false);
        lastResult = null;

        InputImage image;
        try {
            image = InputImage.fromFilePath(this, imageUri);
        } catch (IOException e) {
            txtStatus.setText(getString(R.string.ocr_could_not_read, e.getMessage()));
            return;
        }

        TextRecognizer recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(image)
            .addOnSuccessListener(this::onTextRecognized)
            .addOnFailureListener(e ->
                txtStatus.setText(getString(R.string.ocr_could_not_read, e.getMessage())));
    }

    private void onTextRecognized(@NonNull Text result) {
        String raw = result.getText();
        txtRawText.setText(raw.isEmpty() ? "-" : raw);
        if (raw.isEmpty()) {
            txtStatus.setText(getString(R.string.ocr_no_text));
            return;
        }
        lastResult = OcrParser.parse(raw);
        if (lastResult.getPowerWatts() == null && lastResult.getKwhPerDay() == null
            && lastResult.getName().isEmpty()) {
            txtStatus.setText(getString(R.string.ocr_nothing_found));
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.ocr_found, lastResult.getName()));
        if (lastResult.getPowerWatts() != null) {
            sb.append("\n").append(getString(R.string.ocr_part_watts,
                String.valueOf(lastResult.getPowerWatts())));
        }
        if (lastResult.getKwhPerDay() != null) {
            sb.append("\n").append(getString(R.string.ocr_part_kwh_day,
                String.valueOf(lastResult.getKwhPerDay())));
        }
        txtStatus.setText(sb.toString());
        btnReview.setEnabled(true);
    }

    /** Opens the appliance form with the OCR suggestions (review first!). */
    private void openReview() {
        if (lastResult == null) return;
        long roomId = selectedRoomId();
        if (roomId == -1) {
            Toast.makeText(this, getString(R.string.select_room_first),
                Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(this, ApplianceFormActivity.class);
        i.putExtra("roomId", roomId);
        i.putExtra("fromScan", true);
        if (lastResult.getName() != null) i.putExtra("scanName", lastResult.getName());
        if (lastResult.getPowerWatts() != null)
            i.putExtra("scanPower", lastResult.getPowerWatts());
        if (lastResult.getKwhPerDay() != null)
            i.putExtra("scanKwh", lastResult.getKwhPerDay());
        startActivity(i);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
