package com.example.taskmanagerapp;

import android.content.res.ColorStateList;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReportsFragment extends Fragment {

    private enum ReportMode {
        ALL,
        ACTIVE,
        PROBLEM
    }

    private ProgressBar progress;
    private TextView tvError;

    private MaterialButton btnRefresh;
    private MaterialButton btnModeAll;
    private MaterialButton btnModeActive;
    private MaterialButton btnModeProblem;

    private TextView tvTotal;
    private TextView tvOpen;
    private TextView tvInWork;
    private TextView tvDone;
    private TextView tvOverdue;
    private TextView tvPercent;

    private TextView tvInsightProject;
    private TextView tvInsightExecutor;
    private TextView tvInsightRisk;
    private TextView tvInsightDeadline;

    private LinearLayout llProjectsContainer;
    private LinearLayout llExecutorsContainer;
    private LinearLayout llIssuesContainer;

    private final List<TaskDto> allTasks = new ArrayList<>();
    private ReportMode currentMode = ReportMode.ALL;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progress);
        tvError = view.findViewById(R.id.tvError);

        btnRefresh = view.findViewById(R.id.btnRefreshReports);
        btnModeAll = view.findViewById(R.id.btnModeAll);
        btnModeActive = view.findViewById(R.id.btnModeActive);
        btnModeProblem = view.findViewById(R.id.btnModeProblem);

        tvTotal = view.findViewById(R.id.tvTotal);
        tvOpen = view.findViewById(R.id.tvOpen);
        tvInWork = view.findViewById(R.id.tvInWork);
        tvDone = view.findViewById(R.id.tvDone);
        tvOverdue = view.findViewById(R.id.tvOverdue);
        tvPercent = view.findViewById(R.id.tvPercent);

        tvInsightProject = view.findViewById(R.id.tvInsightProject);
        tvInsightExecutor = view.findViewById(R.id.tvInsightExecutor);
        tvInsightRisk = view.findViewById(R.id.tvInsightRisk);
        tvInsightDeadline = view.findViewById(R.id.tvInsightDeadline);

        llProjectsContainer = view.findViewById(R.id.llProjectsContainer);
        llExecutorsContainer = view.findViewById(R.id.llExecutorsContainer);
        llIssuesContainer = view.findViewById(R.id.llIssuesContainer);

        btnRefresh.setOnClickListener(v -> loadTasks());

        btnModeAll.setOnClickListener(v -> {
            currentMode = ReportMode.ALL;
            updateFilterButtons();
            renderReport();
        });

        btnModeActive.setOnClickListener(v -> {
            currentMode = ReportMode.ACTIVE;
            updateFilterButtons();
            renderReport();
        });

        btnModeProblem.setOnClickListener(v -> {
            currentMode = ReportMode.PROBLEM;
            updateFilterButtons();
            renderReport();
        });

        updateFilterButtons();
        loadTasks();
    }

    private void loadTasks() {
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

                if (!response.isSuccessful()) {
                    showError("Ошибка загрузки: " + response.code());
                    return;
                }

                TasksResponseDto body = response.body();
                List<TaskDto> loaded = new ArrayList<>();

                if (body != null && body.tasks != null && body.tasks.data != null) {
                    loaded = body.tasks.data;
                }

                allTasks.clear();
                allTasks.addAll(loaded);

                renderReport();
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void renderReport() {
        List<TaskDto> filtered = getFilteredTasks();

        applySummary(filtered);
        applyInsights(filtered);
        buildProjectsBlock(filtered);
        buildExecutorsBlock(filtered);
        buildIssuesBlock(filtered);

        tvError.setVisibility(View.GONE);
    }

    private List<TaskDto> getFilteredTasks() {
        List<TaskDto> result = new ArrayList<>();

        for (TaskDto task : allTasks) {
            if (task == null) continue;

            switch (currentMode) {
                case ACTIVE:
                    if (!isDone(task)) {
                        result.add(task);
                    }
                    break;

                case PROBLEM:
                    if (isProblemTask(task)) {
                        result.add(task);
                    }
                    break;

                case ALL:
                default:
                    result.add(task);
                    break;
            }
        }

        return result;
    }

    private void applySummary(List<TaskDto> tasks) {
        int total = tasks.size();
        int open = 0;
        int inWork = 0;
        int done = 0;
        int overdue = 0;

        for (TaskDto task : tasks) {
            if (isDone(task)) {
                done++;
            } else if (isInWork(task)) {
                inWork++;
            } else {
                open++;
            }

            if (isOverdue(task)) {
                overdue++;
            }
        }

        int percent = total > 0 ? (done * 100) / total : 0;

        tvTotal.setText(String.valueOf(total));
        tvOpen.setText(String.valueOf(open));
        tvInWork.setText(String.valueOf(inWork));
        tvDone.setText(String.valueOf(done));
        tvOverdue.setText(String.valueOf(overdue));
        tvPercent.setText(percent + "%");
    }

    private void applyInsights(List<TaskDto> tasks) {
        LinkedHashMap<String, SummaryItem> projectMap = buildProjectMap(tasks);
        LinkedHashMap<String, SummaryItem> executorMap = buildExecutorMap(tasks);

        SummaryItem topProject = getTopByTotal(projectMap);
        SummaryItem topExecutor = getTopByTotal(executorMap);

        int overdueCount = 0;
        int missingProjectCount = 0;
        int missingExecutorCount = 0;
        int missingDescriptionCount = 0;

        Date nearestDeadline = null;
        TaskDto nearestTask = null;

        for (TaskDto task : tasks) {
            if (isOverdue(task)) overdueCount++;
            if (isMissingProject(task)) missingProjectCount++;
            if (isMissingExecutor(task)) missingExecutorCount++;
            if (isMissingDescription(task)) missingDescriptionCount++;

            Date end = parseTaskDate(task.plannedEnd);
            if (end != null && !isDone(task) && end.after(new Date())) {
                if (nearestDeadline == null || end.before(nearestDeadline)) {
                    nearestDeadline = end;
                    nearestTask = task;
                }
            }
        }

        if (topProject != null) {
            tvInsightProject.setText("Самый загруженный проект: " + topProject.title + " (" + topProject.total + ")");
        } else {
            tvInsightProject.setText("Самый загруженный проект: нет данных");
        }

        if (topExecutor != null) {
            tvInsightExecutor.setText("Самый загруженный исполнитель: " + topExecutor.title + " (" + topExecutor.total + ")");
        } else {
            tvInsightExecutor.setText("Самый загруженный исполнитель: нет данных");
        }

        String riskText = "Просрочено: " + overdueCount
                + " • Без проекта: " + missingProjectCount
                + " • Без исполнителя: " + missingExecutorCount
                + " • Без описания: " + missingDescriptionCount;
        tvInsightRisk.setText("Риски: " + riskText);

        if (nearestDeadline != null && nearestTask != null) {
            tvInsightDeadline.setText(
                    "Ближайший дедлайн: "
                            + formatDate(nearestDeadline)
                            + " • "
                            + buildTaskShortLabel(nearestTask)
            );
        } else {
            tvInsightDeadline.setText("Ближайший дедлайн: активных дедлайнов нет");
        }
    }

    private void buildProjectsBlock(List<TaskDto> tasks) {
        llProjectsContainer.removeAllViews();

        LinkedHashMap<String, SummaryItem> map = buildProjectMap(tasks);
        List<SummaryItem> items = new ArrayList<>(map.values());

        Collections.sort(items, (a, b) -> Integer.compare(b.total, a.total));

        if (items.isEmpty()) {
            llProjectsContainer.addView(createEmptyState("Нет данных по проектам."));
            return;
        }

        int limit = Math.min(items.size(), 6);
        for (int i = 0; i < limit; i++) {
            SummaryItem item = items.get(i);
            llProjectsContainer.addView(createSummaryCard(
                    item.title,
                    "Активные: " + item.active + " • Завершено: " + item.done + " • Просрочено: " + item.overdue,
                    item.total,
                    item.done,
                    item.overdue,
                    "#16A34A",
                    "#2563EB",
                    "#DC2626"
            ));
        }
    }

    private void buildExecutorsBlock(List<TaskDto> tasks) {
        llExecutorsContainer.removeAllViews();

        LinkedHashMap<String, SummaryItem> map = buildExecutorMap(tasks);
        List<SummaryItem> items = new ArrayList<>(map.values());

        Collections.sort(items, (a, b) -> Integer.compare(b.total, a.total));

        if (items.isEmpty()) {
            llExecutorsContainer.addView(createEmptyState("Нет данных по исполнителям."));
            return;
        }

        int limit = Math.min(items.size(), 6);
        for (int i = 0; i < limit; i++) {
            SummaryItem item = items.get(i);
            llExecutorsContainer.addView(createSummaryCard(
                    item.title,
                    "Назначено: " + item.total + " • Завершено: " + item.done + " • Просрочено: " + item.overdue,
                    item.total,
                    item.done,
                    item.overdue,
                    "#2563EB",
                    "#16A34A",
                    "#DC2626"
            ));
        }
    }

    private void buildIssuesBlock(List<TaskDto> tasks) {
        llIssuesContainer.removeAllViews();

        int overdue = 0;
        int noProject = 0;
        int noExecutor = 0;
        int noDescription = 0;

        for (TaskDto task : tasks) {
            if (isOverdue(task)) overdue++;
            if (isMissingProject(task)) noProject++;
            if (isMissingExecutor(task)) noExecutor++;
            if (isMissingDescription(task)) noDescription++;
        }

        List<IssueItem> issues = new ArrayList<>();

        if (overdue > 0) {
            issues.add(new IssueItem(
                    "Просроченные задачи",
                    "Нужно срочно проверить дедлайны и исполнение.",
                    overdue,
                    "#DC2626"
            ));
        }

        if (noProject > 0) {
            issues.add(new IssueItem(
                    "Задачи без проекта",
                    "Часть задач не распределена по проектам.",
                    noProject,
                    "#D97706"
            ));
        }

        if (noExecutor > 0) {
            issues.add(new IssueItem(
                    "Задачи без исполнителя",
                    "Есть задачи, у которых не назначен ответственный.",
                    noExecutor,
                    "#7C3AED"
            ));
        }

        if (noDescription > 0) {
            issues.add(new IssueItem(
                    "Задачи без описания",
                    "Стоит уточнить содержание задач для команды.",
                    noDescription,
                    "#0891B2"
            ));
        }

        if (issues.isEmpty()) {
            llIssuesContainer.addView(createEmptyState("Критичных проблем по текущему набору задач не найдено."));
            return;
        }

        for (IssueItem issue : issues) {
            llIssuesContainer.addView(createIssueCard(issue));
        }
    }

    private LinkedHashMap<String, SummaryItem> buildProjectMap(List<TaskDto> tasks) {
        LinkedHashMap<String, SummaryItem> map = new LinkedHashMap<>();

        for (TaskDto task : tasks) {
            String key = safeProjectName(task);

            SummaryItem item = map.get(key);
            if (item == null) {
                item = new SummaryItem(key);
                map.put(key, item);
            }

            item.total++;

            if (isDone(task)) item.done++;
            if (isOverdue(task)) item.overdue++;
            if (!isDone(task)) item.active++;
        }

        return map;
    }

    private LinkedHashMap<String, SummaryItem> buildExecutorMap(List<TaskDto> tasks) {
        LinkedHashMap<String, SummaryItem> map = new LinkedHashMap<>();

        for (TaskDto task : tasks) {
            String key = safeExecutorName(task);

            SummaryItem item = map.get(key);
            if (item == null) {
                item = new SummaryItem(key);
                map.put(key, item);
            }

            item.total++;

            if (isDone(task)) item.done++;
            if (isOverdue(task)) item.overdue++;
            if (!isDone(task)) item.active++;
        }

        return map;
    }

    private SummaryItem getTopByTotal(LinkedHashMap<String, SummaryItem> map) {
        SummaryItem best = null;

        for (SummaryItem item : map.values()) {
            if (best == null || item.total > best.total) {
                best = item;
            }
        }

        return best;
    }

    private View createSummaryCard(String title,
                                   String subtitle,
                                   int total,
                                   int done,
                                   int overdue,
                                   String totalColor,
                                   String doneColor,
                                   String overdueColor) {

        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardLp.topMargin = dp(10);
        card.setLayoutParams(cardLp);
        card.setRadius(dp(18));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.parseColor("#E5E7EB"));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(content);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.parseColor("#111827"));
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(tvTitle);

        TextView tvSubtitle = new TextView(requireContext());
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subLp.topMargin = dp(6);
        tvSubtitle.setLayoutParams(subLp);
        tvSubtitle.setText(subtitle);
        tvSubtitle.setTextColor(Color.parseColor("#6B7280"));
        tvSubtitle.setTextSize(13f);
        content.addView(tvSubtitle);

        LinearLayout chipRow = new LinearLayout(requireContext());
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams chipRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        chipRowLp.topMargin = dp(12);
        chipRow.setLayoutParams(chipRowLp);
        content.addView(chipRow);

        chipRow.addView(createChip("Всего " + total, totalColor));
        chipRow.addView(createChip("Готово " + done, doneColor));
        chipRow.addView(createChip("Просрочено " + overdue, overdueColor));

        int percent = total > 0 ? (done * 100) / total : 0;

        ProgressBar bar = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(10)
        );
        barLp.topMargin = dp(14);
        bar.setLayoutParams(barLp);
        bar.setMax(100);
        bar.setProgress(percent);
        bar.setProgressTintList(ColorStateList.valueOf(Color.parseColor(doneColor)));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E5E7EB")));
        content.addView(bar);

        TextView tvPercent = new TextView(requireContext());
        LinearLayout.LayoutParams percentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        percentLp.topMargin = dp(8);
        tvPercent.setLayoutParams(percentLp);
        tvPercent.setText("Выполнение: " + percent + "%");
        tvPercent.setTextColor(Color.parseColor("#111827"));
        tvPercent.setTextSize(13f);
        tvPercent.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(tvPercent);

        return card;
    }

    private View createIssueCard(IssueItem issue) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardLp.topMargin = dp(10);
        card.setLayoutParams(cardLp);
        card.setRadius(dp(18));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.parseColor("#E5E7EB"));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(content);

        View line = new View(requireContext());
        LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(4)
        );
        line.setLayoutParams(lineLp);
        line.setBackgroundColor(Color.parseColor(issue.colorHex));
        content.addView(line);

        TextView tvTitle = new TextView(requireContext());
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        titleLp.topMargin = dp(12);
        tvTitle.setLayoutParams(titleLp);
        tvTitle.setText(issue.title + " • " + issue.count);
        tvTitle.setTextColor(Color.parseColor("#111827"));
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(tvTitle);

        TextView tvText = new TextView(requireContext());
        LinearLayout.LayoutParams txtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        txtLp.topMargin = dp(6);
        tvText.setLayoutParams(txtLp);
        tvText.setText(issue.subtitle);
        tvText.setTextColor(Color.parseColor("#6B7280"));
        tvText.setTextSize(13f);
        content.addView(tvText);

        return card;
    }

    private View createEmptyState(String text) {
        TextView tv = new TextView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(10);
        tv.setLayoutParams(lp);
        tv.setPadding(dp(14), dp(14), dp(14), dp(14));
        tv.setBackgroundResource(R.drawable.bg_input_rounded);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#6B7280"));
        tv.setTextSize(14f);
        return tv;
    }

    private TextView createChip(String text, String colorHex) {
        TextView chip = new TextView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.rightMargin = dp(8);
        chip.setLayoutParams(lp);
        chip.setText(text);
        chip.setTextSize(12f);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setTextColor(Color.WHITE);
        chip.setPadding(dp(10), dp(6), dp(10), dp(6));
        chip.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(colorHex)));
        chip.setBackgroundResource(R.drawable.bg_status_chip);
        return chip;
    }

    private void updateFilterButtons() {
        styleModeButton(btnModeAll, currentMode == ReportMode.ALL);
        styleModeButton(btnModeActive, currentMode == ReportMode.ACTIVE);
        styleModeButton(btnModeProblem, currentMode == ReportMode.PROBLEM);
    }

    private void styleModeButton(MaterialButton button, boolean selected) {
        if (selected) {
            button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#1D4ED8")));
            button.setTextColor(Color.WHITE);
            button.setStrokeWidth(0);
        } else {
            button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EEF2FF")));
            button.setTextColor(Color.parseColor("#1D4ED8"));
            button.setStrokeWidth(dp(1));
            button.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#C7D2FE")));
        }
    }

    private boolean isDone(TaskDto task) {
        String s = normalizedStatus(task);
        return s.contains("готов")
                || s.contains("выполн")
                || s.contains("закрыт");
    }

    private boolean isInWork(TaskDto task) {
        String s = normalizedStatus(task);
        return s.contains("в работе")
                || s.contains("тестирован")
                || s.contains("проверк");
    }

    private boolean isOverdue(TaskDto task) {
        if (task == null || isDone(task)) return false;

        Date end = parseTaskDate(task.plannedEnd);
        if (end == null) return false;

        return end.before(new Date());
    }

    private boolean isMissingProject(TaskDto task) {
        return TextUtils.isEmpty(safeProjectName(task)) || "Без проекта".equals(safeProjectName(task));
    }

    private boolean isMissingExecutor(TaskDto task) {
        return TextUtils.isEmpty(safeExecutorName(task)) || "Не назначен".equals(safeExecutorName(task));
    }

    private boolean isMissingDescription(TaskDto task) {
        return task == null || TextUtils.isEmpty(task.description) || TextUtils.isEmpty(task.description.trim());
    }

    private boolean isProblemTask(TaskDto task) {
        return isOverdue(task)
                || isMissingProject(task)
                || isMissingExecutor(task)
                || isMissingDescription(task);
    }

    private String normalizedStatus(TaskDto task) {
        String status = task != null ? task.getDisplayStatusName() : "";
        if (status == null) status = "";
        return status.trim().toLowerCase(Locale.ROOT);
    }

    private String safeProjectName(TaskDto task) {
        String project = task != null ? task.getDisplayProjectName() : "";
        if (project == null) project = "";
        project = project.trim();
        return project.isEmpty() ? "Без проекта" : project;
    }

    private String safeExecutorName(TaskDto task) {
        String user = task != null ? task.getDisplayUserName() : "";
        if (user == null) user = "";
        user = user.trim();
        return user.isEmpty() ? "Не назначен" : user;
    }

    private String buildTaskShortLabel(TaskDto task) {
        String id = task.getDisplayId();
        String title = task.getDisplayTitle();
        if (TextUtils.isEmpty(id)) return title;
        return id + " " + title;
    }

    private Date parseTaskDate(String value) {
        if (TextUtils.isEmpty(value)) return null;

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
                Date date = sdf.parse(value);
                if (date != null) return date;
            } catch (ParseException ignored) {
            }
        }

        return null;
    }

    private String formatDate(Date date) {
        if (date == null) return "-";
        SimpleDateFormat out = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        return out.format(date);
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (value * density);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);

        tvTotal.setText("0");
        tvOpen.setText("0");
        tvInWork.setText("0");
        tvDone.setText("0");
        tvOverdue.setText("0");
        tvPercent.setText("0%");

        tvInsightProject.setText("Самый загруженный проект: нет данных");
        tvInsightExecutor.setText("Самый загруженный исполнитель: нет данных");
        tvInsightRisk.setText("Риски: нет данных");
        tvInsightDeadline.setText("Ближайший дедлайн: нет данных");

        llProjectsContainer.removeAllViews();
        llExecutorsContainer.removeAllViews();
        llIssuesContainer.removeAllViews();

        llProjectsContainer.addView(createEmptyState("Не удалось загрузить отчёты."));
        llExecutorsContainer.addView(createEmptyState("Не удалось загрузить отчёты."));
        llIssuesContainer.addView(createEmptyState("Не удалось загрузить отчёты."));
    }

    private static class SummaryItem {
        String title;
        int total;
        int done;
        int overdue;
        int active;

        SummaryItem(String title) {
            this.title = title;
        }
    }

    private static class IssueItem {
        String title;
        String subtitle;
        int count;
        String colorHex;

        IssueItem(String title, String subtitle, int count, String colorHex) {
            this.title = title;
            this.subtitle = subtitle;
            this.count = count;
            this.colorHex = colorHex;
        }
    }
}