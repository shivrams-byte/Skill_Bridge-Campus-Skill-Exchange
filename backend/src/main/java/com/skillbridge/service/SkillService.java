package com.skillbridge.service;

import com.skillbridge.dao.SkillDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.InvalidSkillException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.Skill;
import com.skillbridge.model.UserSkill;
import com.skillbridge.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

/**
 * Manages the campus skill catalog and student TEACH / LEARN listings (Module 2 & Lab 4).
 */
public class SkillService {
    private final SkillDao skillDao = new SkillDao();
    private final UserSkillDao userSkillDao = new UserSkillDao();

    public List<Skill> listCatalog(String category, String query) throws SQLException {
        return skillDao.findAll(category, query);
    }

    public Skill createCatalogSkill(String name, String category, String description)
            throws InvalidSkillException, ValidationException, ConflictException, SQLException {
        String cleanName = ValidationUtil.requireNonBlank(name, "Skill name");
        String cleanCategory = ValidationUtil.requireValidCategory(category);
        return skillDao.create(cleanName, cleanCategory, description);
    }

    public List<UserSkill> listUserSkills(int userId) throws SQLException {
        return userSkillDao.findByUserId(userId);
    }

    public UserSkill addUserSkill(
            int userId,
            Integer skillId,
            String customSkillName,
            String customCategory,
            String direction,
            String proficiency,
            String experienceNotes
    ) throws InvalidSkillException, ValidationException, ResourceNotFoundException, ConflictException, SQLException {
        String cleanDirection = ValidationUtil.requireValidDirection(direction);
        String cleanProficiency = ValidationUtil.requireValidProficiency(proficiency);

        int resolvedSkillId;
        if (skillId != null && skillId > 0) {
            Skill skill = skillDao.findById(skillId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected skill does not exist."));
            resolvedSkillId = skill.getId();
        } else {
            String cleanName = ValidationUtil.requireNonBlank(customSkillName, "Skill name");
            String cleanCat = ValidationUtil.requireValidCategory(
                    customCategory != null && !customCategory.isBlank() ? customCategory : "Others");
            Skill existing = skillDao.findByName(cleanName).orElse(null);
            if (existing != null) {
                resolvedSkillId = existing.getId();
            } else {
                resolvedSkillId = skillDao.create(cleanName, cleanCat, "").getId();
            }
        }

        return userSkillDao.create(userId, resolvedSkillId, cleanDirection, cleanProficiency, experienceNotes);
    }

    public UserSkill updateUserSkill(int userSkillId, int actorUserId, String proficiency, String experienceNotes)
            throws InvalidSkillException, ResourceNotFoundException, AuthorizationException, SQLException {
        UserSkill existing = userSkillDao.findById(userSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (existing.getUserId() != actorUserId) {
            throw new AuthorizationException("You can only edit your own skill listings.");
        }
        String cleanProficiency = ValidationUtil.requireValidProficiency(proficiency);
        return userSkillDao.update(userSkillId, cleanProficiency, experienceNotes);
    }

    public void deleteUserSkill(int userSkillId, int actorUserId)
            throws ResourceNotFoundException, AuthorizationException, SQLException {
        UserSkill existing = userSkillDao.findById(userSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
        if (existing.getUserId() != actorUserId) {
            throw new AuthorizationException("You can only delete your own skill listings.");
        }
        userSkillDao.delete(userSkillId);
    }
}
