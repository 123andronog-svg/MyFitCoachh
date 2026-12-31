package com.example.myfitcoach;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class WalkingActivity extends AppCompatActivity {

    private TextView tvStepCount;
    private ProgressBar progressBarSteps;

    private TextView tvExerciseCount;
    private ProgressBar progressBarExercises;

    private BroadcastReceiver stepReceiver;

    private int currentSteps = 0;
    private int stepGoal = 10000;

    private int completedExercisesToday = 0;
    private int weeklyExerciseGoal = 5;

    private boolean hasNotifiedGoalCompleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_walking);

        tvStepCount = findViewById(R.id.tvStepCount);
        progressBarSteps = findViewById(R.id.progressBarSteps);

        tvExerciseCount = findViewById(R.id.tvExerciseCount);
        progressBarExercises = findViewById(R.id.progressBarExercises);

        Button btnLogExercise = findViewById(R.id.btnLogExercise);
        Button btnLeaderboard = findViewById(R.id.btnLeaderboard);
        Button btnGoToMenu = findViewById(R.id.btnGoToMenu);

        btnGoToMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WalkingActivity.this, MenuActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnLogExercise.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                completedExercisesToday++;
                saveExerciseToFirebase();
                updateDisplay();
                Toast.makeText(WalkingActivity.this, "Exercise logged!", Toast.LENGTH_SHORT).show();
            }
        });

        btnLeaderboard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WalkingActivity.this, LeaderboardActivity.class);
                startActivity(intent);
            }
        });

        requestNotificationPermission();
        fetchFirebaseData();
        startStepService();
        setupStepReceiver();
        updateDisplay();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void fetchFirebaseData() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(userId);
            ref.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        if (snapshot.hasChild("goal")) {
                            Object goalVal = snapshot.child("goal").getValue();
                            if (goalVal != null) {
                                try {
                                    stepGoal = Integer.parseInt(goalVal.toString());
                                } catch (Exception e) {
                                    stepGoal = 10000;
                                }
                            }
                        }

                        if (snapshot.hasChild("completedExercisesToday")) {
                            Object doneVal = snapshot.child("completedExercisesToday").getValue();
                            if (doneVal != null) {
                                try {
                                    completedExercisesToday = Integer.parseInt(doneVal.toString());
                                } catch (Exception e) {
                                    completedExercisesToday = 0;
                                }
                            }
                        }

                        if (snapshot.hasChild("weeklyExerciseGoal")) {
                            Object weekVal = snapshot.child("weeklyExerciseGoal").getValue();
                            if (weekVal != null) {
                                try {
                                    weeklyExerciseGoal = Integer.parseInt(weekVal.toString());
                                } catch (Exception e) {
                                    weeklyExerciseGoal = 5;
                                }
                            }
                        }

                        updateDisplay();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
        }
    }

    private void saveExerciseToFirebase() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            FirebaseDatabase.getInstance().getReference("users")
                    .child(userId)
                    .child("completedExercisesToday")
                    .setValue(completedExercisesToday);
        }
    }

    private void saveStepsToFirebase() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            FirebaseDatabase.getInstance().getReference("users")
                    .child(userId)
                    .child("steps")
                    .setValue(currentSteps);
        }
    }

    private void startStepService() {
        Intent serviceIntent = new Intent(this, StepCounterService.class);
        startService(serviceIntent);
    }

    private void setupStepReceiver() {
        stepReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent != null && StepCounterService.ACTION_STEP_UPDATE.equals(intent.getAction())) {
                    currentSteps = intent.getIntExtra(StepCounterService.EXTRA_STEP_COUNT, 0);
                    saveStepsToFirebase();
                    updateDisplay();
                }
            }
        };
    }

    private void updateDisplay() {
        String stepText = currentSteps + " / " + stepGoal + " steps";
        tvStepCount.setText(stepText);
        progressBarSteps.setMax(stepGoal);
        progressBarSteps.setProgress(currentSteps);

        String exerciseText = completedExercisesToday + " / " + weeklyExerciseGoal + " exercises done this week";
        tvExerciseCount.setText(exerciseText);
        progressBarExercises.setMax(weeklyExerciseGoal);
        progressBarExercises.setProgress(completedExercisesToday);

        checkAndSendGoalNotification();
    }

    private void checkAndSendGoalNotification() {
        if (currentSteps >= stepGoal && stepGoal > 0 && !hasNotifiedGoalCompleted) {
            hasNotifiedGoalCompleted = true;
            sendStepGoalNotification();
        }
    }

    private void sendStepGoalNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "step_goal_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Step Goal Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Step Goal Completed!")
                .setContentText("Congratulations! You have completed your daily step goal of " + stepGoal + " steps.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        if (notificationManager != null) {
            notificationManager.notify(1001, builder.build());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(StepCounterService.ACTION_STEP_UPDATE);
        ContextCompat.registerReceiver(this, stepReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (stepReceiver != null) {
            try {
                unregisterReceiver(stepReceiver);
            } catch (Exception e) {
                // Ignore exception
            }
        }
    }
}
