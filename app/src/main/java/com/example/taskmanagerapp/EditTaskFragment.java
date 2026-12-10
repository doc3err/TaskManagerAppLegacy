package com.example.taskmanagerapp;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.TaskDetailsResponseDto;
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TaskExecutorsResponseDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.lang.reflect.Field;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditTaskFragment extends Fragment {

    private static final String ARG_TASK_ID = "task_id";

    private static class OptionItem {
        final int id;
        final String name;

        OptionItem(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private ProgressBar progress;
    private TextView tvFormError;

    private TextInputEditText etDescription;
    private MaterialAutoCompleteTextView actPriority;
    private MaterialAutoCompleteTextView actProject;
    private MaterialAutoCompleteTextView actDepartment;
    private MaterialAutoCompleteTextView actType;
    private MaterialAutoCompleteTextView actStatus;

    private TextView tvExecutorsSummary;
    private MaterialButton btnPickExecutors;

    private TextInputEditText etDeadlineAt;
    private TextInputEditText etPlannedBegin;
    private TextInputEditText etPlannedEnd;

    private MaterialButton btnSaveTask;

    private TaskApi api;
    private int taskId;

    private TaskDto currentTask;
    private JsonObject currentEditData;
    private JsonObject currentTasksRaw;

    private final List<OptionItem> projects = new ArrayList<>();
    private final List<OptionItem> departments = new ArrayList<>();
    private final List<OptionItem> users = new ArrayList<>();
    private final List<OptionItem> types = new ArrayList<>();
    private final List<OptionItem> statuses = new ArrayList<>();

    private final List<Integer> selectedExecutorIds = new ArrayList<>();

    private OptionItem selectedProject;
    private OptionItem selectedDepartment;
    private OptionItem selectedType;
    private OptionItem selectedStatus;

    private int selectedPriorityValue = 0;

    private boolean taskLoaded = false;
    private boolean executorsLoaded = false;
    private boolean editLoaded = false;
    private boolean statusesLoaded = false;

    public static EditTaskFragment newInstance(int taskId) {
        EditTaskFragment fragment = new EditTaskFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TASK_ID, taskId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_edit_task, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            taskId = getArguments().getInt(ARG_TASK_ID, 0);
        }

        progress = view.findViewById(R.id.progress);
        tvFormError = view.findViewById(R.id.tvFormError);

        etDescription = view.findViewById(R.id.etDescription);
        actPriority = view.findViewById(R.id.actPriority);
        actProject = view.findViewById(R.id.actProject);
        actDepartment = view.findViewById(R.id.actDepartment);
        actType = view.findViewById(R.id.actType);
        actStatus = view.findViewById(R.id.actStatus);

        tvExecutorsSummary = view.findViewById(R.id.tvExecutorsSummary);
        btnPickExecutors = view.findViewById(R.id.btnPickExecutors);

        etDeadlineAt = view.findViewById(R.id.etDeadlineAt);
        etPlannedBegin = view.findViewById(R.id.etPlannedBegin);
        etPlannedEnd = view.findViewById(R.id.etPlannedEnd);

        btnSaveTask = view.findViewById(R.id.btnSaveTask);

        api = ApiProvider.getApi(requireContext());
        if (api == null) {
            showError("API недоступен");
            return;
        }

        setupPriorityDropdown();
        setupDateFields();
        setupButtons();
        loadAllData();
    }

    private void setupButtons() {
        btnPickExecutors.setOnClickListener(v -> showExecutorsDialog());
        btnSaveTask.setOnClickListener(v -> saveTask());
    }

    private void setupPriorityDropdown() {
        List<String> priorityNames = new ArrayList<>();
        priorityNames.add("Обычный");
        priorityNames.add("Средний");
        priorityNames.add("Высокий");
        priorityNames.add("СРОЧНО");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                priorityNames
        );

        actPriority.setAdapter(adapter);
        actPriority.setText(priorityNames.get(0), false);
        selectedPriorityValue = 0;

        actPriority.setOnItemClickListener((parent, view, position, id) -> {
            switch (position) {
                case 1:
                    selectedPriorityValue = 1;
                    break;
                case 2:
                    selectedPriorityValue = 2;
                    break;
                case 3:
                    selectedPriorityValue = 3;
                    break;
                default:
                    selectedPriorityValue = 0;
                    break;
            }
        });
    }

    private void setupDateFields() {
        prepareDateTimeField(etDeadlineAt, "Дедлайн");
        prepareDateTimeField(etPlannedBegin, "Плановое начало");
        prepareDateTimeField(etPlannedEnd, "Плановое окончание");
    }

    private void prepareDateTimeField(TextInputEditText field, String title) {
        field.setFocusable(false);
        field.setClickable(true);
        field.setOnClickListener(v -> showDateTimePicker(field, title));
    }

    private void showDateTimePicker(TextInputEditText target, String title) {
        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(Calendar.YEAR, year);
                    selected.set(Calendar.MONTH, month);
                    selected.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    TimePickerDialog timePickerDialog = new TimePickerDialog(
                            requireContext(),
                            (timeView, hourOfDay, minute) -> {
                                selected.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                selected.set(Calendar.MINUTE, minute);
                                selected.set(Calendar.SECOND, 0);

                                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                                target.setText(sdf.format(selected.getTime()));
                            },
                            calendar.get(Calendar.HOUR_OF_DAY),
                            calendar.get(Calendar.MINUTE),
                            true
                    );

                    timePickerDialog.setTitle(title);
                    timePickerDialog.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.setTitle(title);
        datePickerDialog.show();
    }

    private void loadAllData() {
        showLoading(true);
        tvFormError.setVisibility(View.GONE);

        loadTask();
        loadExecutors();
        loadEditData();
        loadStatusesFromTasks();
    }

    private void loadTask() {
        api.getTask(taskId).enqueue(new Callback<TaskDetailsResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TaskDetailsResponseDto> call,
                                   @NonNull Response<TaskDetailsResponseDto> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().unwrap() == null) {
                    showLoading(false);
                    showError("Не удалось загрузить задачу");
                    return;
                }

                currentTask = response.body().unwrap();
                selectedPriorityValue = currentTask.priority != null ? currentTask.priority : 0;
                taskLoaded = true;
                tryBindAll();
            }

            @Override
            public void onFailure(@NonNull Call<TaskDetailsResponseDto> call, @NonNull Throwable t) {
                showLoading(false);
                showError("Ошибка загрузки задачи: " + t.getMessage());
            }
        });
    }

    private void loadExecutors() {
        api.getTaskExecutors(taskId).enqueue(new Callback<TaskExecutorsResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TaskExecutorsResponseDto> call,
                                   @NonNull Response<TaskExecutorsResponseDto> response) {
                selectedExecutorIds.clear();

                if (response.isSuccessful() && response.body() != null && response.body().executors != null) {
                    for (TaskExecutorsResponseDto.UserDto user : response.body().executors) {
                        if (user != null && user.id != null && !selectedExecutorIds.contains(user.id)) {
                            selectedExecutorIds.add(user.id);
                        }
                    }
                }

                executorsLoaded = true;
                tryBindAll();
            }

            @Override
            public void onFailure(@NonNull Call<TaskExecutorsResponseDto> call, @NonNull Throwable t) {
                executorsLoaded = true;
                tryBindAll();
            }
        });
    }

    private void loadEditData() {
        api.getTaskEditData(taskId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentEditData = response.body();
                    parseEditData(response.body());
                }
                editLoaded = true;
                tryBindAll();
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                editLoaded = true;
                tryBindAll();
            }
        });
    }

    private void loadStatusesFromTasks() {
        api.getTasksRaw().enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentTasksRaw = response.body();
                    parseStatusesFromTasksRaw(response.body());
                }
                statusesLoaded = true;
                tryBindAll();
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                statusesLoaded = true;
                tryBindAll();
            }
        });
    }

    private void tryBindAll() {
        if (!taskLoaded || !executorsLoaded || !editLoaded || !statusesLoaded) {
            return;
        }

        setupDynamicDropdowns();
        bindTaskValues();
        updateExecutorsSummary();
        showLoading(false);
    }

    private void parseEditData(JsonObject root) {
        projects.clear();
        departments.clear();
        users.clear();
        types.clear();

        JsonObject source = extractSourceObject(root);

        parseOptionArray(source, projects, "projects");
        parseOptionArray(source, departments, "departments");
        parseOptionArray(source, users, "users");
        parseOptionArray(source, types, "types");
    }

    private void parseStatusesFromTasksRaw(JsonObject root) {
        statuses.clear();
        if (root == null) {
            return;
        }
        parseOptionArray(root, statuses, "statuses");
    }

    private JsonObject extractSourceObject(JsonObject root) {
        if (root == null) return new JsonObject();

        if (root.has("data") && root.get("data").isJsonObject()) {
            return root.getAsJsonObject("data");
        }

        return root;
    }

    private void parseOptionArray(JsonObject root, List<OptionItem> target, String... keys) {
        if (root == null || keys == null) return;

        for (String key : keys) {
            if (!root.has(key) || root.get(key).isJsonNull() || !root.get(key).isJsonArray()) {
                continue;
            }

            for (JsonElement element : root.getAsJsonArray(key)) {
                if (element == null || !element.isJsonObject()) continue;

                JsonObject obj = element.getAsJsonObject();

                int id = obj.has("id") && !obj.get("id").isJsonNull()
                        ? obj.get("id").getAsInt()
                        : 0;

                String name = "";
                if (obj.has("name") && !obj.get("name").isJsonNull()) {
                    name = obj.get("name").getAsString();
                } else if (obj.has("title") && !obj.get("title").isJsonNull()) {
                    name = obj.get("title").getAsString();
                } else if (obj.has("full_name") && !obj.get("full_name").isJsonNull()) {
                    name = obj.get("full_name").getAsString();
                }

                if (id > 0) {
                    if (TextUtils.isEmpty(name)) {
                        name = "ID " + id;
                    }
                    target.add(new OptionItem(id, name));
                }
            }
        }
    }

    private void setupDynamicDropdowns() {
        Integer selectedProjectId = currentTask != null ? currentTask.projectId : null;
        Integer selectedDepartmentId = currentTask != null ? currentTask.departmentId : null;
        Integer selectedTypeId = currentTask != null ? currentTask.typeId : null;
        Integer selectedStatusId = currentTask != null ? currentTask.statusId : null;

        setupOptionDropdown(actProject, projects, selectedProjectId, item -> selectedProject = item);
        setupOptionDropdown(actDepartment, departments, selectedDepartmentId, item -> selectedDepartment = item);
        setupOptionDropdown(actType, types, selectedTypeId, item -> selectedType = item);
        setupOptionDropdown(actStatus, statuses, selectedStatusId, item -> selectedStatus = item);
    }

    private interface OnOptionSelectedListener {
        void onSelected(OptionItem item);
    }

    private void setupOptionDropdown(MaterialAutoCompleteTextView view,
                                     List<OptionItem> source,
                                     Integer preselectedId,
                                     OnOptionSelectedListener listener) {
        List<String> names = new ArrayList<>();
        for (OptionItem item : source) {
            names.add(item.name);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                names
        );

        view.setAdapter(adapter);

        if (source.isEmpty()) {
            view.setText("", false);
            return;
        }

        int selectedIndex = 0;
        if (preselectedId != null) {
            for (int i = 0; i < source.size(); i++) {
                if (source.get(i).id == preselectedId.intValue()) {
                    selectedIndex = i;
                    break;
                }
            }
        }

        view.setText(source.get(selectedIndex).name, false);
        listener.onSelected(source.get(selectedIndex));

        view.setOnItemClickListener((parent, itemView, position, id) -> {
            if (position >= 0 && position < source.size()) {
                listener.onSelected(source.get(position));
            }
        });
    }

    private void bindTaskValues() {
        if (currentTask == null) return;

        etDescription.setText(currentTask.description);

        String deadline = getStringField(currentTask, "deadlineAt", "deadline_at");
        etDeadlineAt.setText(normalizeForInput(deadline));

        etPlannedBegin.setText(normalizeForInput(currentTask.plannedBegin));
        etPlannedEnd.setText(normalizeForInput(currentTask.plannedEnd));

        actPriority.setText(priorityLabel(selectedPriorityValue), false);
    }

    private String priorityLabel(int value) {
        switch (value) {
            case 1:
                return "Средний";
            case 2:
                return "Высокий";
            case 3:
                return "СРОЧНО";
            default:
                return "Обычный";
        }
    }

    private void showExecutorsDialog() {
        if (users.isEmpty()) {
            Toast.makeText(requireContext(), "Список исполнителей ещё не загружен", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[users.size()];
        boolean[] checked = new boolean[users.size()];

        for (int i = 0; i < users.size(); i++) {
            OptionItem item = users.get(i);
            names[i] = item.name;
            checked[i] = selectedExecutorIds.contains(item.id);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Выбери исполнителей")
                .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> {
                    int userId = users.get(which).id;

                    if (isChecked) {
                        if (!selectedExecutorIds.contains(userId)) {
                            selectedExecutorIds.add(userId);
                        }
                    } else {
                        selectedExecutorIds.remove(Integer.valueOf(userId));
                    }
                })
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Готово", (dialog, which) -> updateExecutorsSummary())
                .show();
    }

    private void updateExecutorsSummary() {
        if (selectedExecutorIds.isEmpty()) {
            tvExecutorsSummary.setText("Исполнители не выбраны");
            return;
        }

        List<String> names = new ArrayList<>();
        for (OptionItem user : users) {
            if (selectedExecutorIds.contains(user.id)) {
                names.add(user.name);
            }
        }

        if (names.isEmpty()) {
            tvExecutorsSummary.setText("Выбрано исполнителей: " + selectedExecutorIds.size());
        } else {
            tvExecutorsSummary.setText(TextUtils.join(", ", names));
        }
    }

    private void saveTask() {
        String description = getText(etDescription);
        String deadlineAt = getText(etDeadlineAt);
        String plannedBegin = getText(etPlannedBegin);
        String plannedEnd = getText(etPlannedEnd);

        if (TextUtils.isEmpty(description)) {
            Toast.makeText(requireContext(), "Введите описание задачи", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedProject == null) {
            Toast.makeText(requireContext(), "Выберите проект", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDepartment == null) {
            Toast.makeText(requireContext(), "Выберите отдел", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedType == null) {
            Toast.makeText(requireContext(), "Выберите тип", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedStatus == null) {
            Toast.makeText(requireContext(), "Выберите статус", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedExecutorIds.isEmpty()) {
            Toast.makeText(requireContext(), "Выберите хотя бы одного исполнителя", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveTask.setEnabled(false);
        tvFormError.setVisibility(View.GONE);

        JsonObject taskJson = new JsonObject();
        taskJson.addProperty("description", description);
        taskJson.addProperty("project_id", selectedProject.id);
        taskJson.addProperty("department_id", selectedDepartment.id);
        taskJson.addProperty("type_id", selectedType.id);
        taskJson.addProperty("status_id", selectedStatus.id);

        JsonArray executors = new JsonArray();
        for (Integer id : selectedExecutorIds) {
            executors.add(id);
        }
        taskJson.add("executors", executors);

        JsonArray viewers = new JsonArray();
        for (Integer id : selectedExecutorIds) {
            viewers.add(id);
        }
        taskJson.add("viewers", viewers);

        if (!TextUtils.isEmpty(deadlineAt)) {
            taskJson.addProperty("deadline_at", deadlineAt);
        }

        if (!TextUtils.isEmpty(plannedBegin)) {
            taskJson.addProperty("planned_begin", plannedBegin);
        }

        if (!TextUtils.isEmpty(plannedEnd)) {
            taskJson.addProperty("planned_end", plannedEnd);
        }

        RequestBody taskBody = RequestBody.create(
                taskJson.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        api.updateTask(taskId, taskBody).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                if (!response.isSuccessful()) {
                    btnSaveTask.setEnabled(true);
                    showHttpError("Ошибка сохранения задачи", response);
                    return;
                }

                updatePriorityAfterTask();
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                btnSaveTask.setEnabled(true);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void updatePriorityAfterTask() {
        JsonObject priorityJson = new JsonObject();
        priorityJson.addProperty("priority", selectedPriorityValue);
        priorityJson.addProperty("comment_priority", "Изменено через мобильное приложение");

        RequestBody priorityBody = RequestBody.create(
                priorityJson.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        api.updateTaskPriority(taskId, priorityBody).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                btnSaveTask.setEnabled(true);

                if (!response.isSuccessful()) {
                    showHttpError("Задача сохранена, но приоритет не обновился", response);
                    return;
                }

                Toast.makeText(requireContext(), "Изменения сохранены", Toast.LENGTH_SHORT).show();

                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, TaskDetailsFragment.newInstance(taskId))
                        .commit();

                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).setToolbarTitle("Задача #" + taskId);
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                btnSaveTask.setEnabled(true);
                showError("Задача сохранена, но приоритет не обновился: " + t.getMessage());
            }
        });
    }

    private void showHttpError(String prefix, Response<JsonObject> response) {
        String errorText = prefix + ": " + response.code();
        try {
            if (response.errorBody() != null) {
                String raw = response.errorBody().string();
                if (!TextUtils.isEmpty(raw)) {
                    errorText = raw;
                }
            }
        } catch (Exception ignored) {
        }
        showError(errorText);
    }

    private String normalizeForInput(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "";
        }

        Date date = parseTaskDate(raw);
        if (date == null) {
            return raw;
        }

        SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return out.format(date);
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
                SimpleDateFormat in = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.contains("'Z'")) {
                    in.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                Date date = in.parse(value);
                if (date != null) {
                    return date;
                }
            } catch (ParseException ignored) {
            }
        }

        return null;
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private String getStringField(Object source, String... fieldNames) {
        if (source == null || fieldNames == null) return "";

        for (String fieldName : fieldNames) {
            try {
                Field field = findField(source.getClass(), fieldName);
                if (field == null) continue;

                field.setAccessible(true);
                Object value = field.get(source);

                if (value != null) {
                    String text = String.valueOf(value).trim();
                    if (!text.isEmpty() && !"null".equalsIgnoreCase(text)) {
                        return text;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return "";
    }

    private Field findField(Class<?> cls, String fieldName) {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSaveTask.setEnabled(!loading);
    }

    private void showError(String message) {
        tvFormError.setText(message);
        tvFormError.setVisibility(View.VISIBLE);
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}