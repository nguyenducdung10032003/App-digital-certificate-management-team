package com.example.certification_management.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Adapter.TagManagementAdapter;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class TagManagementActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private TagManagementAdapter adapter;
    private List<Tag> tagList;
    private AppDatabase db;
    private Button btnAddTag;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tag_management);

        db = AppDatabase.getDatabase(this);
        initViews();
        setupToolbar();
        setupBottomNavigation();
        loadTags();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Tag Management");
        }

        recyclerView = findViewById(R.id.recyclerViewTags);
        btnAddTag = findViewById(R.id.btnAddTag);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        tagList = new ArrayList<>();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TagManagementAdapter(tagList, new TagManagementAdapter.OnTagActionListener() {
            @Override
            public void onEditTag(Tag tag) {
                showEditTagDialog(tag);
            }

            @Override
            public void onDeleteTag(Tag tag) {
                showDeleteTagConfirmationDialog(tag);
            }
        });
        recyclerView.setAdapter(adapter);

        btnAddTag.setOnClickListener(v -> showAddTagDialog());
    }

    // THÊM PHƯƠNG THỨC setupBottomNavigation()
    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                startActivity(new Intent(this, CertificateListActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_add_cert) {
                startActivity(new Intent(this, UploadCertificateActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_manage_tags) {
                return true;
            } else if (itemId == R.id.nav_showcase) {
                startActivity(new Intent(this, ShowcaseActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });

        // Đặt item được chọn là "Manage Tags"
        bottomNavigation.setSelectedItemId(R.id.nav_manage_tags);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void loadTags() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Tag> tags = db.tagDao().getAllTags();
            runOnUiThread(() -> {
                tagList.clear();
                tagList.addAll(tags);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void showAddTagDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Thêm tag mới");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_tag, null);
        EditText etTagName = dialogView.findViewById(R.id.etTagName);
        builder.setView(dialogView);

        builder.setPositiveButton("Thêm", (dialog, which) -> {
            String tagName = etTagName.getText().toString().trim();
            if (!tagName.isEmpty()) {
                addNewTag(tagName);
            } else {
                Toast.makeText(this, "Vui lòng nhập tên tag", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void showEditTagDialog(Tag tag) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Sửa tag");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_tag, null);
        EditText etTagName = dialogView.findViewById(R.id.etTagName);
        etTagName.setText(tag.getTagName());
        builder.setView(dialogView);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String newTagName = etTagName.getText().toString().trim();
            if (!newTagName.isEmpty()) {
                updateTag(tag, newTagName);
            } else {
                Toast.makeText(this, "Vui lòng nhập tên tag", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void addNewTag(String tagName) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Kiểm tra tag đã tồn tại chưa
            Tag existingTag = db.tagDao().getTagByName(tagName);
            if (existingTag != null) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Tag đã tồn tại", Toast.LENGTH_SHORT).show();
                });
                return;
            }

            Tag newTag = new Tag(tagName);
            long tagId = db.tagDao().insert(newTag);
            newTag.setTagId((int) tagId);

            runOnUiThread(() -> {
                tagList.add(newTag);
                adapter.notifyItemInserted(tagList.size() - 1);
                Toast.makeText(this, "Đã thêm tag: " + tagName, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void updateTag(Tag tag, String newTagName) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Kiểm tra tên mới có trùng không
            Tag existingTag = db.tagDao().getTagByName(newTagName);
            if (existingTag != null && existingTag.getTagId() != tag.getTagId()) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Tag đã tồn tại", Toast.LENGTH_SHORT).show();
                });
                return;
            }

            tag.setTagName(newTagName);
            db.tagDao().update(tag);

            runOnUiThread(() -> {
                int position = tagList.indexOf(tag);
                if (position != -1) {
                    adapter.notifyItemChanged(position);
                    Toast.makeText(this, "Đã cập nhật tag", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void showDeleteTagConfirmationDialog(Tag tag) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int usageCount = db.tagDao().getTagUsageCount(tag.getTagId());

            runOnUiThread(() -> {
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle("Xóa tag");

                if (usageCount > 0) {
                    builder.setMessage("Tag '" + tag.getTagName() + "' đang được sử dụng bởi " + usageCount + " chứng chỉ. Bạn có chắc muốn xóa?");
                } else {
                    builder.setMessage("Bạn có chắc muốn xóa tag '" + tag.getTagName() + "'?");
                }

                builder.setPositiveButton("Xóa", (dialog, which) -> {
                    deleteTag(tag);
                });

                builder.setNegativeButton("Hủy", null);
                builder.show();
            });
        });
    }

    private void deleteTag(Tag tag) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Xóa tất cả quan hệ trong certificate_tags trước
                db.certificateTagDao().deleteAllTagsForCertificateByTagId(tag.getTagId());

                // Sau đó xóa tag khỏi bảng tags
                db.tagDao().deleteTagById(tag.getTagId());

                runOnUiThread(() -> {
                    int position = tagList.indexOf(tag);
                    if (position != -1) {
                        tagList.remove(position);
                        adapter.notifyItemRemoved(position);
                        Toast.makeText(this, "Đã xóa tag: " + tag.getTagName(), Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Lỗi khi xóa tag: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}