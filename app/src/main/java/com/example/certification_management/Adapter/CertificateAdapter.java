package com.example.certification_management.Adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Activity.CertificateDetailActivity;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CertificateAdapter extends RecyclerView.Adapter<CertificateAdapter.CertificateViewHolder> implements Filterable {

    private List<Certificate> certificateList;
    private List<Certificate> certificateListFull;
    private Context context;
    private AppDatabase db;
    private Executor executor;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private boolean isArchiveMode;
    private OnUnarchiveClickListener onUnarchiveClickListener;
    public CertificateAdapter(Context context, List<Certificate> certificateList, AppDatabase db) {
        this.context = context;
        this.certificateList = certificateList;
        this.certificateListFull = new ArrayList<>(certificateList);
        this.db = db;
        this.executor = Executors.newSingleThreadExecutor();
    }
    public void updateData(List<Certificate> newCertificates) {
        this.certificateList.clear();
        this.certificateList.addAll(newCertificates);
        notifyDataSetChanged();
    }
    public CertificateAdapter(Context context, List<Certificate> certificateList, boolean isArchiveMode, AppDatabase db) {
        this.context = context;
        this.certificateList = certificateList;
        this.certificateListFull = new ArrayList<>(certificateList);
        this.isArchiveMode = isArchiveMode;
        this.db = db;
        this.executor = Executors.newSingleThreadExecutor();
    }
    public interface OnUnarchiveClickListener {
        void onUnarchiveClick(int certificateId);
    }
    public void setOnUnarchiveClickListener(OnUnarchiveClickListener listener) {
        this.onUnarchiveClickListener = listener;
    }
    @NonNull
    @Override
    public CertificateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_certificate, parent, false);
        return new CertificateViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CertificateViewHolder holder, int position) {
        Certificate certificate = certificateList.get(position);
        holder.tvCertificateName.setText(certificate.getCertificateName());
        holder.tvIssuingOrganization.setText(certificate.getIssuingOrganization());

        // --- PHẦN NÂNG CẤP LOGIC HIỂN THỊ NGÀY HẾT HẠN ---
        holder.tvExpirationDate.setPaintFlags(holder.tvExpirationDate.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG)); // Bỏ gạch ngang (nếu có)

        if (certificate.getExpirationDate() != null) {
            Date expirationDate = certificate.getExpirationDate();
            Date today = new Date();

            // Tính số ngày còn lại
            long diffInMillis = expirationDate.getTime() - today.getTime();
            long daysRemaining = TimeUnit.MILLISECONDS.toDays(diffInMillis);

            String expirationText = "Hết hạn: " + dateFormat.format(expirationDate);
            holder.tvExpirationDate.setText(expirationText);

            if (daysRemaining < 0) {
                // Đã hết hạn
                holder.tvExpirationDate.setTextColor(ContextCompat.getColor(context, R.color.expired_gray));
                holder.tvExpirationDate.setPaintFlags(holder.tvExpirationDate.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG); // Thêm gạch ngang
            } else if (daysRemaining <= 30) {
                // Sắp hết hạn (trong vòng 30 ngày)
                holder.tvExpirationDate.setTextColor(ContextCompat.getColor(context, R.color.expiring_soon_red));
            } else {
                // Vẫn còn hạn
                holder.tvExpirationDate.setTextColor(Color.DKGRAY); // Màu mặc định
            }

        } else {
            holder.tvExpirationDate.setText("Không có ngày hết hạn");
            holder.tvExpirationDate.setTextColor(Color.DKGRAY); // Màu mặc định
        }
        // --- KẾT THÚC PHẦN NÂNG CẤP ---
// Show archived badge if in archive mode or if certificate is archived
        if (certificate.isArchived() || isArchiveMode) {
            holder.tvArchivedBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvArchivedBadge.setVisibility(View.GONE);
        }
        if (isArchiveMode) {
            holder.btnUnarchive.setVisibility(View.VISIBLE);
            holder.btnUnarchive.setOnClickListener(v -> {
                if (onUnarchiveClickListener != null) {
                    onUnarchiveClickListener.onUnarchiveClick(certificate.getCertificateId());
                }
            });
        } else {
            holder.btnUnarchive.setVisibility(View.GONE);
        }

        loadTagsForCertificate(certificate.getCertificateId(), holder.chipGroupTags);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, CertificateDetailActivity.class);
            intent.putExtra("CERTIFICATE_ID", certificate.getCertificateId());
            context.startActivity(intent);
        });
    }
    private void loadTagsForCertificate(int certificateId, ChipGroup chipGroup) {
        executor.execute(() -> {
            List<Tag> tags = db.tagDao().getTagsForCertificate(certificateId);

            ((android.app.Activity) context).runOnUiThread(() -> {
                chipGroup.removeAllViews();
                for (Tag tag : tags) {
                    Chip chip = createTagChip(tag);
                    chipGroup.addView(chip);
                }

                // Show/hide tag container based on whether there are tags
                if (tags.isEmpty()) {
                    chipGroup.setVisibility(View.GONE);
                } else {
                    chipGroup.setVisibility(View.VISIBLE);
                }
            });
        });
    }
    private Chip createTagChip(Tag tag) {
        Chip chip = new Chip(context);
        chip.setText(tag.getTagName());
        chip.setChipBackgroundColorResource(R.color.chip_background_color);
        chip.setTextAppearance(R.style.ChipTextStyle);
        chip.setClickable(false);
        chip.setFocusable(false);
        chip.setCheckable(false);
        return chip;
    }
    @Override
    public int getItemCount() {
        return certificateList.size();
    }

    @Override
    public Filter getFilter() {
        return certificateFilter;
    }

    private Filter certificateFilter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<Certificate> filteredList = new ArrayList<>();
            if (constraint == null || constraint.length() == 0) {
                filteredList.addAll(certificateListFull);
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();
                for (Certificate item : certificateListFull) {
                    if (item.getCertificateName().toLowerCase().contains(filterPattern)) {
                        filteredList.add(item);
                    }
                }
            }
            FilterResults results = new FilterResults();
            results.values = filteredList;
            return results;
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            certificateList.clear();
            certificateList.addAll((List) results.values);
            notifyDataSetChanged();
        }
    };
    public void updateCertificates(List<Certificate> newCertificates) {
        this.certificateList = newCertificates;
        this.certificateListFull = new ArrayList<>(newCertificates);
        notifyDataSetChanged();
    }
    static class CertificateViewHolder extends RecyclerView.ViewHolder {
        TextView tvCertificateName, tvIssuingOrganization, tvExpirationDate, tvArchivedBadge;
        Button btnUnarchive;
        ChipGroup chipGroupTags;
        CertificateViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCertificateName = itemView.findViewById(R.id.tvCertificateName);
            tvIssuingOrganization = itemView.findViewById(R.id.tvIssuingOrganization);
            tvExpirationDate = itemView.findViewById(R.id.tvExpirationDate);
            tvArchivedBadge = itemView.findViewById(R.id.tvArchivedBadge);
            btnUnarchive = itemView.findViewById(R.id.btnUnarchive);
            chipGroupTags = itemView.findViewById(R.id.chipGroupTags);
        }
    }
}