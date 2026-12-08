package com.example.banacia_myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private ProgressBar progressBar;
    private boolean isRedirecting = false;

    @Override
    protected void onStart() {
        super.onStart();
        if (auth != null && auth.getCurrentUser() != null) {
            checkUserRoleAndRedirect(auth.getCurrentUser().getUid());
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this);
            }
            auth = FirebaseAuth.getInstance();
        } catch (Exception e) {
            e.printStackTrace();
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
        TextView txtGoToRegister = findViewById(R.id.txtGoToRegister);

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty()) { etEmail.setError("Email required"); return; }
            if (password.isEmpty()) { etPassword.setError("Password required"); return; }

            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);

            auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful() && auth.getCurrentUser() != null) {
                            Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();
                            checkUserRoleAndRedirect(auth.getCurrentUser().getUid());
                        } else {
                            progressBar.setVisibility(View.GONE);
                            btnLogin.setEnabled(true);
                            String err = task.getException() != null ? task.getException().getMessage() : "Error";
                            if (err != null && err.toLowerCase().contains("network error")) {
                                err = "Network error. Please check your internet connection on the device.";
                            }
                            Toast.makeText(this, "Login Failed: " + err, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        txtGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void checkUserRoleAndRedirect(String uid) {
        if (isRedirecting) return;

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String cachedRole = prefs.getString("role_" + uid, null);

        if (cachedRole != null && !cachedRole.trim().isEmpty()) {
            performRedirect(cachedRole);
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        if (btnLogin != null) btnLogin.setEnabled(false);

        android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        Runnable timeoutRunnable = () -> {
            if (!isRedirecting) {
                performRedirect(cachedRole != null ? cachedRole : "employee");
            }
        };
        handler.postDelayed(timeoutRunnable, 1500);

        FirebaseDatabase.getInstance().getReference("users").child(uid).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        handler.removeCallbacks(timeoutRunnable);
                        if (isRedirecting) return;

                        String role = snapshot.getValue(String.class);
                        if (role != null && !role.trim().isEmpty()) {
                            prefs.edit().putString("role_" + uid, role).apply();
                        } else {
                            role = cachedRole != null ? cachedRole : "employee";
                        }
                        performRedirect(role);
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        handler.removeCallbacks(timeoutRunnable);
                        if (isRedirecting) return;
                        performRedirect(cachedRole != null ? cachedRole : "employee");
                    }
                });
    }

    private void performRedirect(String role) {
        if (isRedirecting) return;
        isRedirecting = true;

        Intent intent;
        if (role != null && "admin".equalsIgnoreCase(role.trim())) {
            intent = new Intent(LoginActivity.this, AdminDashboardActivity.class);
        } else {
            intent = new Intent(LoginActivity.this, EmployeeDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
