package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class TaskCommentDto {

    @SerializedName("id")
    public Integer id;

    @SerializedName("task_id")
    public Integer taskId;

    @SerializedName("user_id")
    public Integer userId;

    @SerializedName("parent_id")
    public Integer parentId;

    @SerializedName("comment")
    public String comment;

    @SerializedName("created_at")
    public String createdAt;

    @SerializedName("updated_at")
    public String updatedAt;

    @SerializedName("deleted_at")
    public String deletedAt;

    @SerializedName("childs")
    public List<TaskCommentDto> childs;
}