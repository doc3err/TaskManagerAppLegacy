package com.example.taskmanagerapp.data.dto;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

public class TaskCommentsResponseDto {

    @SerializedName("comments")
    public JsonElement comments;
}