package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;

public class TaskDto {

    @SerializedName("id")
    public Integer id;

    @SerializedName("user_id")
    public Integer userId;

    @SerializedName("parent_id")
    public Integer parentId;

    @SerializedName("description")
    public String description;

    @SerializedName("status_id")
    public Integer statusId;

    @SerializedName("project_id")
    public Integer projectId;

    @SerializedName("type_id")
    public Integer typeId;

    @SerializedName("department_id")
    public Integer departmentId;

    @SerializedName("priority")
    public Integer priority;

    @SerializedName("planned_begin")
    public String plannedBegin;

    @SerializedName("planned_end")
    public String plannedEnd;

    @SerializedName("deadline_at")
    public String deadlineAt;

    @SerializedName("created_at")
    public String createdAt;

    @SerializedName("updated_at")
    public String updatedAt;

    @SerializedName("project")
    public ProjectDto project;

    @SerializedName("status")
    public StatusDto status;

    @SerializedName("user")
    public UserDto user;

    @SerializedName("type")
    public TypeDto type;

    @SerializedName("department")
    public DepartmentDto department;

    public String getDisplayTitle() {
        if (description == null) return "(без описания)";
        String t = description.trim();
        if (t.isEmpty()) return "(без описания)";
        t = t.replace("\n", " ");
        if (t.length() > 40) return t.substring(0, 40) + "…";
        return t;
    }

    public String getDisplayDescription() {
        if (description == null) return "";
        return description.trim();
    }

    public String getDisplayProjectName() {
        return project != null && project.name != null ? project.name : "";
    }

    public String getDisplayStatusName() {
        return status != null && status.name != null ? status.name : "";
    }

    public String getDisplayUserName() {
        return user != null && user.name != null ? user.name : "";
    }

    public String getDisplayTypeName() {
        return type != null && type.name != null ? type.name : "";
    }

    public String getDisplayDepartmentName() {
        return department != null && department.name != null ? department.name : "";
    }

    public String getDisplayId() {
        return id == null ? "" : ("#" + id);
    }

    public static class ProjectDto {
        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;
    }

    public static class StatusDto {
        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;

        @SerializedName("bg_color")
        public String bgColor;

        @SerializedName("text_color")
        public String textColor;
    }

    public static class UserDto {
        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;

        @SerializedName("email")
        public String email;
    }

    public static class TypeDto {
        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;
    }

    public static class DepartmentDto {
        @SerializedName("id")
        public Integer id;

        @SerializedName("name")
        public String name;
    }
}