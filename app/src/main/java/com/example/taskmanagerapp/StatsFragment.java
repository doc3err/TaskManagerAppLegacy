package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;
import com.google.android.material.card.MaterialCardView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StatsFragment extends Fragment {

    private ProgressBar progress;
    private TextView tvError;

    private TextView tvTotal, tvActive, tvOverdue, tvToday, tvWeek, tvDone;
    private TextView tvClosestDeadline, tvProgressSummary, tvMainProject, tvFocusSummary;
    private LinearLayout llProjectsContainer;

    private final List<TaskDto> allTasks = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progressStats);
        tvError = view.findViewById(R.id.tvErrorStats);

        tvTotal = view.findViewById(R.id.tvTotal);
        tvActive = view.findViewById(R.id.tvActive);
        tvOverdue = view.findViewById(R.id.tvOverdue);
        tvToday = view.findViewById(R.id.tvToday);
        tvWeek = view.findViewById(R.id.tvWeek);
        tvDone = view.findViewById(R.id.tvDone);

        tvClosestDeadline = view.findViewById(R.id.tvClosestDeadline);
        tvProgressSummary = view.findViewById(R.id.tvProgressSummary);
        tvMainProject = view.findViewById(R.id.tvMainProject);
        tvFocusSummary = view.findViewById(R.id.tvFocusSummary);

        llProjectsContainer = view.findViewById(R.id.llProjectsContainer);

        loadStats();
    }

    private void loadStats() {
        TaskApi api = ApiProvider.getApi(requireContext());
        if (api == null) {
            showError("Нет сохранённой сессии. Выполни вход заново.");
            return;
        }

        progress.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        api.getTasks().enqueue(new Callback<TasksResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TasksResponseDto> call,
                                   @NonNull Response<TasksResponseDto> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful() || response.body() == null
                        || response.body().tasks == null
                        || response.body().tasks.data == null) {
                    showError("Ошибка загрузки данных.");
                    return;
                }

                allTasks.clear();
                allTasks.addAll(response.body().tasks.data);
                applyStats(allTasks);
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void applyStats(List<TaskDto> tasks) {
        int total = tasks.size(), active = 0, overdue = 0, today = 0, week = 0, done = 0;
        Date now = new Date();
        Date endOfToday = getEndOfToday();
        Date weekEnd = new Date(now.getTime() + 7L * 24L * 60L * 60L * 1000L);

        TaskDto closestTask = null;
        Date closestDeadline = null;

        for (TaskDto task : tasks) {
            boolean taskDone = isDone(task);
            Date end = parseTaskDate(task.plannedEnd);

            if (taskDone) done++; else active++;
            if (!taskDone && end != null && end.before(now)) overdue++;
            if (!taskDone && isTaskForToday(task, now, endOfToday)) today++;
            if (!taskDone && end != null && !end.before(now) && !end.after(weekEnd)) week++;

            if (!taskDone && end != null && end.after(now)) {
                if (closestDeadline == null || end.before(closestDeadline)) {
                    closestDeadline = end;
                    closestTask = task;
                }
            }
        }

        tvTotal.setText(String.valueOf(total));
        tvActive.setText(String.valueOf(active));
        tvOverdue.setText(String.valueOf(overdue));
        tvToday.setText(String.valueOf(today));
        tvWeek.setText(String.valueOf(week));
        tvDone.setText(String.valueOf(done));

        int percent = total > 0 ? (done * 100) / total : 0;
        tvClosestDeadline.setText(
                closestTask != null ? formatDate(closestDeadline) + " • " + buildTaskShortLabel(closestTask) : "Нет данных"
        );
        tvProgressSummary.setText("Выполнено " + done + " из " + total + " задач • " + percent + "%");
        tvMainProject.setText(getMainProject(tasks));
        tvFocusSummary.setText("Просрочено: " + overdue + " • На сегодня: " + today + " • На 7 дней: " + week);

        buildProjectsBlock(tasks);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
        tvTotal.setText("0"); tvActive.setText("0"); tvOverdue.setText("0");
        tvToday.setText("0"); tvWeek.setText("0"); tvDone.setText("0");
        tvClosestDeadline.setText("-"); tvProgressSummary.setText("-");
        tvMainProject.setText("-"); tvFocusSummary.setText("-");
        llProjectsContainer.removeAllViews();
    }

    private boolean isDone(TaskDto task) {
        String status = normalizedStatus(task);
        return status.contains("готов") || status.contains("выполн") || status.contains("закрыт");
    }

    private boolean isTaskForToday(TaskDto task, Date now, Date endOfToday) {
        Date end = parseTaskDate(task.plannedEnd);
        Date begin = parseTaskDate(task.plannedBegin);
        return (end != null && !end.before(now) && !end.after(endOfToday))
                || (begin != null && !begin.before(now) && !begin.after(endOfToday));
    }

    private String safeProjectName(TaskDto task) {
        String project = task != null ? task.getDisplayProjectName() : "";
        if (project == null || project.trim().isEmpty()) project = "Без проекта";
        return project.trim();
    }

    private String normalizedStatus(TaskDto task) {
        String status = task != null ? task.getDisplayStatusName() : "";
        return status != null ? status.trim().toLowerCase(Locale.ROOT) : "";
    }

    private Date parseTaskDate(String value) {
        if (TextUtils.isEmpty(value)) return null;
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.contains("'Z'")) sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date date = sdf.parse(value);
                if (date != null) return date;
            } catch (ParseException ignored) {}
        }
        return null;
    }

    private String formatDate(Date date) {
        if (date == null) return "-";
        SimpleDateFormat out = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        return out.format(date);
    }

    private Date getEndOfToday() {
        long now = System.currentTimeMillis();
        long day = 24L * 60L * 60L * 1000L;
        long startToday = now - (now % day);
        return new Date(startToday + day - 1);
    }

    private String buildTaskShortLabel(TaskDto task) {
        return (task.getDisplayId() != null ? task.getDisplayId() + " " : "") + task.getDisplayTitle();
    }

    private String getMainProject(List<TaskDto> tasks) {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        for (TaskDto task : tasks) {
            String name = safeProjectName(task);
            map.put(name, map.getOrDefault(name, 0) + 1);
        }
        String main = "Нет данных";
        int max = 0;
        for (String key : map.keySet()) {
            int count = map.get(key);
            if (count > max) {
                max = count;
                main = key + " • " + count + " задач";
            }
        }
        return main;
    }

    private void buildProjectsBlock(List<TaskDto> tasks) {
        llProjectsContainer.removeAllViews();
        LinkedHashMap<String, Integer> projectMap = new LinkedHashMap<>();
        for (TaskDto task : tasks) {
            String name = safeProjectName(task);
            projectMap.put(name, projectMap.getOrDefault(name, 0) + 1);
        }

        for (String project : projectMap.keySet()) {
            int count = projectMap.get(project);
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 8, 0, 8);
            card.setLayoutParams(params);
            card.setRadius(16);
            card.setCardElevation(6);

            LinearLayout innerLayout = new LinearLayout(requireContext());
            innerLayout.setOrientation(LinearLayout.VERTICAL);
            innerLayout.setPadding(24, 24, 24, 24);

            TextView tvProjectName = new TextView(requireContext());
            tvProjectName.setText(project);
            tvProjectName.setTypeface(Typeface.DEFAULT_BOLD);
            tvProjectName.setTextSize(16f);

            TextView tvCount = new TextView(requireContext());
            tvCount.setText("Задач: " + count);
            tvCount.setTextSize(14f);
            tvCount.setTextColor(Color.DKGRAY);

            innerLayout.addView(tvProjectName);
            innerLayout.addView(tvCount);
            card.addView(innerLayout);
            llProjectsContainer.addView(card);
        }
    }
}