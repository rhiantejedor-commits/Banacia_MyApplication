package com.example.banacia_myapplication.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.banacia_myapplication.models.TaskModel;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TaskManager {

    private static final String PREF_NAME = "TaskPrefs";
    private static final String KEY_TASKS_JSON = "tasks_json";

    public static synchronized List<TaskModel> getLocalTasks(Context context) {
        List<TaskModel> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_TASKS_JSON, "[]");
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                TaskModel task = new TaskModel();
                task.setTaskId(obj.optString("taskId"));
                task.setTitle(obj.optString("title"));
                task.setDescription(obj.optString("description"));
                task.setAssignedToUid(obj.optString("assignedToUid"));
                task.setAssignedToName(obj.optString("assignedToName"));
                task.setCreatedByUid(obj.optString("createdByUid"));
                task.setCreatedByName(obj.optString("createdByName"));
                task.setStatus(obj.optString("status"));
                task.setTimestamp(obj.optLong("timestamp"));
                list.add(task);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public static synchronized void saveLocalTasks(Context context, List<TaskModel> taskList) {
        try {
            JSONArray array = new JSONArray();
            for (TaskModel task : taskList) {
                JSONObject obj = new JSONObject();
                obj.put("taskId", task.getTaskId());
                obj.put("title", task.getTitle());
                obj.put("description", task.getDescription());
                obj.put("assignedToUid", task.getAssignedToUid());
                obj.put("assignedToName", task.getAssignedToName());
                obj.put("createdByUid", task.getCreatedByUid());
                obj.put("createdByName", task.getCreatedByName());
                obj.put("status", task.getStatus());
                obj.put("timestamp", task.getTimestamp());
                array.put(obj);
            }
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_TASKS_JSON, array.toString()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized void addTask(Context context, TaskModel task) {
        List<TaskModel> current = getLocalTasks(context);
        current.add(0, task);
        saveLocalTasks(context, current);

        try {
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("tasks");
            if (task.getTaskId() != null) {
                ref.child(task.getTaskId()).setValue(task);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized void updateStatus(Context context, String taskId, String newStatus) {
        List<TaskModel> current = getLocalTasks(context);
        for (TaskModel task : current) {
            if (taskId != null && taskId.equalsIgnoreCase(task.getTaskId())) {
                task.setStatus(newStatus);
                break;
            }
        }
        saveLocalTasks(context, current);

        try {
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("tasks");
            if (taskId != null) {
                ref.child(taskId).child("status").setValue(newStatus);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized void deleteTask(Context context, String taskId) {
        List<TaskModel> current = getLocalTasks(context);
        TaskModel toRemove = null;
        for (TaskModel task : current) {
            if (taskId != null && taskId.equalsIgnoreCase(task.getTaskId())) {
                toRemove = task;
                break;
            }
        }
        if (toRemove != null) {
            current.remove(toRemove);
            saveLocalTasks(context, current);
        }

        try {
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("tasks");
            if (taskId != null) {
                ref.child(taskId).removeValue();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
