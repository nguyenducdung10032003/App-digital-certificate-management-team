package com.example.certification_management.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;

import java.util.List;

public class TagManagementAdapter extends RecyclerView.Adapter<TagManagementAdapter.TagViewHolder> {

    private List<Tag> tagList;
    private OnTagActionListener listener;

    public TagManagementAdapter(List<Tag> tagList, OnTagActionListener listener) {
        this.tagList = tagList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TagViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tag_management, parent, false);
        return new TagViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TagViewHolder holder, int position) {
        Tag tag = tagList.get(position);
        holder.tvTagName.setText(tag.getTagName());

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditTag(tag);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteTag(tag);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tagList.size();
    }

    static class TagViewHolder extends RecyclerView.ViewHolder {
        TextView tvTagName;
        Button btnEdit, btnDelete;

        public TagViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTagName = itemView.findViewById(R.id.tvTagName);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }

    public interface OnTagActionListener {
        void onEditTag(Tag tag);
        void onDeleteTag(Tag tag);
    }
}
