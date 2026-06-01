package com.example.contactmanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.contactmanager.model.Contact;
import com.example.contactmanager.util.VCardHelper;
import com.example.contactmanager.viewmodel.ContactViewModel;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class ContactDetailActivity extends AppCompatActivity {

    private static final int PERM_CALL = 300;

    private ContactViewModel viewModel;
    private Contact contact;
    private int contactId;

    private ImageView imgPhoto;
    private TextView tvName, tvJobTitle, tvCompany;
    private TextView tvPhonePrimary, tvPhoneSecondary, tvPhoneWork;
    private TextView tvEmailPersonal, tvEmailWork;
    private TextView tvAddress, tvBirthday, tvWebsite, tvNotes;
    private TextView tvGroup;
    private TextView tvTwitter, tvLinkedin, tvInstagram;

    private LinearLayout rowPhoneSecondary, rowPhoneWork;
    private LinearLayout rowEmailWork;
    private LinearLayout rowAddress, rowBirthday, rowWebsite, rowNotes;
    private LinearLayout rowGroup;
    private LinearLayout rowSocial;

    private FloatingActionButton fabEdit;
    private FloatingActionButton fabCall, fabSms, fabEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_detail);

        viewModel = new ViewModelProvider(this).get(ContactViewModel.class);
        contactId = getIntent().getIntExtra("contact_id", -1);

        setupToolbar();
        setupViews();
        loadContact();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupViews() {
        imgPhoto = findViewById(R.id.img_detail_photo);
        tvName = findViewById(R.id.tv_detail_name);
        tvJobTitle = findViewById(R.id.tv_detail_job_title);
        tvCompany = findViewById(R.id.tv_detail_company);
        tvPhonePrimary = findViewById(R.id.tv_phone_primary);
        tvPhoneSecondary = findViewById(R.id.tv_phone_secondary);
        tvPhoneWork = findViewById(R.id.tv_phone_work);
        tvEmailPersonal = findViewById(R.id.tv_email_personal);
        tvEmailWork = findViewById(R.id.tv_email_work);
        tvAddress = findViewById(R.id.tv_address);
        tvBirthday = findViewById(R.id.tv_birthday);
        tvWebsite = findViewById(R.id.tv_website);
        tvNotes = findViewById(R.id.tv_notes);
        tvGroup = findViewById(R.id.tv_group);
        tvTwitter = findViewById(R.id.tv_twitter);
        tvLinkedin = findViewById(R.id.tv_linkedin);
        tvInstagram = findViewById(R.id.tv_instagram);

        rowPhoneSecondary = findViewById(R.id.row_phone_secondary);
        rowPhoneWork = findViewById(R.id.row_phone_work);
        rowEmailWork = findViewById(R.id.row_email_work);
        rowAddress = findViewById(R.id.row_address);
        rowBirthday = findViewById(R.id.row_birthday);
        rowWebsite = findViewById(R.id.row_website);
        rowNotes = findViewById(R.id.row_notes);
        rowGroup = findViewById(R.id.row_group);
        rowSocial = findViewById(R.id.row_social);

        fabEdit = findViewById(R.id.fab_edit);
        fabCall = findViewById(R.id.fab_call);
        fabSms = findViewById(R.id.fab_sms);
        fabEmail = findViewById(R.id.fab_email);

        fabEdit.setOnClickListener(v -> editContact());
        fabCall.setOnClickListener(v -> callContact());
        fabSms.setOnClickListener(v -> smsContact());
        fabEmail.setOnClickListener(v -> emailContact());
    }

    private void loadContact() {
        if (contactId == -1) {
            finish();
            return;
        }
        viewModel.getContactById(contactId, c -> runOnUiThread(() -> {
            if (c == null) {
                finish();
                return;
            }
            contact = c;
            populateUI(c);
        }));
    }

    private void populateUI(Contact c) {
        // Name / header
        String fullName = c.getFullName();
        tvName.setText(fullName.isEmpty() ? "Unknown Contact" : fullName);

        CollapsingToolbarLayout collapsingToolbar = findViewById(R.id.collapsing_toolbar);
        if (collapsingToolbar != null) {
            collapsingToolbar.setTitle(fullName.isEmpty() ? "Contact" : fullName);
        }

        showOrHide(tvJobTitle, c.getJobTitle());
        showOrHide(tvCompany, c.getCompany());

        // Photo
        if (c.getPhotoUri() != null && !c.getPhotoUri().isEmpty()) {
            Glide.with(this).load(Uri.parse(c.getPhotoUri())).circleCrop().into(imgPhoto);
        } else {
            imgPhoto.setImageResource(R.drawable.ic_person_placeholder);
        }

        // Phone numbers
        showOrHide(tvPhonePrimary, c.getPhonePrimary());
        setRowVisibility(rowPhoneSecondary, tvPhoneSecondary, c.getPhoneSecondary());
        setRowVisibility(rowPhoneWork, tvPhoneWork, c.getPhoneWork());

        // Email
        showOrHide(tvEmailPersonal, c.getEmailPersonal());
        setRowVisibility(rowEmailWork, tvEmailWork, c.getEmailWork());

        // Address
        String fullAddress = buildAddress(c);
        if (!fullAddress.isEmpty()) {
            tvAddress.setText(fullAddress);
            rowAddress.setVisibility(View.VISIBLE);
        } else {
            rowAddress.setVisibility(View.GONE);
        }

        // Other details
        setRowVisibility(rowBirthday, tvBirthday, c.getBirthday());
        setRowVisibility(rowWebsite, tvWebsite, c.getWebsite());
        setRowVisibility(rowNotes, tvNotes, c.getNotes());
        setRowVisibility(rowGroup, tvGroup, c.getGroupName());

        // Social media
        boolean hasSocial = notEmpty(c.getTwitter()) || notEmpty(c.getLinkedin()) || notEmpty(c.getInstagram());
        rowSocial.setVisibility(hasSocial ? View.VISIBLE : View.GONE);
        showOrHide(tvTwitter, c.getTwitter());
        showOrHide(tvLinkedin, c.getLinkedin());
        showOrHide(tvInstagram, c.getInstagram());

        // Phone number click actions
        tvPhonePrimary.setOnClickListener(v -> showPhoneOptions(c.getPhonePrimary()));
        tvPhoneSecondary.setOnClickListener(v -> showPhoneOptions(c.getPhoneSecondary()));
        tvPhoneWork.setOnClickListener(v -> showPhoneOptions(c.getPhoneWork()));
        tvEmailPersonal.setOnClickListener(v -> emailTo(c.getEmailPersonal()));
        tvEmailWork.setOnClickListener(v -> emailTo(c.getEmailWork()));
        tvWebsite.setOnClickListener(v -> openWebsite(c.getWebsite()));
        tvTwitter.setOnClickListener(v -> openUrl("https://twitter.com/" + c.getTwitter().replace("@", "")));
        tvLinkedin.setOnClickListener(v -> openUrl("https://linkedin.com/in/" + c.getLinkedin()));
        tvInstagram.setOnClickListener(v -> openUrl("https://instagram.com/" + c.getInstagram().replace("@", "")));
    }

    private void showOrHide(TextView tv, String value) {
        if (notEmpty(value)) {
            tv.setText(value);
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setVisibility(View.GONE);
        }
    }

    private void setRowVisibility(LinearLayout row, TextView tv, String value) {
        if (notEmpty(value)) {
            tv.setText(value);
            row.setVisibility(View.VISIBLE);
        } else {
            row.setVisibility(View.GONE);
        }
    }

    private String buildAddress(Contact c) {
        StringBuilder sb = new StringBuilder();
        append(sb, c.getAddress(), "\n");
        if (notEmpty(c.getCity()) || notEmpty(c.getState()) || notEmpty(c.getPostalCode())) {
            if (notEmpty(c.getCity())) append(sb, c.getCity(), ", ");
            if (notEmpty(c.getState())) append(sb, c.getState(), " ");
            if (notEmpty(c.getPostalCode())) append(sb, c.getPostalCode(), "\n");
        }
        if (notEmpty(c.getCountry())) append(sb, c.getCountry(), "");
        return sb.toString().trim();
    }

    private void append(StringBuilder sb, String val, String suffix) {
        if (notEmpty(val)) sb.append(val).append(suffix);
    }

    private boolean notEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private void showPhoneOptions(String phone) {
        if (phone == null || phone.isEmpty()) return;
        String[] options = {"Call", "Send SMS", "Copy Number"};
        new AlertDialog.Builder(this)
                .setTitle(phone)
                .setItems(options, (d, w) -> {
                    if (w == 0) dialPhone(phone);
                    else if (w == 1) sendSms(phone);
                    else copyToClipboard(phone);
                })
                .show();
    }

    private void dialPhone(String phone) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, PERM_CALL);
            return;
        }
        startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + phone)));
    }

    private void sendSms(String phone) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + phone)));
    }

    private void emailTo(String email) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + email));
        startActivity(intent);
    }

    private void openWebsite(String url) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private void openUrl(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private void copyToClipboard(String text) {
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("phone", text));
        Toast.makeText(this, "Copied: " + text, Toast.LENGTH_SHORT).show();
    }

    private void callContact() {
        if (contact != null && notEmpty(contact.getPhonePrimary())) {
            dialPhone(contact.getPhonePrimary());
        } else {
            Toast.makeText(this, "No phone number", Toast.LENGTH_SHORT).show();
        }
    }

    private void smsContact() {
        if (contact != null && notEmpty(contact.getPhonePrimary())) {
            sendSms(contact.getPhonePrimary());
        } else {
            Toast.makeText(this, "No phone number", Toast.LENGTH_SHORT).show();
        }
    }

    private void emailContact() {
        if (contact == null) return;
        String email = notEmpty(contact.getEmailPersonal()) ? contact.getEmailPersonal() : contact.getEmailWork();
        if (notEmpty(email)) {
            emailTo(email);
        } else {
            Toast.makeText(this, "No email address", Toast.LENGTH_SHORT).show();
        }
    }

    private void editContact() {
        Intent intent = new Intent(this, AddEditContactActivity.class);
        intent.putExtra("contact_id", contactId);
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        if (contact != null) {
            MenuItem favItem = menu.findItem(R.id.action_favorite);
            favItem.setIcon(contact.isFavorite()
                    ? android.R.drawable.btn_star_big_on
                    : android.R.drawable.btn_star_big_off);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (id == R.id.action_favorite) {
            if (contact != null) {
                viewModel.toggleFavorite(contact);
                contact.setFavorite(!contact.isFavorite());
                item.setIcon(contact.isFavorite()
                        ? android.R.drawable.btn_star_big_on
                        : android.R.drawable.btn_star_big_off);
                Toast.makeText(this,
                        contact.isFavorite() ? "Added to favorites" : "Removed from favorites",
                        Toast.LENGTH_SHORT).show();
            }
            return true;
        } else if (id == R.id.action_share) {
            if (contact != null) shareContact();
            return true;
        } else if (id == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void shareContact() {
        String vcard = VCardHelper.exportToVCard(contact);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, vcard);
        startActivity(Intent.createChooser(intent, "Share " + contact.getFullName()));
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Contact")
                .setMessage("Delete " + contact.getFullName() + "?")
                .setPositiveButton("Delete", (d, w) -> {
                    viewModel.delete(contact);
                    Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload contact in case it was edited
        if (contactId != -1) loadContact();
    }
}
