package com.example.taskmanagerapp.data.api;

import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String BASE_URL = "https://task-dev.nick.ip-home.net/";

    public static Retrofit getRetrofit(String login, String password) {
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new BasicAuthInterceptor(login, password))
                .build();

        return new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    private static class BasicAuthInterceptor implements Interceptor {

        private final String credentials;

        BasicAuthInterceptor(String login, String password) {
            String safeLogin = login == null ? "" : login;
            String safePass = password == null ? "" : password;

            String raw = safeLogin + ":" + safePass;
            String base64 = Base64.encodeToString(raw.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
            credentials = "Basic " + base64;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("Authorization", credentials)
                    .build();
            return chain.proceed(request);
        }
    }
}
