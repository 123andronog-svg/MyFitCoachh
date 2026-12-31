package com.example.myfitcoach;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class LeaderboardActivity extends AppCompatActivity {

    private TextView tvLeaderboard;

    // Simple helper class to store each user's rank info
    public static class UserRank {
        String username;
        int steps;

        public UserRank(String username, int steps) {
            this.username = username;
            this.steps = steps;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        tvLeaderboard = findViewById(R.id.tvLeaderboard);
        Button btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        loadLeaderboard();
    }

    private void loadLeaderboard() {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<UserRank> userList = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String username = "Anonymous";
                    if (child.hasChild("username") && child.child("username").getValue() != null) {
                        username = child.child("username").getValue().toString();
                    }

                    int steps = 0;
                    if (child.hasChild("steps") && child.child("steps").getValue() != null) {
                        try {
                            steps = Integer.parseInt(child.child("steps").getValue().toString());
                        } catch (Exception e) {
                            steps = 0;
                        }
                    }

                    userList.add(new UserRank(username, steps));
                }

                // Sort users by step count (highest steps first)
                Collections.sort(userList, new Comparator<UserRank>() {
                    @Override
                    public int compare(UserRank u1, UserRank u2) {
                        return Integer.compare(u2.steps, u1.steps);
                    }
                });

                // Build a simple string ranking
                StringBuilder builder = new StringBuilder();
                int rank = 1;
                for (UserRank user : userList) {
                    builder.append(rank).append(". ").append(user.username)
                           .append(" - ").append(user.steps).append(" steps\n\n");
                    rank++;
                }

                if (userList.isEmpty()) {
                    tvLeaderboard.setText("No users found.");
                } else {
                    tvLeaderboard.setText(builder.toString());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LeaderboardActivity.this, "Error loading leaderboard", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
