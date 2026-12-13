package com.skillbridge.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.skillbridge.android.R;
import com.skillbridge.android.adapter.MentorAdapter;
import com.skillbridge.android.adapter.SessionAdapter;
import com.skillbridge.android.model.CreditWallet;
import com.skillbridge.android.model.LearningSession;
import com.skillbridge.android.model.MatchRecommendation;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;

import java.util.List;

/**
 * Screen 4: Home Dashboard showing Skill Minutes wallet, quick actions, top mentors, and upcoming sessions.
 */
public class HomeFragment extends Fragment {
    private SwipeRefreshLayout swipeHome;
    private TextView tvWelcome;
    private TextView tvSubtitleDept;
    private TextView tvHomeBalance;
    private TextView tvHomeError;
    private TextView tvEmptyMentors;
    private TextView tvEmptySessions;
    private ProgressBar pbHome;

    private MentorAdapter mentorAdapter;
    private SessionAdapter sessionAdapter;
    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = new SessionManager(requireContext());
        repository = new SkillBridgeRepository(requireContext());

        swipeHome = view.findViewById(R.id.swipeHome);
        tvWelcome = view.findViewById(R.id.tvWelcome);
        tvSubtitleDept = view.findViewById(R.id.tvSubtitleDept);
        tvHomeBalance = view.findViewById(R.id.tvHomeBalance);
        tvHomeError = view.findViewById(R.id.tvHomeError);
        tvEmptyMentors = view.findViewById(R.id.tvEmptyHomeMentors);
        tvEmptySessions = view.findViewById(R.id.tvEmptyHomeSessions);
        pbHome = view.findViewById(R.id.pbHome);

        RecyclerView rvMentors = view.findViewById(R.id.rvHomeMentors);
        rvMentors.setLayoutManager(new LinearLayoutManager(requireContext()));
        mentorAdapter = new MentorAdapter(rec -> {
            Intent intent = new Intent(requireContext(), MentorProfileActivity.class);
            intent.putExtra(MentorProfileActivity.EXTRA_MENTOR_ID, rec.mentor.id);
            intent.putExtra(MentorProfileActivity.EXTRA_RECOMMENDATION, rec);
            startActivity(intent);
        });
        rvMentors.setAdapter(mentorAdapter);

        RecyclerView rvSessions = view.findViewById(R.id.rvHomeSessions);
        rvSessions.setLayoutManager(new LinearLayoutManager(requireContext()));
        sessionAdapter = new SessionAdapter(sessionManager.getUserId(), true, null);
        rvSessions.setAdapter(sessionAdapter);

        view.findViewById(R.id.cardWalletSummary).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WalletActivity.class)));

        view.findViewById(R.id.btnTeachSkill).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SkillManagementActivity.class);
            intent.putExtra(SkillManagementActivity.EXTRA_INITIAL_TAB, 0);
            startActivity(intent);
        });

        view.findViewById(R.id.btnLearnSkill).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity main) {
                main.switchToDiscoverTab();
            }
        });

        view.findViewById(R.id.btnOpenSessions).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SessionsActivity.class)));

        view.findViewById(R.id.btnOpenPassport).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SkillPassportActivity.class)));

        view.findViewById(R.id.tvSeeAllMentors).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity main) {
                main.switchToDiscoverTab();
            }
        });

        view.findViewById(R.id.tvManageSessions).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SessionsActivity.class)));

        swipeHome.setOnRefreshListener(this::loadDashboard);
        bindCachedHeader();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindCachedHeader();
        loadDashboard();
    }

    private void bindCachedHeader() {
        tvWelcome.setText("Welcome, " + sessionManager.getFullName());
        String usn = sessionManager.getUsn();
        String academic = (usn.isEmpty() ? "" : usn + " • ")
                + sessionManager.getDepartment() + " • Semester " + sessionManager.getSemester();
        tvSubtitleDept.setText(academic);
        tvHomeBalance.setText(sessionManager.getWalletBalance() + " min");
    }

    private void loadDashboard() {
        if (!isAdded()) {
            return;
        }
        pbHome.setVisibility(View.VISIBLE);
        tvHomeError.setVisibility(View.GONE);

        repository.getWallet(sessionManager.getUserId(), new ApiCallback<CreditWallet>() {
            @Override
            public void onSuccess(CreditWallet wallet, String message) {
                if (!isAdded()) return;
                if (wallet != null) {
                    sessionManager.updateWalletBalance(wallet.balance);
                    tvHomeBalance.setText(wallet.balance + " min");
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                showHomeError(message);
            }
        });

        repository.getMatches(null, null, null, "weighted", new ApiCallback<List<MatchRecommendation>>() {
            @Override
            public void onSuccess(List<MatchRecommendation> data, String message) {
                if (!isAdded()) return;
                pbHome.setVisibility(View.GONE);
                swipeHome.setRefreshing(false);
                if (data == null || data.isEmpty()) {
                    mentorAdapter.submitList(List.of());
                    tvEmptyMentors.setVisibility(View.VISIBLE);
                } else {
                    List<MatchRecommendation> top = data.size() > 3 ? data.subList(0, 3) : data;
                    mentorAdapter.submitList(top);
                    tvEmptyMentors.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                pbHome.setVisibility(View.GONE);
                swipeHome.setRefreshing(false);
                showHomeError(message);
            }
        });

        repository.getSessions("SCHEDULED", new ApiCallback<List<LearningSession>>() {
            @Override
            public void onSuccess(List<LearningSession> data, String message) {
                if (!isAdded()) return;
                if (data == null || data.isEmpty()) {
                    sessionAdapter.submitList(List.of());
                    tvEmptySessions.setVisibility(View.VISIBLE);
                } else {
                    List<LearningSession> upcoming = data.size() > 3 ? data.subList(0, 3) : data;
                    sessionAdapter.submitList(upcoming);
                    tvEmptySessions.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                showHomeError(message);
            }
        });
    }

    private void showHomeError(String msg) {
        tvHomeError.setText(msg);
        tvHomeError.setVisibility(View.VISIBLE);
    }
}
