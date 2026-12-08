package com.example.banacia_myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.banacia_myapplication.adapters.TaskAdapter;
import com.example.banacia_myapplication.models.TaskModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class EmployeeDashboardActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private DatabaseReference dbRef;
    private RecyclerView rvEmployeeTasks;
    private ProgressBar progressBarEmployeeTasks;
    private TextView txtNoEmployeeTasks;
    private TaskAdapter taskAdapter;
    private final List<TaskModel> taskList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_employee_dashboard);

        auth = FirebaseAuth.getInstance();
        dbRef = FirebaseDatabase.getInstance().getReference();

        TextView textSubtitle = findViewById(R.id.textSubtitle);
        Button btnLogout = findViewById(R.id.btnLogout);
        rvEmployeeTasks = findViewById(R.id.rvEmployeeTasks);
        progressBarEmployeeTasks = findViewById(R.id.progressBarEmployeeTasks);
        txtNoEmployeeTasks = findViewById(R.id.txtNoEmployeeTasks);

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            String name = currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()
                    ? currentUser.getDisplayName() : currentUser.getEmail();
            textSubtitle.setText("Welcome, " + name);
        }

        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            Toast.makeText(EmployeeDashboardActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(EmployeeDashboardActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        setupRecyclerView();
        loadAssignedTasks();
    }

    private void setupRecyclerView() {
        taskAdapter = new TaskAdapter(taskList, false, new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onStatusUpdate(TaskModel task, String newStatus) {
                if (task.getTaskId() != null) {
                    com.example.banacia_myapplication.utils.TaskManager.updateStatus(EmployeeDashboardActivity.this, task.getTaskId(), newStatus);
                    loadAssignedTasks();
                    Toast.makeText(EmployeeDashboardActivity.this, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onTaskDelete(TaskModel task) {
            }
        });
        rvEmployeeTasks.setLayoutManager(new LinearLayoutManager(this));
        rvEmployeeTasks.setAdapter(taskAdapter);
    }

    private void loadAssignedTasks() {
        FirebaseUser currentUser = auth.getCurrentUser();
        String currentUid = currentUser != null ? currentUser.getUid() : "";

        List<TaskModel> allLocal = com.example.banacia_myapplication.utils.TaskManager.getLocalTasks(this);
        taskList.clear();
        for (TaskModel task : allLocal) {
            if ("all".equalsIgnoreCase(task.getAssignedToUid()) ||
                    currentUid.equalsIgnoreCase(task.getAssignedToUid())) {
                taskList.add(task);
            }
        }
        taskAdapter.notifyDataSetChanged();

        if (taskList.isEmpty()) {
            txtNoEmployeeTasks.setVisibility(View.VISIBLE);
            rvEmployeeTasks.setVisibility(View.GONE);
        } else {
            txtNoEmployeeTasks.setVisibility(View.GONE);
            rvEmployeeTasks.setVisibility(View.VISIBLE);
        }
        progressBarEmployeeTasks.setVisibility(View.GONE);

        try {
            dbRef.child("tasks").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        List<TaskModel> remoteTasks = new ArrayList<>();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            TaskModel task = ds.getValue(TaskModel.class);
                            if (task != null) {
                                remoteTasks.add(0, task);
                            }
                        }
                        if (!remoteTasks.isEmpty()) {
                            com.example.banacia_myapplication.utils.TaskManager.saveLocalTasks(EmployeeDashboardActivity.this, remoteTasks);
                            taskList.clear();
                            for (TaskModel task : remoteTasks) {
                                if ("all".equalsIgnoreCase(task.getAssignedToUid()) ||
                                        currentUid.equalsIgnoreCase(task.getAssignedToUid())) {
                                    taskList.add(task);
                                }
                            }
                            taskAdapter.notifyDataSetChanged();

                            txtNoEmployeeTasks.setVisibility(taskList.isEmpty() ? View.VISIBLE : View.GONE);
                            rvEmployeeTasks.setVisibility(taskList.isEmpty() ? View.GONE : View.VISIBLE);
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
