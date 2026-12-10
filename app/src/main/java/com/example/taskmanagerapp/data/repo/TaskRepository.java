package com.example.taskmanagerapp.data.repo;

import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.TaskDetailsResponseDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;

import retrofit2.Call;

public class TaskRepository {

    private final TaskApi api;

    public TaskRepository(TaskApi api) {
        this.api = api;
    }

    public Call<TasksResponseDto> loadTasks() {
        return api.getTasks();
    }

    public Call<TaskDetailsResponseDto> loadTask(int taskId) {
        return api.getTask(taskId);
    }
}
