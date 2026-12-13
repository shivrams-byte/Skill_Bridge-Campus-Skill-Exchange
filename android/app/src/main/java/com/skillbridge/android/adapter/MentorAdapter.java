package com.skillbridge.android.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.model.MatchRecommendation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays recommended mentors with normalized rule-based match % and explanation reasons.
 */
public class MentorAdapter extends RecyclerView.Adapter<MentorAdapter.ViewHolder> {

    public interface OnMentorClickListener {
        void onMentorClick(MatchRecommendation recommendation);
    }

    private final List<MatchRecommendation> items = new ArrayList<>();
    private final OnMentorClickListener listener;

    public MentorAdapter(OnMentorClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<MatchRecommendation> newItems) {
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
                .inflate(R.layout.item_mentor_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MatchRecommendation rec = items.get(position);
        String name = rec.mentor != null ? rec.mentor.fullName : "Mentor";
        String deptSem = rec.mentor != null
                ? rec.mentor.department + " • Sem " + rec.mentor.semester
                : "";
        String skillLabel = rec.matchedSkill != null
                ? rec.matchedSkill.skillName + " (" + rec.matchedSkill.proficiency + ")"
                : "";

        holder.tvName.setText(name);
        holder.tvDeptSem.setText(deptSem);
        holder.tvSkill.setText(skillLabel);
        holder.tvMatchPercent.setText(String.format(Locale.US, "%.0f%% Match", rec.matchScore));

        String ratingText = rec.reviewCount > 0
                ? String.format(Locale.US, "★ %.1f (%d)", rec.averageRating, rec.reviewCount)
                : "★ New Mentor";
        holder.tvRating.setText(ratingText);

        if (rec.reasons != null && !rec.reasons.isEmpty()) {
            holder.tvReason.setText(rec.reasons.get(0));
            holder.tvReason.setVisibility(View.VISIBLE);
        } else {
            holder.tvReason.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMentorClick(rec);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvDeptSem;
        final TextView tvSkill;
        final TextView tvMatchPercent;
        final TextView tvRating;
        final TextView tvReason;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvMentorName);
            tvDeptSem = itemView.findViewById(R.id.tvMentorDeptSem);
            tvSkill = itemView.findViewById(R.id.tvMentorSkill);
            tvMatchPercent = itemView.findViewById(R.id.tvMatchPercent);
            tvRating = itemView.findViewById(R.id.tvMentorRating);
            tvReason = itemView.findViewById(R.id.tvMatchReason);
        }
    }
}
