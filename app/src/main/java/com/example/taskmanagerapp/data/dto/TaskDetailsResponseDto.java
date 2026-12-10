package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class TaskDetailsResponseDto {

    @SerializedName("task")
    public TaskDto task;

    @SerializedName("data")
    public TaskDto data;

    @SerializedName("result")
    public TaskDto result;

    @SerializedName("statuses")
    public List<TaskDto.StatusDto> statuses;

    @SerializedName("users")
    public List<TaskDto.UserDto> users;

    @SerializedName("departments")
    public List<TaskDto.DepartmentDto> departments;

    @SerializedName("projects")
    public List<TaskDto.ProjectDto> projects;

    @SerializedName("types")
    public List<TaskDto.TypeDto> types;

    public TaskDto unwrap() {
        if (task != null) return task;
        if (data != null) return data;
        return result;
    }
}