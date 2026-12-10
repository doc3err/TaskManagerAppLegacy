package com.example.taskmanagerapp;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class KanbanFragment extends Fragment {

    private enum FilterMode {
        ALL,
        ACTIVE,
        OVERDUE,
        NO_PROJECT,
        DONE
    }

    private static class ColumnBucket {
        final String title;
        final List<TaskDto> tasks = new ArrayList<>();

        ColumnBucket(String title) {
            this.title = title;
        }
    }

    private ProgressBar progress;
    private TextView tvError;
    private TextView tvKanbanSummary;
    private RecyclerView rvKanban;

    private TextInputEditText etKanbanSearch;

    private MaterialButton btnAll;
    private MaterialButton btnActive;
    private MaterialButton btnOverdue;
    private MaterialButton btnNoProject;
    private MaterialButton btnDone;
    private MaterialButton btnReset;

    private KanbanAdapter adapter;

    private final List<TaskDto> allTasks = new ArrayList<>();
    private FilterMode currentMode = FilterMode.ALL;
    private String currentQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_kanban, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progress);
        tvError = view.findViewById(R.id.tvError);
        tvKanbanSummary = view.findViewById(R.id.tvKanbanSummary);
        rvKanban = view.findViewById(R.id.rvKanban);

        etKanbanSearch = view.findViewById(R.id.etKanbanSearch);

        btnAll = view.findViewById(R.id.btnKanbanAll);
        btnActive = view.findViewById(R.id.btnKanbanActive);
        btnOverdue = view.findViewById(R.id.btnKanbanOverdue);
        btnNoProject = view.findViewById(R.id.btnKanbanNoProject);
        btnDone = view.findViewById(R.id.btnKanbanDone);
        btnReset = view.findViewById(R.id.btnKanbanReset);

        rvKanban.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new KanbanAdapter(task -> {
            if (task == null || task.id == null) {
                return;
            }

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, TaskDetailsFragment.newInstance(task.id))
                    .addToBackStack("task_details")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Задача #" + task.id);
            }
        });

        rvKanban.setAdapter(adapter);

        btnAll.setOnClickListener(v -> {
            currentMode = FilterMode.ALL;
            updateFilterButtons();
            applyKanban();
        });

        btnActive.setOnClickListener(v -> {
            currentMode = FilterMode.ACTIVE;
            updateFilterButtons();
            applyKanban();
        });

        btnOverdue.setOnClickListener(v -> {
            currentMode = FilterMode.OVERDUE;
            updateFilterButtons();
            applyKanban();
        });

        btnNoProject.setOnClickListener(v -> {
            currentMode = FilterMode.NO_PROJECT;
            updateFilterButtons();
            applyKanban();
        });

        btnDone.setOnClickListener(v -> {
            currentMode = FilterMode.DONE;
            updateFilterButtons();
            applyKanban();
        });

        btnReset.setOnClickListener(v -> resetFilters());

        etKanbanSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // не используется
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s == null ? "" : s.toString().trim();
                applyKanban();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // не используется
            }
        });

        updateFilterButtons();
        loadTasks();
    }

    private void resetFilters() {
        currentMode = FilterMode.ALL;
        currentQuery = "";

        if (etKanbanSearch.getText() != null) {
            etKanbanSearch.setText("");
        }

        updateFilterButtons();
        applyKanban();
    }

    private void loadTasks() {
        TaskApi api = ApiProvider.getApi(requireContext());
        if (api == null) {
            showError("Нет логина/пароля. Сначала войдите.");
            adapter.setItems(buildEmptyColumns());
            tvKanbanSummary.setText("Данные не загружены");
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
                    showError("Ошибка загрузки задач: " + response.code());
                    adapter.setItems(buildEmptyColumns());
                    tvKanbanSummary.setText("Ошибка загрузки");
                    return;
                }

                TasksResponseDto body = response.body();
                if (body == null || body.tasks == null || body.tasks.data == null) {
                    showError("Пустой ответ от сервера.");
                    adapter.setItems(buildEmptyColumns());
                    tvKanbanSummary.setText("Задачи не найдены");
                    return;
                }

                allTasks.clear();
                allTasks.addAll(body.tasks.data);

                applyKanban();
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Сеть или сервер недоступны.");
                adapter.setItems(buildEmptyColumns());
                tvKanbanSummary.setText("Ошибка сети");
            }
        });
    }

    private void applyKanban() {
        List<TaskDto> filtered = getFilteredTasks();
        List<KanbanAdapter.KanbanColumn> grouped = groupTasksByStatus(filtered);

        adapter.setItems(grouped);

        int totalTasks = filtered.size();
        int nonEmptyColumns = 0;
        for (KanbanAdapter.KanbanColumn column : grouped) {
            if (column != null && column.tasks != null && !column.tasks.isEmpty()) {
                nonEmptyColumns++;
            }
        }

        tvKanbanSummary.setText(
                "Фильтр: " + getModeTitle(currentMode)
                        + " • Найдено задач: " + totalTasks
                        + " • Активных колонок: " + nonEmptyColumns
        );

        if (filtered.isEmpty()) {
            showError("По выбранному фильтру задач нет.");
        } else {
            tvError.setVisibility(View.GONE);
        }
    }

    private List<TaskDto> getFilteredTasks() {
        List<TaskDto> result = new ArrayList<>();

        for (TaskDto task : allTasks) {
            if (task == null) {
                continue;
            }

            boolean matchesMode;

            switch (currentMode) {
                case ACTIVE:
                    matchesMode = !isDone(task);
                    break;

                case OVERDUE:
                    matchesMode = !isDone(task) && isOverdue(task);
                    break;

                case NO_PROJECT:
                    matchesMode = isNoProject(task);
                    break;

                case DONE:
                    matchesMode = isDone(task);
                    break;

                case ALL:
                default:
                    matchesMode = true;
                    break;
            }

            if (!matchesMode) {
                continue;
            }

            if (!matchesSearch(task, currentQuery)) {
                continue;
            }

            result.add(task);
        }

        return result;
    }

    private boolean matchesSearch(TaskDto task, String query) {
        if (TextUtils.isEmpty(query)) {
            return true;
        }

        String q = query.toLowerCase(Locale.ROOT);

        String id = safe(task.getDisplayId()).toLowerCase(Locale.ROOT);
        String title = safe(task.getDisplayTitle()).toLowerCase(Locale.ROOT);
        String description = safe(task.getDisplayDescription()).toLowerCase(Locale.ROOT);
        String project = safe(task.getDisplayProjectName()).toLowerCase(Locale.ROOT);
        String user = safe(task.getDisplayUserName()).toLowerCase(Locale.ROOT);
        String status = safe(task.getDisplayStatusName()).toLowerCase(Locale.ROOT);
        String type = safe(task.getDisplayTypeName()).toLowerCase(Locale.ROOT);
        String department = safe(task.getDisplayDepartmentName()).toLowerCase(Locale.ROOT);

        return id.contains(q)
                || title.contains(q)
                || description.contains(q)
                || project.contains(q)
                || user.contains(q)
                || status.contains(q)
                || type.contains(q)
                || department.contains(q);
    }

    private List<KanbanAdapter.KanbanColumn> buildEmptyColumns() {
        List<KanbanAdapter.KanbanColumn> result = new ArrayList<>();
        result.add(new KanbanAdapter.KanbanColumn("Открыто", new ArrayList<>()));
        result.add(new KanbanAdapter.KanbanColumn("В работе", new ArrayList<>()));
        result.add(new KanbanAdapter.KanbanColumn("Тестирование", new ArrayList<>()));
        result.add(new KanbanAdapter.KanbanColumn("Готово", new ArrayList<>()));
        result.add(new KanbanAdapter.KanbanColumn("Прочее", new ArrayList<>()));
        return result;
    }

    private List<KanbanAdapter.KanbanColumn> groupTasksByStatus(List<TaskDto> tasks) {
        ColumnBucket open = new ColumnBucket("Открыто");
        ColumnBucket inWork = new ColumnBucket("В работе");
        ColumnBucket testing = new ColumnBucket("Тестирование");
        ColumnBucket done = new ColumnBucket("Готово");
        ColumnBucket other = new ColumnBucket("Прочее");

        for (TaskDto task : tasks) {
            int bucket = resolveBucket(task);

            switch (bucket) {
                case 1:
                    open.tasks.add(task);
                    break;
                case 2:
                    inWork.tasks.add(task);
                    break;
                case 3:
                    testing.tasks.add(task);
                    break;
                case 4:
                    done.tasks.add(task);
                    break;
                default:
                    other.tasks.add(task);
                    break;
            }
        }

        sortTasksForKanban(open.tasks);
        sortTasksForKanban(inWork.tasks);
        sortTasksForKanban(testing.tasks);
        sortTasksForKanban(done.tasks);
        sortTasksForKanban(other.tasks);

        List<KanbanAdapter.KanbanColumn> result = new ArrayList<>();
        result.add(new KanbanAdapter.KanbanColumn(open.title, open.tasks));
        result.add(new KanbanAdapter.KanbanColumn(inWork.title, inWork.tasks));
        result.add(new KanbanAdapter.KanbanColumn(testing.title, testing.tasks));
        result.add(new KanbanAdapter.KanbanColumn(done.title, done.tasks));
        result.add(new KanbanAdapter.KanbanColumn(other.title, other.tasks));

        return result;
    }

    /**
     * 1 = Открыто
     * 2 = В работе
     * 3 = Тестирование
     * 4 = Готово
     * 5 = Прочее
     */
    private int resolveBucket(TaskDto task) {
        if (task == null) {
            return 5;
        }

        Integer statusId = task.statusId;
        String statusName = safeStatus(task).toLowerCase(Locale.ROOT);

        if (statusId != null) {
            switch (statusId) {
                case 1:
                case 4:
                case 5:
                    return 1;

                case 2:
                case 7:
                    return 2;

                case 6:
                    return 3;

                case 8:
                case 9:
                case 10:
                case 3:
                    return 4;
            }
        }

        if (statusName.contains("откры")
                || statusName.contains("отлож")
                || statusName.contains("уточн")) {
            return 1;
        }

        if (statusName.contains("в работе")
                || statusName.contains("работе")
                || statusName.contains("доработ")) {
            return 2;
        }

        if (statusName.contains("тест")
                || statusName.contains("проверк")) {
            return 3;
        }

        if (statusName.contains("готов")
                || statusName.contains("выполн")
                || statusName.contains("закрыт")
                || statusName.contains("отмен")
                || statusName.contains("отклон")) {
            return 4;
        }

        return 5;
    }

    private void sortTasksForKanban(List<TaskDto> tasks) {
        tasks.sort(this::compareTasksForKanban);
    }

    private int compareTasksForKanban(TaskDto a, TaskDto b) {
        boolean aOverdue = !isDone(a) && isOverdue(a);
        boolean bOverdue = !isDone(b) && isOverdue(b);

        if (aOverdue && !bOverdue) return -1;
        if (!aOverdue && bOverdue) return 1;

        Integer aPriority = a != null ? a.priority : null;
        Integer bPriority = b != null ? b.priority : null;

        int aPriorityValue = aPriority == null ? -1 : aPriority;
        int bPriorityValue = bPriority == null ? -1 : bPriority;

        if (aPriorityValue != bPriorityValue) {
            return Integer.compare(bPriorityValue, aPriorityValue);
        }

        Date aDeadline = parseTaskDate(a != null ? a.deadlineAt : null);
        Date bDeadline = parseTaskDate(b != null ? b.deadlineAt : null);

        if (aDeadline != null && bDeadline != null) {
            int cmp = aDeadline.compareTo(bDeadline);
            if (cmp != 0) return cmp;
        } else if (aDeadline != null) {
            return -1;
        } else if (bDeadline != null) {
            return 1;
        }

        Date aEnd = parseTaskDate(a != null ? a.plannedEnd : null);
        Date bEnd = parseTaskDate(b != null ? b.plannedEnd : null);

        if (aEnd != null && bEnd != null) {
            int cmp = aEnd.compareTo(bEnd);
            if (cmp != 0) return cmp;
        } else if (aEnd != null) {
            return -1;
        } else if (bEnd != null) {
            return 1;
        }

        Integer aId = a != null ? a.id : null;
        Integer bId = b != null ? b.id : null;

        if (aId != null && bId != null) {
            return bId.compareTo(aId);
        } else if (aId != null) {
            return -1;
        } else if (bId != null) {
            return 1;
        }

        return 0;
    }

    private void updateFilterButtons() {
        styleButton(btnAll, currentMode == FilterMode.ALL);
        styleButton(btnActive, currentMode == FilterMode.ACTIVE);
        styleButton(btnOverdue, currentMode == FilterMode.OVERDUE);
        styleButton(btnNoProject, currentMode == FilterMode.NO_PROJECT);
        styleButton(btnDone, currentMode == FilterMode.DONE);
    }

    private void styleButton(MaterialButton button, boolean selected) {
        if (selected) {
            button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#334155")));
            button.setTextColor(Color.WHITE);
            button.setStrokeWidth(0);
        } else {
            button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E2E8F0")));
            button.setTextColor(Color.parseColor("#334155"));
            button.setStrokeWidth(dp(1));
            button.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#CBD5E1")));
        }
    }

    private void showError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private String getModeTitle(FilterMode mode) {
        switch (mode) {
            case ACTIVE:
                return "Активные";
            case OVERDUE:
                return "Просроченные";
            case NO_PROJECT:
                return "Без проекта";
            case DONE:
                return "Готово";
            case ALL:
            default:
                return "Все";
        }
    }

    private boolean isDone(TaskDto task) {
        if (task == null) {
            return false;
        }

        Integer statusId = task.statusId;
        if (statusId != null) {
            return statusId == 3 || statusId == 8 || statusId == 9 || statusId == 10;
        }

        String status = safeStatus(task).toLowerCase(Locale.ROOT);
        return status.contains("готов")
                || status.contains("выполн")
                || status.contains("закрыт")
                || status.contains("отмен")
                || status.contains("отклон");
    }

    private boolean isOverdue(TaskDto task) {
        if (task == null) return false;

        Date end = parseTaskDate(task.deadlineAt);
        if (end == null) {
            end = parseTaskDate(task.plannedEnd);
        }
        if (end == null) return false;

        return end.before(new Date());
    }

    private boolean isNoProject(TaskDto task) {
        if (task == null) {
            return true;
        }

        if (task.projectId == null || task.projectId == 0) {
            return true;
        }

        String project = task.getDisplayProjectName();
        return TextUtils.isEmpty(project) || "Без проекта".equalsIgnoreCase(project.trim());
    }

    private String safeStatus(TaskDto task) {
        String status = task != null ? task.getDisplayStatusName() : null;
        if (TextUtils.isEmpty(status)) {
            return "Без статуса";
        }
        return status.trim();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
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

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (value * density);
    }
}