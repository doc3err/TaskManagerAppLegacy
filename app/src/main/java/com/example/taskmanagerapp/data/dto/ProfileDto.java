package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ProfileDto {

    @SerializedName("id")
    public int id;

    @SerializedName("name")
    public String name;

    @SerializedName("email")
    public String email;

    @SerializedName("telegram_id")
    public String telegramId;

    @SerializedName("is_active")
    public int isActive;

    @SerializedName("is_admin")
    public int isAdmin;

    @SerializedName("message_confirmed")
    public int messageConfirmed;

    @SerializedName("channels")
    public List<String> channels;

    @SerializedName("thumbnail_path")
    public String thumbnailPath;

    @SerializedName("created_at")
    public String createdAt;

    @SerializedName("period_planned")
    public String periodPlanned;

    @SerializedName("frequency_planned")
    public String frequencyPlanned;

    @SerializedName("period_deadline")
    public String periodDeadline;

    @SerializedName("frequency_deadline")
    public String frequencyDeadline;

    @SerializedName("updated_at")
    public String updatedAt;

    @SerializedName("deleted_at")
    public String deletedAt;
}
