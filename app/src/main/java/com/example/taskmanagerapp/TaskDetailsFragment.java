package com.example.taskmanagerapp;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.CreateTaskCommentResponseDto;
import com.example.taskmanagerapp.data.dto.MessageResponseDto;
import com.example.taskmanagerapp.data.dto.ProfileDto;
import com.example.taskmanagerapp.data.dto.TaskCommentDto;
import com.example.taskmanagerapp.data.dto.TaskCommentsResponseDto;
import com.example.taskmanagerapp.data.dto.TaskDetailsResponseDto;
import com.example.taskmanagerapp.data.dto.TaskDto;
import com.example.taskmanagerapp.data.dto.TaskExecutorsResponseDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.lang.reflect.Field;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TaskDetailsFragment extends Fragment {

    private static final String ARG_TASK_ID = "task_id";

    private static final int MENU_REPLY = 1;
    private static final int MENU_EDIT = 2;
    private static final int MENU_DELETE = 3;

    private int taskId;

    private ProgressBar progress;
    private TextView tvError;

    private TextView tvHeroTitle;
    private TextView tvHeroStatus;
    private TextView tvHeroPriority;
    private TextView tvHeroProject;
    private TextView tvHeroPeriod;
    private TextView tvHeroTaskId;

    private TextView tvDescription;

    private TextView tvInfoProject;
    private TextView tvInfoExecutor;
    private TextView tvInfoExecutors;
    private TextView tvInfoType;
    private TextView tvInfoPriority;
    private TextView tvInfoStatus;
    private TextView tvInfoTaskId;

    private TextView tvPlanStart;
    private TextView tvPlanEnd;
    private TextView tvPlanPeriod;
    private TextView tvDeadlineState;

    private TextView tvAuthor;
    private TextView tvCreated;
    private TextView tvUpdated;
    private TextView tvDepartment;

    private MaterialButton btnActionFiles;
  //  private MaterialButton btnActionHistory;
    private MaterialButton btnActionEdit;

    private TextView tvDiscussionTitle;
    private RecyclerView rvComments;
    private View layoutReplyPreview;
    private TextView tvReplyTarget;
    private TextView tvReplyMessage;
    private MaterialButton btnCancelReply;

    private View layoutPendingAttachment;
    private TextView tvPendingAttachment;
    private MaterialButton btnClearAttachment;

    private TextInputEditText etCommentMessage;
    private MaterialButton btnAttachComment;
    private MaterialButton btnSendComment;

    private CommentsAdapter commentsAdapter;
    private final List<CommentsAdapter.CommentItem> comments = new ArrayList<>();
    private final Gson gson = new Gson();

    private CommentsAdapter.CommentItem replyingTo;
    private CommentsAdapter.CommentItem editingComment;

    private TaskApi api;
    private Integer currentUserId = null;
    private String currentUserName = "Вы";

    private TaskDto currentTask;
    private JsonObject currentTaskResponseRaw;
    private JsonObject currentEditData;
    private List<TaskExecutorsResponseDto.UserDto> currentExecutors = new ArrayList<>();

    public static TaskDetailsFragment newInstance(int taskId) {
        TaskDetailsFragment fragment = new TaskDetailsFragment();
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
        return inflater.inflate(R.layout.fragment_task_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            taskId = getArguments().getInt(ARG_TASK_ID, 0);
        }

        api = ApiProvider.getApi(requireContext());

        progress = view.findViewById(R.id.progress);
        tvError = view.findViewById(R.id.tvError);

        tvHeroTitle = view.findViewById(R.id.tvHeroTitle);
        tvHeroStatus = view.findViewById(R.id.tvHeroStatus);
        tvHeroPriority = view.findViewById(R.id.tvHeroPriority);
        tvHeroProject = view.findViewById(R.id.tvHeroProject);
        tvHeroPeriod = view.findViewById(R.id.tvHeroPeriod);
        tvHeroTaskId = view.findViewById(R.id.tvHeroTaskId);

        tvDescription = view.findViewById(R.id.tvDescription);

        tvInfoProject = view.findViewById(R.id.tvInfoProject);
        tvInfoExecutor = view.findViewById(R.id.tvInfoExecutor);
        tvInfoExecutors = view.findViewById(R.id.tvInfoExecutors);
        tvInfoType = view.findViewById(R.id.tvInfoType);
        tvInfoPriority = view.findViewById(R.id.tvInfoPriority);
        tvInfoStatus = view.findViewById(R.id.tvInfoStatus);
        tvInfoTaskId = view.findViewById(R.id.tvInfoTaskId);

        tvPlanStart = view.findViewById(R.id.tvPlanStart);
        tvPlanEnd = view.findViewById(R.id.tvPlanEnd);
        tvPlanPeriod = view.findViewById(R.id.tvPlanPeriod);
        tvDeadlineState = view.findViewById(R.id.tvDeadlineState);

        tvAuthor = view.findViewById(R.id.tvAuthor);
        tvCreated = view.findViewById(R.id.tvCreated);
        tvUpdated = view.findViewById(R.id.tvUpdated);
        tvDepartment = view.findViewById(R.id.tvDepartment);

        btnActionFiles = view.findViewById(R.id.btnActionFiles);
        //btnActionHistory = view.findViewById(R.id.btnActionHistory);
        btnActionEdit = view.findViewById(R.id.btnActionEdit);

        tvDiscussionTitle = view.findViewById(R.id.tvDiscussionTitle);
        rvComments = view.findViewById(R.id.rvComments);
        layoutReplyPreview = view.findViewById(R.id.layoutReplyPreview);
        tvReplyTarget = view.findViewById(R.id.tvReplyTarget);
        tvReplyMessage = view.findViewById(R.id.tvReplyMessage);
        btnCancelReply = view.findViewById(R.id.btnCancelReply);

        layoutPendingAttachment = view.findViewById(R.id.layoutPendingAttachment);
        tvPendingAttachment = view.findViewById(R.id.tvPendingAttachment);
        btnClearAttachment = view.findViewById(R.id.btnClearAttachment);

        etCommentMessage = view.findViewById(R.id.etCommentMessage);
        btnAttachComment = view.findViewById(R.id.btnAttachComment);
        btnSendComment = view.findViewById(R.id.btnSendComment);

        setupActions();
        setupComments();

        if (api == null) {
            showError("API недоступен");
            return;
        }

        loadTask();
        loadTaskEditData();
        loadTaskExecutors();
        loadCurrentProfileAndComments();
    }

    private void setupActions() {
        btnActionFiles.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, FilesFragment.newInstance(taskId))
                    .addToBackStack("task_files")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Файлы задачи #" + taskId);
            }
        });

