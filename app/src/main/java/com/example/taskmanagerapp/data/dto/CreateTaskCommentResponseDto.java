package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;

public class CreateTaskCommentResponseDto {

    @SerializedName("message")
    public String message;

    @SerializedName("comment")
    public TaskCommentDto comment;
}