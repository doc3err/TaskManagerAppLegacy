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
import com.google.android.material.card.MaterialCardView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class KanbanTaskAdapter extends RecyclerView.Adapter<KanbanTaskAdapter.TaskViewHolder> {

    private final List<TaskDto> items = new ArrayList<>();
    private final KanbanAdapter.OnKanbanTaskClickListener listener;

    public KanbanTaskAdapter(List<TaskDto> tasks, KanbanAdapter.OnKanbanTaskClickListener listener) {
        if (tasks != null) {
            items.addAll(tasks);
        }
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_kanban_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskDto task = items.get(position);

        String title = safe(task.getDisplayTitle(), "(без названия)");
        String desc = safe(task.getDisplayDescription(), "(описание отсутствует)");
        String project = safe(task.getDisplayProjectName(), "Без проекта");
        String statusName = safe(task.getDisplayStatusName(), "Без статуса");
        String user = safe(task.getDisplayUserName(), "Без исполнителя");
        String dates = buildDates(task.plannedBegin, task.plannedEnd);

        holder.tvTitle.setText(title);
        holder.tvDesc.setText(desc);
        holder.tvProject.setText(project);
        holder.tvStatus.setText(statusName);

        applyStatusColors(holder.tvStatus, getStatusBgColor(task), getStatusTextColor(task));

        boolean done = isDone(task);
        boolean overdue = !done && isOverdue(task);

        StringBuilder meta = new StringBuilder();

        if (overdue) {
            meta.append("⚠ Просрочено");
        }

        String id = safe(task.getDisplayId(), "");
        if (!TextUtils.isEmpty(id)) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append(id);
        }

        if (!TextUtils.isEmpty(user)) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append(user);
        }

        if (!TextUtils.isEmpty(dates)) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append(dates);
        }

        holder.tvMeta.setText(meta.toString());

        applyCardState(holder, overdue, done);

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

    private void applyCardState(@NonNull TaskViewHolder holder, boolean overdue, boolean done) {
        int titleColor = Color.parseColor("#111827");
        int descColor = Color.parseColor("#4B5563");
        int metaColor = Color.parseColor("#6B7280");
        int projectColor = Color.parseColor("#6B7280");

        if (overdue) {
            titleColor = Color.parseColor("#991B1B");
            metaColor = Color.parseColor("#DC2626");
        } else if (done) {
            metaColor = Color.parseColor("#16A34A");
        }

        holder.tvTitle.setTextColor(titleColor);
        holder.tvDesc.setTextColor(descColor);
        holder.tvMeta.setTextColor(metaColor);
        holder.tvProject.setTextColor(projectColor);

        if (holder.itemView instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) holder.itemView;

            if (overdue) {
                card.setStrokeWidth(dp(holder.itemView, 2));
                card.setStrokeColor(Color.parseColor("#FCA5A5"));
                card.setCardBackgroundColor(Color.parseColor("#FFF7F7"));
            } else if (done) {
                card.setStrokeWidth(dp(holder.itemView, 1));
                card.setStrokeColor(Color.parseColor("#BBF7D0"));
                card.setCardBackgroundColor(Color.WHITE);
            } else {
                card.setStrokeWidth(dp(holder.itemView, 1));
                card.setStrokeColor(Color.parseColor("#E5E7EB"));
                card.setCardBackgroundColor(Color.WHITE);
            }
        }
    }

    private String safe(String s, String fallback) {
        if (s == null) return fallback;
        String value = s.trim();
        return value.isEmpty() ? fallback : value;
    }

    private String getStatusBgColor(TaskDto task) {
        if (task != null && task.status != null) {
            return task.status.bgColor;
        }
        return null;
    }

    private String getStatusTextColor(TaskDto task) {
        if (task != null && task.status != null) {
            return task.status.textColor;
        }
        return null;
    }

    private void applyStatusColors(TextView tv, String bgHex, String textHex) {
        if (tv.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tv.getBackground().mutate();

            int bg = parseColorOrMin(bgHex);
            if (bg != Integer.MIN_VALUE) {
                drawable.setColor(bg);
            } else {
                drawable.setColor(Color.parseColor("#EAEAEA"));
            }
        }

        int text = parseColorOrMin(textHex);
        if (text != Integer.MIN_VALUE) {
            tv.setTextColor(text);
        } else {
            tv.setTextColor(Color.parseColor("#111827"));
        }
    }

    private int parseColorOrMin(String hex) {
        if (hex == null) return Integer.MIN_VALUE;
        String value = hex.trim();
        if (value.isEmpty()) return Integer.MIN_VALUE;

        try {
            return Color.parseColor(value);
        } catch (Exception e) {
            return Integer.MIN_VALUE;
        }
    }

    private String buildDates(String beginIso, String endIso) {
        String begin = formatIso(beginIso);
        String end = formatIso(endIso);

        if (!TextUtils.isEmpty(begin) && !TextUtils.isEmpty(end)) {
            return begin + " – " + end;
        }
        if (!TextUtils.isEmpty(begin)) {
            return "с " + begin;
        }
        if (!TextUtils.isEmpty(end)) {
            return "до " + end;
        }
        return "";
    }

    private String formatIso(String iso) {
        Date date = parseTaskDate(iso);
        if (date == null) return "";

        SimpleDateFormat out = new SimpleDateFormat("dd.MM", Locale.getDefault());
        return out.format(date);
    }

    private Date parseTaskDate(String value) {
        if (value == null) return null;

        String source = value.trim();
        if (source.isEmpty()) return null;

        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.contains("'Z'")) {
                    sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date date = sdf.parse(source);
                if (date != null) return date;
            } catch (ParseException ignored) {
            }
        }

        return null;
    }

    private boolean isDone(TaskDto task) {
        String status = task != null ? task.getDisplayStatusName() : null;
        if (status == null) return false;

        String normalized = status.trim().toLowerCase(Locale.ROOT);
        return normalized.contains("готов")
                || normalized.contains("выполн")
                || normalized.contains("закрыт");
    }

    private boolean isOverdue(TaskDto task) {
        if (task == null) return false;

        Date end = parseTaskDate(task.plannedEnd);
        if (end == null) return false;

        return end.before(new Date());
    }

    private int dp(View view, int value) {
        float density = view.getResources().getDisplayMetrics().density;
        return (int) (value * density);
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle;
        TextView tvDesc;
        TextView tvProject;
        TextView tvStatus;
        TextView tvMeta;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDesc = itemView.findViewById(R.id.tvDesc);
            tvProject = itemView.findViewById(R.id.tvProject);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMeta = itemView.findViewById(R.id.tvMeta);
        }
    }
}