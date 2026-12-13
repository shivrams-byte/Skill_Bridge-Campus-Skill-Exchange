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
import com.skillbridge.android.model.MatchRequest;
import com.skillbridge.android.util.UiHelper;

import java.util.ArrayList;
import java.util.List;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.ViewHolder> {

    public interface RequestActionListener {
        void onAccept(MatchRequest request);
        void onReject(MatchRequest request);
        void onCancel(MatchRequest request);
    }

    private final List<MatchRequest> items = new ArrayList<>();
    private final int currentUserId;
    private final RequestActionListener listener;

    public RequestAdapter(int currentUserId, RequestActionListener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void submitList(List<MatchRequest> newItems) {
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
                .inflate(R.layout.item_request_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MatchRequest req = items.get(position);
        boolean isIncoming = req.mentorId == currentUserId;

        holder.tvSkillTitle.setText(req.skillName);
        String peerLine = isIncoming
                ? "From: " + req.requesterName + " (" + (req.requesterUsn != null ? req.requesterUsn : "Student") + ")"
                : "To Mentor: " + req.mentorName;
        holder.tvPeer.setText(peerLine);
        holder.tvMeta.setText(req.proposedTime + " • " + req.durationMinutes + " min • " + req.mode);
        UiHelper.styleStatusBadge(holder.tvStatus, req.status);

        if (req.note != null && !req.note.trim().isEmpty()) {
            holder.tvNote.setText(req.note);
            holder.tvNote.setVisibility(View.VISIBLE);
        } else {
            holder.tvNote.setVisibility(View.GONE);
        }

        boolean isPending = "PENDING".equalsIgnoreCase(req.status);
        holder.actionRow.setVisibility(isPending ? View.VISIBLE : View.GONE);
        if (isPending) {
            if (isIncoming) {
                holder.btnAccept.setVisibility(View.VISIBLE);
                holder.btnReject.setVisibility(View.VISIBLE);
                holder.btnCancel.setVisibility(View.GONE);
            } else {
                holder.btnAccept.setVisibility(View.GONE);
                holder.btnReject.setVisibility(View.GONE);
                holder.btnCancel.setVisibility(View.VISIBLE);
            }
        }

        holder.btnAccept.setOnClickListener(v -> listener.onAccept(req));
        holder.btnReject.setOnClickListener(v -> listener.onReject(req));
        holder.btnCancel.setOnClickListener(v -> listener.onCancel(req));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSkillTitle;
        final TextView tvStatus;
        final TextView tvPeer;
        final TextView tvMeta;
        final TextView tvNote;
        final LinearLayout actionRow;
        final Button btnAccept;
        final Button btnReject;
        final Button btnCancel;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSkillTitle = itemView.findViewById(R.id.tvRequestSkill);
            tvStatus = itemView.findViewById(R.id.tvRequestStatus);
            tvPeer = itemView.findViewById(R.id.tvRequestPeer);
            tvMeta = itemView.findViewById(R.id.tvRequestMeta);
            tvNote = itemView.findViewById(R.id.tvRequestNote);
            actionRow = itemView.findViewById(R.id.layoutRequestActions);
            btnAccept = itemView.findViewById(R.id.btnAcceptRequest);
            btnReject = itemView.findViewById(R.id.btnRejectRequest);
            btnCancel = itemView.findViewById(R.id.btnCancelRequest);
        }
    }
}
