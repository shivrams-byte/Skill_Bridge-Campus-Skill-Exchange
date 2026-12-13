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

import com.google.android.material.tabs.TabLayout;
import com.skillbridge.android.R;
import com.skillbridge.android.adapter.RequestAdapter;
import com.skillbridge.android.model.MatchRequest;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;

import java.util.List;
import java.util.Map;

/**
 * Screen 8: Learning Requests Screen showing Incoming and Outgoing requests with Accept/Reject/Cancel.
 */
public class RequestsFragment extends Fragment {
    private String activeType = "incoming";
    private ProgressBar pbRequests;
    private TextView tvError;
    private TextView tvEmpty;
    private RequestAdapter adapter;
    private SkillBridgeRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_requests, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SessionManager sessionManager = new SessionManager(requireContext());
        repository = new SkillBridgeRepository(requireContext());

        pbRequests = view.findViewById(R.id.pbRequests);
        tvError = view.findViewById(R.id.tvRequestsError);
        tvEmpty = view.findViewById(R.id.tvRequestsEmpty);

        RecyclerView rv = view.findViewById(R.id.rvRequests);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RequestAdapter(sessionManager.getUserId(), new RequestAdapter.RequestActionListener() {
            @Override
            public void onAccept(MatchRequest request) {
                UiHelper.showConfirmDialog(
                        requireContext(),
                        "Accept Learning Request",
                        "Accept " + request.requesterName + "'s request for " + request.skillName
                                + " (" + request.durationMinutes + " min) and schedule the session?",
                        "Accept & Schedule",
                        () -> respond(request.id, "ACCEPT")
                );
            }

            @Override
            public void onReject(MatchRequest request) {
                UiHelper.showConfirmDialog(
                        requireContext(),
                        "Reject Request",
                        "Reject learning request from " + request.requesterName + "?",
                        "Reject",
                        () -> respond(request.id, "REJECT")
                );
            }

            @Override
            public void onCancel(MatchRequest request) {
                UiHelper.showConfirmDialog(
                        requireContext(),
                        "Cancel Request",
                        "Cancel your outgoing learning request to " + request.mentorName + "?",
                        "Cancel Request",
                        () -> respond(request.id, "CANCEL")
                );
            }
        });
        rv.setAdapter(adapter);

        view.findViewById(R.id.btnViewAllSessions).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SessionsActivity.class)));

        TabLayout tabs = view.findViewById(R.id.tabLayoutRequests);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                activeType = tab.getPosition() == 0 ? "incoming" : "outgoing";
                loadRequests();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        loadRequests();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRequests();
    }

    private void loadRequests() {
        if (!isAdded()) return;
        pbRequests.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        repository.getRequests(activeType, new ApiCallback<List<MatchRequest>>() {
            @Override
            public void onSuccess(List<MatchRequest> data, String message) {
                if (!isAdded()) return;
                pbRequests.setVisibility(View.GONE);
                if (data == null || data.isEmpty()) {
                    adapter.submitList(List.of());
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    adapter.submitList(data);
                    tvEmpty.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                pbRequests.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void respond(int requestId, String action) {
        repository.respondToRequest(requestId, action, null, null, new ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                String feedback = "ACCEPT".equals(action)
                        ? "Request accepted! Session added to Session Management."
                        : "Request updated (" + action + ").";
                UiHelper.showToast(requireContext(), feedback);
                loadRequests();
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                UiHelper.showToast(requireContext(), message);
            }
        });
    }
}
