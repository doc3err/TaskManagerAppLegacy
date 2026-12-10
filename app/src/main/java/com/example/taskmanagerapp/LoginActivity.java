package com.example.taskmanagerapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanagerapp.data.api.ApiProvider;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.ProfileDto;
import com.example.taskmanagerapp.data.session.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etLogin;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private ProgressBar progressBar;
    private TextView tvError;

    private SessionManager sessionManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = new SessionManager(this);

        etLogin = findViewById(R.id.etLogin);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
        tvError = findViewById(R.id.tvError);

        String savedLogin = sessionManager.getLogin();
        String savedPassword = sessionManager.getPassword();

        if (!TextUtils.isEmpty(savedLogin)) {
            etLogin.setText(savedLogin);
        }
        if (!TextUtils.isEmpty(savedPassword)) {
            etPassword.setText(savedPassword);
        }

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        hideError();

        String login = getText(etLogin);
        String password = getText(etPassword);

        if (TextUtils.isEmpty(login)) {
            showError("Введите логин");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            showError("Введите пароль");
            return;
        }

        setLoading(true);

        sessionManager.saveCredentials(login, password);

        TaskApi api = ApiProvider.getApi(this);
        if (api == null) {
            setLoading(false);
            showError("Не удалось инициализировать API");
            return;
        }

        api.getProfile().enqueue(new Callback<ProfileDto>() {
            @Override
            public void onResponse(Call<ProfileDto> call, Response<ProfileDto> response) {
                setLoading(false);

                if (response.isSuccessful() && response.body() != null) {
                    openMainScreen();
                } else {
                    sessionManager.clearSession();
                    showError("Неверный логин или пароль");
                }
            }

            @Override
            public void onFailure(Call<ProfileDto> call, Throwable t) {
                setLoading(false);
                sessionManager.clearSession();
                showError("Ошибка сети: " + (t.getMessage() == null ? "неизвестно" : t.getMessage()));
            }
        });
    }

    private void openMainScreen() {
        Toast.makeText(this, "Вход выполнен", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        etLogin.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setText("");
        tvError.setVisibility(View.GONE);
    }
}