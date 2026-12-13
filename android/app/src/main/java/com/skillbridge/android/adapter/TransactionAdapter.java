package com.skillbridge.android.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.model.CreditTransaction;
import com.skillbridge.android.util.UiHelper;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<CreditTransaction> items = new ArrayList<>();

    public void submitList(List<CreditTransaction> newItems) {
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
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CreditTransaction tx = items.get(position);
        UiHelper.styleStatusBadge(holder.tvType, tx.txType);
        holder.tvDescription.setText(tx.description);
        holder.tvBalanceAfter.setText("Balance after: " + tx.balanceAfter + " min");
        holder.tvDate.setText(tx.createdAt != null && tx.createdAt.length() >= 10
                ? tx.createdAt.substring(0, 10) : "");

        boolean isDebit = "SPEND".equalsIgnoreCase(tx.txType);
        holder.tvAmount.setText((isDebit ? "-" : "+") + tx.amount + " min");
        int color = ContextCompat.getColor(
                holder.tvAmount.getContext(),
                isDebit ? R.color.sb_error : R.color.sb_success
        );
        holder.tvAmount.setTextColor(color);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvType;
        final TextView tvAmount;
        final TextView tvDescription;
        final TextView tvBalanceAfter;
        final TextView tvDate;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tvTxType);
            tvAmount = itemView.findViewById(R.id.tvTxAmount);
            tvDescription = itemView.findViewById(R.id.tvTxDesc);
            tvBalanceAfter = itemView.findViewById(R.id.tvTxBalanceAfter);
            tvDate = itemView.findViewById(R.id.tvTxDate);
        }
    }
}
