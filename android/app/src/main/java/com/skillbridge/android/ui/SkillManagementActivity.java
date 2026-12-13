package com.skillbridge.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.skillbridge.android.R;
import com.skillbridge.android.adapter.UserSkillAdapter;
import com.skillbridge.android.model.Skill;
import com.skillbridge.android.model.UserSkill;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Screen 7: Skill Management Screen for adding, editing, and deleting TEACH and LEARN skills.
 */
public class SkillManagementActivity extends AppCompatActivity {
    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";

    private static final String[] CATEGORIES = {
            "Programming", "AI/ML", "Web Development", "UI/UX Design",
            "Communication", "Mathematics", "Others"
    };
    private static final String[] PROFICIENCIES = {"BEGINNER", "INTERMEDIATE", "ADVANCED"};

    private String activeDirection = "TEACH";
    private final List<UserSkill> allUserSkills = new ArrayList<>();
    private final List<Skill> catalogSkills = new ArrayList<>();

    private ProgressBar pbSkills;
    private TextView tvError;
    private TextView tvEmpty;
    private UserSkillAdapter adapter;
    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_skill_management);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        pbSkills = findViewById(R.id.pbSkills);
        tvError = findViewById(R.id.tvSkillsError);
        tvEmpty = findViewById(R.id.tvSkillsEmpty);

        RecyclerView rv = findViewById(R.id.rvUserSkills);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserSkillAdapter(false, new UserSkillAdapter.SkillActionListener() {
            @Override
            public void onEdit(UserSkill skill) {
                openEditSkillDialog(skill);
            }

            @Override
            public void onDelete(UserSkill skill) {
                UiHelper.showConfirmDialog(
                        SkillManagementActivity.this,
                        "Remove Skill",
                        "Remove '" + skill.skillName + "' from your " + skill.direction + " list?",
                        "Remove",
                        () -> deleteSkill(skill.id)
                );
            }
        });
        rv.setAdapter(adapter);

        TabLayout tabs = findViewById(R.id.tabLayoutSkills);
        int initialTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, 0);
        if (initialTab == 1) {
            activeDirection = "LEARN";
            TabLayout.Tab tab = tabs.getTabAt(1);
            if (tab != null) tab.select();
        }
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                activeDirection = (tab.getPosition() == 0) ? "TEACH" : "LEARN";
                filterSkillsByDirection();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        findViewById(R.id.btnBackSkills).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddSkillTop).setOnClickListener(v -> openAddSkillDialog());

        loadData();
    }

    private void loadData() {
        pbSkills.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);

        repository.getSkillsCatalog(new ApiCallback<List<Skill>>() {
            @Override
            public void onSuccess(List<Skill> data, String message) {
                catalogSkills.clear();
                if (data != null) catalogSkills.addAll(data);
            }

            @Override
            public void onError(String message, int httpStatus) { }
        });

        repository.getUserSkills(sessionManager.getUserId(), new ApiCallback<List<UserSkill>>() {
            @Override
            public void onSuccess(List<UserSkill> data, String message) {
                pbSkills.setVisibility(View.GONE);
                allUserSkills.clear();
                if (data != null) allUserSkills.addAll(data);
                filterSkillsByDirection();
            }

            @Override
            public void onError(String message, int httpStatus) {
                pbSkills.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void filterSkillsByDirection() {
        List<UserSkill> filtered = new ArrayList<>();
        for (UserSkill us : allUserSkills) {
            if (activeDirection.equalsIgnoreCase(us.direction)) {
                filtered.add(us);
            }
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openAddSkillDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_skill, null);
        Spinner spSkill = view.findViewById(R.id.spDialogSkill);
        EditText etCustomName = view.findViewById(R.id.etCustomSkillName);
        Spinner spCategory = view.findViewById(R.id.spDialogCategory);
        Spinner spProf = view.findViewById(R.id.spDialogProficiency);
        EditText etNotes = view.findViewById(R.id.etSkillNotes);

        List<String> skillLabels = new ArrayList<>();
        for (Skill s : catalogSkills) {
            skillLabels.add(s.name + " (" + s.category + ")");
        }
        skillLabels.add("Other / Add New Skill");

        spSkill.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, skillLabels));
        spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES));
        spProf.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, PROFICIENCIES));

        new AlertDialog.Builder(this)
                .setTitle("Add Skill (" + activeDirection + ")")
                .setView(view)
                .setPositiveButton("Save", (d, w) -> {
                    int pos = spSkill.getSelectedItemPosition();
                    Integer skillId = pos < catalogSkills.size() ? catalogSkills.get(pos).id : null;
                    String customName = skillId == null ? etCustomName.getText().toString().trim() : null;
                    if (skillId == null && (customName == null || customName.isEmpty())) {
                        UiHelper.showToast(this, "Please enter a skill name.");
                        return;
                    }
                    String category = spCategory.getSelectedItem().toString();
                    String prof = spProf.getSelectedItem().toString();
                    String notes = etNotes.getText().toString().trim();

                    repository.addUserSkill(skillId, customName, category, activeDirection, prof, notes,
                            new ApiCallback<UserSkill>() {
                                @Override
                                public void onSuccess(UserSkill data, String message) {
                                    UiHelper.showToast(SkillManagementActivity.this, message);
                                    loadData();
                                }

                                @Override
                                public void onError(String message, int httpStatus) {
                                    UiHelper.showToast(SkillManagementActivity.this, message);
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openEditSkillDialog(UserSkill existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_skill, null);
        Spinner spSkill = view.findViewById(R.id.spDialogSkill);
        EditText etCustomName = view.findViewById(R.id.etCustomSkillName);
        Spinner spCategory = view.findViewById(R.id.spDialogCategory);
        Spinner spProf = view.findViewById(R.id.spDialogProficiency);
        EditText etNotes = view.findViewById(R.id.etSkillNotes);

        spSkill.setVisibility(View.GONE);
        etCustomName.setVisibility(View.GONE);
        spCategory.setVisibility(View.GONE);
        spProf.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, PROFICIENCIES));
        for (int i = 0; i < PROFICIENCIES.length; i++) {
            if (PROFICIENCIES[i].equalsIgnoreCase(existing.proficiency)) {
                spProf.setSelection(i);
                break;
            }
        }
        etNotes.setText(existing.experienceNotes);

        new AlertDialog.Builder(this)
                .setTitle("Edit " + existing.skillName)
                .setView(view)
                .setPositiveButton("Update", (d, w) -> {
                    String prof = spProf.getSelectedItem().toString();
                    String notes = etNotes.getText().toString().trim();
                    repository.updateUserSkill(existing.id, prof, notes, new ApiCallback<UserSkill>() {
                        @Override
                        public void onSuccess(UserSkill data, String message) {
                            UiHelper.showToast(SkillManagementActivity.this, message);
                            loadData();
                        }

                        @Override
                        public void onError(String message, int httpStatus) {
                            UiHelper.showToast(SkillManagementActivity.this, message);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteSkill(int userSkillId) {
        repository.deleteUserSkill(userSkillId, new ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                UiHelper.showToast(SkillManagementActivity.this, message);
                loadData();
            }

            @Override
            public void onError(String message, int httpStatus) {
                UiHelper.showToast(SkillManagementActivity.this, message);
            }
        });
    }
}
