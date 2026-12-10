package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.dto.TaskDto;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarTasksAdapter extends RecyclerView.Adapter<CalendarTasksAdapter.TaskViewHolder> {

    public interface OnTaskClickListener {
        void onTaskClick(TaskDto task);
    }

    private final List<TaskDto> items = new ArrayList<>();
    private final OnTaskClickListener listener;

    public CalendarTasksAdapter(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<TaskDto> tasks) {
        items.clear();
        if (tasks != null) {
            items.addAll(tasks);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskDto task = items.get(position);

        String project = safe(task.getDisplayProjectName(), "Без проекта");
        String status = safe(task.getDisplayStatusName(), "Без статуса");
        String title = safe(task.getDisplayTitle(), "Новая задача");
        String description = safe(task.getDisplayDescription(), "(описание отсутствует)");
        String timeRange = buildTimeRange(task.plannedBegin, task.plannedEnd);

        holder.tvProject.setText(project);
        holder.tvStatus.setText(status);
        holder.tvTitle.setText(title);
        holder.tvDescription.setText(description);
        holder.tvTime.setText(TextUtils.isEmpty(timeRange) ? "Время не указано" : timeRange);

        String bgColor = task.status != null ? task.status.bgColor : "#EAEAEA";
        String textColor = task.status != null ? task.status.textColor : "#111111";
        applyStatusColors(holder.tvStatus, bgColor, textColor);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskClick(task);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String safe(String value, String fallback) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private void applyStatusColors(TextView tv, String bgHex, String textHex) {
        if (tv.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tv.getBackground().mutate();
            drawable.setColor(parseColor(bgHex, "#EAEAEA"));
        }
        tv.setTextColor(parseColor(textHex, "#111111"));
    }

    private int parseColor(String value, String fallback) {
        try {
            return Color.parseColor(value);
        } catch (Exception e) {
            return Color.parseColor(fallback);
        }
    }

    private String buildTimeRange(String beginIso, String endIso) {
        String begin = formatIsoToTime(beginIso);
        String end = formatIsoToTime(endIso);

        if (!TextUtils.isEmpty(begin) && !TextUtils.isEmpty(end)) {
            return begin + " — " + end;
        }
        if (!TextUtils.isEmpty(begin)) {
            return "с " + begin;
        }
        if (!TextUtils.isEmpty(end)) {
            return "до " + end;
        }
        return "";
    }

    private String formatIsoToTime(String iso) {
        if (TextUtils.isEmpty(iso)) return "";
        try {
            return DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
                    .format(Instant.parse(iso).atZone(ZoneId.systemDefault()));
        } catch (Exception e) {
            return "";
        }
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvProject;
        TextView tvStatus;
        TextView tvTitle;
        TextView tvDescription;
        TextView tvTime;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvProject = itemView.findViewById(R.id.tvProject);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }
}