package com.skillbridge.android.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.model.SkillPassport;

import java.util.ArrayList;
import java.util.List;

public class BadgeAdapter extends RecyclerView.Adapter<BadgeAdapter.ViewHolder> {

    private final List<SkillPassport.Badge> items = new ArrayList<>();

    public void submitList(List<SkillPassport.Badge> newItems) {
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
                .inflate(R.layout.item_badge, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SkillPassport.Badge badge = items.get(position);
        holder.tvTitle.setText(badge.title);
        holder.tvDesc.setText(badge.description);
        if (badge.earned) {
            holder.tvState.setText("EARNED");
            holder.tvState.setBackgroundResource(R.drawable.bg_pill_green);
            holder.tvState.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.sb_success));
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.sb_primary));
            holder.itemView.setAlpha(1.0f);
        } else {
            holder.tvState.setText("LOCKED");
            holder.tvState.setBackgroundResource(R.drawable.bg_chip_blue);
            holder.tvState.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.sb_text_muted));
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.sb_text_muted));
            holder.itemView.setAlpha(0.65f);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle;
        final TextView tvDesc;
        final TextView tvState;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivBadgeIcon);
            tvTitle = itemView.findViewById(R.id.tvBadgeTitle);
            tvDesc = itemView.findViewById(R.id.tvBadgeDesc);
            tvState = itemView.findViewById(R.id.tvBadgeState);
        }
    }
}
