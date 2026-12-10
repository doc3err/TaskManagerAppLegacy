package com.example.taskmanagerapp.data.api;

import android.content.Context;

import com.example.taskmanagerapp.data.session.SessionManager;

import retrofit2.Retrofit;

public class ApiProvider {

    private static TaskApi api;

    public static TaskApi getApi(Context context) {
        if (api != null) return api;

        SessionManager sm = new SessionManager(context.getApplicationContext());
        if (!sm.hasCredentials()) return null;

        Retrofit retrofit = ApiClient.getRetrofit(sm.getLogin(), sm.getPassword());
        api = retrofit.create(TaskApi.class);
        return api;
    }

    public static void reset() {
        api = null;
    }
}
