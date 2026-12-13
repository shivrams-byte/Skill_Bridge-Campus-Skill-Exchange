package com.skillbridge.android.service;

import android.content.Context;

import com.google.gson.reflect.TypeToken;
import com.skillbridge.android.model.AuthPayload;
import com.skillbridge.android.model.AvailabilitySlot;
import com.skillbridge.android.model.CreditWallet;
import com.skillbridge.android.model.LearningSession;
import com.skillbridge.android.model.MatchRecommendation;
import com.skillbridge.android.model.MatchRequest;
import com.skillbridge.android.model.Review;
import com.skillbridge.android.model.Skill;
import com.skillbridge.android.model.SkillPassport;
import com.skillbridge.android.model.StudentProfilePayload;
import com.skillbridge.android.model.StudentUser;
import com.skillbridge.android.model.UserSkill;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.ApiClient;

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clean service repository insulating Android Activities/Fragments from HTTP paths and Gson TypeTokens.
 */
public class SkillBridgeRepository {
    private final ApiClient api;

    public SkillBridgeRepository(Context context) {
        this.api = new ApiClient(context);
    }

    public void login(String email, String password, ApiCallback<AuthPayload> cb) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        api.post("/api/auth/login", body, AuthPayload.class, cb);
    }

    public void register(
            String fullName,
            String email,
            String usn,
            String department,
            int semester,
            String password,
            String bio,
            ApiCallback<AuthPayload> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", fullName);
        body.put("email", email);
        body.put("usn", usn);
        body.put("department", department);
        body.put("semester", semester);
        body.put("password", password);
        body.put("bio", bio);
        api.post("/api/auth/register", body, AuthPayload.class, cb);
    }

    public void logout(ApiCallback<Map<String, Object>> cb) {
        Type mapType = new TypeToken<Map<String, Object>>() { }.getType();
        api.post("/api/auth/logout", new HashMap<>(), mapType, cb);
    }

    public void getStudentProfile(int userId, ApiCallback<StudentProfilePayload> cb) {
        api.get("/api/users/" + userId, StudentProfilePayload.class, cb);
    }

    public void updateProfile(
            int userId,
            String fullName,
            String usn,
            String department,
            int semester,
            String bio,
            ApiCallback<StudentUser> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", fullName);
        body.put("usn", usn);
        body.put("department", department);
        body.put("semester", semester);
        body.put("bio", bio);
        api.put("/api/users/" + userId, body, StudentUser.class, cb);
    }

    public void addAvailability(
            int userId,
            String dayOfWeek,
            String startTime,
            String endTime,
            String preferredMode,
            ApiCallback<AvailabilitySlot> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("dayOfWeek", dayOfWeek);
        body.put("startTime", startTime);
        body.put("endTime", endTime);
        body.put("preferredMode", preferredMode);
        api.post("/api/users/" + userId + "/availability", body, AvailabilitySlot.class, cb);
    }

    public void deleteAvailability(int userId, int slotId, ApiCallback<Map<String, Object>> cb) {
        Type mapType = new TypeToken<Map<String, Object>>() { }.getType();
        api.delete("/api/users/" + userId + "/availability/" + slotId, mapType, cb);
    }

    public void getSkillsCatalog(ApiCallback<List<Skill>> cb) {
        Type listType = new TypeToken<List<Skill>>() { }.getType();
        api.get("/api/skills", listType, cb);
    }

    public void getUserSkills(int userId, ApiCallback<List<UserSkill>> cb) {
        Type listType = new TypeToken<List<UserSkill>>() { }.getType();
        api.get("/api/user-skills/" + userId, listType, cb);
    }

    public void addUserSkill(
            Integer skillId,
            String customSkillName,
            String customCategory,
            String direction,
            String proficiency,
            String experienceNotes,
            ApiCallback<UserSkill> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        if (skillId != null) {
            body.put("skillId", skillId);
        }
        if (customSkillName != null) {
            body.put("skillName", customSkillName);
        }
        if (customCategory != null) {
            body.put("category", customCategory);
        }
        body.put("direction", direction);
        body.put("proficiency", proficiency);
        body.put("experienceNotes", experienceNotes);
        api.post("/api/user-skills", body, UserSkill.class, cb);
    }

    public void updateUserSkill(int id, String proficiency, String notes, ApiCallback<UserSkill> cb) {
        Map<String, Object> body = new HashMap<>();
        body.put("proficiency", proficiency);
        body.put("experienceNotes", notes);
        api.put("/api/user-skills/" + id, body, UserSkill.class, cb);
    }

    public void deleteUserSkill(int id, ApiCallback<Map<String, Object>> cb) {
        Type mapType = new TypeToken<Map<String, Object>>() { }.getType();
        api.delete("/api/user-skills/" + id, mapType, cb);
    }

    public void getMatches(
            String query,
            String category,
            String proficiency,
            String strategy,
            ApiCallback<List<MatchRecommendation>> cb
    ) {
        StringBuilder path = new StringBuilder("/api/matches?");
        if (query != null && !query.trim().isEmpty()) {
            path.append("q=").append(encode(query.trim())).append("&");
        }
        if (category != null && !category.trim().isEmpty() && !"All".equalsIgnoreCase(category)) {
            path.append("category=").append(encode(category.trim())).append("&");
        }
        if (proficiency != null && !proficiency.trim().isEmpty() && !"All".equalsIgnoreCase(proficiency)) {
            path.append("proficiency=").append(encode(proficiency.trim())).append("&");
        }
        if (strategy != null && !strategy.trim().isEmpty()) {
            path.append("strategy=").append(encode(strategy.trim())).append("&");
        }
        Type listType = new TypeToken<List<MatchRecommendation>>() { }.getType();
        api.get(path.toString(), listType, cb);
    }

    public void createRequest(
            int mentorId,
            int skillId,
            String proposedTime,
            int durationMinutes,
            String mode,
            String note,
            ApiCallback<MatchRequest> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("mentorId", mentorId);
        body.put("skillId", skillId);
        body.put("proposedTime", proposedTime);
        body.put("durationMinutes", durationMinutes);
        body.put("mode", mode);
        body.put("note", note);
        api.post("/api/requests", body, MatchRequest.class, cb);
    }

    public void getRequests(String typeFilter, ApiCallback<List<MatchRequest>> cb) {
        String path = "/api/requests" + (typeFilter != null ? "?type=" + encode(typeFilter) : "");
        Type listType = new TypeToken<List<MatchRequest>>() { }.getType();
        api.get(path, listType, cb);
    }

    public void respondToRequest(
            int requestId,
            String action,
            String scheduledAt,
            String locationOrLink,
            ApiCallback<Map<String, Object>> cb
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("action", action);
        if (scheduledAt != null) {
            body.put("scheduledAt", scheduledAt);
        }
        if (locationOrLink != null) {
            body.put("locationOrLink", locationOrLink);
        }
        Type mapType = new TypeToken<Map<String, Object>>() { }.getType();
        api.put("/api/requests/" + requestId, body, mapType, cb);
    }

    public void getSessions(String statusFilter, ApiCallback<List<LearningSession>> cb) {
        String path = "/api/sessions" + (statusFilter != null ? "?status=" + encode(statusFilter) : "");
        Type listType = new TypeToken<List<LearningSession>>() { }.getType();
        api.get(path, listType, cb);
    }

    public void confirmSession(int sessionId, ApiCallback<LearningSession> cb) {
        api.post("/api/sessions/" + sessionId + "/confirm", new HashMap<>(), LearningSession.class, cb);
    }

    public void cancelSession(int sessionId, ApiCallback<LearningSession> cb) {
        api.post("/api/sessions/" + sessionId + "/cancel", new HashMap<>(), LearningSession.class, cb);
    }

    public void submitReview(int sessionId, int rating, String comment, ApiCallback<Review> cb) {
        Map<String, Object> body = new HashMap<>();
        body.put("rating", rating);
        body.put("comment", comment);
        api.post("/api/sessions/" + sessionId + "/review", body, Review.class, cb);
    }

    public void getWallet(int userId, ApiCallback<CreditWallet> cb) {
        api.get("/api/wallet/" + userId, CreditWallet.class, cb);
    }

    public void getSkillPassport(int userId, ApiCallback<SkillPassport> cb) {
        api.get("/api/analytics/" + userId, SkillPassport.class, cb);
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (Exception ex) {
            return value;
        }
    }
}
