package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.dto.TaskDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class KanbanAdapter extends RecyclerView.Adapter<KanbanAdapter.ColumnViewHolder> {

    public interface OnKanbanTaskClickListener {
        void onTaskClick(TaskDto task);
    }

    public static class KanbanColumn {
        public final String title;
        public final List<TaskDto> tasks;

        public KanbanColumn(String title, List<TaskDto> tasks) {
            this.title = title;
            this.tasks = tasks;
        }
    }

    private final List<KanbanColumn> items = new ArrayList<>();
    private final OnKanbanTaskClickListener listener;

    public KanbanAdapter(OnKanbanTaskClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<KanbanColumn> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ColumnViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_kanban_column, parent, false);
        return new ColumnViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ColumnViewHolder holder, int position) {
        KanbanColumn column = items.get(position);

        holder.tvColumnTitle.setText(column.title);
        holder.tvTaskCount.setText(String.valueOf(column.tasks.size()));
        holder.tvColumnSubtitle.setText(buildSubtitle(column.tasks.size()));

        applyColumnStyle(holder, column.title);

        holder.rvColumnTasks.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
        holder.rvColumnTasks.setNestedScrollingEnabled(false);
        holder.rvColumnTasks.setAdapter(new KanbanTaskAdapter(column.tasks, listener));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String buildSubtitle(int count) {
        if (count == 0) return "Нет задач в этой колонке";
        if (count == 1) return "1 задача в этой колонке";
        if (count >= 2 && count <= 4) return count + " задачи в этой колонке";
        return count + " задач в этой колонке";
    }

    private void applyColumnStyle(@NonNull ColumnViewHolder holder, String title) {
        String normalized = title == null ? "" : title.trim().toLowerCase(Locale.ROOT);

        int accentColor = Color.parseColor("#94A3B8");
        int headerBg = Color.parseColor("#F8FAFC");

        if (normalized.contains("откры")) {
            accentColor = Color.parseColor("#94A3B8");
            headerBg = Color.parseColor("#F8FAFC");
        } else if (normalized.contains("работ")) {
            accentColor = Color.parseColor("#2563EB");
            headerBg = Color.parseColor("#EFF6FF");
        } else if (normalized.contains("тест")) {
            accentColor = Color.parseColor("#9333EA");
            headerBg = Color.parseColor("#FAF5FF");
        } else if (normalized.contains("готов")) {
            accentColor = Color.parseColor("#16A34A");
            headerBg = Color.parseColor("#F0FDF4");
        } else if (normalized.contains("проч")) {
            accentColor = Color.parseColor("#F59E0B");
            headerBg = Color.parseColor("#FFFBEB");
        }

        holder.layoutColumnHeader.setBackgroundColor(headerBg);

        if (holder.viewColumnAccent.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) holder.viewColumnAccent.getBackground().mutate();
            drawable.setColor(accentColor);
        } else {
            holder.viewColumnAccent.setBackgroundColor(accentColor);
        }
    }

    static class ColumnViewHolder extends RecyclerView.ViewHolder {

        View layoutColumnHeader;
        View viewColumnAccent;
        TextView tvColumnTitle;
        TextView tvColumnSubtitle;
        TextView tvTaskCount;
        RecyclerView rvColumnTasks;

        public ColumnViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutColumnHeader = itemView.findViewById(R.id.layoutColumnHeader);
            viewColumnAccent = itemView.findViewById(R.id.viewColumnAccent);
            tvColumnTitle = itemView.findViewById(R.id.tvColumnTitle);
            tvColumnSubtitle = itemView.findViewById(R.id.tvColumnSubtitle);
            tvTaskCount = itemView.findViewById(R.id.tvTaskCount);
            rvColumnTasks = itemView.findViewById(R.id.rvColumnTasks);
        }
    }
}