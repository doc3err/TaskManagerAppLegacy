package com.example.taskmanagerapp.data.dto;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class CreateTaskRequest implements Serializable {

    @SerializedName("description")
    public String description;

    @SerializedName("priority")
    public Integer priority;

    @SerializedName("type_id")
    public Integer typeId;

    @SerializedName("project_id")
    public Integer projectId;

    @SerializedName("department_id")
    public Integer departmentId;

    @SerializedName("executors")
    public List<Integer> executors;

    @SerializedName("deadline_at")
    public String deadlineAt;

    @SerializedName("planned_begin")
    public String plannedBegin;

    @SerializedName("planned_end")
    public String plannedEnd;

    @SerializedName("parent_id")
    public Integer parentId;
}