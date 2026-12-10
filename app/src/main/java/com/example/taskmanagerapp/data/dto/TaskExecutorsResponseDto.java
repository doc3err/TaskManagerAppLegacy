package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class TaskExecutorsResponseDto {

    @SerializedName("executors")
    public List<UserDto> executors;

    @SerializedName("message")
    public String message;

    public static class UserDto {

        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;

        @SerializedName("email")
        public String email;

        @SerializedName("telegram_id")
        public Long telegramId;

        @SerializedName("is_active")
        public Integer isActive;

        @SerializedName("is_admin")
        public Integer isAdmin;

        @SerializedName("message_confirmed")
        public Integer messageConfirmed;

        @SerializedName("thumbnail_path")
        public String thumbnailPath;
    }
}