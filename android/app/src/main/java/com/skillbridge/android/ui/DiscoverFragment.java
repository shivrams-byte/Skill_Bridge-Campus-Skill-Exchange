package com.skillbridge.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.skillbridge.android.R;
import com.skillbridge.android.adapter.MentorAdapter;
import com.skillbridge.android.model.MatchRecommendation;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.service.SkillBridgeRepository;

import java.util.List;

/**
 * Screen 5: Discover Skills Screen with search, category filters, proficiency filters, and smart match scores.
 */
public class DiscoverFragment extends Fragment {
    private TextInputEditText etSearch;
    private ChipGroup chipCategory;
    private ChipGroup chipProficiency;
    private ProgressBar pbDiscover;
    private TextView tvError;
    private TextView tvEmpty;

    private MentorAdapter adapter;
    private SkillBridgeRepository repository;

    private String selectedCategory = "All";
    private String selectedProficiency = "All";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_discover, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new SkillBridgeRepository(requireContext());

        etSearch = view.findViewById(R.id.etDiscoverSearch);
        chipCategory = view.findViewById(R.id.chipGroupCategory);
        chipProficiency = view.findViewById(R.id.chipGroupProficiency);
        pbDiscover = view.findViewById(R.id.pbDiscover);
        tvError = view.findViewById(R.id.tvDiscoverError);
        tvEmpty = view.findViewById(R.id.tvDiscoverEmpty);

        RecyclerView rvMentors = view.findViewById(R.id.rvDiscoverMentors);
        rvMentors.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MentorAdapter(rec -> {
            Intent intent = new Intent(requireContext(), MentorProfileActivity.class);
            intent.putExtra(MentorProfileActivity.EXTRA_MENTOR_ID, rec.mentor.id);
            intent.putExtra(MentorProfileActivity.EXTRA_RECOMMENDATION, rec);
            startActivity(intent);
        });
        rvMentors.setAdapter(adapter);

        chipCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                selectedCategory = chip != null ? chip.getText().toString() : "All";
            } else {
                selectedCategory = "All";
            }
            loadMatches();
        });

        chipProficiency.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                String label = chip != null ? chip.getText().toString() : "Any Level";
                selectedProficiency = "Any Level".equalsIgnoreCase(label) ? "All" : label;
            } else {
                selectedProficiency = "All";
            }
            loadMatches();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                loadMatches();
            }
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                loadMatches();
                return true;
            }
            return false;
        });

        loadMatches();
    }

    private void loadMatches() {
        if (!isAdded()) return;
        String query = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
        pbDiscover.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        repository.getMatches(query, selectedCategory, selectedProficiency, "weighted",
                new ApiCallback<List<MatchRecommendation>>() {
                    @Override
                    public void onSuccess(List<MatchRecommendation> data, String message) {
                        if (!isAdded()) return;
                        pbDiscover.setVisibility(View.GONE);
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
                        pbDiscover.setVisibility(View.GONE);
                        tvError.setText(message);
                        tvError.setVisibility(View.VISIBLE);
                    }
                });
    }
}
