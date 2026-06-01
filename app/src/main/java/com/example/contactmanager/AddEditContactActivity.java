package com.example.contactmanager;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.contactmanager.model.Contact;
import com.example.contactmanager.viewmodel.ContactViewModel;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddEditContactActivity extends AppCompatActivity {

    private static final int PERM_CAMERA = 200;
    private static final int PERM_GALLERY = 201;

    private ContactViewModel viewModel;
    private Contact editContact;
    private int editContactId = -1;
    private String currentPhotoPath;
    private Uri photoUri;

    // Views
    private ImageView imgPhoto;
    private EditText etFirstName, etLastName;
    private EditText etPhonePrimary, etPhoneSecondary, etPhoneWork;
    private EditText etEmailPersonal, etEmailWork;
    private EditText etCompany, etJobTitle;
    private EditText etAddress, etCity, etState, etCountry, etPostalCode;
    private EditText etBirthday, etWebsite, etNotes;
    private EditText etTwitter, etLinkedin, etInstagram;
    private AutoCompleteTextView etGroup;

    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<Intent> galleryLauncher;

    private static final String[] PREDEFINED_GROUPS = {
            "Family", "Friends", "Work", "School", "Gym", "Church", "Neighbors", "VIP"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_contact);

        viewModel = new ViewModelProvider(this).get(ContactViewModel.class);

        setupToolbar();
        setupViews();
        setupPhotoLaunchers();

        editContactId = getIntent().getIntExtra("contact_id", -1);
        if (editContactId != -1) {
            loadContactForEdit(editContactId);
        }
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(
                    getIntent().hasExtra("contact_id") ? "Edit Contact" : "New Contact");
        }
    }

    private void setupViews() {
        imgPhoto = findViewById(R.id.img_contact_photo);
        etFirstName = findViewById(R.id.et_first_name);
        etLastName = findViewById(R.id.et_last_name);
        etPhonePrimary = findViewById(R.id.et_phone_primary);
        etPhoneSecondary = findViewById(R.id.et_phone_secondary);
        etPhoneWork = findViewById(R.id.et_phone_work);
        etEmailPersonal = findViewById(R.id.et_email_personal);
        etEmailWork = findViewById(R.id.et_email_work);
        etCompany = findViewById(R.id.et_company);
        etJobTitle = findViewById(R.id.et_job_title);
        etAddress = findViewById(R.id.et_address);
        etCity = findViewById(R.id.et_city);
        etState = findViewById(R.id.et_state);
        etCountry = findViewById(R.id.et_country);
        etPostalCode = findViewById(R.id.et_postal_code);
        etBirthday = findViewById(R.id.et_birthday);
        etWebsite = findViewById(R.id.et_website);
        etNotes = findViewById(R.id.et_notes);
        etTwitter = findViewById(R.id.et_twitter);
        etLinkedin = findViewById(R.id.et_linkedin);
        etInstagram = findViewById(R.id.et_instagram);
        etGroup = findViewById(R.id.et_group);

        // Group autocomplete
        ArrayAdapter<String> groupAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, PREDEFINED_GROUPS);
        etGroup.setAdapter(groupAdapter);

        // Photo options
        imgPhoto.setOnClickListener(v -> showPhotoOptions());

        // Birthday date picker
        etBirthday.setOnClickListener(v -> showDatePicker());
        etBirthday.setFocusable(false);
    }

    private void showPhotoOptions() {
        String[] options = {"Take Photo", "Choose from Gallery", "Remove Photo"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Contact Photo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) openCamera();
                    else if (which == 1) openGallery();
                    else removePhoto();
                })
                .show();
    }

    private void openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, PERM_CAMERA);
            return;
        }
        try {
            File photoFile = createImageFile();
            photoUri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", photoFile);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            cameraLauncher.launch(intent);
        } catch (IOException e) {
            Toast.makeText(this, "Could not create image file", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void removePhoto() {
        currentPhotoPath = null;
        photoUri = null;
        imgPhoto.setImageResource(R.drawable.ic_person_placeholder);
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String imageFileName = "CONTACT_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(null);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void setupPhotoLaunchers() {
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && photoUri != null) {
                        currentPhotoPath = photoUri.toString();
                        loadPhoto(currentPhotoPath);
                    }
                }
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri selectedUri = result.getData().getData();
                        if (selectedUri != null) {
                            currentPhotoPath = selectedUri.toString();
                            loadPhoto(currentPhotoPath);
                        }
                    }
                }
        );
    }

    private void loadPhoto(String uriStr) {
        Glide.with(this)
                .load(Uri.parse(uriStr))
                .circleCrop()
                .into(imgPhoto);
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    String date = String.format(Locale.getDefault(),
                            "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    etBirthday.setText(date);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadContactForEdit(int id) {
        viewModel.getContactById(id, contact -> runOnUiThread(() -> {
            if (contact == null) return;
            editContact = contact;
            populateFields(contact);
        }));
    }

    private void populateFields(Contact c) {
        setText(etFirstName, c.getFirstName());
        setText(etLastName, c.getLastName());
        setText(etPhonePrimary, c.getPhonePrimary());
        setText(etPhoneSecondary, c.getPhoneSecondary());
        setText(etPhoneWork, c.getPhoneWork());
        setText(etEmailPersonal, c.getEmailPersonal());
        setText(etEmailWork, c.getEmailWork());
        setText(etCompany, c.getCompany());
        setText(etJobTitle, c.getJobTitle());
        setText(etAddress, c.getAddress());
        setText(etCity, c.getCity());
        setText(etState, c.getState());
        setText(etCountry, c.getCountry());
        setText(etPostalCode, c.getPostalCode());
        setText(etBirthday, c.getBirthday());
        setText(etWebsite, c.getWebsite());
        setText(etNotes, c.getNotes());
        setText(etTwitter, c.getTwitter());
        setText(etLinkedin, c.getLinkedin());
        setText(etInstagram, c.getInstagram());
        setText(etGroup, c.getGroupName());

        if (c.getPhotoUri() != null && !c.getPhotoUri().isEmpty()) {
            currentPhotoPath = c.getPhotoUri();
            loadPhoto(currentPhotoPath);
        }
    }

    private void setText(EditText et, String value) {
        if (value != null) et.setText(value);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_add_edit, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (id == R.id.action_save) {
            saveContact();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveContact() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String phone = etPhonePrimary.getText().toString().trim();

        if (firstName.isEmpty() && lastName.isEmpty() && phone.isEmpty()) {
            Toast.makeText(this, "Please enter at least a name or phone number", Toast.LENGTH_SHORT).show();
            etFirstName.setError("Required");
            return;
        }

        Contact contact = editContact != null ? editContact : new Contact();
        contact.setFirstName(firstName);
        contact.setLastName(lastName);
        contact.setPhonePrimary(phone);
        contact.setPhoneSecondary(etPhoneSecondary.getText().toString().trim());
        contact.setPhoneWork(etPhoneWork.getText().toString().trim());
        contact.setEmailPersonal(etEmailPersonal.getText().toString().trim());
        contact.setEmailWork(etEmailWork.getText().toString().trim());
        contact.setCompany(etCompany.getText().toString().trim());
        contact.setJobTitle(etJobTitle.getText().toString().trim());
        contact.setAddress(etAddress.getText().toString().trim());
        contact.setCity(etCity.getText().toString().trim());
        contact.setState(etState.getText().toString().trim());
        contact.setCountry(etCountry.getText().toString().trim());
        contact.setPostalCode(etPostalCode.getText().toString().trim());
        contact.setBirthday(etBirthday.getText().toString().trim());
        contact.setWebsite(etWebsite.getText().toString().trim());
        contact.setNotes(etNotes.getText().toString().trim());
        contact.setTwitter(etTwitter.getText().toString().trim());
        contact.setLinkedin(etLinkedin.getText().toString().trim());
        contact.setInstagram(etInstagram.getText().toString().trim());
        contact.setGroupName(etGroup.getText().toString().trim());
        contact.setPhotoUri(currentPhotoPath);
        contact.setUpdatedAt(System.currentTimeMillis());

        if (editContact != null) {
            viewModel.update(contact, () -> runOnUiThread(() -> {
                Toast.makeText(this, "Contact updated", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }));
        } else {
            viewModel.insert(contact, id -> runOnUiThread(() -> {
                Toast.makeText(this, "Contact saved", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERM_CAMERA && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        }
    }
}
