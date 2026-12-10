package com.example.taskmanagerapp;

import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FilesFragment extends Fragment {

    private static final String ARG_TASK_ID = "task_id";

    private enum FilterMode {
        ALL,
        DOCS,
        IMAGES,
        ARCHIVES,
        OTHER,
        RECENT
    }

    private ProgressBar progress;
    private TextView tvError;
    private TextView tvSummary;
    private TextView tvTotalFiles;
    private TextView tvRecentFiles;
    private TextView tvLinkedTasks;
    private TextView tvCurrentTask;

    private TextInputEditText etFileSearch;
    private TextInputEditText etTaskId;
    private MaterialButton btnFilesReset;
    private MaterialButton btnLoadFiles;
    private MaterialButton btnUploadFiles;
    private TabLayout tabFiles;

    private RecyclerView rvFiles;
    private FilesAdapter adapter;

    private final List<FilesAdapter.FileItem> allFiles = new ArrayList<>();
    private FilterMode currentMode = FilterMode.ALL;
    private String currentQuery = "";

    private TaskApi api;
    private int currentTaskId = 0;
    private boolean fixedTaskMode = false;

    private final ActivityResultLauncher<String[]> pickFilesLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris == null || uris.isEmpty()) {
                    return;
                }

                if (currentTaskId <= 0) {
                    Toast.makeText(requireContext(), "Сначала укажи ID задачи", Toast.LENGTH_SHORT).show();
                    return;
                }

                uploadSelectedFiles(uris);
            });

    public static FilesFragment newInstance(int taskId) {
        FilesFragment fragment = new FilesFragment();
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
        return inflater.inflate(R.layout.fragment_files, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        api = ApiProvider.getApi(requireContext());

        progress = view.findViewById(R.id.progressFiles);
        tvError = view.findViewById(R.id.tvErrorFiles);
        tvSummary = view.findViewById(R.id.tvFilesSummary);
        tvTotalFiles = view.findViewById(R.id.tvTotalFiles);
        tvRecentFiles = view.findViewById(R.id.tvRecentFiles);
        tvLinkedTasks = view.findViewById(R.id.tvLinkedTasks);
        tvCurrentTask = view.findViewById(R.id.tvCurrentTask);

        etFileSearch = view.findViewById(R.id.etFileSearch);
        etTaskId = view.findViewById(R.id.etTaskId);
        btnFilesReset = view.findViewById(R.id.btnFilesReset);
        btnLoadFiles = view.findViewById(R.id.btnLoadFiles);
        btnUploadFiles = view.findViewById(R.id.btnUploadFiles);
        tabFiles = view.findViewById(R.id.tabFiles);

        rvFiles = view.findViewById(R.id.rvFiles);
        rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new FilesAdapter(new FilesAdapter.Listener() {
            @Override
            public void onActionClick(FilesAdapter.FileItem item) {
                if (item == null) return;

                if (item.isDeleted) {
                    restoreFile(item);
                } else {
                    deleteFile(item);
                }
            }

            @Override
            public void onTaskClick(FilesAdapter.FileItem item) {
                if (item == null || item.taskId == null) {
                    Toast.makeText(requireContext(), "У файла нет привязки к задаче", Toast.LENGTH_SHORT).show();
                    return;
                }

                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, TaskDetailsFragment.newInstance(item.taskId))
                        .addToBackStack("task_details")
                        .commit();

                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).setToolbarTitle("Задача #" + item.taskId);
                }
            }

            @Override
            public void onInfoClick(FilesAdapter.FileItem item) {
                if (item != null) {
                    showFileInfo(item);
                }
            }
        });

        rvFiles.setAdapter(adapter);

        setupTabs();
        setupListeners();
        initModeAndLoad();
    }

    private void setupListeners() {
        btnFilesReset.setOnClickListener(v -> resetFilters());

        btnLoadFiles.setOnClickListener(v -> {
            int enteredId = parseTaskIdInput();
            if (enteredId <= 0) {
                Toast.makeText(requireContext(), "Введите корректный ID задачи", Toast.LENGTH_SHORT).show();
                return;
            }

            currentTaskId = enteredId;
            fixedTaskMode = false;
            updateTaskHeader();
            loadTaskFiles();
        });

        btnUploadFiles.setOnClickListener(v -> {
            int enteredId = currentTaskId;

            if (!fixedTaskMode) {
                enteredId = parseTaskIdInput();
            }

            if (enteredId <= 0) {
                Toast.makeText(requireContext(), "Сначала укажи ID задачи", Toast.LENGTH_SHORT).show();
                return;
            }

            currentTaskId = enteredId;
            pickFilesLauncher.launch(new String[]{"*/*"});
        });

        etFileSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s == null ? "" : s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void initModeAndLoad() {
        if (getArguments() != null) {
            currentTaskId = getArguments().getInt(ARG_TASK_ID, 0);
        }

        fixedTaskMode = currentTaskId > 0;

        if (fixedTaskMode) {
            etTaskId.setText(String.valueOf(currentTaskId));
            etTaskId.setEnabled(false);
            btnLoadFiles.setVisibility(View.GONE);

            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).setToolbarTitle("Файлы задачи #" + currentTaskId);
            }

            updateTaskHeader();
            loadTaskFiles();
        } else {
            etTaskId.setEnabled(true);
            btnLoadFiles.setVisibility(View.VISIBLE);
            updateTaskHeader();
            updateSummary(new ArrayList<>());
            adapter.setItems(new ArrayList<>());
        }
    }

    private void setupTabs() {
        tabFiles.removeAllTabs();

        tabFiles.addTab(tabFiles.newTab().setText("Все"));
        tabFiles.addTab(tabFiles.newTab().setText("Документы"));
        tabFiles.addTab(tabFiles.newTab().setText("Изображения"));
        tabFiles.addTab(tabFiles.newTab().setText("Архивы"));
        tabFiles.addTab(tabFiles.newTab().setText("Прочее"));
        tabFiles.addTab(tabFiles.newTab().setText("Недавние"));

        tabFiles.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();

                switch (position) {
                    case 1:
                        currentMode = FilterMode.DOCS;
                        break;
                    case 2:
                        currentMode = FilterMode.IMAGES;
                        break;
                    case 3:
                        currentMode = FilterMode.ARCHIVES;
                        break;
                    case 4:
                        currentMode = FilterMode.OTHER;
                        break;
                    case 5:
                        currentMode = FilterMode.RECENT;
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
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void loadTaskFiles() {
        if (api == null) {
            showError("API недоступен");
            return;
        }

        if (currentTaskId <= 0) {
            showError("Не указан ID задачи");
            return;
        }

        progress.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        api.getTaskFiles(currentTaskId).enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(@NonNull Call<JsonElement> call,
                                   @NonNull Response<JsonElement> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful()) {
                    allFiles.clear();
                    adapter.setItems(new ArrayList<>());
                    updateSummary(new ArrayList<>());
                    showError("Ошибка загрузки файлов: " + response.code());
                    return;
                }

                allFiles.clear();

                JsonElement body = response.body();
                if (body != null && !body.isJsonNull()) {
                    allFiles.addAll(parseFiles(body));
                }

                updateTaskHeader();
                applyFilters();
            }

            @Override
            public void onFailure(@NonNull Call<JsonElement> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                allFiles.clear();
                adapter.setItems(new ArrayList<>());
                updateSummary(new ArrayList<>());
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private List<FilesAdapter.FileItem> parseFiles(JsonElement root) {
        List<FilesAdapter.FileItem> result = new ArrayList<>();

        if (root == null || root.isJsonNull()) {
            return result;
        }

        if (root.isJsonArray()) {
            JsonArray array = root.getAsJsonArray();
            for (JsonElement element : array) {
                if (element != null && element.isJsonObject()) {
                    FilesAdapter.FileItem item = parseSingleFile(element.getAsJsonObject());
                    if (item != null) {
                        result.add(item);
                    }
                }
            }
            return result;
        }

        if (root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            for (String key : object.keySet()) {
                JsonElement element = object.get(key);
                if (element != null && element.isJsonObject()) {
                    FilesAdapter.FileItem item = parseSingleFile(element.getAsJsonObject());
                    if (item != null) {
                        result.add(item);
                    }
                }
            }
        }

        return result;
    }

    private FilesAdapter.FileItem parseSingleFile(JsonObject obj) {
        if (obj == null) {
            return null;
        }

        int fileId = getInt(obj, "id");
        int userId = getInt(obj, "user_id");
        String path = getString(obj, "path");
        String name = getString(obj, "name");
        long size = getLong(obj, "size");
        String mime = getString(obj, "mime");
        String createdAt = getString(obj, "created_at");
        String deletedAt = getString(obj, "deleted_at");

        JsonObject pivot = obj.has("pivot") && obj.get("pivot").isJsonObject()
                ? obj.getAsJsonObject("pivot")
                : null;

        int fileableId = pivot != null ? getInt(pivot, "id") : 0;
        int taskId = pivot != null ? getInt(pivot, "fileable_id") : currentTaskId;
        int pivotUserId = pivot != null ? getInt(pivot, "user_id") : userId;
        String pivotDeletedAt = pivot != null ? getString(pivot, "deleted_at") : "";

        boolean isDeleted = !TextUtils.isEmpty(pivotDeletedAt) || !TextUtils.isEmpty(deletedAt);

        FilesAdapter.FileCategory category = resolveCategory(name, mime);

        return new FilesAdapter.FileItem(
                fileId,
                fileableId,
                taskId > 0 ? taskId : null,
                safeText(name, "Файл"),
                detectFileType(name, mime),
                formatFileSize(size),
                formatApiDate(createdAt),
                "Пользователь #" + (pivotUserId > 0 ? pivotUserId : userId),
                buildDescription(path, mime),
                taskId > 0 ? ("Задача #" + taskId) : "Не привязан",
                mime,
                path,
                category,
                isRecentDate(createdAt),
                isDeleted
        );
    }

    private void uploadSelectedFiles(List<Uri> uris) {
        if (api == null) {
            showError("API недоступен");
            return;
        }

        if (currentTaskId <= 0) {
            showError("Не указан ID задачи");
            return;
        }

        try {
            List<MultipartBody.Part> parts = new ArrayList<>();

            for (Uri uri : uris) {
                MultipartBody.Part part = buildFilePart(requireContext(), uri);
                if (part != null) {
                    parts.add(part);
                }
            }

            if (parts.isEmpty()) {
                Toast.makeText(requireContext(), "Не удалось подготовить файлы", Toast.LENGTH_SHORT).show();
                return;
            }

            progress.setVisibility(View.VISIBLE);
            tvError.setVisibility(View.GONE);

            api.uploadTaskFiles(currentTaskId, parts).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call,
                                       @NonNull Response<JsonObject> response) {
                    progress.setVisibility(View.GONE);

                    if (!response.isSuccessful()) {
                        showError("Ошибка загрузки файлов: " + response.code());
                        return;
                    }

                    Toast.makeText(requireContext(), "Файлы загружены", Toast.LENGTH_SHORT).show();
                    loadTaskFiles();
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                    progress.setVisibility(View.GONE);
                    showError("Ошибка сети: " + t.getMessage());
                }
            });

        } catch (Exception e) {
            showError("Ошибка подготовки файлов: " + e.getMessage());
        }
    }

    private void deleteFile(FilesAdapter.FileItem item) {
        if (item == null || item.fileableId <= 0) {
            Toast.makeText(requireContext(), "Не удалось определить связь файла", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Удалить файл")
                .setMessage("Файл будет удалён из задачи. Продолжить?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> performDeleteFile(item))
                .show();
    }

    private void performDeleteFile(FilesAdapter.FileItem item) {
        if (api == null) {
            showError("API недоступен");
            return;
        }

        if (currentTaskId <= 0) {
            showError("Не указан ID задачи");
            return;
        }

        progress.setVisibility(View.VISIBLE);

        api.deleteTaskFile(currentTaskId, item.fileableId).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call,
                                   @NonNull Response<ResponseBody> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful()) {
                    showError("Ошибка удаления файла: " + response.code());
                    return;
                }

                Toast.makeText(requireContext(), "Файл удалён", Toast.LENGTH_SHORT).show();
                loadTaskFiles();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void restoreFile(FilesAdapter.FileItem item) {
        if (api == null) {
            showError("API недоступен");
            return;
        }

        if (currentTaskId <= 0) {
            showError("Не указан ID задачи");
            return;
        }

        if (item == null || item.fileableId <= 0) {
            Toast.makeText(requireContext(), "Не удалось определить связь файла", Toast.LENGTH_SHORT).show();
            return;
        }

        progress.setVisibility(View.VISIBLE);

        api.restoreTaskFile(currentTaskId, item.fileableId).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call,
                                   @NonNull Response<ResponseBody> response) {
                progress.setVisibility(View.GONE);

                if (!response.isSuccessful()) {
                    showError("Ошибка восстановления файла: " + response.code());
                    return;
                }

                Toast.makeText(requireContext(), "Файл восстановлен", Toast.LENGTH_SHORT).show();
                loadTaskFiles();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                progress.setVisibility(View.GONE);
                showError("Ошибка сети: " + t.getMessage());
            }
        });
    }

    private void showFileInfo(FilesAdapter.FileItem item) {
        String message =
                "Имя: " + item.fileName + "\n\n" +
                        "Тип: " + item.fileType + "\n" +
                        "MIME: " + safeText(item.mime, "—") + "\n" +
                        "Размер: " + item.fileSize + "\n" +
                        "Дата: " + item.fileDate + "\n" +
                        "Путь: " + safeText(item.path, "—") + "\n" +
                        "ID файла: " + item.fileId + "\n" +
                        "ID связи: " + item.fileableId + "\n" +
                        "Задача: " + safeText(item.taskTitle, "—");

        new AlertDialog.Builder(requireContext())
                .setTitle("Информация о файле")
                .setMessage(message)
                .setPositiveButton("Ок", null)
                .show();
    }

    private void applyFilters() {
        List<FilesAdapter.FileItem> filtered = new ArrayList<>();

        for (FilesAdapter.FileItem item : allFiles) {
            if (!matchesMode(item)) {
                continue;
            }

            if (!matchesQuery(item, currentQuery)) {
                continue;
            }

            filtered.add(item);
        }

        adapter.setItems(filtered);
        updateSummary(filtered);

        if (filtered.isEmpty()) {
            tvError.setText("По текущим фильтрам файлы не найдены.");
            tvError.setVisibility(View.VISIBLE);
        } else {
            tvError.setVisibility(View.GONE);
        }
    }

    private void updateSummary(List<FilesAdapter.FileItem> filtered) {
        int total = allFiles.size();
        int recent = 0;
        int linked = 0;

        for (FilesAdapter.FileItem item : allFiles) {
            if (item.isRecent) {
                recent++;
            }
            if (item.taskId != null) {
                linked++;
            }
        }

        tvTotalFiles.setText(String.valueOf(total));
        tvRecentFiles.setText(String.valueOf(recent));
        tvLinkedTasks.setText(String.valueOf(linked));
        tvSummary.setText("Режим: " + getModeTitle(currentMode) + " • Найдено файлов: " + filtered.size());
    }

    private void updateTaskHeader() {
        if (currentTaskId > 0) {
            tvCurrentTask.setText("Текущая задача: #" + currentTaskId);
        } else {
            tvCurrentTask.setText("Текущая задача: не выбрана");
        }
    }

    private boolean matchesMode(FilesAdapter.FileItem item) {
        switch (currentMode) {
            case DOCS:
                return item.category == FilesAdapter.FileCategory.DOCUMENT;

            case IMAGES:
                return item.category == FilesAdapter.FileCategory.IMAGE;

            case ARCHIVES:
                return item.category == FilesAdapter.FileCategory.ARCHIVE;

            case OTHER:
                return item.category == FilesAdapter.FileCategory.OTHER;

            case RECENT:
                return item.isRecent;

            case ALL:
            default:
                return true;
        }
    }

    private boolean matchesQuery(FilesAdapter.FileItem item, String query) {
        if (TextUtils.isEmpty(query)) {
            return true;
        }

        String q = query.toLowerCase(Locale.ROOT);

        return safe(item.fileName).contains(q)
                || safe(item.taskTitle).contains(q)
                || safe(item.author).contains(q)
                || safe(item.fileType).contains(q)
                || safe(item.description).contains(q)
                || safe(item.path).contains(q)
                || safe(item.mime).contains(q);
    }

    private String safe(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private void resetFilters() {
        currentMode = FilterMode.ALL;
        currentQuery = "";

        if (etFileSearch.getText() != null) {
            etFileSearch.setText("");
        }

        TabLayout.Tab firstTab = tabFiles.getTabAt(0);
        if (firstTab != null) {
            firstTab.select();
        }

        applyFilters();
    }

    private String getModeTitle(FilterMode mode) {
        switch (mode) {
            case DOCS:
                return "Документы";
            case IMAGES:
                return "Изображения";
            case ARCHIVES:
                return "Архивы";
            case OTHER:
                return "Прочее";
            case RECENT:
                return "Недавние";
            case ALL:
            default:
                return "Все";
        }
    }

    private int parseTaskIdInput() {
        String text = etTaskId.getText() == null ? "" : etTaskId.getText().toString().trim();

        if (TextUtils.isEmpty(text)) {
            return 0;
        }

        try {
            return Integer.parseInt(text);
        } catch (Exception e) {
            return 0;
        }
    }

    private MultipartBody.Part buildFilePart(Context context, Uri uri) throws Exception {
        String fileName = getFileName(context, uri);
        if (TextUtils.isEmpty(fileName)) {
            fileName = "upload_file";
        }

        String mimeType = context.getContentResolver().getType(uri);
        if (TextUtils.isEmpty(mimeType)) {
            mimeType = "application/octet-stream";
        }

        InputStream inputStream = context.getContentResolver().openInputStream(uri);
        if (inputStream == null) {
            return null;
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[8192];
        int nRead;

        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }

        buffer.flush();
        inputStream.close();

        RequestBody requestBody = RequestBody.create(
                buffer.toByteArray(),
                MediaType.parse(mimeType)
        );

        return MultipartBody.Part.createFormData("files[]", fileName, requestBody);
    }

    private String getFileName(Context context, Uri uri) {
        String result = null;

        if ("content".equals(uri.getScheme())) {
            android.database.Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) {
                        result = cursor.getString(index);
                    }
                }
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }

        if (result == null) {
            result = uri.getLastPathSegment();
        }

        return result;
    }

    private FilesAdapter.FileCategory resolveCategory(String name, String mime) {
        String lowerName = safeText(name, "").toLowerCase(Locale.ROOT);
        String lowerMime = safeText(mime, "").toLowerCase(Locale.ROOT);

        if (lowerMime.startsWith("image/")
                || lowerName.endsWith(".png")
                || lowerName.endsWith(".jpg")
                || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".webp")
                || lowerName.endsWith(".gif")) {
            return FilesAdapter.FileCategory.IMAGE;
        }

        if (lowerName.endsWith(".zip")
                || lowerName.endsWith(".rar")
                || lowerName.endsWith(".7z")
                || lowerName.endsWith(".tar")
                || lowerName.endsWith(".gz")
                || lowerMime.contains("zip")
                || lowerMime.contains("rar")
                || lowerMime.contains("compressed")) {
            return FilesAdapter.FileCategory.ARCHIVE;
        }

        if (lowerName.endsWith(".pdf")
                || lowerName.endsWith(".doc")
                || lowerName.endsWith(".docx")
                || lowerName.endsWith(".xls")
                || lowerName.endsWith(".xlsx")
                || lowerName.endsWith(".txt")
                || lowerName.endsWith(".json")
                || lowerName.endsWith(".csv")
                || lowerName.endsWith(".ppt")
                || lowerName.endsWith(".pptx")) {
            return FilesAdapter.FileCategory.DOCUMENT;
        }

        return FilesAdapter.FileCategory.OTHER;
    }

    private String detectFileType(String name, String mime) {
        String lowerName = safeText(name, "").toLowerCase(Locale.ROOT);

        int dot = lowerName.lastIndexOf('.');
        if (dot >= 0 && dot < lowerName.length() - 1) {
            return lowerName.substring(dot + 1).toUpperCase(Locale.ROOT);
        }

        if (!TextUtils.isEmpty(mime)) {
            return mime.toUpperCase(Locale.ROOT);
        }

        return "FILE";
    }

    private String buildDescription(String path, String mime) {
        return "Путь: " + safeText(path, "—") + " • MIME: " + safeText(mime, "—");
    }

    private String formatFileSize(long bytes) {
        if (bytes <= 0) {
            return "0 Б";
        }

        if (bytes < 1024) {
            return bytes + " Б";
        }

        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.getDefault(), "%.1f КБ", kb);
        }

        double mb = kb / 1024.0;
        if (mb < 1024) {
            return String.format(Locale.getDefault(), "%.1f МБ", mb);
        }

        double gb = mb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f ГБ", gb);
    }

    private String formatApiDate(String value) {
        if (TextUtils.isEmpty(value)) {
            return "—";
        }

        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat input = new SimpleDateFormat(pattern, Locale.US);
                input.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date date = input.parse(value);
                if (date != null) {
                    return new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(date);
                }
            } catch (ParseException ignored) {
            }
        }

        return value;
    }

    private boolean isRecentDate(String value) {
        if (TextUtils.isEmpty(value)) {
            return false;
        }

        String[] patterns = new String[]{
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat input = new SimpleDateFormat(pattern, Locale.US);
                input.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date date = input.parse(value);
                if (date == null) {
                    continue;
                }

                long diff = Math.abs(System.currentTimeMillis() - date.getTime());
                long threeDays = 3L * 24L * 60L * 60L * 1000L;
                return diff <= threeDays;
            } catch (Exception ignored) {
            }
        }

        return false;
    }

    private int getInt(JsonObject obj, String key) {
        try {
            if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsInt();
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private long getLong(JsonObject obj, String key) {
        try {
            if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsLong();
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    private String getString(JsonObject obj, String key) {
        try {
            if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsString();
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private String safeText(String value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}