package com.example.banacia_myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private EditText etFullName, etRegisterEmail, etRegisterPassword, etConfirmPassword;
    private Spinner spinnerRole;
    private Button btnRegister;
    private ProgressBar progressBarRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this);
            }
            auth = FirebaseAuth.getInstance();
        } catch (Exception e) {
            e.printStackTrace();
        }

        etFullName = findViewById(R.id.etFullName);
        etRegisterEmail = findViewById(R.id.etRegisterEmail);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        spinnerRole = findViewById(R.id.spinnerRole);
        btnRegister = findViewById(R.id.btnRegister);
        progressBarRegister = findViewById(R.id.progressBarRegister);
        TextView txtGoToLogin = findViewById(R.id.txtGoToLogin);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Employee", "Admin"});
        spinnerRole.setAdapter(adapter);

        btnRegister.setOnClickListener(v -> {
            if (auth == null) {
                Toast.makeText(this, "Firebase is not configured!", Toast.LENGTH_LONG).show();
                return;
            }

            String name = etFullName.getText().toString().trim();
            String email = etRegisterEmail.getText().toString().trim();
            String password = etRegisterPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();
            String selectedRole = spinnerRole.getSelectedItem().toString().trim().toLowerCase();

            if (name.isEmpty()) { etFullName.setError("Full name required"); return; }
            if (email.isEmpty()) { etRegisterEmail.setError("Email required"); return; }
            if (password.length() < 6) { etRegisterPassword.setError("Min 6 characters"); return; }
            if (!password.equals(confirmPassword)) { etConfirmPassword.setError("Passwords mismatch"); return; }

            progressBarRegister.setVisibility(View.VISIBLE);
            btnRegister.setEnabled(false);

            auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user = auth.getCurrentUser();
                            if (user != null) {
                                SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                                prefs.edit()
                                        .putString("role_" + user.getUid(), selectedRole)
                                        .putString("name_" + user.getUid(), name)
                                        .apply();

                                UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build();
                                user.updateProfile(profileUpdates);

                                try {
                                    Map<String, Object> userData = new HashMap<>();
                                    userData.put("uid", user.getUid());
                                    userData.put("name", name);
                                    userData.put("email", email);
                                    userData.put("role", selectedRole);

                                    FirebaseDatabase.getInstance().getReference("users")
                                            .child(user.getUid())
                                            .setValue(userData);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }

                                progressBarRegister.setVisibility(View.GONE);
                                btnRegister.setEnabled(true);
                                Toast.makeText(RegisterActivity.this, "Registration Successful!", Toast.LENGTH_SHORT).show();
                                redirectUser(selectedRole);
                            } else {
                                progressBarRegister.setVisibility(View.GONE);
                                btnRegister.setEnabled(true);
                                redirectUser(selectedRole);
                            }
                        } else {
                            progressBarRegister.setVisibility(View.GONE);
                            btnRegister.setEnabled(true);
                            String err = task.getException() != null ? task.getException().getMessage() : "Error";
                            if (err != null && err.toLowerCase().contains("network error")) {
                                err = "Network error. Please check your internet connection on the device.";
                            }
                            Toast.makeText(RegisterActivity.this, "Failed: " + err, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        txtGoToLogin.setOnClickListener(v -> finish());
    }

    private void redirectUser(String role) {
        Intent intent;
        if ("admin".equalsIgnoreCase(role)) {
            intent = new Intent(RegisterActivity.this, AdminDashboardActivity.class);
        } else {
            intent = new Intent(RegisterActivity.this, EmployeeDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
