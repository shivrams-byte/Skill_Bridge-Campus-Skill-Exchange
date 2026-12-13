package com.skillbridge.android.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.model.UserSkill;

import java.util.ArrayList;
import java.util.List;

public class UserSkillAdapter extends RecyclerView.Adapter<UserSkillAdapter.ViewHolder> {

    public interface SkillActionListener {
        void onEdit(UserSkill skill);
        void onDelete(UserSkill skill);
    }

    private final List<UserSkill> items = new ArrayList<>();
    private final SkillActionListener listener;
    private final boolean readOnly;

    public UserSkillAdapter(boolean readOnly, SkillActionListener listener) {
        this.readOnly = readOnly;
        this.listener = listener;
    }

    public void submitList(List<UserSkill> newItems) {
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
                .inflate(R.layout.item_user_skill, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserSkill item = items.get(position);
        holder.tvSkillName.setText(item.skillName);
        holder.tvCategory.setText(item.skillCategory + " • " + item.proficiency);
        if (item.experienceNotes != null && !item.experienceNotes.trim().isEmpty()) {
            holder.tvNotes.setText(item.experienceNotes);
            holder.tvNotes.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        if (readOnly) {
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnDelete.setVisibility(View.GONE);
        } else {
            holder.btnEdit.setVisibility(View.VISIBLE);
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnEdit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEdit(item);
                }
            });
            holder.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDelete(item);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSkillName;
        final TextView tvCategory;
        final TextView tvNotes;
        final TextView btnEdit;
        final ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSkillName = itemView.findViewById(R.id.tvUserSkillName);
            tvCategory = itemView.findViewById(R.id.tvUserSkillMeta);
            tvNotes = itemView.findViewById(R.id.tvUserSkillNotes);
            btnEdit = itemView.findViewById(R.id.btnEditSkill);
            btnDelete = itemView.findViewById(R.id.btnDeleteSkill);
        }
    }
}
