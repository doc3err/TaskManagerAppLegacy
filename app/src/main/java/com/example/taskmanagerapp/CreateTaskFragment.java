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
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateTaskFragment extends Fragment {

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
    private MaterialAutoCompleteTextView actType;
    private MaterialAutoCompleteTextView actProject;
    private MaterialAutoCompleteTextView actDepartment;

    private TextView tvExecutorsSummary;
    private MaterialButton btnPickExecutors;

    private TextInputEditText etDeadlineAt;
    private TextInputEditText etPlannedBegin;
    private TextInputEditText etPlannedEnd;
    private TextInputEditText etParentId;

    private MaterialButton btnCreateTask;

    private TaskApi api;

    private final List<OptionItem> types = new ArrayList<>();
    private final List<OptionItem> projects = new ArrayList<>();
    private final List<OptionItem> departments = new ArrayList<>();
    private final List<OptionItem> users = new ArrayList<>();

    private final List<Integer> selectedExecutorIds = new ArrayList<>();

    private OptionItem selectedType;
    private OptionItem selectedProject;
    private OptionItem selectedDepartment;

    private int selectedPriorityValue = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_create_task, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        progress = view.findViewById(R.id.progress);
        tvFormError = view.findViewById(R.id.tvFormError);

        etDescription = view.findViewById(R.id.etDescription);
        actPriority = view.findViewById(R.id.actPriority);
        actType = view.findViewById(R.id.actType);
        actProject = view.findViewById(R.id.actProject);
        actDepartment = view.findViewById(R.id.actDepartment);

        tvExecutorsSummary = view.findViewById(R.id.tvExecutorsSummary);
        btnPickExecutors = view.findViewById(R.id.btnPickExecutors);

        etDeadlineAt = view.findViewById(R.id.etDeadlineAt);
        etPlannedBegin = view.findViewById(R.id.etPlannedBegin);
        etPlannedEnd = view.findViewById(R.id.etPlannedEnd);
        //  etParentId = view.findViewById(R.id.etParentId);

        btnCreateTask = view.findViewById(R.id.btnCreateTask);

        api = ApiProvider.getApi(requireContext());
        if (api == null) {
            showError("API недоступен");
            return;
        }

        setupPriorityDropdown();
        setupDateFields();
        setupButtons();
        loadReferenceData();
    }

    private void setupButtons() {
        btnPickExecutors.setOnClickListener(v -> showExecutorsDialog());
        btnCreateTask.setOnClickListener(v -> createTask());
    }

    private void setupPriorityDropdown() {
        List<String> priorityNames = new ArrayList<>();
        priorityNames.add("Обычный");
        priorityNames.add("Средний");
        priorityNames.add("Высокий");
        priorityNames.add("Срочно");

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

    private void loadReferenceData() {
        showLoading(true);
        tvFormError.setVisibility(View.GONE);

        api.getTasks().enqueue(new Callback<TasksResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TasksResponseDto> call,
                                   @NonNull Response<TasksResponseDto> response) {
                int referenceTaskId = 10;

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().tasks != null
                        && response.body().tasks.data != null
                        && !response.body().tasks.data.isEmpty()) {

                    TaskDto firstTask = response.body().tasks.data.get(0);
                    if (firstTask != null && firstTask.id != null) {
                        referenceTaskId = firstTask.id;
                    }
                }

                requestEditData(referenceTaskId, true);
            }

            @Override
            public void onFailure(@NonNull Call<TasksResponseDto> call, @NonNull Throwable t) {
                requestEditData(10, false);
            }
        });
    }

    private void requestEditData(int taskId, boolean allowFallbackToTen) {
        api.getTaskEditData(taskId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    if (allowFallbackToTen && taskId != 10) {
                        requestEditData(10, false);
                        return;
                    }
                    showLoading(false);
                    showError("Не удалось загрузить справочники для формы");
                    return;
                }

                parseEditData(response.body());
                setupDynamicDropdowns();
                updateExecutorsSummary();
                showLoading(false);
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                if (allowFallbackToTen && taskId != 10) {
                    requestEditData(10, false);
                    return;
                }
                showLoading(false);
                showError("Ошибка загрузки справочников: " + t.getMessage());
            }
        });
    }

    private void parseEditData(JsonObject root) {
        types.clear();
        projects.clear();
        departments.clear();
        users.clear();

        parseOptionArray(root, "types", types);
        parseOptionArray(root, "projects", projects);
        parseOptionArray(root, "departments", departments);
        parseOptionArray(root, "users", users);
    }

    private void parseOptionArray(JsonObject root, String key, List<OptionItem> target) {
        if (root == null || !root.has(key) || root.get(key).isJsonNull()) {
            return;
        }

        for (JsonElement element : root.getAsJsonArray(key)) {
            if (element == null || !element.isJsonObject()) continue;

            JsonObject obj = element.getAsJsonObject();

            int id = obj.has("id") && !obj.get("id").isJsonNull()
                    ? obj.get("id").getAsInt()
                    : 0;

            String name = obj.has("name") && !obj.get("name").isJsonNull()
                    ? obj.get("name").getAsString()
                    : ("ID " + id);

            if (id > 0) {
                target.add(new OptionItem(id, name));
            }
        }
    }

    private void setupDynamicDropdowns() {
        setupOptionDropdown(actType, types, item -> selectedType = item);
        setupOptionDropdown(actProject, projects, item -> selectedProject = item);
        setupOptionDropdown(actDepartment, departments, item -> selectedDepartment = item);
    }

    private interface OnOptionSelectedListener {
        void onSelected(OptionItem item);
    }

    private void setupOptionDropdown(MaterialAutoCompleteTextView view,
                                     List<OptionItem> source,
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

        if (!source.isEmpty()) {
            view.setText(source.get(0).name, false);
            listener.onSelected(source.get(0));
        }

        view.setOnItemClickListener((parent, itemView, position, id) -> {
            if (position >= 0 && position < source.size()) {
                listener.onSelected(source.get(position));
            }
        });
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
            tvExecutorsSummary.setText("Исполнители не выбраны");
        } else {
            tvExecutorsSummary.setText(TextUtils.join(", ", names));
        }
    }

    private void createTask() {
        String description = getText(etDescription);
        String deadlineAt = getText(etDeadlineAt);
        String plannedBegin = getText(etPlannedBegin);
        String plannedEnd = getText(etPlannedEnd);
        String parentIdText = getText(etParentId);

        if (TextUtils.isEmpty(description)) {
            Toast.makeText(requireContext(), "Введите описание задачи", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedType == null) {
            Toast.makeText(requireContext(), "Выберите тип задачи", Toast.LENGTH_SHORT).show();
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

        if (selectedExecutorIds.isEmpty()) {
            Toast.makeText(requireContext(), "Выберите хотя бы одного исполнителя", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(deadlineAt)) {
            Toast.makeText(requireContext(), "Укажите дедлайн", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(plannedBegin)) {
            Toast.makeText(requireContext(), "Укажите плановое начало", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(plannedEnd)) {
            Toast.makeText(requireContext(), "Укажите плановое окончание", Toast.LENGTH_SHORT).show();
            return;
        }

        Date deadlineDate = parseLocalDateTime(deadlineAt);
        Date beginDate = parseLocalDateTime(plannedBegin);
        Date endDate = parseLocalDateTime(plannedEnd);

        if (deadlineDate == null || beginDate == null || endDate == null) {
            Toast.makeText(requireContext(), "Проверь формат дат", Toast.LENGTH_SHORT).show();
            return;
        }

        if (deadlineDate.before(new Date())) {
            Toast.makeText(requireContext(), "Дедлайн должен быть позже текущего времени", Toast.LENGTH_SHORT).show();
            return;
        }

        if (endDate.before(beginDate)) {
            Toast.makeText(requireContext(), "Плановое окончание не может быть раньше начала", Toast.LENGTH_SHORT).show();
            return;
        }

        int parentId = 0;
        if (!TextUtils.isEmpty(parentIdText)) {
            try {
                parentId = Integer.parseInt(parentIdText);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Parent ID должен быть числом", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        RequestBody descriptionBody = plain(description);
        RequestBody priorityBody = plain(String.valueOf(selectedPriorityValue));
        RequestBody typeIdBody = plain(String.valueOf(selectedType.id));
        RequestBody projectIdBody = plain(String.valueOf(selectedProject.id));
        RequestBody departmentIdBody = plain(String.valueOf(selectedDepartment.id));
        RequestBody deadlineBody = plain(deadlineAt);
        RequestBody plannedBeginBody = plain(plannedBegin);
        RequestBody plannedEndBody = plain(plannedEnd);
        RequestBody parentIdBody = plain(String.valueOf(parentId));

        List<MultipartBody.Part> executorsParts = new ArrayList<>();
        for (Integer executorId : selectedExecutorIds) {
            executorsParts.add(
                    MultipartBody.Part.createFormData("executors[]", String.valueOf(executorId))
            );
        }

        btnCreateTask.setEnabled(false);
        tvFormError.setVisibility(View.GONE);

        api.createTask(
                descriptionBody,
                priorityBody,
                typeIdBody,
                projectIdBody,
                departmentIdBody,
                deadlineBody,
                plannedBeginBody,
                plannedEndBody,
                parentIdBody,
                executorsParts
        ).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    btnCreateTask.setEnabled(true);

                    String errorText = "Ошибка создания: " + response.code();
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
                    return;
                }

                Integer newTaskId = extractCreatedTaskId(response.body());
                if (newTaskId == null || newTaskId <= 0) {
                    btnCreateTask.setEnabled(true);
                    showError("Сервер не вернул id созданной задачи");
                    return;
                }

                updateCreatedTask(
                        newTaskId,
                        description,
                        deadlineAt,
                        plannedBegin,
                        plannedEnd
                );
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                btnCreateTask.setEnabled(true);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void updateCreatedTask(int taskId,
                                   String description,
                                   String deadlineAt,
                                   String plannedBegin,
                                   String plannedEnd) {
        try {
            JsonObject json = new JsonObject();
            json.addProperty("description", description);
            json.addProperty("project_id", selectedProject.id);
            json.addProperty("department_id", selectedDepartment.id);
            json.addProperty("type_id", selectedType.id);

            JsonArray executors = new JsonArray();
            for (Integer id : selectedExecutorIds) {
                executors.add(id);
            }
            json.add("executors", executors);

            JsonArray viewers = new JsonArray();
            for (Integer id : selectedExecutorIds) {
                viewers.add(id);
            }
            json.add("viewers", viewers);

            json.addProperty("deadline_at", deadlineAt);
            json.addProperty("planned_begin", plannedBegin);
            json.addProperty("planned_end", plannedEnd);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json; charset=utf-8")
            );

            api.updateTask(taskId, body).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call,
                                       @NonNull Response<JsonObject> response) {
                    if (!response.isSuccessful()) {
                        btnCreateTask.setEnabled(true);

                        String errorText = "Задача создалась, но не заполнилась: " + response.code();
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
                        return;
                    }

                    updateCreatedTaskPriority(taskId);
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                    btnCreateTask.setEnabled(true);
                    showError("Задача создалась, но не обновилась: " + t.getMessage());
                }
            });

        } catch (Exception e) {
            btnCreateTask.setEnabled(true);
            showError("Ошибка подготовки обновления: " + e.getMessage());
        }
    }

    private void updateCreatedTaskPriority(int taskId) {
        JsonObject priorityJson = new JsonObject();
        priorityJson.addProperty("priority", selectedPriorityValue);
        priorityJson.addProperty("comment_priority", "Изменено через мобильное приложение");

        RequestBody body = RequestBody.create(
                priorityJson.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        api.updateTaskPriority(taskId, body).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call,
                                   @NonNull Response<JsonObject> response) {
                btnCreateTask.setEnabled(true);

                if (!response.isSuccessful()) {
                    String errorText = "Задача создана, но приоритет не обновился: " + response.code();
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
                    return;
                }

                Toast.makeText(requireContext(), "Задача создана", Toast.LENGTH_SHORT).show();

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
                btnCreateTask.setEnabled(true);
                showError("Задача создана, но приоритет не обновился: " + t.getMessage());
            }
        });
    }

    private Integer extractCreatedTaskId(JsonObject body) {
        try {
            if (body.has("task") && body.get("task").isJsonObject()) {
                JsonObject task = body.getAsJsonObject("task");
                if (task.has("id") && !task.get("id").isJsonNull()) {
                    return task.get("id").getAsInt();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private RequestBody plain(String value) {
        return RequestBody.create(MediaType.parse("text/plain"), value);
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private Date parseLocalDateTime(String value) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnCreateTask.setEnabled(!loading);
    }

    private void showError(String message) {
        tvFormError.setText(message);
        tvFormError.setVisibility(View.VISIBLE);
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}