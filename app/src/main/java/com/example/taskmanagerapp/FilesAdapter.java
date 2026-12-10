package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FilesAdapter extends RecyclerView.Adapter<FilesAdapter.FileViewHolder> {

    public enum FileCategory {
        DOCUMENT,
        IMAGE,
        ARCHIVE,
        OTHER
    }

    public static class FileItem {
        public final int fileId;
        public final int fileableId;
        public final Integer taskId;

        public final String fileName;
        public final String fileType;
        public final String fileSize;
        public final String fileDate;
        public final String author;
        public final String description;
        public final String taskTitle;

        public final String mime;
        public final String path;

        public final FileCategory category;
        public final boolean isRecent;
        public final boolean isDeleted;

        public FileItem(int fileId,
                        int fileableId,
                        Integer taskId,
                        String fileName,
                        String fileType,
                        String fileSize,
                        String fileDate,
                        String author,
                        String description,
                        String taskTitle,
                        String mime,
                        String path,
                        FileCategory category,
                        boolean isRecent,
                        boolean isDeleted) {
            this.fileId = fileId;
            this.fileableId = fileableId;
            this.taskId = taskId;
            this.fileName = fileName;
            this.fileType = fileType;
            this.fileSize = fileSize;
            this.fileDate = fileDate;
            this.author = author;
            this.description = description;
            this.taskTitle = taskTitle;
            this.mime = mime;
            this.path = path;
            this.category = category;
            this.isRecent = isRecent;
            this.isDeleted = isDeleted;
        }
    }

    public interface Listener {
        void onActionClick(FileItem item);
        void onTaskClick(FileItem item);
        void onInfoClick(FileItem item);
    }

    private final List<FileItem> items = new ArrayList<>();
    private final Listener listener;

    public FilesAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<FileItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        FileItem item = items.get(position);

        holder.tvFileBadge.setText(getBadgeText(item.fileType));
        applyBadgeStyle(holder.tvFileBadge, item.category);

        holder.tvFileName.setText(item.fileName);
        holder.tvFileDescription.setText(item.description);
        holder.tvFileMeta.setText(item.fileType + " • " + item.fileSize + " • " + item.fileDate);
        holder.tvFileAuthor.setText("Автор: " + item.author);
        holder.tvFileTask.setText(item.taskTitle);

        holder.tvRecent.setVisibility(item.isRecent ? View.VISIBLE : View.GONE);

        if (item.isDeleted) {
            holder.tvDeleted.setVisibility(View.VISIBLE);
            holder.tvDeleted.setText("Удалён");
            applyDeletedStyle(holder, true);
            holder.btnAction.setText("Восстановить");
        } else {
            holder.tvDeleted.setVisibility(View.GONE);
            applyDeletedStyle(holder, false);
            holder.btnAction.setText("Удалить");
        }

        if (item.taskId == null) {
            holder.btnGoTask.setEnabled(false);
            holder.btnGoTask.setAlpha(0.5f);
        } else {
            holder.btnGoTask.setEnabled(true);
            holder.btnGoTask.setAlpha(1f);
        }

        holder.btnAction.setOnClickListener(v -> {
            if (listener != null) {
                listener.onActionClick(item);
            }
        });

        holder.btnGoTask.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskClick(item);
            }
        });

        holder.btnInfo.setOnClickListener(v -> {
            if (listener != null) {
                listener.onInfoClick(item);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onInfoClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String getBadgeText(String type) {
        if (type == null) return "FILE";

        String upper = type.trim().toUpperCase(Locale.ROOT);
        if (upper.length() <= 4) {
            return upper;
        }
        return upper.substring(0, 4);
    }

    private void applyBadgeStyle(TextView tv, FileCategory category) {
        int bgColor;
        int textColor = Color.parseColor("#111827");

        switch (category) {
            case IMAGE:
                bgColor = Color.parseColor("#DBEAFE");
                break;
            case ARCHIVE:
                bgColor = Color.parseColor("#FEE2E2");
                break;
            case OTHER:
                bgColor = Color.parseColor("#EDE9FE");
                break;
            case DOCUMENT:
            default:
                bgColor = Color.parseColor("#DCFCE7");
                break;
        }

        if (tv.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tv.getBackground().mutate();
            drawable.setColor(bgColor);
        } else {
            tv.setBackgroundColor(bgColor);
        }

        tv.setTextColor(textColor);
    }

    private void applyDeletedStyle(@NonNull FileViewHolder holder, boolean deleted) {
        if (deleted) {
            holder.tvFileName.setTextColor(Color.parseColor("#9CA3AF"));
            holder.tvFileDescription.setTextColor(Color.parseColor("#9CA3AF"));
            holder.tvFileMeta.setTextColor(Color.parseColor("#9CA3AF"));
            holder.tvFileAuthor.setTextColor(Color.parseColor("#9CA3AF"));
            holder.tvFileTask.setTextColor(Color.parseColor("#6B7280"));
        } else {
            holder.tvFileName.setTextColor(Color.parseColor("#111827"));
            holder.tvFileDescription.setTextColor(Color.parseColor("#374151"));
            holder.tvFileMeta.setTextColor(Color.parseColor("#6B7280"));
            holder.tvFileAuthor.setTextColor(Color.parseColor("#6B7280"));
            holder.tvFileTask.setTextColor(Color.parseColor("#111827"));
        }
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {

        TextView tvFileBadge;
        TextView tvFileName;
        TextView tvFileDescription;
        TextView tvFileMeta;
        TextView tvFileAuthor;
        TextView tvFileTask;
        TextView tvRecent;
        TextView tvDeleted;

        MaterialButton btnAction;
        MaterialButton btnGoTask;
        MaterialButton btnInfo;

        FileViewHolder(@NonNull View itemView) {
            super(itemView);

            tvFileBadge = itemView.findViewById(R.id.tvFileBadge);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvFileDescription = itemView.findViewById(R.id.tvFileDescription);
            tvFileMeta = itemView.findViewById(R.id.tvFileMeta);
            tvFileAuthor = itemView.findViewById(R.id.tvFileAuthor);
            tvFileTask = itemView.findViewById(R.id.tvFileTask);
            tvRecent = itemView.findViewById(R.id.tvRecent);
            tvDeleted = itemView.findViewById(R.id.tvDeleted);

            btnAction = itemView.findViewById(R.id.btnActionFile);
            btnGoTask = itemView.findViewById(R.id.btnGoTask);
            btnInfo = itemView.findViewById(R.id.btnInfoFile);
        }
    }
}