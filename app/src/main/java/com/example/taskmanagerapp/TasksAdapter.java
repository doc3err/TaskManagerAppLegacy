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

public class TasksAdapter extends RecyclerView.Adapter<TasksAdapter.TaskViewHolder> {

    public interface OnTaskClickListener {
        void onTaskClick(TaskDto task);
    }

    private final List<TaskDto> items = new ArrayList<>();
    private final OnTaskClickListener listener;

    public TasksAdapter(OnTaskClickListener listener) {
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
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskDto task = items.get(position);

        String taskNumber = buildTaskNumber(task);
        String project = safe(task.getDisplayProjectName(), "Без проекта");
        String status = safe(task.getDisplayStatusName(), "Без статуса");
        String title = safe(task.getDisplayTitle(), "Новая задача");
        String description = safe(task.getDisplayDescription(), "(описание отсутствует)");
        String executor = safe(task.getDisplayUserName(), "Не назначен");
        String priority = mapPriority(task.priority);
        String dates = buildDates(task.plannedBegin, task.plannedEnd);
        String deadlineState = buildDeadlineState(task);
        String bottomHint = buildBottomHint(task, project);

        holder.tvTaskNumber.setText(taskNumber);
        holder.tvProject.setText(project);
        holder.tvStatus.setText(status);
        holder.tvTitle.setText(title);
        holder.tvDescription.setText(description);
        holder.tvExecutorMeta.setText("Исполнитель: " + executor);
        holder.tvPeriodMeta.setText(
                TextUtils.isEmpty(dates) ? "Период: не указан" : "Период: " + dates
        );
        holder.tvPriorityBadge.setText(priority);
        holder.tvDeadlineBadge.setText(deadlineState);
        holder.tvBottomHint.setText(bottomHint);

        String bgColor = task.status != null ? task.status.bgColor : "#EAEAEA";
        String textColor = task.status != null ? task.status.textColor : "#111111";

        applyStatusColors(holder.tvStatus, bgColor, textColor);
        applyPriorityBadge(holder.tvPriorityBadge, task.priority);
        applyDeadlineBadge(holder.tvDeadlineBadge, deadlineState);
        applyCardState(holder, task);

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

    private void applyCardState(@NonNull TaskViewHolder holder, TaskDto task) {
        boolean done = isDone(task);
        boolean overdue = !done && isOverdue(task);

        int titleColor = Color.parseColor("#111827");
        int descColor = Color.parseColor("#4B5563");
        int projectColor = Color.parseColor("#6B7280");
        int metaColor = Color.parseColor("#374151");
        int hintColor = Color.parseColor("#6B7280");

        if (overdue) {
            titleColor = Color.parseColor("#991B1B");
            hintColor = Color.parseColor("#B91C1C");
        } else if (done) {
            hintColor = Color.parseColor("#166534");
        }

        holder.tvTitle.setTextColor(titleColor);
        holder.tvDescription.setTextColor(descColor);
        holder.tvProject.setTextColor(projectColor);
        holder.tvExecutorMeta.setTextColor(metaColor);
        holder.tvPeriodMeta.setTextColor(metaColor);
        holder.tvBottomHint.setTextColor(hintColor);

        if (holder.itemView instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) holder.itemView;

            if (overdue) {
                card.setStrokeColor(Color.parseColor("#FCA5A5"));
                card.setStrokeWidth(dp(holder.itemView, 2));
                card.setCardBackgroundColor(Color.parseColor("#FFF7F7"));
            } else if (done) {
                card.setStrokeColor(Color.parseColor("#BBF7D0"));
                card.setStrokeWidth(dp(holder.itemView, 1));
                card.setCardBackgroundColor(Color.WHITE);
            } else {
                card.setStrokeColor(Color.parseColor("#E5E7EB"));
                card.setStrokeWidth(dp(holder.itemView, 1));
                card.setCardBackgroundColor(Color.WHITE);
            }
        }
    }

    private void applyStatusColors(TextView tv, String bgHex, String textHex) {
        if (tv.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tv.getBackground().mutate();
            drawable.setColor(parseColor(bgHex, "#EAEAEA"));
        }
        tv.setTextColor(parseColor(textHex, "#111111"));
    }

    private void applyPriorityBadge(TextView tv, Integer priority) {
        String bg;
        String text = "#111827";

        if (priority == null) {
            bg = "#E5E7EB";
        } else {
            switch (priority) {
                case 1:
                    bg = "#DBEAFE";
                    break;
                case 2:
                    bg = "#FDE68A";
                    break;
                case 3:
                    bg = "#FECACA";
                    break;
                default:
                    bg = "#E5E7EB";
                    break;
            }
        }

        applyChipColors(tv, bg, text, "#E5E7EB", "#111827");
    }

