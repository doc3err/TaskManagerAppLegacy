package com.example.taskmanagerapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CalendarFragment extends Fragment {

    private ProgressBar progress;
    private TextView tvError;
    private TextView tvMonthTitle;
    private TextView tvSelectedDate;
    private TextView tvEmpty;

    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;

    private RecyclerView rvCalendarDays;
    private RecyclerView rvCalendarTasks;

    private CalendarDayAdapter dayAdapter;
    private CalendarTasksAdapter taskAdapter;

    private final List<TaskDto> allTasks = new ArrayList<>();

    private YearMonth currentMonth;
    private LocalDate selectedDate;

    private final DateTimeFormatter monthFormatter =
            DateTimeFormatter.ofPattern("LLLL yyyy", new Locale("ru"));
    private final DateTimeFormatter selectedFormatter =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progress);
        tvError = view.findViewById(R.id.tvError);
        tvMonthTitle = view.findViewById(R.id.tvMonthTitle);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        btnPrevMonth = view.findViewById(R.id.btnPrevMonth);
        btnNextMonth = view.findViewById(R.id.btnNextMonth);

        rvCalendarDays = view.findViewById(R.id.rvCalendarDays);
        rvCalendarTasks = view.findViewById(R.id.rvCalendarTasks);

        selectedDate = LocalDate.now();
        currentMonth = YearMonth.from(selectedDate);

        dayAdapter = new CalendarDayAdapter(day -> {
            selectedDate = day.date;
            renderCalendar();
            applyTaskFilter();
        });

        taskAdapter = new CalendarTasksAdapter(task -> {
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

        rvCalendarDays.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        rvCalendarDays.setNestedScrollingEnabled(false);
        rvCalendarDays.setAdapter(dayAdapter);

        rvCalendarTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvCalendarTasks.setNestedScrollingEnabled(false);
        rvCalendarTasks.setAdapter(taskAdapter);

        btnPrevMonth.setOnClickListener(v -> {
            currentMonth = currentMonth.minusMonths(1);
            renderCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentMonth = currentMonth.plusMonths(1);
            renderCalendar();
        });

        renderCalendar();
        loadTasks();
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

                allTasks.clear();
                if (response.body().tasks.data != null) {
                    allTasks.addAll(response.body().tasks.data);
                }

                renderCalendar();
                applyTaskFilter();
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void renderCalendar() {
        tvMonthTitle.setText(capitalize(currentMonth.format(monthFormatter)));
        tvSelectedDate.setText("Задачи на " + capitalize(selectedDate.format(selectedFormatter)));

        List<CalendarDayAdapter.DayItem> items = buildMonthItems(currentMonth);
        dayAdapter.setItems(items);
    }

    private List<CalendarDayAdapter.DayItem> buildMonthItems(YearMonth month) {
        List<CalendarDayAdapter.DayItem> result = new ArrayList<>();

        LocalDate firstDayOfMonth = month.atDay(1);
        int firstWeekday = firstDayOfMonth.getDayOfWeek().getValue(); // 1=Mon ... 7=Sun
        int leadingDays = firstWeekday - 1;

        LocalDate gridStart = firstDayOfMonth.minusDays(leadingDays);

        for (int i = 0; i < 42; i++) {
            LocalDate date = gridStart.plusDays(i);

            boolean inCurrentMonth = date.getMonthValue() == month.getMonthValue();
            boolean isSelected = date.equals(selectedDate);
            boolean isToday = date.equals(LocalDate.now());

            boolean hasAnyTask = false;
            boolean isRangeStart = false;
            boolean isRangeMiddle = false;
            boolean isRangeEnd = false;

            for (TaskDto task : allTasks) {
                LocalDate begin = parseIsoToDate(task.plannedBegin);
                LocalDate end = parseIsoToDate(task.plannedEnd);

                if (begin == null && end == null) continue;

                if (begin != null && end != null) {
                    if (!date.isBefore(begin) && !date.isAfter(end)) {
                        hasAnyTask = true;

                        if (date.equals(begin) && date.equals(end)) {
                            isRangeStart = true;
                            isRangeEnd = true;
                        } else if (date.equals(begin)) {
                            isRangeStart = true;
                        } else if (date.equals(end)) {
                            isRangeEnd = true;
                        } else {
                            isRangeMiddle = true;
                        }
                    }
                } else if (begin != null) {
                    if (date.equals(begin)) {
                        hasAnyTask = true;
                        isRangeStart = true;
                        isRangeEnd = true;
                    }
                } else {
                    if (date.equals(end)) {
                        hasAnyTask = true;
                        isRangeStart = true;
                        isRangeEnd = true;
                    }
                }
            }

            result.add(new CalendarDayAdapter.DayItem(
                    date,
                    inCurrentMonth,
                    isSelected,
                    isToday,
                    hasAnyTask,
                    isRangeStart,
                    isRangeMiddle,
                    isRangeEnd
            ));
        }

        return result;
    }

    private void applyTaskFilter() {
        List<TaskDto> filtered = new ArrayList<>();

        for (TaskDto task : allTasks) {
            if (isTaskOnSelectedDate(task, selectedDate)) {
                filtered.add(task);
            }
        }

        taskAdapter.setItems(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean isTaskOnSelectedDate(TaskDto task, LocalDate date) {
        LocalDate begin = parseIsoToDate(task.plannedBegin);
        LocalDate end = parseIsoToDate(task.plannedEnd);

        if (begin != null && end != null) {
            return !date.isBefore(begin) && !date.isAfter(end);
        }
        if (begin != null) {
            return date.equals(begin);
        }
        if (end != null) {
            return date.equals(end);
        }

        return false;
    }

    private LocalDate parseIsoToDate(String iso) {
        if (TextUtils.isEmpty(iso)) return null;
        try {
            return Instant.parse(iso)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        } catch (Exception e) {
            return null;
        }
    }

    private String capitalize(String value) {
        if (TextUtils.isEmpty(value)) return value;
        return value.substring(0, 1).toUpperCase(new Locale("ru")) + value.substring(1);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
        dayAdapter.setItems(new ArrayList<>());
        taskAdapter.setItems(new ArrayList<>());
        tvEmpty.setVisibility(View.VISIBLE);
    }
}