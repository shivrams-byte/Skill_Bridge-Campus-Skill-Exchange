package com.skillbridge.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.adapter.BadgeAdapter;
import com.skillbridge.android.model.SkillPassport;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;

import java.util.Locale;

/**
 * Screen 11: Digital Skill Passport showing teaching/learning analytics, ratings, activity chart, and badges.
 */
public class SkillPassportActivity extends AppCompatActivity {
    private ProgressBar pbPassport;
    private TextView tvError;
    private TextView tvName;
    private TextView tvMeta;
    private TextView tvRating;
    private TextView tvTeachStats;
    private TextView tvTaughtSkills;
    private TextView tvLearnStats;
    private TextView tvLearnedSkills;
    private TextView tvCampusInsights;
    private ActivityChartView chartView;
    private BadgeAdapter badgeAdapter;

    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_skill_passport);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        pbPassport = findViewById(R.id.pbPassport);
        tvError = findViewById(R.id.tvPassportError);
        tvName = findViewById(R.id.tvPassportStudentName);
        tvMeta = findViewById(R.id.tvPassportStudentMeta);
        tvRating = findViewById(R.id.tvPassportRating);
        tvTeachStats = findViewById(R.id.tvPassportTeachStats);
        tvTaughtSkills = findViewById(R.id.tvPassportTaughtSkills);
        tvLearnStats = findViewById(R.id.tvPassportLearnStats);
        tvLearnedSkills = findViewById(R.id.tvPassportLearnedSkills);
        tvCampusInsights = findViewById(R.id.tvCampusInsights);
        chartView = findViewById(R.id.activityChartView);

        RecyclerView rvBadges = findViewById(R.id.rvBadges);
        rvBadges.setLayoutManager(new LinearLayoutManager(this));
        badgeAdapter = new BadgeAdapter();
        rvBadges.setAdapter(badgeAdapter);

        findViewById(R.id.btnBackPassport).setOnClickListener(v -> finish());
        loadPassport();
    }

    private void loadPassport() {
        pbPassport.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        repository.getSkillPassport(sessionManager.getUserId(), new ApiCallback<SkillPassport>() {
            @Override
            public void onSuccess(SkillPassport p, String message) {
                pbPassport.setVisibility(View.GONE);
                if (p == null) return;

                if (p.user != null) {
                    tvName.setText(p.user.fullName);
                    String usn = p.user.usn != null ? p.user.usn + " • " : "";
                    tvMeta.setText(usn + p.user.department + " • Sem " + p.user.semester
                            + " • Balance: " + p.walletBalance + " min");
                }
                String ratingLine = p.totalReviewsReceived > 0
                        ? String.format(Locale.US, "Mentor Rating: ★ %.2f (%d review%s)",
                                p.averageMentorRating, p.totalReviewsReceived,
                                p.totalReviewsReceived == 1 ? "" : "s")
                        : "Mentor Rating: No peer reviews yet";
                tvRating.setText(ratingLine);

                tvTeachStats.setText(p.completedTeachingSessions
                        + (p.completedTeachingSessions == 1 ? " session • " : " sessions • ")
                        + p.totalTeachingMinutes + " min");
                tvTaughtSkills.setText(p.taughtSkillNames != null && !p.taughtSkillNames.isEmpty()
                        ? "Teaches: " + String.join(", ", p.taughtSkillNames)
                        : "No teaching skills listed yet");

                tvLearnStats.setText(p.completedLearningSessions
                        + (p.completedLearningSessions == 1 ? " session • " : " sessions • ")
                        + p.totalLearningMinutes + " min");
                tvLearnedSkills.setText(p.learnedSkillNames != null && !p.learnedSkillNames.isEmpty()
                        ? "Learning: " + String.join(", ", p.learnedSkillNames)
                        : "No learning goals listed yet");

                chartView.setChartData(p.totalTeachingMinutes, p.totalLearningMinutes, p.categoryMinutes);
                badgeAdapter.submitList(p.badges);

                StringBuilder insights = new StringBuilder();
                if (p.topCampusMentors != null && !p.topCampusMentors.isEmpty()) {
                    insights.append("Top Campus Mentors:\n");
                    for (SkillPassport.MentorStat m : p.topCampusMentors) {
                        insights.append(String.format(Locale.US, "• %s (%s) — ★ %.1f (%d session%s)\n",
                                m.fullName, m.department, m.averageRating, m.completedSessions,
                                m.completedSessions == 1 ? "" : "s"));
                    }
                }
                if (p.popularCampusSkills != null && !p.popularCampusSkills.isEmpty()) {
                    if (insights.length() > 0) insights.append("\n");
                    insights.append("Popular Campus Skills:\n");
                    for (SkillPassport.SkillStat s : p.popularCampusSkills) {
                        insights.append(String.format(Locale.US, "• %s (%s) — %d mentor%s, %d session%s\n",
                                s.skillName, s.category, s.mentorCount,
                                s.mentorCount == 1 ? "" : "s",
                                s.sessionCount, s.sessionCount == 1 ? "" : "s"));
                    }
                }
                tvCampusInsights.setText(insights.length() > 0
                        ? insights.toString().trim()
                        : "Campus analytics will appear as students complete peer sessions.");
            }

            @Override
            public void onError(String message, int httpStatus) {
                pbPassport.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }
}