//        btnActionHistory.setOnClickListener(v ->
//                Toast.makeText(requireContext(), "Историю изменений подключим следующим этапом", Toast.LENGTH_SHORT).show()
//        );

        btnActionEdit.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, EditTaskFragment.newInstance(taskId))
                    .addToBackStack("edit_task")
                    .commit();

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Редактирование задачи");
            }
        });
    }

    private void setupComments() {
        commentsAdapter = new CommentsAdapter(new CommentsAdapter.Listener() {
            @Override
            public void onReplyClick(CommentsAdapter.CommentItem item) {
                setReplyTarget(item);
            }

            @Override
            public void onCommentLongClick(CommentsAdapter.CommentItem item, View anchor) {
                showCommentActionsMenu(item, anchor);
            }
        });

        rvComments.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvComments.setNestedScrollingEnabled(false);
        rvComments.setAdapter(commentsAdapter);

        btnCancelReply.setOnClickListener(v -> clearComposerState());

        layoutPendingAttachment.setVisibility(View.GONE);
        tvPendingAttachment.setText("");
        btnClearAttachment.setOnClickListener(v -> {
            layoutPendingAttachment.setVisibility(View.GONE);
            tvPendingAttachment.setText("");
        });

        btnAttachComment.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Файлы к комментариям подключим следующим этапом", Toast.LENGTH_SHORT).show()
        );

        btnSendComment.setOnClickListener(v -> sendComment());

        updateComposerState();
        refreshComments();
    }

    private void loadTask() {
        progress.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        api.getTask(taskId).enqueue(new Callback<TaskDetailsResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TaskDetailsResponseDto> call,
                                   @NonNull Response<TaskDetailsResponseDto> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful() || response.body() == null || response.body().unwrap() == null) {
                    showError("Ошибка загрузки: " + response.code());
                    return;
                }

                currentTask = response.body().unwrap();

                try {
                    currentTaskResponseRaw = gson.toJsonTree(response.body()).getAsJsonObject();
                } catch (Exception ignored) {
                    currentTaskResponseRaw = null;
                }

                renderTask();
            }

            @Override
            public void onFailure(@NonNull Call<TaskDetailsResponseDto> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void loadTaskEditData() {
        api.getTaskEditData(taskId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentEditData = response.body();
                    renderTask();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
            }
        });
    }

    private void loadTaskExecutors() {
        api.getTaskExecutors(taskId).enqueue(new Callback<TaskExecutorsResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TaskExecutorsResponseDto> call,
                                   @NonNull Response<TaskExecutorsResponseDto> response) {
                if (response.isSuccessful() && response.body() != null && response.body().executors != null) {
                    currentExecutors = response.body().executors;
                    renderTask();
                }
            }

            @Override
            public void onFailure(@NonNull Call<TaskExecutorsResponseDto> call, @NonNull Throwable t) {
            }
        });
    }

    private void renderTask() {
        if (currentTask == null) {
            return;
        }

        String idText = currentTask.id == null ? ("#" + taskId) : ("#" + currentTask.id);

        String title = firstNonEmpty(
                currentTask.getDisplayTitle(),
                "Задача " + idText
        );

        String description = firstNonEmpty(
                currentTask.getDisplayDescription(),
                "(описание отсутствует)"
        );

        Integer projectId = currentTask.projectId;
        Integer statusId = currentTask.statusId;
        Integer typeId = currentTask.typeId;
        Integer departmentId = currentTask.departmentId;
        Integer authorId = currentTask.userId;
        Integer priorityValue = currentTask.priority;

        String project = firstNonEmpty(
                resolveNameFromEditData("projects", projectId),
                currentTask.getDisplayProjectName(),
                "Без проекта"
        );

        String status = firstNonEmpty(
                resolveStatusName(statusId),
                currentTask.getDisplayStatusName(),
                "Без статуса"
        );

        String type = firstNonEmpty(
                resolveNameFromEditData("types", typeId),
                currentTask.getDisplayTypeName(),
                "Не указан"
        );

        String department = firstNonEmpty(
                resolveNameFromEditData("departments", departmentId),
                currentTask.getDisplayDepartmentName(),
                "—"
        );

        String author = firstNonEmpty(
                resolveNameFromEditData("users", authorId),
                currentTask.getDisplayUserName(),
                "—"
        );

        String executorsText = buildExecutorsText();
        String priorityText = mapPriority(priorityValue);

        String beginText = firstNonEmpty(formatIso(currentTask.plannedBegin), "-");
        String deadlineText = firstNonEmpty(formatIso(currentTask.deadlineAt), "-");
        String periodText = buildDates(currentTask.plannedBegin, currentTask.plannedEnd);
        String deadlineState = buildDeadlineState(currentTask.deadlineAt, isDoneStatus(statusId, status));

        String created = firstNonEmpty(formatAnyDate(currentTask.createdAt), "-");
        String updated = firstNonEmpty(formatAnyDate(currentTask.updatedAt), "-");

        String statusBg = firstNonEmpty(
                resolveStatusColor(statusId, "bg_color"),
                currentTask.status != null ? currentTask.status.bgColor : "",
                getDefaultStatusBg(statusId)
        );

        String statusText = firstNonEmpty(
                resolveStatusColor(statusId, "text_color"),
                currentTask.status != null ? currentTask.status.textColor : "",
                getDefaultStatusText(statusId)
        );

        tvHeroTitle.setText(title);
        tvHeroStatus.setText(status);
        tvHeroPriority.setText(priorityText);
        tvHeroProject.setText(project);
        tvHeroPeriod.setText(periodText);
        tvHeroTaskId.setText(idText);

        tvDescription.setText(description);

        tvInfoProject.setText(project);
        tvInfoExecutor.setText(author);
        tvInfoExecutors.setText(firstNonEmpty(executorsText, "Не назначены"));
        tvInfoType.setText(type);
        tvInfoPriority.setText(priorityText);
        tvInfoStatus.setText(status);
        tvInfoTaskId.setText(idText);

        tvPlanStart.setText(beginText);
        tvPlanEnd.setText(deadlineText);
        tvPlanPeriod.setText(periodText);
        tvDeadlineState.setText(deadlineState);

        tvAuthor.setText(author);
        tvCreated.setText(created);
        tvUpdated.setText(updated);
        tvDepartment.setText(department);

        applyChipColors(tvHeroStatus, statusBg, statusText, "#E5E7EB", "#111827");
        applyPriorityColors(tvHeroPriority, priorityValue);
        applyDeadlineStateStyle(tvDeadlineState, deadlineState);

        tvError.setVisibility(View.GONE);

        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).setToolbarTitle(title);
        }
    }

    private String resolveStatusName(Integer statusId) {
        if (statusId == null) {
            return "";
        }

        if (currentTask != null && currentTask.status != null && !TextUtils.isEmpty(currentTask.status.name)) {
            return currentTask.status.name.trim();
        }

        String fromEdit = resolveNameFromEditData("statuses", statusId);
        if (!TextUtils.isEmpty(fromEdit)) {
            return fromEdit;
        }

        if (currentTaskResponseRaw != null && currentTaskResponseRaw.has("statuses")
                && currentTaskResponseRaw.get("statuses").isJsonArray()) {
            for (JsonElement element : currentTaskResponseRaw.getAsJsonArray("statuses")) {
                if (element == null || !element.isJsonObject()) continue;

                JsonObject obj = element.getAsJsonObject();
                try {
                    if (obj.has("id") && !obj.get("id").isJsonNull()
                            && obj.get("id").getAsInt() == statusId.intValue()) {
                        if (obj.has("name") && !obj.get("name").isJsonNull()) {
                            return obj.get("name").getAsString();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }

        switch (statusId) {
            case 1:
                return "Открыто";
            case 2:
                return "В работе";
            case 3:
                return "Отклонено";
            case 4:
                return "Отложено";
            case 5:
                return "Требуется уточнение";
            case 6:
                return "Тестирование";
            case 7:
                return "Требуется доработка";
            case 8:
                return "Готово";
            case 9:
                return "Закрыто";
            case 10:
                return "Отмена";
            default:
                return "";
        }
    }

    private String buildExecutorsText() {
        if (currentExecutors == null || currentExecutors.isEmpty()) {
            return "";
        }

        List<String> names = new ArrayList<>();
        for (TaskExecutorsResponseDto.UserDto user : currentExecutors) {
            if (user != null && !TextUtils.isEmpty(user.name)) {
                names.add(user.name.trim());
            }
        }

        if (names.isEmpty()) {
            return "";
        }

        return TextUtils.join(", ", names);
    }

    private String resolveNameFromEditData(String key, Integer id) {
        if (currentEditData == null || id == null) {
            return "";
        }

        JsonObject source = extractSourceObject(currentEditData);

        if (!source.has(key) || source.get(key).isJsonNull() || !source.get(key).isJsonArray()) {
            return "";
        }

        for (JsonElement element : source.getAsJsonArray(key)) {
            if (element == null || !element.isJsonObject()) continue;

            JsonObject obj = element.getAsJsonObject();
            if (!obj.has("id") || obj.get("id").isJsonNull()) continue;

            try {
                int currentId = obj.get("id").getAsInt();
                if (currentId == id.intValue()) {
                    if (obj.has("name") && !obj.get("name").isJsonNull()) {
                        return obj.get("name").getAsString();
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return "";
    }

    private String resolveStatusColor(Integer statusId, String fieldName) {
        if (statusId == null) {
            return "";
        }

        if (currentTask != null && currentTask.status != null) {
            if ("bg_color".equals(fieldName) && !TextUtils.isEmpty(currentTask.status.bgColor)) {
                return currentTask.status.bgColor.trim();
            }
            if ("text_color".equals(fieldName) && !TextUtils.isEmpty(currentTask.status.textColor)) {
                return currentTask.status.textColor.trim();
            }
        }

        if (currentEditData != null) {
            JsonObject source = extractSourceObject(currentEditData);
            if (source.has("statuses") && source.get("statuses").isJsonArray()) {
                for (JsonElement element : source.getAsJsonArray("statuses")) {
                    if (element == null || !element.isJsonObject()) continue;

                    JsonObject obj = element.getAsJsonObject();
                    try {
                        if (obj.has("id") && !obj.get("id").isJsonNull()
                                && obj.get("id").getAsInt() == statusId.intValue()) {
                            if (obj.has(fieldName) && !obj.get(fieldName).isJsonNull()) {
                                return obj.get(fieldName).getAsString();
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        if (currentTaskResponseRaw != null && currentTaskResponseRaw.has("statuses")
                && currentTaskResponseRaw.get("statuses").isJsonArray()) {
            for (JsonElement element : currentTaskResponseRaw.getAsJsonArray("statuses")) {
                if (element == null || !element.isJsonObject()) continue;

                JsonObject obj = element.getAsJsonObject();
                try {
                    if (obj.has("id") && !obj.get("id").isJsonNull()
                            && obj.get("id").getAsInt() == statusId.intValue()) {
                        if (obj.has(fieldName) && !obj.get(fieldName).isJsonNull()) {
                            return obj.get(fieldName).getAsString();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }

        return "";
    }

    private String getDefaultStatusBg(Integer statusId) {
        if (statusId == null) return "#E5E7EB";

        switch (statusId) {
            case 1:
                return "#EAEAEA";
            case 2:
            case 7:
                return "#0000FF";
            case 3:
                return "#FF0000";
            case 4:
                return "#663300";
            case 5:
                return "#FF6600";
            case 6:
                return "#9966FF";
            case 8:
                return "#339933";
            case 9:
                return "#336699";
            case 10:
                return "#000000";
            default:
                return "#E5E7EB";
        }
    }

    private String getDefaultStatusText(Integer statusId) {
        if (statusId == null) return "#111827";
        if (statusId == 1) return "#000000";
        return "#FFFFFF";
    }

    private JsonObject extractSourceObject(JsonObject root) {
        if (root == null) return new JsonObject();
        if (root.has("data") && root.get("data").isJsonObject()) {
            return root.getAsJsonObject("data");
        }
        return root;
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

    private void applyPriorityColors(TextView tv, Integer priority) {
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

    private void applyDeadlineStateStyle(TextView tv, String state) {
        String normalized = state == null ? "" : state.toLowerCase(Locale.ROOT);

        if (normalized.contains("просроч")) {
            applyChipColors(tv, "#FEE2E2", "#991B1B", "#FEE2E2", "#991B1B");
        } else if (normalized.contains("сегодня") || normalized.contains("скоро")) {
            applyChipColors(tv, "#FEF3C7", "#92400E", "#FEF3C7", "#92400E");
        } else if (normalized.contains("заверш")) {
            applyChipColors(tv, "#DCFCE7", "#166534", "#DCFCE7", "#166534");
        } else {
            applyChipColors(tv, "#E5E7EB", "#374151", "#E5E7EB", "#374151");
        }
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
                return "СРОЧНО";
            default:
                return "Обычный";
        }
    }

    private String buildDates(String beginIso, String endIso) {
        String begin = formatIso(beginIso);
        String end = formatIso(endIso);

        if (!TextUtils.isEmpty(begin) && !TextUtils.isEmpty(end)) {
            return begin + " — " + end;
        }
        if (!TextUtils.isEmpty(begin)) {
            return "С " + begin;
        }
        if (!TextUtils.isEmpty(end)) {
            return "До " + end;
        }
        return "Даты не указаны";
    }

    private String buildDeadlineState(String endIso, boolean isDone) {
        if (isDone) {
            return "Задача завершена";
        }

        Date end = parseTaskDate(endIso);
        if (end == null) {
            return "Дедлайн не указан";
        }

        long now = System.currentTimeMillis();
        long diff = end.getTime() - now;
        long dayMs = 24L * 60L * 60L * 1000L;

        if (diff < 0) {
            long overdueDays = Math.max(1, Math.abs(diff) / dayMs);
            return "Просрочено на " + overdueDays + " д.";
        }

        if (diff <= dayMs) {
            return "Срок сегодня";
        }

        long daysLeft = Math.max(1, diff / dayMs);
        if (daysLeft <= 3) {
            return "Скоро дедлайн • " + daysLeft + " д.";
        }

        return "До дедлайна " + daysLeft + " д.";
    }

    private boolean isDoneStatus(Integer statusId, String statusName) {
        if (statusId != null) {
            if (statusId == 8 || statusId == 9 || statusId == 10) {
                return true;
            }
        }

        if (statusName == null) return false;
        String normalized = statusName.trim().toLowerCase(Locale.ROOT);
        return normalized.contains("готов")
                || normalized.contains("выполн")
                || normalized.contains("закрыт")
                || normalized.contains("отмен");
    }

    private String formatIso(String iso) {
        Date date = parseTaskDate(iso);
        if (date == null) return "";

        SimpleDateFormat out = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        return out.format(date);
    }

    private String formatAnyDate(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "";
        }

        String formatted = formatIso(raw);
        if (!TextUtils.isEmpty(formatted)) {
            return formatted;
        }

        return raw.trim();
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

    private void showCommentActionsMenu(CommentsAdapter.CommentItem item, View anchor) {
        PopupMenu popupMenu = new PopupMenu(requireContext(), anchor);
        Menu menu = popupMenu.getMenu();

        menu.add(0, MENU_REPLY, 0, "Ответить");

        if (item.mine) {
            menu.add(0, MENU_EDIT, 1, "Изменить");
            menu.add(0, MENU_DELETE, 2, "Удалить");
        }

        popupMenu.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();

            if (id == MENU_REPLY) {
                setReplyTarget(item);
                return true;
            }

            if (id == MENU_EDIT) {
                startEditComment(item);
                return true;
            }

            if (id == MENU_DELETE) {
                confirmDeleteComment(item);
                return true;
            }

            return false;
        });

        popupMenu.show();
    }

    private void startEditComment(CommentsAdapter.CommentItem item) {
        editingComment = item;
        replyingTo = null;

        etCommentMessage.setText(item.messageText);
        if (etCommentMessage.getText() != null) {
            etCommentMessage.setSelection(etCommentMessage.getText().length());
        }

        updateComposerState();
        etCommentMessage.requestFocus();
    }

    private void confirmDeleteComment(CommentsAdapter.CommentItem item) {
        if (item.commentId == null) {
            Toast.makeText(requireContext(), "Не удалось определить id комментария", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Удалить комментарий")
                .setMessage("Комментарий будет удалён окончательно. Продолжить?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> deleteComment(item.commentId))
                .show();
    }

    private void deleteComment(int commentId) {
        if (api == null) {
            Toast.makeText(requireContext(), "API недоступен", Toast.LENGTH_SHORT).show();
            return;
        }

        api.deleteTaskComment(commentId).enqueue(new Callback<MessageResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<MessageResponseDto> call,
                                   @NonNull Response<MessageResponseDto> response) {
                if (!response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Ошибка удаления: " + response.code(), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (editingComment != null && editingComment.commentId != null
                        && editingComment.commentId == commentId) {
                    clearComposerState();
                    etCommentMessage.setText("");
                }

                loadComments();
                Toast.makeText(requireContext(), "Комментарий удалён", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(@NonNull Call<MessageResponseDto> call, @NonNull Throwable t) {
                Toast.makeText(requireContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadCurrentProfileAndComments() {
        api.getProfile().enqueue(new Callback<ProfileDto>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto> call, @NonNull Response<ProfileDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ProfileDto profile = response.body();

                    currentUserId = getIntField(profile, "id");
                    String profileName = getStringField(profile, "name");
                    if (!TextUtils.isEmpty(profileName)) {
                        currentUserName = profileName;
                    }
                }

                loadComments();
            }

            @Override
            public void onFailure(@NonNull Call<ProfileDto> call, @NonNull Throwable t) {
                loadComments();
            }
        });
    }

    private void loadComments() {
        api.getTaskComments(taskId).enqueue(new Callback<TaskCommentsResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<TaskCommentsResponseDto> call,
                                   @NonNull Response<TaskCommentsResponseDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    comments.clear();
                    refreshComments();
                    return;
                }

                comments.clear();
                comments.addAll(mapComments(response.body()));
                refreshComments();
            }

            @Override
            public void onFailure(@NonNull Call<TaskCommentsResponseDto> call, @NonNull Throwable t) {
                comments.clear();
                refreshComments();
            }
        });
    }

    private List<CommentsAdapter.CommentItem> mapComments(TaskCommentsResponseDto responseDto) {
        List<CommentsAdapter.CommentItem> result = new ArrayList<>();
        List<TaskCommentDto> roots = parseRootComments(responseDto != null ? responseDto.comments : null);

        sortCommentsByDate(roots);

        for (TaskCommentDto root : roots) {
            appendCommentRecursive(root, null, 0, result);
        }

        return result;
    }

    private void sortCommentsByDate(List<TaskCommentDto> list) {
        if (list == null) return;

        Collections.sort(list, new Comparator<TaskCommentDto>() {
            @Override
            public int compare(TaskCommentDto a, TaskCommentDto b) {
                Date da = parseTaskDate(a != null ? a.createdAt : null);
                Date db = parseTaskDate(b != null ? b.createdAt : null);

                if (da != null && db != null) return da.compareTo(db);
                if (da != null) return -1;
                if (db != null) return 1;
                return 0;
            }
        });
    }

    private List<TaskCommentDto> parseRootComments(JsonElement commentsElement) {
        List<TaskCommentDto> result = new ArrayList<>();

        if (commentsElement == null || commentsElement.isJsonNull()) {
            return result;
        }

        if (commentsElement.isJsonArray()) {
            for (JsonElement item : commentsElement.getAsJsonArray()) {
                if (item != null && item.isJsonObject()) {
                    TaskCommentDto dto = gson.fromJson(item, TaskCommentDto.class);
                    if (dto != null) {
                        result.add(dto);
                    }
                }
            }
            return result;
        }

        if (commentsElement.isJsonObject()) {
            JsonObject obj = commentsElement.getAsJsonObject();
            List<String> keys = new ArrayList<>();

            for (String key : obj.keySet()) {
                keys.add(key);
            }

            Collections.sort(keys, new Comparator<String>() {
                @Override
                public int compare(String a, String b) {
                    try {
                        return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
                    } catch (Exception e) {
                        return a.compareTo(b);
                    }
                }
            });

            for (String key : keys) {
                JsonElement item = obj.get(key);
                if (item != null && item.isJsonObject()) {
                    TaskCommentDto dto = gson.fromJson(item, TaskCommentDto.class);
                    if (dto != null) {
                        result.add(dto);
                    }
                }
            }
        }

        return result;
    }

    private void appendCommentRecursive(TaskCommentDto dto,
                                        TaskCommentDto parent,
                                        int nestingLevel,
                                        List<CommentsAdapter.CommentItem> out) {
        if (dto == null) return;
        if (!TextUtils.isEmpty(dto.deletedAt)) return;

        String authorName = resolveUserName(dto.userId);
        String timeText = formatCommentTime(dto.createdAt);
        String messageText = safeText(dto.comment, "(без текста)");

        String replyAuthor = null;
        String replyText = null;

        if (parent != null) {
            replyAuthor = resolveUserName(parent.userId);
            replyText = safeText(parent.comment, "");
        }

        boolean mine = currentUserId != null
                && dto.userId != null
                && currentUserId.intValue() == dto.userId.intValue();

        out.add(new CommentsAdapter.CommentItem(
                dto.id,
                dto.userId,
                authorName,
                timeText,
                messageText,
                replyAuthor,
                replyText,
                null,
                mine,
                nestingLevel
        ));

        if (dto.childs != null) {
            sortCommentsByDate(dto.childs);
            for (TaskCommentDto child : dto.childs) {
                appendCommentRecursive(child, dto, nestingLevel + 1, out);
            }
        }
    }

    private String resolveUserName(Integer userId) {
        if (userId == null) {
            return "Пользователь";
        }

        if (currentUserId != null && currentUserId.intValue() == userId.intValue()) {
            return currentUserName;
        }

        String fromLookup = resolveNameFromEditData("users", userId);
        if (!TextUtils.isEmpty(fromLookup)) {
            return fromLookup;
        }

        return "Пользователь #" + userId;
    }

    private String formatCommentTime(String raw) {
        String formatted = formatIso(raw);
        return TextUtils.isEmpty(formatted) ? "-" : formatted;
    }

    private void sendComment() {
        if (api == null) {
            Toast.makeText(requireContext(), "API недоступен", Toast.LENGTH_SHORT).show();
            return;
        }

        String message = etCommentMessage.getText() == null
                ? ""
                : etCommentMessage.getText().toString().trim();

        if (TextUtils.isEmpty(message)) {
            Toast.makeText(requireContext(), "Напиши комментарий", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSendComment.setEnabled(false);

        if (editingComment != null && editingComment.commentId != null) {
            sendEditComment(editingComment.commentId, message);
            return;
        }

        RequestBody commentBody = RequestBody.create(MediaType.parse("text/plain"), message);

        RequestBody parentBody = null;
        if (replyingTo != null && replyingTo.commentId != null) {
            parentBody = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(replyingTo.commentId));
        }

        api.createTaskComment(taskId, commentBody, parentBody)
                .enqueue(new Callback<CreateTaskCommentResponseDto>() {
                    @Override
                    public void onResponse(@NonNull Call<CreateTaskCommentResponseDto> call,
                                           @NonNull Response<CreateTaskCommentResponseDto> response) {
                        btnSendComment.setEnabled(true);

                        if (!response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Ошибка отправки: " + response.code(), Toast.LENGTH_SHORT).show();
                            return;
                        }

                        etCommentMessage.setText("");
                        clearComposerState();
                        loadComments();
                    }

                    @Override
                    public void onFailure(@NonNull Call<CreateTaskCommentResponseDto> call,
                                          @NonNull Throwable t) {
                        btnSendComment.setEnabled(true);
                        Toast.makeText(requireContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void sendEditComment(int commentId, String message) {
        RequestBody methodBody = RequestBody.create(MediaType.parse("text/plain"), "PUT");
        RequestBody commentBody = RequestBody.create(MediaType.parse("text/plain"), message);

        api.updateTaskComment(commentId, methodBody, commentBody)
                .enqueue(new Callback<CreateTaskCommentResponseDto>() {
                    @Override
                    public void onResponse(@NonNull Call<CreateTaskCommentResponseDto> call,
                                           @NonNull Response<CreateTaskCommentResponseDto> response) {
                        btnSendComment.setEnabled(true);

                        if (!response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Ошибка изменения: " + response.code(), Toast.LENGTH_SHORT).show();
                            return;
                        }

                        etCommentMessage.setText("");
                        clearComposerState();
                        loadComments();
                        Toast.makeText(requireContext(), "Комментарий изменён", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(@NonNull Call<CreateTaskCommentResponseDto> call,
                                          @NonNull Throwable t) {
                        btnSendComment.setEnabled(true);
                        Toast.makeText(requireContext(), "Ошибка сети: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setReplyTarget(CommentsAdapter.CommentItem item) {
        replyingTo = item;
        editingComment = null;

        if (etCommentMessage.getText() != null) {
            etCommentMessage.setText("");
        }

        updateComposerState();
        etCommentMessage.requestFocus();
    }

    private void clearComposerState() {
        replyingTo = null;
        editingComment = null;
        updateComposerState();
    }

    private void updateComposerState() {
        if (editingComment != null) {
            layoutReplyPreview.setVisibility(View.VISIBLE);
            tvReplyTarget.setText("Редактирование комментария");
            tvReplyMessage.setText(editingComment.messageText);
            btnCancelReply.setText("Отменить");
            btnSendComment.setText("Сохранить");
            return;
        }

        if (replyingTo != null) {
            layoutReplyPreview.setVisibility(View.VISIBLE);
            tvReplyTarget.setText("Ответ для: " + replyingTo.authorName);
            tvReplyMessage.setText(replyingTo.messageText);
            btnCancelReply.setText("Отменить ответ");
            btnSendComment.setText("Опубликовать");
            return;
        }

        layoutReplyPreview.setVisibility(View.GONE);
        tvReplyTarget.setText("");
        tvReplyMessage.setText("");
        btnCancelReply.setText("Отменить");
        btnSendComment.setText("Опубликовать");
    }

    private void refreshComments() {
        commentsAdapter.setItems(comments);
        tvDiscussionTitle.setText("Обсуждение задачи • " + comments.size());
    }

    private String firstNonEmpty(String... values) {
        if (values == null) return "";

        for (String value : values) {
            if (!TextUtils.isEmpty(value) && !"null".equalsIgnoreCase(value.trim())) {
                return value.trim();
            }
        }

        return "";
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

    private Integer getIntField(Object source, String... fieldNames) {
        if (source == null || fieldNames == null) return null;

        for (String fieldName : fieldNames) {
            try {
                Field field = findField(source.getClass(), fieldName);
                if (field == null) continue;

                field.setAccessible(true);
                Object value = field.get(source);

                if (value instanceof Number) {
                    return ((Number) value).intValue();
                }

                if (value != null) {
                    return Integer.parseInt(String.valueOf(value).trim());
                }
            } catch (Exception ignored) {
            }
        }

        return null;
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

    private String safeText(String value, String fallback) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}