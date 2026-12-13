package com.skillbridge.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.skillbridge.android.R;
import com.skillbridge.android.adapter.TransactionAdapter;
import com.skillbridge.android.model.CreditWallet;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;

import java.util.List;

/**
 * Screen 10: Skill Minutes Wallet Screen showing balance, earned, spent, and immutable ledger history.
 */
public class WalletActivity extends AppCompatActivity {
    private TextView tvBalance;
    private TextView tvEarned;
    private TextView tvSpent;
    private TextView tvError;
    private TextView tvEmpty;
    private ProgressBar pbWallet;

    private TransactionAdapter adapter;
    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallet);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        tvBalance = findViewById(R.id.tvWalletBalance);
        tvEarned = findViewById(R.id.tvWalletEarned);
        tvSpent = findViewById(R.id.tvWalletSpent);
        tvError = findViewById(R.id.tvWalletError);
        tvEmpty = findViewById(R.id.tvWalletEmpty);
        pbWallet = findViewById(R.id.pbWallet);

        RecyclerView rv = findViewById(R.id.rvWalletTransactions);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.btnBackWallet).setOnClickListener(v -> finish());
        loadWallet();
    }

    private void loadWallet() {
        pbWallet.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        repository.getWallet(sessionManager.getUserId(), new ApiCallback<CreditWallet>() {
            @Override
            public void onSuccess(CreditWallet wallet, String message) {
                pbWallet.setVisibility(View.GONE);
                if (wallet == null) return;
                sessionManager.updateWalletBalance(wallet.balance);
                tvBalance.setText(wallet.balance + " min");
                tvEarned.setText("+" + wallet.totalEarned + " min");
                tvSpent.setText("-" + wallet.totalSpent + " min");

                if (wallet.transactions == null || wallet.transactions.isEmpty()) {
                    adapter.submitList(List.of());
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    adapter.submitList(wallet.transactions);
                    tvEmpty.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                pbWallet.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }
}
