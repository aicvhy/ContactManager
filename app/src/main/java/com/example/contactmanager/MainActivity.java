package com.example.contactmanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.contactmanager.adapter.ContactAdapter;
import com.example.contactmanager.model.Contact;
import com.example.contactmanager.util.SwipeToDeleteCallback;
import com.example.contactmanager.util.VCardHelper;
import com.example.contactmanager.viewmodel.ContactViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ContactViewModel viewModel;
    private ContactAdapter adapter;

    private RecyclerView recyclerView;
    private EditText searchBar;
    private View tvEmpty;
    private TextView tvContactCount;
    private ChipGroup chipGroupFilter;
    private ExtendedFloatingActionButton fab;
    private View progressBar;

    private static final int PERM_CALL = 101;
    private static final int PERM_STORAGE = 102;

    private ActivityResultLauncher<Intent> addContactLauncher;
    private ActivityResultLauncher<Intent> editContactLauncher;
    private ActivityResultLauncher<Intent> importVcfLauncher;
    private ActivityResultLauncher<Intent> exportVcfLauncher;

    private Contact pendingCallContact;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setupToolbar();
        setupViews();
        setupViewModel();
        setupRecyclerView();
        setupFab();
        setupSearch();
        setupFilterChips();
        setupBottomNav();
        setupActivityLaunchers();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Contacts");
        }
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.recycler_contacts);
        searchBar = findViewById(R.id.search_bar);
        tvEmpty = findViewById(R.id.tv_empty);
        tvContactCount = findViewById(R.id.tv_contact_count);
        chipGroupFilter = findViewById(R.id.chip_group_filter);
        fab = findViewById(R.id.fab_add_contact);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(ContactViewModel.class);
    }

    private void setupRecyclerView() {
        adapter = new ContactAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.addItemDecoration(new ContactDividerDecoration(this));

        // Swipe to delete
        SwipeToDeleteCallback swipeCallback = new SwipeToDeleteCallback(this) {
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Contact contact = adapter.getContactAt(position);
                Contact copy = cloneContact(contact);

                viewModel.delete(contact);

                Snackbar.make(recyclerView, contact.getFullName() + " deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> viewModel.insert(copy, null))
                        .setActionTextColor(getColor(R.color.colorSecondary))
                        .show();
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView);

        // Click listener
        adapter.setOnContactClickListener((contact, sharedView) -> {
            Intent intent = new Intent(this, ContactDetailActivity.class);
            intent.putExtra("contact_id", contact.getId());
            editContactLauncher.launch(intent);
        });

        // Long click → context menu
        adapter.setOnContactLongClickListener((contact, view) -> showContactMenu(contact, view));

        // Show FAB/hide based on scroll
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && fab.isExtended()) fab.shrink();
                else if (dy < 0 && !fab.isExtended()) fab.extend();
            }
        });

        // Observe contacts
        viewModel.getContacts().observe(this, contacts -> {
            adapter.submitList(contacts);
            updateEmptyState(contacts);
            if (contacts != null) {
                tvContactCount.setText(contacts.size() + " contacts");
            }
        });
    }

    private void updateEmptyState(List<Contact> contacts) {
        if (contacts == null || contacts.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void setupFab() {
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditContactActivity.class);
            addContactLauncher.launch(intent);
        });

        findViewById(R.id.btn_add_contact_empty).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditContactActivity.class);
            addContactLauncher.launch(intent);
        });
    }

    private void setupSearch() {
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s.toString());
            }
        });
    }

    private void setupFilterChips() {
        // Observe groups and dynamically add chips
        viewModel.getAllGroups().observe(this, groups -> {
            chipGroupFilter.removeAllViews();

            // Add "All" chip
            Chip chipAll = createChip("All", true);
            chipGroupFilter.addView(chipAll);

            // Add "Favorites" chip
            Chip chipFav = createChip("⭐ Favorites", false);
            chipFav.setOnClickListener(v -> {
                viewModel.setShowFavoritesOnly(true);
                viewModel.setSearchQuery("");
                searchBar.setText("");
            });
            chipGroupFilter.addView(chipFav);

            if (groups != null) {
                for (String group : groups) {
                    if (group != null && !group.isEmpty()) {
                        Chip chip = createChip(group, false);
                        chip.setOnClickListener(v -> {
                            viewModel.setSelectedGroup(group);
                            viewModel.setSearchQuery("");
                            searchBar.setText("");
                        });
                        chipGroupFilter.addView(chip);
                    }
                }
            }

            chipAll.setOnClickListener(v -> {
                viewModel.clearFilters();
                searchBar.setText("");
            });
        });
    }

    private Chip createChip(String label, boolean checked) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(false);
        chip.setChipBackgroundColorResource(R.color.chip_background);
        chip.setTextColor(getColor(R.color.chip_text));
        return chip;
    }

    private void setupBottomNav() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_all) {
                viewModel.clearFilters();
                searchBar.setText("");
                return true;
            } else if (itemId == R.id.nav_favorites) {
                viewModel.setShowFavoritesOnly(true);
                searchBar.setText("");
                return true;
            } else if (itemId == R.id.nav_groups) {
                showGroupsDialog();
                return true;
            }
            return false;
        });
    }

    private void setupActivityLaunchers() {
        addContactLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Toast.makeText(this, "Contact added!", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        editContactLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // No-op; LiveData auto-refreshes
                }
        );

        importVcfLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) importVcf(uri);
                    }
                }
        );

        exportVcfLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) exportVcf(uri);
                    }
                }
        );
    }

    private void showContactMenu(Contact contact, View anchor) {
        String[] options = {"Call", "Send SMS", "Send Email", "Edit", "Toggle Favorite", "Share", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle(contact.getFullName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: callContact(contact); break;
                        case 1: smsContact(contact); break;
                        case 2: emailContact(contact); break;
                        case 3: editContact(contact); break;
                        case 4: toggleFavorite(contact); break;
                        case 5: shareContact(contact); break;
                        case 6: confirmDelete(contact); break;
                    }
                })
                .show();
    }

    private void callContact(Contact contact) {
        if (contact.getPhonePrimary() == null || contact.getPhonePrimary().isEmpty()) {
            Toast.makeText(this, "No phone number available", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingCallContact = contact;
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE}, PERM_CALL);
        } else {
            startActivity(new Intent(Intent.ACTION_CALL,
                    Uri.parse("tel:" + contact.getPhonePrimary())));
        }
    }

    private void smsContact(Contact contact) {
        if (contact.getPhonePrimary() == null || contact.getPhonePrimary().isEmpty()) {
            Toast.makeText(this, "No phone number available", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("sms:" + contact.getPhonePrimary())));
    }

    private void emailContact(Contact contact) {
        String email = contact.getEmailPersonal() != null ? contact.getEmailPersonal()
                : contact.getEmailWork();
        if (email == null || email.isEmpty()) {
            Toast.makeText(this, "No email address available", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + email));
        startActivity(intent);
    }

    private void editContact(Contact contact) {
        Intent intent = new Intent(this, AddEditContactActivity.class);
        intent.putExtra("contact_id", contact.getId());
        editContactLauncher.launch(intent);
    }

    private void toggleFavorite(Contact contact) {
        viewModel.toggleFavorite(contact);
        String msg = contact.isFavorite() ? "Removed from favorites" : "Added to favorites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void shareContact(Contact contact) {
        String vcard = VCardHelper.exportToVCard(contact);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/x-vcard");
        intent.putExtra(Intent.EXTRA_TEXT, vcard);
        startActivity(Intent.createChooser(intent, "Share " + contact.getFullName()));
    }

    private void confirmDelete(Contact contact) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Contact")
                .setMessage("Delete " + contact.getFullName() + "?")
                .setPositiveButton("Delete", (d, w) -> {
                    viewModel.delete(contact);
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showGroupsDialog() {
        viewModel.getAllGroups().observe(this, groups -> {
            if (groups == null || groups.isEmpty()) {
                Toast.makeText(this, "No groups yet. Add groups when editing contacts.", Toast.LENGTH_LONG).show();
                return;
            }
            String[] groupArr = groups.toArray(new String[0]);
            new AlertDialog.Builder(this)
                    .setTitle("Select Group")
                    .setItems(groupArr, (d, i) -> {
                        viewModel.setSelectedGroup(groupArr[i]);
                        searchBar.setText("");
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_add_contact) {
            Intent intent = new Intent(this, AddEditContactActivity.class);
            addContactLauncher.launch(intent);
            return true;
        } else if (id == R.id.action_sort_name) {
            viewModel.setSortMode(ContactViewModel.SortMode.NAME);
            return true;
        } else if (id == R.id.action_sort_recent) {
            viewModel.setSortMode(ContactViewModel.SortMode.RECENT);
            return true;
        } else if (id == R.id.action_sort_company) {
            viewModel.setSortMode(ContactViewModel.SortMode.COMPANY);
            return true;
        } else if (id == R.id.action_import_vcf) {
            pickVcfFile();
            return true;
        } else if (id == R.id.action_export_vcf) {
            saveVcfFile();
            return true;
        } else if (id == R.id.action_delete_all) {
            confirmDeleteAll();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void pickVcfFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        importVcfLauncher.launch(intent);
    }

    private void saveVcfFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/x-vcard");
        intent.putExtra(Intent.EXTRA_TITLE, "contacts.vcf");
        exportVcfLauncher.launch(intent);
    }

    private void importVcf(Uri uri) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getContentResolver().openInputStream(uri)))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            List<Contact> imported = VCardHelper.parseVCards(sb.toString());
            for (Contact c : imported) {
                viewModel.insert(c, null);
            }
            Toast.makeText(this, "Imported " + imported.size() + " contacts", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportVcf(Uri uri) {
        viewModel.getAllContacts(contacts -> {
            String vcardContent = VCardHelper.exportAll(contacts);
            runOnUiThread(() -> {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os != null) {
                        os.write(vcardContent.getBytes());
                        Toast.makeText(this, "Exported " + contacts.size() + " contacts", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setTitle("Delete All Contacts")
                .setMessage("This will permanently delete ALL contacts. Are you sure?")
                .setPositiveButton("Delete All", (d, w) -> {
                    viewModel.deleteAll();
                    Toast.makeText(this, "All contacts deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERM_CALL && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (pendingCallContact != null) {
                callContact(pendingCallContact);
                pendingCallContact = null;
            }
        }
    }

    private Contact cloneContact(Contact src) {
        Contact clone = new Contact();
        clone.setFirstName(src.getFirstName());
        clone.setLastName(src.getLastName());
        clone.setPhonePrimary(src.getPhonePrimary());
        clone.setPhoneSecondary(src.getPhoneSecondary());
        clone.setPhoneWork(src.getPhoneWork());
        clone.setEmailPersonal(src.getEmailPersonal());
        clone.setEmailWork(src.getEmailWork());
        clone.setAddress(src.getAddress());
        clone.setCity(src.getCity());
        clone.setState(src.getState());
        clone.setCountry(src.getCountry());
        clone.setPostalCode(src.getPostalCode());
        clone.setCompany(src.getCompany());
        clone.setJobTitle(src.getJobTitle());
        clone.setBirthday(src.getBirthday());
        clone.setWebsite(src.getWebsite());
        clone.setNotes(src.getNotes());
        clone.setPhotoUri(src.getPhotoUri());
        clone.setFavorite(src.isFavorite());
        clone.setGroupName(src.getGroupName());
        return clone;
    }

    // Divider decoration
    private static class ContactDividerDecoration extends RecyclerView.ItemDecoration {
        private final android.graphics.drawable.Drawable divider;

        ContactDividerDecoration(android.content.Context context) {
            int[] attrs = {android.R.attr.listDivider};
            android.content.res.TypedArray a = context.obtainStyledAttributes(attrs);
            divider = a.getDrawable(0);
            a.recycle();
        }

        @Override
        public void onDraw(@NonNull android.graphics.Canvas c, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
            if (divider == null) return;
            int left = parent.getPaddingLeft() + 72;
            int right = parent.getWidth() - parent.getPaddingRight();
            for (int i = 0; i < parent.getChildCount() - 1; i++) {
                View child = parent.getChildAt(i);
                RecyclerView.LayoutParams params = (RecyclerView.LayoutParams) child.getLayoutParams();
                int top = child.getBottom() + params.bottomMargin;
                int bottom = top + divider.getIntrinsicHeight();
                divider.setBounds(left, top, right, bottom);
                divider.draw(c);
            }
        }
    }
}