    private void applyDeadlineBadge(TextView tv, String state) {
        String normalized = state == null ? "" : state.toLowerCase(Locale.ROOT);

        if (normalized.contains("просроч")) {
            applyChipColors(tv, "#FEE2E2", "#991B1B", "#FEE2E2", "#991B1B");
        } else if (normalized.contains("сегодня") || normalized.contains("скоро")) {
            applyChipColors(tv, "#FEF3C7", "#92400E", "#FEF3C7", "#92400E");
        } else if (normalized.contains("готов")) {
            applyChipColors(tv, "#DCFCE7", "#166534", "#DCFCE7", "#166534");
        } else {
            applyChipColors(tv, "#E5E7EB", "#374151", "#E5E7EB", "#374151");
        }
    }

    private void applyChipColors(TextView tv,
                                 String bgHex,
                                 String textHex,
                                 String fallbackBg,
                                 String fallbackText) {
        if (tv.getBackground() instanceof GradientDrawable) {
            GradientDrawable drawable = (GradientDrawable) tv.getBackground().mutate();
            drawable.setColor(parseColor(bgHex, fallbackBg));
        }
        tv.setTextColor(parseColor(textHex, fallbackText));
    }

    private String buildTaskNumber(TaskDto task) {
        if (task != null && task.id != null) {
            return "#" + task.id;
        }

        String displayId = safe(task != null ? task.getDisplayId() : null, "#-");
        if (displayId.startsWith("#")) {
            return displayId;
        }
        return "#" + displayId;
    }

    private String buildBottomHint(TaskDto task, String project) {
        boolean done = isDone(task);
        boolean overdue = !done && isOverdue(task);

        if (overdue) {
            return "Требует внимания • задача просрочена";
        }

        if (done) {
            return "Задача завершена";
        }

        if ("Без проекта".equals(project)) {
            return "Нужно уточнить проект";
        }

        return "Активная рабочая задача";
    }

    private String buildDeadlineState(TaskDto task) {
        if (isDone(task)) {
            return "Готово";
        }

        Date end = parseTaskDate(task != null ? task.plannedEnd : null);
        if (end == null) {
            return "Без дедлайна";
        }

        long now = System.currentTimeMillis();
        long diff = end.getTime() - now;
        long dayMs = 24L * 60L * 60L * 1000L;

        if (diff < 0) {
            long overdueDays = Math.max(1, Math.abs(diff) / dayMs);
            return "Просрочено " + overdueDays + " д.";
        }

        if (diff <= dayMs) {
            return "Срок сегодня";
        }

        long leftDays = Math.max(1, diff / dayMs);
        if (leftDays <= 3) {
            return "Скоро • " + leftDays + " д.";
        }

        return "До " + leftDays + " д.";
    }

    private String safe(String value, String fallback) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private boolean isDone(TaskDto task) {
        String status = safe(task != null ? task.getDisplayStatusName() : null, "");
        String normalized = status.toLowerCase(Locale.ROOT);
        return normalized.contains("готов")
                || normalized.contains("выполн")
                || normalized.contains("закрыт");
    }

    private boolean isOverdue(TaskDto task) {
        Date end = parseTaskDate(task != null ? task.plannedEnd : null);
        return end != null && end.before(new Date());
    }

    private int parseColor(String value, String fallback) {
        try {
            return Color.parseColor(value);
        } catch (Exception e) {
            return Color.parseColor(fallback);
        }
    }

    private String mapPriority(Integer priority) {
        if (priority == null) return "Обычный";
        switch (priority) {
            case 1:
                return "Средний";
            case 2:
                return "Высокий";
            case 3:
                return "Срочно";
            default:
                return "Обычный";
        }
    }

    private String buildDates(String beginIso, String endIso) {
        String begin = formatIsoToShort(beginIso);
        String end = formatIsoToShort(endIso);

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

    private String formatIsoToShort(String iso) {
        Date date = parseTaskDate(iso);
        if (date == null) return "";

        SimpleDateFormat out = new SimpleDateFormat("dd.MM", Locale.getDefault());
        return out.format(date);
    }

    private Date parseTaskDate(String iso) {
        if (TextUtils.isEmpty(iso)) return null;

        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat in = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.contains("'Z'")) {
                    in.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date date = in.parse(iso);
                if (date != null) {
                    return date;
                }
            } catch (ParseException ignored) {
            }
        }

        return null;
    }

    private int dp(View view, int value) {
        float density = view.getResources().getDisplayMetrics().density;
        return (int) (value * density);
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {

        TextView tvTaskNumber;
        TextView tvProject;
        TextView tvStatus;
        TextView tvTitle;
        TextView tvDescription;
        TextView tvExecutorMeta;
        TextView tvPeriodMeta;
        TextView tvPriorityBadge;
        TextView tvDeadlineBadge;
        TextView tvBottomHint;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTaskNumber = itemView.findViewById(R.id.tvTaskNumber);
            tvProject = itemView.findViewById(R.id.tvProject);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvExecutorMeta = itemView.findViewById(R.id.tvExecutorMeta);
            tvPeriodMeta = itemView.findViewById(R.id.tvPeriodMeta);
            tvPriorityBadge = itemView.findViewById(R.id.tvPriorityBadge);
            tvDeadlineBadge = itemView.findViewById(R.id.tvDeadlineBadge);
            tvBottomHint = itemView.findViewById(R.id.tvBottomHint);
        }
    }
}