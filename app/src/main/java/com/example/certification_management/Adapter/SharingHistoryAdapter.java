package com.example.certification_management.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Entity.ShareHistory;
import com.example.certification_management.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SharingHistoryAdapter extends RecyclerView.Adapter<SharingHistoryAdapter.ViewHolder> {

    private List<ShareHistory> sharingEvents;
    private OnSharingEventListener listener;
    private SimpleDateFormat dateFormatter;

    public interface OnSharingEventListener {
        void onViewDetails(ShareHistory event);
        void onRevokeAccess(ShareHistory event);
        void onCopyLink(ShareHistory event);
    }

    public SharingHistoryAdapter(List<ShareHistory> sharingEvents, OnSharingEventListener listener) {
        this.sharingEvents = sharingEvents;
        this.listener = listener;
        this.dateFormatter = new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_sharing_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ShareHistory event = sharingEvents.get(position);
        holder.bind(event);
    }

    @Override
    public int getItemCount() {
        return sharingEvents.size();
    }

    public void updateData(List<ShareHistory> newEvents) {
        this.sharingEvents = newEvents;
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private TextView tvRecipient, tvSharedDate, tvExpiryDate, tvStatus, tvAccessCount;
        private Button btnViewDetails, btnRevoke, btnCopyLink;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRecipient = itemView.findViewById(R.id.tvRecipient);
            tvSharedDate = itemView.findViewById(R.id.tvSharedDate);
            tvExpiryDate = itemView.findViewById(R.id.tvExpiryDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvAccessCount = itemView.findViewById(R.id.tvAccessCount);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            btnRevoke = itemView.findViewById(R.id.btnRevoke);
            btnCopyLink = itemView.findViewById(R.id.btnCopyLink);

            setupListeners();
        }

        private void setupListeners() {
            btnViewDetails.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onViewDetails(sharingEvents.get(getAdapterPosition()));
                }
            });

            btnRevoke.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRevokeAccess(sharingEvents.get(getAdapterPosition()));
                }
            });

            btnCopyLink.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCopyLink(sharingEvents.get(getAdapterPosition()));
                }
            });
        }

        public void bind(ShareHistory event) {
            // Recipient email
            tvRecipient.setText(event.getRecipientEmail());

            // Shared date
            if (event.getCreatedAt() != null) {
                tvSharedDate.setText("Shared on " + dateFormatter.format(event.getCreatedAt()));
            } else {
                tvSharedDate.setText("Shared on Unknown date");
            }

            // Expiration date
            if (event.getExpirationDate() != null) {
                tvExpiryDate.setText("Expires " + dateFormatter.format(event.getExpirationDate()));
                tvExpiryDate.setVisibility(View.VISIBLE);
            } else {
                tvExpiryDate.setVisibility(View.GONE);
            }

            // Access count
            tvAccessCount.setText("Accessed " + event.getAccessCount() + " times");

            // Last accessed date
            if (event.getAccessedAt() != null) {
                tvAccessCount.append(" • Last: " + dateFormatter.format(event.getAccessedAt()));
            }

            // Status với logic phù hợp
            String status;
            int statusColorRes;

            if (!event.isActive()) {
                status = "REVOKED";
                statusColorRes = R.drawable.status_revoked_bg;
            } else if (event.getExpirationDate() != null &&
                    event.getExpirationDate().before(new Date())) {
                status = "EXPIRED";
                statusColorRes = R.drawable.status_expired_bg;
            } else {
                status = "ACTIVE";
                statusColorRes = R.drawable.status_active_bg;
            }

            tvStatus.setText(status);
            tvStatus.setBackgroundResource(statusColorRes);

            // Ẩn/hiện nút dựa trên trạng thái
            boolean isActive = event.isActive() &&
                    (event.getExpirationDate() == null ||
                            event.getExpirationDate().after(new Date()));

            btnRevoke.setVisibility(isActive ? View.VISIBLE : View.GONE);
            btnCopyLink.setVisibility(isActive ? View.VISIBLE : View.GONE);
        }
    }
}