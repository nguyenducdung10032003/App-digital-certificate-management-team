package com.example.certification_management.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.R;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ShowcaseAdapter extends RecyclerView.Adapter<ShowcaseAdapter.CertificateViewHolder> {

    private List<Certificate> certificateList;
    private OnCertificateCheckListener checkListener;

    public ShowcaseAdapter(List<Certificate> certificateList, OnCertificateCheckListener checkListener) {
        this.certificateList = certificateList;
        this.checkListener = checkListener;
    }

    @NonNull
    @Override
    public CertificateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_showcase, parent, false);
        return new CertificateViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CertificateViewHolder holder, int position) {
        Certificate certificate = certificateList.get(position);
        holder.tvCertificateName.setText(certificate.getCertificateName());
        holder.tvIssuer.setText(certificate.getIssuingOrganization());

        SimpleDateFormat sdf = new SimpleDateFormat("MMM yyyy", Locale.getDefault());
        if (certificate.getExpirationDate() != null) {
            holder.tvExpirationDate.setText("Expires: " + sdf.format(certificate.getExpirationDate()));
        } else {
            holder.tvExpirationDate.setText("No expiration");
        }

        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(false);

        holder.checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (checkListener != null) {
                    checkListener.onCertificateChecked(certificate.getCertificateId(), isChecked);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return certificateList.size();
    }

    static class CertificateViewHolder extends RecyclerView.ViewHolder {
        TextView tvCertificateName, tvIssuer, tvExpirationDate;
        CheckBox checkBox;

        public CertificateViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCertificateName = itemView.findViewById(R.id.tvCertificateName);
            tvIssuer = itemView.findViewById(R.id.tvIssuer);
            tvExpirationDate = itemView.findViewById(R.id.tvExpirationDate);
            checkBox = itemView.findViewById(R.id.checkBox);
        }
    }

    public interface OnCertificateCheckListener {
        void onCertificateChecked(int certificateId, boolean isChecked);
    }
}