package com.example.taskmanagerapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.ProfileDto;
import com.example.taskmanagerapp.data.repo.ProfileRepository;
import com.example.taskmanagerapp.data.session.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private static final String TELEGRAM_BOT_URL = "https://t.me/IpHomeTaskBot";

    private static final String PREFS_NAME = "profile_local_prefs";
    private static final String KEY_LOCAL_PHOTO_URI = "local_photo_uri";
    private static final String KEY_TELEGRAM_UNLINKED_LOCAL = "telegram_unlinked_local";

    private ProgressBar progressBar;

    private ImageView ivProfilePhoto;
    private ImageButton btnEditPhoto;

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfileRole;

    private TextView tvTelegramStatus;
    private TextView tvTelegramLink;

    private MaterialButton btnOpenTelegram;
    private MaterialButton btnUnlinkTelegram;
    private MaterialButton btnLogout;

    private SessionManager sessionManager;
    private ProfileRepository profileRepository;
    private ProfileDto profile;

    private final ActivityResultLauncher<String[]> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || getContext() == null) return;

                try {
                    requireContext().getContentResolver().takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch (Exception ignored) {
                }

                ivProfilePhoto.setImageURI(uri);
                getPrefs().edit().putString(KEY_LOCAL_PHOTO_URI, uri.toString()).apply();
                Toast.makeText(requireContext(), "Фото обновлено локально", Toast.LENGTH_SHORT).show();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = new SessionManager(requireContext());

        progressBar = view.findViewById(R.id.progressProfile);

        ivProfilePhoto = view.findViewById(R.id.ivProfilePhoto);
        btnEditPhoto = view.findViewById(R.id.btnEditPhoto);

        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvProfileRole = view.findViewById(R.id.tvProfileRole);

        tvTelegramStatus = view.findViewById(R.id.tvTelegramStatus);
        tvTelegramLink = view.findViewById(R.id.tvTelegramLink);

        btnOpenTelegram = view.findViewById(R.id.btnOpenTelegram);
        btnUnlinkTelegram = view.findViewById(R.id.btnUnlinkTelegram);
        btnLogout = view.findViewById(R.id.btnLogout);

        btnEditPhoto.setOnClickListener(v -> pickPhotoLauncher.launch(new String[]{"image/*"}));
        btnOpenTelegram.setOnClickListener(v -> openTelegramBot());
        btnUnlinkTelegram.setOnClickListener(v -> unlinkTelegramLocal());
        btnLogout.setOnClickListener(v -> logout());

        restoreLocalPhoto();
        loadProfile();
    }

    private void loadProfile() {
        TaskApi api = ApiProvider.getApi(requireContext());

        if (api == null) {
            showFallbackProfile("Нет авторизации", "", "Сотрудник");
            return;
        }

        profileRepository = new ProfileRepository(api);

        progressBar.setVisibility(View.VISIBLE);

        profileRepository.loadProfile().enqueue(new Callback<ProfileDto>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto> call, @NonNull Response<ProfileDto> response) {
                progressBar.setVisibility(View.GONE);

                if (!response.isSuccessful() || response.body() == null) {
                    showFallbackProfile("Ошибка загрузки", "Код: " + response.code(), "Сотрудник");
                    return;
                }

                profile = response.body();
                bindProfile(profile);
            }

            @Override
            public void onFailure(@NonNull Call<ProfileDto> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                showFallbackProfile("Ошибка сети", "Не удалось загрузить профиль", "Сотрудник");
            }
        });
    }

    private void bindProfile(ProfileDto p) {
        String name = !TextUtils.isEmpty(p.name) ? p.name : "Без имени";
        String email = !TextUtils.isEmpty(p.email) ? p.email : "Email не указан";
        String role = p.isAdmin == 1 ? "Администратор" : "Сотрудник";

        tvProfileName.setText(name);
        tvProfileEmail.setText(email);
        tvProfileRole.setText(role);

        boolean locallyUnlinked = getPrefs().getBoolean(KEY_TELEGRAM_UNLINKED_LOCAL, false);
        updateTelegramState(!locallyUnlinked && isTelegramLinkedOnServer(p));
    }

    private void showFallbackProfile(String name, String email, String role) {
        tvProfileName.setText(name);
        tvProfileEmail.setText(email);
        tvProfileRole.setText(role);
        updateTelegramState(false);
    }

    private void updateTelegramState(boolean linked) {
        tvTelegramLink.setText("@" + Uri.parse(TELEGRAM_BOT_URL).getLastPathSegment());

        if (linked) {
            tvTelegramStatus.setText("Привязан к учетной записи");
            btnUnlinkTelegram.setEnabled(true);
            btnUnlinkTelegram.setAlpha(1f);
        } else {
            tvTelegramStatus.setText("Не привязан");
            btnUnlinkTelegram.setEnabled(false);
            btnUnlinkTelegram.setAlpha(0.5f);
        }
    }

    private boolean isTelegramLinkedOnServer(@Nullable ProfileDto p) {
        if (p == null) return false;
        boolean hasTelegramId = !TextUtils.isEmpty(p.telegramId);
        boolean confirmed = p.messageConfirmed == 1;
        return hasTelegramId || confirmed;
    }

    private void unlinkTelegramLocal() {
        if (!btnUnlinkTelegram.isEnabled()) return;

        getPrefs().edit()
                .putBoolean(KEY_TELEGRAM_UNLINKED_LOCAL, true)
                .apply();

        updateTelegramState(false);
        Toast.makeText(requireContext(), "Telegram отвязан локально", Toast.LENGTH_SHORT).show();
    }

    private void openTelegramBot() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_BOT_URL));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Не удалось открыть Telegram", Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreLocalPhoto() {
        String uriString = getPrefs().getString(KEY_LOCAL_PHOTO_URI, null);
        if (TextUtils.isEmpty(uriString)) return;

        try {
            ivProfilePhoto.setImageURI(Uri.parse(uriString));
        } catch (Exception ignored) {
        }
    }

    private SharedPreferences getPrefs() {
        return requireContext().getSharedPreferences(PREFS_NAME, 0);
    }

    private void logout() {
        sessionManager.clear();
        ApiProvider.reset();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}