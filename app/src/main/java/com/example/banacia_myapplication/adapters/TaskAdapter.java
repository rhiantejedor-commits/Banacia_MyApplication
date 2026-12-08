package com.example.banacia_myapplication.adapters;

import android.graphics.Color;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.banacia_myapplication.R;
import com.example.banacia_myapplication.models.TaskModel;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskActionListener {
        void onStatusUpdate(TaskModel task, String newStatus);
        void onTaskDelete(TaskModel task);
    }

    private final List<TaskModel> taskList;
    private final boolean isAdmin;
    private final OnTaskActionListener listener;

    public TaskAdapter(List<TaskModel> taskList, boolean isAdmin, OnTaskActionListener listener) {
        this.taskList = taskList;
        this.isAdmin = isAdmin;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskModel task = taskList.get(position);
        holder.txtTaskTitle.setText(task.getTitle());
        holder.txtTaskDesc.setText(task.getDescription());

        String assigneeText = "Assigned to: " + (task.getAssignedToName() != null ? task.getAssignedToName() : "Employee");
        holder.txtTaskAssignee.setText(assigneeText);

        if (task.getTimestamp() > 0) {
            Calendar cal = Calendar.getInstance(Locale.ENGLISH);
            cal.setTimeInMillis(task.getTimestamp());
            String date = DateFormat.format("MMM dd, yyyy", cal).toString();
            holder.txtTaskDate.setText(date);
        } else {
            holder.txtTaskDate.setText("");
        }

        String status = task.getStatus() != null ? task.getStatus() : "Pending";
        holder.txtTaskStatus.setText(status);

        if ("Completed".equalsIgnoreCase(status)) {
            holder.txtTaskStatus.setBackgroundColor(Color.parseColor("#D4EDDA"));
            holder.txtTaskStatus.setTextColor(Color.parseColor("#155724"));
        } else if ("In Progress".equalsIgnoreCase(status)) {
            holder.txtTaskStatus.setBackgroundColor(Color.parseColor("#E2E8F0"));
            holder.txtTaskStatus.setTextColor(Color.parseColor("#1E201E"));
        } else {
            holder.txtTaskStatus.setBackgroundColor(Color.parseColor("#FFF3CD"));
            holder.txtTaskStatus.setTextColor(Color.parseColor("#856404"));
        }

        if (isAdmin) {
            holder.btnDeleteTask.setVisibility(View.VISIBLE);
            holder.btnDeleteTask.setOnClickListener(v -> {
                if (listener != null) listener.onTaskDelete(task);
            });

            if ("Completed".equalsIgnoreCase(status)) {
                holder.btnStatusAction.setVisibility(View.GONE);
            } else {
                holder.btnStatusAction.setVisibility(View.VISIBLE);
                holder.btnStatusAction.setText("Mark Completed");
                holder.btnStatusAction.setOnClickListener(v -> {
                    if (listener != null) listener.onStatusUpdate(task, "Completed");
                });
            }
        } else {
            holder.btnDeleteTask.setVisibility(View.GONE);

            if ("Pending".equalsIgnoreCase(status)) {
                holder.btnStatusAction.setVisibility(View.VISIBLE);
                holder.btnStatusAction.setText("Start Task");
                holder.btnStatusAction.setOnClickListener(v -> {
                    if (listener != null) listener.onStatusUpdate(task, "In Progress");
                });
            } else if ("In Progress".equalsIgnoreCase(status)) {
                holder.btnStatusAction.setVisibility(View.VISIBLE);
                holder.btnStatusAction.setText("Mark Complete");
                holder.btnStatusAction.setOnClickListener(v -> {
                    if (listener != null) listener.onStatusUpdate(task, "Completed");
                });
            } else {
                holder.btnStatusAction.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView txtTaskTitle, txtTaskStatus, txtTaskDesc, txtTaskAssignee, txtTaskDate;
        Button btnStatusAction, btnDeleteTask;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTaskTitle = itemView.findViewById(R.id.txtTaskTitle);
            txtTaskStatus = itemView.findViewById(R.id.txtTaskStatus);
            txtTaskDesc = itemView.findViewById(R.id.txtTaskDesc);
            txtTaskAssignee = itemView.findViewById(R.id.txtTaskAssignee);
            txtTaskDate = itemView.findViewById(R.id.txtTaskDate);
            btnStatusAction = itemView.findViewById(R.id.btnStatusAction);
            btnDeleteTask = itemView.findViewById(R.id.btnDeleteTask);
        }
    }
}
