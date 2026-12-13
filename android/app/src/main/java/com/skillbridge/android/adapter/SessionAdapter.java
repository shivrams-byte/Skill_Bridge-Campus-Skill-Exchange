package com.skillbridge.android.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.model.LearningSession;
import com.skillbridge.android.util.UiHelper;

import java.util.ArrayList;
import java.util.List;

public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.ViewHolder> {

    public interface SessionActionListener {
        void onConfirm(LearningSession session);
        void onCancel(LearningSession session);
        void onReview(LearningSession session);
    }

    private final List<LearningSession> items = new ArrayList<>();
    private final int currentUserId;
    private final boolean compact;
    private final SessionActionListener listener;

    public SessionAdapter(int currentUserId, boolean compact, SessionActionListener listener) {
        this.currentUserId = currentUserId;
        this.compact = compact;
        this.listener = listener;
    }

    public void submitList(List<LearningSession> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LearningSession s = items.get(position);
        boolean isMentor = s.mentorId == currentUserId;

        holder.tvSkill.setText(s.skillName);
        String roleText = isMentor
                ? "Teaching " + s.learnerName + " (+" + s.durationMinutes + " min)"
                : "Learning from " + s.mentorName + " (-" + s.durationMinutes + " min)";
        holder.tvRole.setText(roleText);
        holder.tvSchedule.setText(s.scheduledAt + " • " + s.mode + " • " + s.durationMinutes + " min");

        if (s.locationOrLink != null && !s.locationOrLink.trim().isEmpty()) {
            holder.tvLocation.setText(s.locationOrLink);
            holder.tvLocation.setVisibility(View.VISIBLE);
        } else {
            holder.tvLocation.setVisibility(View.GONE);
        }

        UiHelper.styleStatusBadge(holder.tvStatus, s.status);

        String confirmSummary = "Learner: " + (s.learnerConfirmed ? "Confirmed" : "Pending")
                + "  |  Mentor: " + (s.mentorConfirmed ? "Confirmed" : "Pending");
        holder.tvConfirmState.setText(confirmSummary);

        if (compact || listener == null) {
            holder.actionRow.setVisibility(View.GONE);
            return;
        }

        boolean isScheduled = "SCHEDULED".equalsIgnoreCase(s.status);
        boolean isCompleted = "COMPLETED".equalsIgnoreCase(s.status);
        boolean currentUserConfirmed = isMentor ? s.mentorConfirmed : s.learnerConfirmed;

        if (isScheduled) {
            holder.actionRow.setVisibility(View.VISIBLE);
            holder.btnConfirm.setVisibility(View.VISIBLE);
            holder.btnConfirm.setEnabled(!currentUserConfirmed);
            holder.btnConfirm.setText(currentUserConfirmed ? "Waiting Peer" : "Confirm Complete");
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.btnReview.setVisibility(View.GONE);
        } else if (isCompleted && !s.userReviewed) {
            holder.actionRow.setVisibility(View.VISIBLE);
            holder.btnConfirm.setVisibility(View.GONE);
            holder.btnCancel.setVisibility(View.GONE);
            holder.btnReview.setVisibility(View.VISIBLE);
        } else {
            holder.actionRow.setVisibility(View.GONE);
        }

        holder.btnConfirm.setOnClickListener(v -> listener.onConfirm(s));
        holder.btnCancel.setOnClickListener(v -> listener.onCancel(s));
        holder.btnReview.setOnClickListener(v -> listener.onReview(s));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSkill;
        final TextView tvStatus;
        final TextView tvRole;
        final TextView tvSchedule;
        final TextView tvLocation;
        final TextView tvConfirmState;
        final LinearLayout actionRow;
        final Button btnConfirm;
        final Button btnCancel;
        final Button btnReview;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSkill = itemView.findViewById(R.id.tvSessionSkill);
            tvStatus = itemView.findViewById(R.id.tvSessionStatus);
            tvRole = itemView.findViewById(R.id.tvSessionRole);
            tvSchedule = itemView.findViewById(R.id.tvSessionSchedule);
            tvLocation = itemView.findViewById(R.id.tvSessionLocation);
            tvConfirmState = itemView.findViewById(R.id.tvSessionConfirmState);
            actionRow = itemView.findViewById(R.id.layoutSessionActions);
            btnConfirm = itemView.findViewById(R.id.btnConfirmSession);
            btnCancel = itemView.findViewById(R.id.btnCancelSession);
            btnReview = itemView.findViewById(R.id.btnReviewSession);
        }
    }
}
