package com.example.banacia_myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.banacia_myapplication.adapters.TaskAdapter;
import com.example.banacia_myapplication.models.TaskModel;
import com.example.banacia_myapplication.models.UserModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private DatabaseReference dbRef;
    private RecyclerView rvAdminTasks;
    private ProgressBar progressBarTasks;
    private TextView txtNoTasks;
    private TaskAdapter taskAdapter;
    private final List<TaskModel> taskList = new ArrayList<>();
    private final List<UserModel> employeeList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        auth = FirebaseAuth.getInstance();
        dbRef = FirebaseDatabase.getInstance().getReference();

        TextView textSubtitle = findViewById(R.id.textSubtitle);
        Button btnLogout = findViewById(R.id.btnLogout);
        Button btnCreateTask = findViewById(R.id.btnCreateTask);
        rvAdminTasks = findViewById(R.id.rvAdminTasks);
        progressBarTasks = findViewById(R.id.progressBarTasks);
        txtNoTasks = findViewById(R.id.txtNoTasks);

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            String name = currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()
                    ? currentUser.getDisplayName() : currentUser.getEmail();
            textSubtitle.setText("Admin: " + name);
        }

        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            Toast.makeText(AdminDashboardActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        setupRecyclerView();
        loadAllTasks();
        loadEmployeesList();

        btnCreateTask.setOnClickListener(v -> showCreateTaskDialog());
    }

    private void setupRecyclerView() {
        taskAdapter = new TaskAdapter(taskList, true, new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onStatusUpdate(TaskModel task, String newStatus) {
                if (task.getTaskId() != null) {
                    com.example.banacia_myapplication.utils.TaskManager.updateStatus(AdminDashboardActivity.this, task.getTaskId(), newStatus);
                    loadAllTasks();
                    Toast.makeText(AdminDashboardActivity.this, "Task status updated!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onTaskDelete(TaskModel task) {
                if (task.getTaskId() != null) {
                    com.example.banacia_myapplication.utils.TaskManager.deleteTask(AdminDashboardActivity.this, task.getTaskId());
                    loadAllTasks();
                    Toast.makeText(AdminDashboardActivity.this, "Task deleted", Toast.LENGTH_SHORT).show();
                }
            }
        });
        rvAdminTasks.setLayoutManager(new LinearLayoutManager(this));
        rvAdminTasks.setAdapter(taskAdapter);
    }

    private void loadAllTasks() {
        List<TaskModel> localList = com.example.banacia_myapplication.utils.TaskManager.getLocalTasks(this);
        taskList.clear();
        taskList.addAll(localList);
        taskAdapter.notifyDataSetChanged();

        if (taskList.isEmpty()) {
            txtNoTasks.setVisibility(View.VISIBLE);
            rvAdminTasks.setVisibility(View.GONE);
        } else {
            txtNoTasks.setVisibility(View.GONE);
            rvAdminTasks.setVisibility(View.VISIBLE);
        }
        progressBarTasks.setVisibility(View.GONE);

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
                            com.example.banacia_myapplication.utils.TaskManager.saveLocalTasks(AdminDashboardActivity.this, remoteTasks);
                            taskList.clear();
                            taskList.addAll(remoteTasks);
                            taskAdapter.notifyDataSetChanged();

                            txtNoTasks.setVisibility(taskList.isEmpty() ? View.VISIBLE : View.GONE);
                            rvAdminTasks.setVisibility(taskList.isEmpty() ? View.GONE : View.VISIBLE);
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

    private void loadEmployeesList() {
        dbRef.child("users").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                employeeList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    UserModel user = ds.getValue(UserModel.class);
                    if (user != null) {
                        employeeList.add(user);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void showCreateTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_create_task, null);
        builder.setView(view);

        EditText etTitle = view.findViewById(R.id.etDialogTaskTitle);
        EditText etDesc = view.findViewById(R.id.etDialogTaskDesc);
        Spinner spinnerAssignee = view.findViewById(R.id.spinnerAssignee);
        Button btnCancel = view.findViewById(R.id.btnCancelTask);
        Button btnSubmit = view.findViewById(R.id.btnSubmitTask);

        List<String> displayNames = new ArrayList<>();
        if (employeeList.isEmpty()) {
            displayNames.add("All Employees");
        } else {
            for (UserModel emp : employeeList) {
                String name = emp.getName() != null && !emp.getName().isEmpty() ? emp.getName() : emp.getEmail();
                String roleTag = emp.getRole() != null ? " (" + emp.getRole() + ")" : "";
                displayNames.add(name + roleTag);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, displayNames);
        spinnerAssignee.setAdapter(adapter);

        AlertDialog dialog = builder.create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.setError("Title is required");
                return;
            }

            String assignedToUid = "all";
            String assignedToName = "All Employees";

            if (!employeeList.isEmpty()) {
                int selectedPos = spinnerAssignee.getSelectedItemPosition();
                if (selectedPos >= 0 && selectedPos < employeeList.size()) {
                    UserModel selectedUser = employeeList.get(selectedPos);
                    assignedToUid = selectedUser.getUid();
                    assignedToName = selectedUser.getName() != null ? selectedUser.getName() : selectedUser.getEmail();
                }
            }

            FirebaseUser currentUser = auth.getCurrentUser();
            String createdByUid = currentUser != null ? currentUser.getUid() : "admin";
            String createdByName = currentUser != null && currentUser.getDisplayName() != null
                    ? currentUser.getDisplayName() : "Admin";

            String taskId = dbRef.child("tasks").push().getKey();
            if (taskId == null) {
                taskId = String.valueOf(System.currentTimeMillis());
            }

            TaskModel newTask = new TaskModel(
                    taskId,
                    title,
                    desc,
                    assignedToUid,
                    assignedToName,
                    createdByUid,
                    createdByName,
                    "Pending",
                    System.currentTimeMillis()
            );

            com.example.banacia_myapplication.utils.TaskManager.addTask(AdminDashboardActivity.this, newTask);
            loadAllTasks();
            Toast.makeText(AdminDashboardActivity.this, "Task assigned successfully!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }
}
