package com.example.taskmanagerapp.data.repo;

import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.ProfileDto;

import retrofit2.Call;

public class ProfileRepository {

    private final TaskApi api;

    public ProfileRepository(TaskApi api) {
        this.api = api;
    }

    public Call<ProfileDto> loadProfile() {
        return api.getProfile();
    }
}
