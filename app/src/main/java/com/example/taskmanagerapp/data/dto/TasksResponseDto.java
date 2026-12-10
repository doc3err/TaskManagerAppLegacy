package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class TasksResponseDto {

    @SerializedName("tasks")
    public TasksPageDto tasks;

    public static class TasksPageDto {

        @SerializedName("data")
        public List<TaskDto> data;
    }
}
