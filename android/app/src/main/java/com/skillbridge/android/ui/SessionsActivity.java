package com.skillbridge.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.skillbridge.android.R;
import com.skillbridge.android.adapter.SessionAdapter;
import com.skillbridge.android.model.CreditWallet;
import com.skillbridge.android.model.LearningSession;
import com.skillbridge.android.model.Review;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen 9: Session Management Screen with Scheduled vs History tabs, dual completion confirmation,
 * cancellation, and post-session peer rating/review.
 */
public class SessionsActivity extends AppCompatActivity {
    private boolean showScheduledOnly = true;
    private final List<LearningSession> allSessions = new ArrayList<>();

    private ProgressBar pbSessions;
    private TextView tvError;
    private TextView tvEmpty;
    private SessionAdapter adapter;
    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sessions);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        pbSessions = findViewById(R.id.pbSessions);
        tvError = findViewById(R.id.tvSessionsError);
        tvEmpty = findViewById(R.id.tvSessionsEmpty);

        RecyclerView rv = findViewById(R.id.rvSessions);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SessionAdapter(sessionManager.getUserId(), false, new SessionAdapter.SessionActionListener() {
            @Override
            public void onConfirm(LearningSession session) {
                UiHelper.showConfirmDialog(
                        SessionsActivity.this,
                        "Confirm Session Completion",
                        "Confirm that '" + session.skillName + "' (" + session.durationMinutes
                                + " min) is complete? Once both students confirm, Skill Minutes transfer atomically.",
                        "Confirm Complete",
                        () -> confirmSession(session.id)
                );
            }

            @Override
            public void onCancel(LearningSession session) {
                UiHelper.showConfirmDialog(
                        SessionsActivity.this,
                        "Cancel Session",
                        "Cancel this session? Cancelled sessions do not transfer any Skill Minutes.",
                        "Cancel Session",
                        () -> cancelSession(session.id)
                );
            }

            @Override
            public void onReview(LearningSession session) {
                openReviewDialog(session);
            }
        });
        rv.setAdapter(adapter);

        TabLayout tabs = findViewById(R.id.tabLayoutSessions);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showScheduledOnly = (tab.getPosition() == 0);
                applyFilter();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        findViewById(R.id.btnBackSessions).setOnClickListener(v -> finish());
        loadSessions();
    }

    private void loadSessions() {
        pbSessions.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        repository.getSessions("ALL", new ApiCallback<List<LearningSession>>() {
            @Override
            public void onSuccess(List<LearningSession> data, String message) {
                pbSessions.setVisibility(View.GONE);
                allSessions.clear();
                if (data != null) allSessions.addAll(data);
                applyFilter();
            }

            @Override
            public void onError(String message, int httpStatus) {
                pbSessions.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void applyFilter() {
        List<LearningSession> filtered = new ArrayList<>();
        for (LearningSession s : allSessions) {
            boolean isScheduled = "SCHEDULED".equalsIgnoreCase(s.status);
            if (showScheduledOnly == isScheduled) {
                filtered.add(s);
            }
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmSession(int sessionId) {
        repository.confirmSession(sessionId, new ApiCallback<LearningSession>() {
            @Override
            public void onSuccess(LearningSession data, String message) {
                UiHelper.showToast(SessionsActivity.this, message);
                refreshWalletCache();
                loadSessions();
            }

            @Override
            public void onError(String message, int httpStatus) {
                UiHelper.showToast(SessionsActivity.this, message);
            }
        });
    }

    private void cancelSession(int sessionId) {
        repository.cancelSession(sessionId, new ApiCallback<LearningSession>() {
            @Override
            public void onSuccess(LearningSession data, String message) {
                UiHelper.showToast(SessionsActivity.this, message);
                loadSessions();
            }

            @Override
            public void onError(String message, int httpStatus) {
                UiHelper.showToast(SessionsActivity.this, message);
            }
        });
    }

    private void openReviewDialog(LearningSession session) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_submit_review, null);
        RatingBar rb = view.findViewById(R.id.rbReviewStars);
        EditText etComment = view.findViewById(R.id.etReviewComment);

        new AlertDialog.Builder(this)
                .setTitle("Review " + session.skillName)
                .setView(view)
                .setPositiveButton("Submit Review", (d, w) -> {
                    int rating = Math.max(1, Math.min(5, Math.round(rb.getRating())));
                    String comment = etComment.getText().toString().trim();
                    repository.submitReview(session.id, rating, comment, new ApiCallback<Review>() {
                        @Override
                        public void onSuccess(Review data, String message) {
                            UiHelper.showToast(SessionsActivity.this, message);
                            loadSessions();
                        }

                        @Override
                        public void onError(String message, int httpStatus) {
                            UiHelper.showToast(SessionsActivity.this, message);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshWalletCache() {
        repository.getWallet(sessionManager.getUserId(), new ApiCallback<CreditWallet>() {
            @Override
            public void onSuccess(CreditWallet data, String message) {
                if (data != null) {
                    sessionManager.updateWalletBalance(data.balance);
                }
            }

            @Override
            public void onError(String message, int httpStatus) { }
        });
    }
}
