package com.example.taskmanagerapp;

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
import com.google.android.material.tabs.TabLayout;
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

public class TasksFragment extends Fragment {

    private enum FilterMode {
        ALL,
        ACTIVE,
        OVERDUE,
        DONE
    }

    private ProgressBar progress;
    private TextView tvError;
    private RecyclerView rvTasks;

    private TextView tvTotalCount;
    private TextView tvOpenCount;
    private TextView tvDoneCount;
    private TextView tvOverdueCount;
    private TextView tvTasksSummary;

    private TextInputEditText etTaskSearch;
    private MaterialButton btnTasksReset;
    private MaterialButton btnCreateTask;
    private MaterialButton btnOpenKanban;
    private TabLayout tabTasks;

    private TasksAdapter adapter;

    private final List<TaskDto> allTasks = new ArrayList<>();
    private FilterMode currentMode = FilterMode.ALL;
    private String currentQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tasks, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progress);
        tvError = view.findViewById(R.id.tvError);
        rvTasks = view.findViewById(R.id.rvTasks);

        tvTotalCount = view.findViewById(R.id.tvTotalCount);
        tvOpenCount = view.findViewById(R.id.tvOpenCount);
        tvDoneCount = view.findViewById(R.id.tvDoneCount);
        tvOverdueCount = view.findViewById(R.id.tvOverdueCount);
        tvTasksSummary = view.findViewById(R.id.tvTasksSummary);

        etTaskSearch = view.findViewById(R.id.etTaskSearch);
        btnTasksReset = view.findViewById(R.id.btnTasksReset);
        btnCreateTask = view.findViewById(R.id.btnCreateTask);
        btnOpenKanban = view.findViewById(R.id.btnOpenKanban);
        tabTasks = view.findViewById(R.id.tabTasks);

        adapter = new TasksAdapter(task -> {
            if (task == null || task.id == null) return;

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, TaskDetailsFragment.newInstance(task.id))
                    .addToBackStack("task_details")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Задача #" + task.id);
            }
        });

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTasks.setAdapter(adapter);

        setupTabs();
        setupActions();
        loadTasks();
    }

    private void setupTabs() {
        tabTasks.removeAllTabs();

        tabTasks.addTab(tabTasks.newTab().setText("Все"));
        tabTasks.addTab(tabTasks.newTab().setText("Активные"));
        tabTasks.addTab(tabTasks.newTab().setText("Просроченные"));
        tabTasks.addTab(tabTasks.newTab().setText("Готово"));

        tabTasks.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 1:
                        currentMode = FilterMode.ACTIVE;
                        break;
                    case 2:
                        currentMode = FilterMode.OVERDUE;
                        break;
                    case 3:
                        currentMode = FilterMode.DONE;
                        break;
                    case 0:
                    default:
                        currentMode = FilterMode.ALL;
                        break;
                }

                applyFilters();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // не используется
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // не используется
            }
        });
    }

    private void setupActions() {
        btnTasksReset.setOnClickListener(v -> resetFilters());

        btnCreateTask.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new CreateTaskFragment())
                    .addToBackStack("create_task")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Создать задачу");
            }
        });

        btnOpenKanban.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new KanbanFragment())
                    .addToBackStack("kanban")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Канбан");
            }
        });

        etTaskSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // не используется
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s == null ? "" : s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // не используется
            }
        });
    }

    private void loadTasks() {
        TaskApi api = ApiProvider.getApi(requireContext());
        if (api == null) {
            showError("API недоступен");
            return;
        }

        progress.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        api.getTasks().enqueue(new Callback<TasksResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TasksResponseDto> call,
                                   @NonNull Response<TasksResponseDto> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful() || response.body() == null || response.body().tasks == null) {
                    showError("Ошибка загрузки: " + response.code());
                    return;
                }

                List<TaskDto> tasks = response.body().tasks.data;
                if (tasks == null) {
                    tasks = new ArrayList<>();
                }

                allTasks.clear();
                allTasks.addAll(tasks);

                updateCardsSummary(allTasks);
                applyFilters();
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void applyFilters() {
        List<TaskDto> filtered = new ArrayList<>();

        for (TaskDto task : allTasks) {
            if (task == null) continue;

            if (!matchesMode(task)) {
                continue;
            }

            if (!matchesSearch(task, currentQuery)) {
                continue;
            }

            filtered.add(task);
        }

        sortTasks(filtered);
        adapter.setItems(filtered);

        tvTasksSummary.setText(
                "Режим: " + getModeTitle(currentMode) + " • Найдено задач: " + filtered.size()
        );

        if (filtered.isEmpty()) {
            tvError.setText("По текущим фильтрам задачи не найдены.");
            tvError.setVisibility(View.VISIBLE);
        } else {
            tvError.setVisibility(View.GONE);
        }
    }

    private boolean matchesMode(TaskDto task) {
        switch (currentMode) {
            case ACTIVE:
                return !isDone(task);

            case OVERDUE:
                return !isDone(task) && isOverdue(task);

            case DONE:
                return isDone(task);

            case ALL:
            default:
                return true;
        }
    }

    private boolean matchesSearch(TaskDto task, String query) {
        if (TextUtils.isEmpty(query)) {
            return true;
        }

        String q = query.toLowerCase(Locale.ROOT);

        return safe(task.getDisplayId()).contains(q)
                || safe(task.getDisplayTitle()).contains(q)
                || safe(task.getDisplayDescription()).contains(q)
                || safe(task.getDisplayProjectName()).contains(q)
                || safe(task.getDisplayUserName()).contains(q)
                || safe(task.getDisplayStatusName()).contains(q)
                || mapPriority(task.priority).toLowerCase(Locale.ROOT).contains(q);
    }

    private void sortTasks(List<TaskDto> tasks) {
        tasks.sort(this::compareTasks);
    }

    private int compareTasks(TaskDto a, TaskDto b) {
        boolean aOverdue = !isDone(a) && isOverdue(a);
        boolean bOverdue = !isDone(b) && isOverdue(b);

        if (aOverdue && !bOverdue) return -1;
        if (!aOverdue && bOverdue) return 1;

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

        Date aBegin = parseTaskDate(a != null ? a.plannedBegin : null);
        Date bBegin = parseTaskDate(b != null ? b.plannedBegin : null);

        if (aBegin != null && bBegin != null) {
            int cmp = aBegin.compareTo(bBegin);
            if (cmp != 0) return cmp;
        } else if (aBegin != null) {
            return -1;
        } else if (bBegin != null) {
            return 1;
        }

        Integer aId = a != null ? a.id : null;
        Integer bId = b != null ? b.id : null;

        if (aId != null && bId != null) {
            return aId.compareTo(bId);
        } else if (aId != null) {
            return -1;
        } else if (bId != null) {
            return 1;
        }

        return 0;
    }

    private void updateCardsSummary(List<TaskDto> tasks) {
        int total = tasks.size();
        int active = 0;
        int done = 0;
        int overdue = 0;

        for (TaskDto task : tasks) {
            if (isDone(task)) {
                done++;
            } else {
                active++;
            }

            if (!isDone(task) && isOverdue(task)) {
                overdue++;
            }
        }

        tvTotalCount.setText(String.valueOf(total));
        tvOpenCount.setText(String.valueOf(active));
        tvDoneCount.setText(String.valueOf(done));
        tvOverdueCount.setText(String.valueOf(overdue));
    }

    private void resetFilters() {
        currentMode = FilterMode.ALL;
        currentQuery = "";

        if (etTaskSearch.getText() != null) {
            etTaskSearch.setText("");
        }

        TabLayout.Tab firstTab = tabTasks.getTabAt(0);
        if (firstTab != null) {
            firstTab.select();
        }

        applyFilters();
    }

    private String getModeTitle(FilterMode mode) {
        switch (mode) {
            case ACTIVE:
                return "Активные";
            case OVERDUE:
                return "Просроченные";
            case DONE:
                return "Готово";
            case ALL:
            default:
                return "Все";
        }
    }

    private boolean isDone(TaskDto task) {
        String status = safe(task != null ? task.getDisplayStatusName() : null);
        return status.contains("готов")
                || status.contains("выполн")
                || status.contains("закрыт");
    }

    private boolean isOverdue(TaskDto task) {
        Date end = parseTaskDate(task != null ? task.plannedEnd : null);
        return end != null && end.before(new Date());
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

    private String safe(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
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

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);

        adapter.setItems(new ArrayList<>());
        tvTotalCount.setText("0");
        tvOpenCount.setText("0");
        tvDoneCount.setText("0");
        tvOverdueCount.setText("0");
        tvTasksSummary.setText("Данные недоступны");
    }
}