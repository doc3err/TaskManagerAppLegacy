package com.example.taskmanagerapp.data.api;

import com.example.taskmanagerapp.data.dto.CreateTaskCommentResponseDto;
import com.example.taskmanagerapp.data.dto.MessageResponseDto;
import com.example.taskmanagerapp.data.dto.ProfileDto;
import com.example.taskmanagerapp.data.dto.TaskCommentsResponseDto;
import com.example.taskmanagerapp.data.dto.TaskDetailsResponseDto;
import com.example.taskmanagerapp.data.dto.TaskExecutorsResponseDto;
import com.example.taskmanagerapp.data.dto.TasksResponseDto;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface TaskApi {

    @GET("api/profile")
    Call<ProfileDto> getProfile();

    @GET("api/task")
    Call<TasksResponseDto> getTasks();

    @GET("api/task")
    Call<JsonObject> getTasksRaw();

    @GET("api/task/{id}")
    Call<TaskDetailsResponseDto> getTask(@Path("id") int id);

    @GET("api/task/{task_id}/executors")
    Call<TaskExecutorsResponseDto> getTaskExecutors(@Path("task_id") int taskId);

    @Multipart
    @POST("api/task")
    Call<JsonObject> createTask(
            @Part("description") RequestBody description,
            @Part("priority") RequestBody priority,
            @Part("type_id") RequestBody typeId,
            @Part("project_id") RequestBody projectId,
            @Part("department_id") RequestBody departmentId,
            @Part("deadline_at") RequestBody deadlineAt,
            @Part("planned_begin") RequestBody plannedBegin,
            @Part("planned_end") RequestBody plannedEnd,
            @Part("parent_id") RequestBody parentId,
            @Part List<MultipartBody.Part> executors
    );

    @PUT("api/task/{task_id}")
    Call<JsonObject> updateTask(
            @Path("task_id") int taskId,
            @Body RequestBody body
    );

    @GET("api/task/{task_id}/edit")
    Call<JsonObject> getTaskEditData(@Path("task_id") int taskId);

    @GET("api/task/{task_id}/comment")
    Call<TaskCommentsResponseDto> getTaskComments(@Path("task_id") int taskId);

    @Multipart
    @POST("api/task/{task_id}/comment")
    Call<CreateTaskCommentResponseDto> createTaskComment(
            @Path("task_id") int taskId,
            @Part("comment") RequestBody comment,
            @Part("parent_id") RequestBody parentId
    );

    @DELETE("api/task/{comment_id}/comment")
    Call<MessageResponseDto> deleteTaskComment(@Path("comment_id") int commentId);

    @Multipart
    @POST("api/task/{comment_id}/comment")
    Call<CreateTaskCommentResponseDto> updateTaskComment(
            @Path("comment_id") int commentId,
            @Part("_method") RequestBody method,
            @Part("comment") RequestBody comment
    );

    @GET("api/task/{task_id}/priority")
    Call<JsonObject> getTaskPriority(@Path("task_id") int taskId);

    @PUT("api/task/{task_id}/priority")
    Call<JsonObject> updateTaskPriority(
            @Path("task_id") int taskId,
            @Body RequestBody body
    );

    @GET("api/task/{task_id}/files")
    Call<JsonElement> getTaskFiles(@Path("task_id") int taskId);

    @Multipart
    @POST("api/task/{task_id}/files")
    Call<JsonObject> uploadTaskFiles(
            @Path("task_id") int taskId,
            @Part List<MultipartBody.Part> files
    );

    @DELETE("api/task/{task_id}/files/{fileable_id}")
    Call<ResponseBody> deleteTaskFile(
            @Path("task_id") int taskId,
            @Path("fileable_id") int fileableId
    );

    @PUT("api/task/{task_id}/files/{fileable_id}/restore")
    Call<ResponseBody> restoreTaskFile(
            @Path("task_id") int taskId,
            @Path("fileable_id") int fileableId
    );
}