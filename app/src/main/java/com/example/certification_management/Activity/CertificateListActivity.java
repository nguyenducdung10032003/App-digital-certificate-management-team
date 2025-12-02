package com.example.certification_management.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Adapter.CertificateAdapter;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class CertificateListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private CertificateAdapter adapter;
    private AppDatabase db;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private SearchView searchView;
    private Button btnFilter;
    private BottomNavigationView bottomNavigation;
    private Toolbar toolbar;

    // Variables for storing and handling filter/sort
    private List<Certificate> originalCertificates = new ArrayList<>();
    private List<Tag> allTags = new ArrayList<>();
    private ArrayList<Integer> selectedTagIndices = new ArrayList<>();
    private int selectedSortOption = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_certificate_list);

        db = AppDatabase.getDatabase(getApplicationContext());

        // Map UI elements
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        searchView = findViewById(R.id.searchView);
        btnFilter = findViewById(R.id.btnFilter);
        recyclerView = findViewById(R.id.recyclerViewCertificates);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        bottomNavigation = findViewById(R.id.bottom_navigation);
        toolbar = findViewById(R.id.toolbar);

        // Setup toolbar
        setSupportActionBar(toolbar);

        loadCertificates(); // Load user certificates from DB
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        loadCertificates();
    }

    private void setupListeners() {
        setupSearch();
        setupBottomNavigation();

        btnFilter.setOnClickListener(v -> {
            if (allTags.isEmpty()) {
                // Sử dụng thread riêng
                new Thread(() -> {
                    try {
                        ensureDatabaseOpen();
                        List<Tag> tags = db.tagDao().getAllTags();
                        allTags.clear();
                        allTags.addAll(tags);
                        runOnUiThread(this::showFilterDialog);
                    } catch (Exception e) {
                        Log.e("TagLoad", "Error loading tags", e);
                    }
                }).start();
            } else {
                showFilterDialog();
            }
        });
    }

    // Load certificates for the current user
    private void loadCertificates() {
        progressBar.setVisibility(View.VISIBLE);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId == -1) {
            finish();
            return;
        }

        // Sử dụng thread riêng thay vì databaseWriteExecutor chung
        new Thread(() -> {
            try {
                ensureDatabaseOpen();
                List<Certificate> certificates = db.certificateDao().getUserCertificates(userId);

                // Tự động archive các certificate đã hết hạn
                List<Certificate> expiredCertificates = new ArrayList<>();
                Date currentDate = new Date();

                for (Certificate cert : certificates) {
                    if (cert.isExpired() && !cert.isArchived()) {
                        cert.setArchived(true);
                        db.certificateDao().update(cert);
                        expiredCertificates.add(cert);
                    }
                }

                // Reload danh sách sau khi update - chỉ lấy certificate chưa archived
                certificates = db.certificateDao().getUserCertificates(userId);

                originalCertificates.clear();
                originalCertificates.addAll(certificates);

                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    if (!expiredCertificates.isEmpty()) {
                        showAutoArchiveNotification(expiredCertificates.size());
                    }
                    if (originalCertificates.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                        adapter = new CertificateAdapter(this, new ArrayList<>(originalCertificates), db);
                        recyclerView.setAdapter(adapter);
                    }
                });
            } catch (Exception e) {
                Log.e("CertificateList", "Error loading certificates", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                });
            }
        }).start();
    }
    private void ensureDatabaseOpen() {
        if (db == null || !db.isOpen()) {
            db = AppDatabase.getDatabase(getApplicationContext());
        }
    }
    private void showAutoArchiveNotification(int expiredCount) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Auto-Archive Notification");
        builder.setMessage(expiredCount + " certificate(s) have been automatically archived because they expired.");
        builder.setPositiveButton("OK", null);
        builder.setNeutralButton("View Archived", (dialog, which) -> {
            startActivity(new Intent(this, ArchiveActivity.class));
        });
        builder.show();
    }

    // Dynamically build Filter + Sort dialog
    private void showFilterDialog() {
        try {
            if (allTags == null) allTags = new ArrayList<>();
            if (selectedTagIndices == null) selectedTagIndices = new ArrayList<>();

            // Root ScrollView container
            ScrollView sv = new ScrollView(this);
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            sv.setPadding(pad, pad, pad, pad);

            LinearLayout container = new LinearLayout(this);
            container.setOrientation(LinearLayout.VERTICAL);
            sv.addView(container, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            // --- SORT SECTION ---
            TextView tvSort = new TextView(this);
            tvSort.setText("Sort");
            tvSort.setTypeface(null, Typeface.BOLD);
            tvSort.setTextSize(16f);
            container.addView(tvSort);

            RadioGroup rgSort = new RadioGroup(this);
            rgSort.setOrientation(RadioGroup.VERTICAL);

            RadioButton rbDefault = new RadioButton(this);
            rbDefault.setText("Default");
            int rbDefaultId = View.generateViewId();
            rbDefault.setId(rbDefaultId);
            rgSort.addView(rbDefault);

            RadioButton rbName = new RadioButton(this);
            rbName.setText("Sort by Name (A-Z)");
            int rbNameId = View.generateViewId();
            rbName.setId(rbNameId);
            rgSort.addView(rbName);

            RadioButton rbExp = new RadioButton(this);
            rbExp.setText("Sort by Expiration Date");
            int rbExpId = View.generateViewId();
            rbExp.setId(rbExpId);
            rgSort.addView(rbExp);

            // Pre-select saved sort option
            switch (selectedSortOption) {
                case 1:
                    rgSort.check(rbNameId);
                    break;
                case 2:
                    rgSort.check(rbExpId);
                    break;
                default:
                    rgSort.check(rbDefaultId);
                    break;
            }
            container.addView(rgSort);

            // Spacer
            Space space = new Space(this);
            container.addView(space, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (12 * getResources().getDisplayMetrics().density)));

            // --- TAG SECTION ---
            TextView tvTags = new TextView(this);
            tvTags.setText("Tags");
            tvTags.setTypeface(null, Typeface.BOLD);
            tvTags.setTextSize(16f);
            container.addView(tvTags);

            ListView lvTags = new ListView(this);
            lvTags.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

            // Build tag name array safely
            String[] tagNames = new String[Math.max(0, allTags.size())];
            for (int i = 0; i < allTags.size(); i++) {
                Tag t = allTags.get(i);
                tagNames[i] = (t == null || t.getTagName() == null)
                        ? ("Tag " + i)
                        : t.getTagName();
            }

            ArrayAdapter<String> tagAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_list_item_multiple_choice,
                    tagNames
            );
            lvTags.setAdapter(tagAdapter);

            // Limit ListView height (max 200dp)
            int heightPx = (int) (200 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams lvParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, heightPx);
            container.addView(lvTags, lvParams);

            // Pre-check existing selections
            for (int i = 0; i < tagNames.length; i++) {
                if (selectedTagIndices.contains(i)) lvTags.setItemChecked(i, true);
            }

            // --- BUILD ALERT DIALOG ---
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Filter and Sort")
                    .setView(sv)
                    .setPositiveButton("Apply", (dialog, which) -> {
                        try {
                            selectedTagIndices.clear();
                            SparseBooleanArray checked = lvTags.getCheckedItemPositions();
                            for (int i = 0; i < lvTags.getCount(); i++) {
                                if (checked.get(i)) selectedTagIndices.add(i);
                            }

                            int checkedRadioId = rgSort.getCheckedRadioButtonId();
                            if (checkedRadioId == rbNameId) selectedSortOption = 1;
                            else if (checkedRadioId == rbExpId) selectedSortOption = 2;
                            else selectedSortOption = 0;

                            applyFiltersAndSort();
                        } catch (Exception ex) {
                            Toast.makeText(this, "Apply failed: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                            Log.e("FilterDialog", "Apply error", ex);
                        }
                    })
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    .setNeutralButton("Clear Filter", (dialog, which) -> {
                        selectedTagIndices.clear();
                        selectedSortOption = 0;
                        applyFiltersAndSort();
                    });

            builder.create().show();
        } catch (Exception e) {
            Log.e("FilterDialog", "Error creating filter dialog", e);
            Toast.makeText(this, "Error opening dialog: " + e.getClass().getSimpleName() + " - " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // Apply selected filters and sorting to the certificate list
    private void applyFiltersAndSort() {
        // Sử dụng thread riêng
        new Thread(() -> {
            try {
                ensureDatabaseOpen();
                List<Certificate> processingList;

                // --- STEP 1: FILTER BY TAG ---
                if (!selectedTagIndices.isEmpty()) {
                    List<Integer> selectedTagIds = new ArrayList<>();
                    for (int index : selectedTagIndices) {
                        if (index < allTags.size()) {
                            selectedTagIds.add(allTags.get(index).getTagId());
                        }
                    }

                    List<Certificate> tagFilteredList = new ArrayList<>();
                    for (Certificate cert : originalCertificates) {
                        List<Integer> tagIdsForCert = db.tagDao()
                                .getTagsForCertificate(cert.getCertificateId())
                                .stream()
                                .map(Tag::getTagId)
                                .collect(Collectors.toList());

                        // Require certificate contains ALL selected tags
                        if (tagIdsForCert.containsAll(selectedTagIds)) {
                            tagFilteredList.add(cert);
                        }
                    }
                    processingList = tagFilteredList;
                } else {
                    processingList = new ArrayList<>(originalCertificates);
                }

                // --- STEP 2: SORT ---
                switch (selectedSortOption) {
                    case 1:
                        Collections.sort(processingList, Comparator.comparing(Certificate::getCertificateName));
                        break;
                    case 2:
                        Collections.sort(processingList, (c1, c2) -> {
                            if (c1.getExpirationDate() == null) return 1;
                            if (c2.getExpirationDate() == null) return -1;
                            return c1.getExpirationDate().compareTo(c2.getExpirationDate());
                        });
                        break;
                }

                // --- STEP 3: UPDATE UI ---
                List<Certificate> finalList = processingList;
                runOnUiThread(() -> {
                    if (adapter == null) {
                        adapter = new CertificateAdapter(this, finalList, db);
                        recyclerView.setAdapter(adapter);
                    } else {
                        adapter.updateData(finalList);
                    }

                    if (finalList.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    }

                    // Reset search bar (optional)
                    searchView.setQuery("", false);
                    searchView.clearFocus();
                });
            } catch (Exception e) {
                Log.e("FilterSort", "Error applying filters and sort", e);
            }
        }).start();
    }

    // Setup search listener
    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (adapter != null) adapter.getFilter().filter(newText);
                return false;
            }
        });
    }

    // Setup bottom navigation
    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                return true;
            } else if (itemId == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_manage_tags) {
                startActivity(new Intent(this, TagManagementActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_showcase) {
                startActivity(new Intent(this, ShowcaseActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_add_cert) {
                startActivity(new Intent(this, UploadCertificateActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_certificate_list, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_export_report) {
            // Open Export Report Bottom Sheet - xuất TẤT CẢ certificates của user
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            int userId = prefs.getInt("userId", -1);
            
            if (userId == -1) {
                Toast.makeText(this, "User ID not found", Toast.LENGTH_SHORT).show();
                return false;
            }
            
            ExportReportBottomSheet.newInstance(userId)
                    .show(getSupportFragmentManager(), "ExportBottomSheet");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
