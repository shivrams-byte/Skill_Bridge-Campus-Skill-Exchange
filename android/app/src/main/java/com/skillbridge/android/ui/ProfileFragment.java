package com.skillbridge.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.skillbridge.android.R;
import com.skillbridge.android.model.AvailabilitySlot;
import com.skillbridge.android.model.StudentProfilePayload;
import com.skillbridge.android.model.StudentUser;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;
import com.skillbridge.android.util.ValidationHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Screen 12: Student Profile Screen with profile editing, availability management,
 * navigation shortcuts, server URL settings, and secure logout.
 */
public class ProfileFragment extends Fragment {
    private static final String[] DAYS = {"MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"};
    private static final String[] AVAIL_MODES = {"BOTH", "ONLINE", "IN_PERSON"};

    private TextView tvName;
    private TextView tvEmail;
    private TextView tvAcademic;
    private TextView tvBio;
    private TextView tvAvailability;
    private ProgressBar pbProfile;

    private final List<AvailabilitySlot> currentSlots = new ArrayList<>();
    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionManager = new SessionManager(requireContext());
        repository = new SkillBridgeRepository(requireContext());

        tvName = view.findViewById(R.id.tvProfileName);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvAcademic = view.findViewById(R.id.tvProfileAcademic);
        tvBio = view.findViewById(R.id.tvProfileBio);
        tvAvailability = view.findViewById(R.id.tvProfileAvailability);
        pbProfile = view.findViewById(R.id.pbProfile);

        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> openEditProfileDialog());
        view.findViewById(R.id.btnAddAvailability).setOnClickListener(v -> openAddAvailabilityDialog());
        tvAvailability.setOnClickListener(v -> openManageAvailabilityDialog());

        view.findViewById(R.id.btnNavSkills).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SkillManagementActivity.class)));
        view.findViewById(R.id.btnNavSessions).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SessionsActivity.class)));
        view.findViewById(R.id.btnNavWallet).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WalletActivity.class)));
        view.findViewById(R.id.btnNavPassport).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SkillPassportActivity.class)));
        view.findViewById(R.id.btnProfileServerUrl).setOnClickListener(v -> openServerUrlDialog());
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());

        bindCachedProfile();
        loadProfile();
    }

    private void bindCachedProfile() {
        tvName.setText(sessionManager.getFullName());
        tvEmail.setText(sessionManager.getEmail());
        String usn = sessionManager.getUsn();
        tvAcademic.setText((usn.isEmpty() ? "" : usn + " • ")
                + sessionManager.getDepartment() + " • Semester " + sessionManager.getSemester());
        String bio = sessionManager.getBio();
        tvBio.setText(bio.isEmpty() ? "Tap Edit Profile to add a short campus bio." : bio);
    }

    private void loadProfile() {
        if (!isAdded()) return;
        pbProfile.setVisibility(View.VISIBLE);
        repository.getStudentProfile(sessionManager.getUserId(), new ApiCallback<StudentProfilePayload>() {
            @Override
            public void onSuccess(StudentProfilePayload data, String message) {
                if (!isAdded()) return;
                pbProfile.setVisibility(View.GONE);
                if (data == null) return;
                if (data.user != null) {
                    sessionManager.updateUser(data.user);
                    bindCachedProfile();
                }
                currentSlots.clear();
                if (data.availability != null) {
                    currentSlots.addAll(data.availability);
                }
                if (currentSlots.isEmpty()) {
                    tvAvailability.setText("No weekly availability slots added yet. Tap + Add Slot.");
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (AvailabilitySlot slot : currentSlots) {
                        sb.append("• ").append(slot.formatDisplay()).append("\n");
                    }
                    sb.append("(Tap here to remove a slot)");
                    tvAvailability.setText(sb.toString());
                }
            }

            @Override
            public void onError(String message, int httpStatus) {
                if (!isAdded()) return;
                pbProfile.setVisibility(View.GONE);
                UiHelper.showToast(requireContext(), message);
            }
        });
    }

    private void openEditProfileDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);
        EditText etName = view.findViewById(R.id.etEditName);
        EditText etUsn = view.findViewById(R.id.etEditUsn);
        EditText etDept = view.findViewById(R.id.etEditDept);
        EditText etSem = view.findViewById(R.id.etEditSemester);
        EditText etBio = view.findViewById(R.id.etEditBio);

        etName.setText(sessionManager.getFullName());
        etUsn.setText(sessionManager.getUsn());
        etDept.setText(sessionManager.getDepartment());
        etSem.setText(String.valueOf(sessionManager.getSemester()));
        etBio.setText(sessionManager.getBio());

        new AlertDialog.Builder(requireContext())
                .setTitle("Edit Student Profile")
                .setView(view)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String usn = etUsn.getText().toString().trim();
                    String dept = etDept.getText().toString().trim();
                    String semStr = etSem.getText().toString().trim();
                    String bio = etBio.getText().toString().trim();

                    if (name.length() < 2 || dept.length() < 2 || !ValidationHelper.isValidSemester(semStr)) {
                        UiHelper.showToast(requireContext(), "Enter valid name, department, and semester (1-8).");
                        return;
                    }
                    if (!ValidationHelper.isValidUsn(usn)) {
                        UiHelper.showToast(requireContext(), "Enter a valid alphanumeric USN.");
                        return;
                    }

                    repository.updateProfile(sessionManager.getUserId(), name, usn, dept,
                            Integer.parseInt(semStr), bio, new ApiCallback<StudentUser>() {
                                @Override
                                public void onSuccess(StudentUser user, String message) {
                                    if (!isAdded()) return;
                                    sessionManager.updateUser(user);
                                    bindCachedProfile();
                                    UiHelper.showToast(requireContext(), message);
                                }

                                @Override
                                public void onError(String message, int httpStatus) {
                                    if (!isAdded()) return;
                                    UiHelper.showToast(requireContext(), message);
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openAddAvailabilityDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_availability, null);
        Spinner spDay = view.findViewById(R.id.spAvailDay);
        EditText etStart = view.findViewById(R.id.etAvailStart);
        EditText etEnd = view.findViewById(R.id.etAvailEnd);
        Spinner spMode = view.findViewById(R.id.spAvailMode);

        spDay.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, DAYS));
        spMode.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, AVAIL_MODES));

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Weekly Availability")
                .setView(view)
                .setPositiveButton("Add Slot", (d, w) -> {
                    String day = spDay.getSelectedItem().toString();
                    String start = etStart.getText().toString().trim();
                    String end = etEnd.getText().toString().trim();
                    String mode = spMode.getSelectedItem().toString();

                    repository.addAvailability(sessionManager.getUserId(), day, start, end, mode,
                            new ApiCallback<AvailabilitySlot>() {
                                @Override
                                public void onSuccess(AvailabilitySlot data, String message) {
                                    if (!isAdded()) return;
                                    UiHelper.showToast(requireContext(), message);
                                    loadProfile();
                                }

                                @Override
                                public void onError(String message, int httpStatus) {
                                    if (!isAdded()) return;
                                    UiHelper.showToast(requireContext(), message);
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openManageAvailabilityDialog() {
        if (currentSlots.isEmpty()) {
            openAddAvailabilityDialog();
            return;
        }
        String[] labels = new String[currentSlots.size()];
        for (int i = 0; i < currentSlots.size(); i++) {
            labels[i] = "Remove: " + currentSlots.get(i).formatDisplay();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Manage Availability Slots")
                .setItems(labels, (d, which) -> {
                    AvailabilitySlot slot = currentSlots.get(which);
                    repository.deleteAvailability(sessionManager.getUserId(), slot.id,
                            new ApiCallback<Map<String, Object>>() {
                                @Override
                                public void onSuccess(Map<String, Object> data, String message) {
                                    if (!isAdded()) return;
                                    UiHelper.showToast(requireContext(), message);
                                    loadProfile();
                                }

                                @Override
                                public void onError(String message, int httpStatus) {
                                    if (!isAdded()) return;
                                    UiHelper.showToast(requireContext(), message);
                                }
                            });
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void openServerUrlDialog() {
        EditText input = new EditText(requireContext());
        input.setText(sessionManager.getBaseUrl());
        new AlertDialog.Builder(requireContext())
                .setTitle("Backend Server URL")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    sessionManager.setBaseUrl(input.getText().toString());
                    UiHelper.showToast(requireContext(), "Updated: " + sessionManager.getBaseUrl());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmLogout() {
        UiHelper.showConfirmDialog(
                requireContext(),
                "Log Out",
                "Log out of SkillBridge on this device?",
                "Log Out",
                () -> repository.logout(new ApiCallback<Map<String, Object>>() {
                    @Override
                    public void onSuccess(Map<String, Object> data, String message) {
                        finishLogout();
                    }

                    @Override
                    public void onError(String message, int httpStatus) {
                        finishLogout();
                    }
                })
        );
    }

    private void finishLogout() {
        if (!isAdded()) return;
        sessionManager.clearSession();
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
