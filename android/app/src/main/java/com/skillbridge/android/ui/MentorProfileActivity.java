package com.skillbridge.android.ui;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.adapter.UserSkillAdapter;
import com.skillbridge.android.model.AvailabilitySlot;
import com.skillbridge.android.model.MatchRecommendation;
import com.skillbridge.android.model.MatchRequest;
import com.skillbridge.android.model.StudentProfilePayload;
import com.skillbridge.android.model.StudentUser;
import com.skillbridge.android.model.UserSkill;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;
import com.skillbridge.android.util.ValidationHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Screen 6: Mentor Profile Screen displaying bio, teaching skills, rating, availability,
 * explainable match breakdown, and the Request Learning Session flow.
 */
public class MentorProfileActivity extends AppCompatActivity {
    public static final String EXTRA_MENTOR_ID = "extra_mentor_id";
    public static final String EXTRA_RECOMMENDATION = "extra_recommendation";

    private int mentorId;
    private MatchRecommendation recommendation;
    private final List<UserSkill> teachingSkills = new ArrayList<>();

    private TextView tvName;
    private TextView tvMeta;
    private TextView tvMatch;
    private TextView tvRating;
    private TextView tvBio;
    private TextView tvMatchReasons;
    private TextView tvAvailability;
    private ProgressBar pbLoading;
    private UserSkillAdapter skillAdapter;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mentor_profile);

        mentorId = getIntent().getIntExtra(EXTRA_MENTOR_ID, -1);
        recommendation = readRecommendationExtra();
        if (mentorId <= 0 && recommendation != null && recommendation.mentor != null) {
            mentorId = recommendation.mentor.id;
        }
        if (mentorId <= 0) {
            finish();
            return;
        }

        repository = new SkillBridgeRepository(this);
        tvName = findViewById(R.id.tvMentorProfileName);
        tvMeta = findViewById(R.id.tvMentorProfileMeta);
        tvMatch = findViewById(R.id.tvMentorProfileMatch);
        tvRating = findViewById(R.id.tvMentorProfileRating);
        tvBio = findViewById(R.id.tvMentorProfileBio);
        tvMatchReasons = findViewById(R.id.tvMatchReasons);
        tvAvailability = findViewById(R.id.tvMentorAvailability);
        pbLoading = findViewById(R.id.pbMentorProfile);

        RecyclerView rvSkills = findViewById(R.id.rvMentorTeachingSkills);
        rvSkills.setLayoutManager(new LinearLayoutManager(this));
        skillAdapter = new UserSkillAdapter(true, null);
        rvSkills.setAdapter(skillAdapter);

        findViewById(R.id.btnBackMentor).setOnClickListener(v -> finish());
        Button btnRequest = findViewById(R.id.btnRequestSession);
        btnRequest.setOnClickListener(v -> openRequestDialog());

        bindRecommendationSummary();
        loadFullProfile();
    }

    @SuppressWarnings("deprecation")
    private MatchRecommendation readRecommendationExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(EXTRA_RECOMMENDATION, MatchRecommendation.class);
        }
        return (MatchRecommendation) getIntent().getSerializableExtra(EXTRA_RECOMMENDATION);
    }

    private void bindRecommendationSummary() {
        if (recommendation == null) {
            tvMatch.setVisibility(View.GONE);
            findViewById(R.id.cardMatchExplain).setVisibility(View.GONE);
            return;
        }
        tvMatch.setText(String.format(Locale.US, "%.0f%% Match", recommendation.matchScore));
        if (recommendation.reasons != null && !recommendation.reasons.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String r : recommendation.reasons) {
                sb.append("• ").append(r).append("\n");
            }
            tvMatchReasons.setText(sb.toString().trim());
        }
    }

    private void loadFullProfile() {
        pbLoading.setVisibility(View.VISIBLE);
        repository.getStudentProfile(mentorId, new ApiCallback<StudentProfilePayload>() {
            @Override
            public void onSuccess(StudentProfilePayload data, String message) {
                pbLoading.setVisibility(View.GONE);
                if (data == null || data.user == null) {
                    return;
                }
                StudentUser mentor = data.user;
                tvName.setText(mentor.fullName);
                String usn = mentor.usn != null ? mentor.usn + " • " : "";
                tvMeta.setText(usn + mentor.department + " • Semester " + mentor.semester);
                String ratingStr = mentor.reviewCount > 0
                        ? String.format(Locale.US, "★ %.1f (%d review%s) • %d session%s taught",
                                mentor.averageRating, mentor.reviewCount,
                                mentor.reviewCount == 1 ? "" : "s",
                                mentor.completedSessionsCount,
                                mentor.completedSessionsCount == 1 ? "" : "s")
                        : "★ New Mentor • " + mentor.completedSessionsCount
                                + (mentor.completedSessionsCount == 1 ? " session taught" : " sessions taught");
                tvRating.setText(ratingStr);
                tvBio.setText(mentor.bio != null && !mentor.bio.isBlank()
                        ? mentor.bio
                        : "Campus peer ready to help classmates learn.");

                teachingSkills.clear();
                if (data.skills != null) {
                    for (UserSkill us : data.skills) {
                        if ("TEACH".equalsIgnoreCase(us.direction)) {
                            teachingSkills.add(us);
                        }
                    }
                }
                skillAdapter.submitList(teachingSkills);

                if (data.availability == null || data.availability.isEmpty()) {
                    tvAvailability.setText("No fixed weekly slots listed. Propose a convenient time when requesting.");
                } else {
                    StringBuilder avail = new StringBuilder();
                    for (AvailabilitySlot slot : data.availability) {
                        avail.append("• ").append(slot.formatDisplay()).append("\n");
                    }
                    tvAvailability.setText(avail.toString().trim());
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                pbLoading.setVisibility(View.GONE);
                UiHelper.showToast(MentorProfileActivity.this, message);
            }
        });
    }

    private void openRequestDialog() {
        if (teachingSkills.isEmpty()) {
            UiHelper.showToast(this, "This mentor has no active teaching skills yet.");
            return;
        }
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_request_session, null);
        Spinner spSkill = dialogView.findViewById(R.id.spRequestSkill);
        EditText etTime = dialogView.findViewById(R.id.etProposedTime);
        EditText etDuration = dialogView.findViewById(R.id.etDurationMinutes);
        Spinner spMode = dialogView.findViewById(R.id.spRequestMode);
        EditText etNote = dialogView.findViewById(R.id.etRequestNote);

        List<String> skillNames = new ArrayList<>();
        int defaultIndex = 0;
        for (int i = 0; i < teachingSkills.size(); i++) {
            UserSkill us = teachingSkills.get(i);
            skillNames.add(us.skillName + " (" + us.proficiency + ")");
            if (recommendation != null && recommendation.matchedSkill != null
                    && us.skillId == recommendation.matchedSkill.skillId) {
                defaultIndex = i;
            }
        }
        spSkill.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, skillNames));
        spSkill.setSelection(defaultIndex);

        String[] modes = {"ONLINE", "IN_PERSON"};
        spMode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, modes));
        etTime.setText("2026-12-18 16:30");

        new AlertDialog.Builder(this)
                .setTitle("Request Learning Session")
                .setView(dialogView)
                .setPositiveButton("Send Request", (d, which) -> {
                    int idx = spSkill.getSelectedItemPosition();
                    UserSkill chosenSkill = teachingSkills.get(idx);
                    String proposed = etTime.getText().toString().trim();
                    String durationStr = etDuration.getText().toString().trim();
                    String mode = spMode.getSelectedItem().toString();
                    String note = etNote.getText().toString().trim();

                    if (proposed.length() < 5) {
                        UiHelper.showToast(this, "Please enter a proposed date & time.");
                        return;
                    }
                    if (!ValidationHelper.isValidDuration(durationStr)) {
                        UiHelper.showToast(this, "Duration must be between 15 and 180 minutes.");
                        return;
                    }
                    int duration = Integer.parseInt(durationStr);

                    repository.createRequest(mentorId, chosenSkill.skillId, proposed, duration, mode, note,
                            new ApiCallback<MatchRequest>() {
                                @Override
                                public void onSuccess(MatchRequest data, String message) {
                                    UiHelper.showToast(MentorProfileActivity.this, message);
                                }

                                @Override
                                public void onError(String message, int httpStatus) {
                                    UiHelper.showToast(MentorProfileActivity.this, message);
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
