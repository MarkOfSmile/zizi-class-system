package cn.fish.cloud.classbuddy.core.clazz.impl;

import cn.fish.cloud.classbuddy.core.clazz.ClazzCoreService;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassDetailDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinPreviewDTO;
import cn.fish.cloud.classbuddy.core.clazz.support.ClassConverter;
import cn.fish.cloud.classbuddy.core.clazz.support.NameSortSupport;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkPendingSupport;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 班级核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class ClazzCoreServiceImpl implements ClazzCoreService {

    /** 班级名称最大长度 */
    private static final int CLASS_NAME_MAX_LENGTH = 20;

    /** 成员姓名最大长度 */
    private static final int MEMBER_NAME_MAX_LENGTH = 20;

    /** 老师班级上限 */
    private static final int CLASS_LIMIT = 20;

    /** 班级成员上限（含占位） */
    private static final int MEMBER_LIMIT = 100;

    /** 邀请码长度 */
    private static final int INVITE_CODE_LENGTH = 8;

    /** 邀请码字符集：大写字母与数字，排除易混淆的 0/O/1/I */
    private static final String INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int INVITE_CODE_MAX_ATTEMPTS = 20;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final HomeworkClassDb homeworkClassDb;

    private final WeeklySummaryDb weeklySummaryDb;

    private final WeeklySummaryRowDb weeklySummaryRowDb;

    private final HomeworkPendingSupport homeworkPendingSupport;

    private final TransactionTemplate transactionTemplate;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public List<ClassSummaryDTO> listForTeacher(Long teacherId) {
        return classDb.queryByTeacher(teacherId).stream()
                .map(this::toTeacherSummary)
                .toList();
    }

    @Override
    public ClassDetailDTO detailForTeacher(Long teacherId, Long classId) {
        ClassEntity entity = requireOwnedClass(teacherId, classId);
        ClassDetailDTO detail = new ClassDetailDTO();
        copySummary(entity, detail);
        List<ClassMemberDTO> members = classMemberDb.queryByClass(classId).stream()
                .map(ClassConverter::toMember)
                .toList();
        detail.setMembers(new ArrayList<>(members));
        return detail;
    }

    @Override
    public ClassSummaryDTO create(Long teacherId, String name) {
        String normalized = normalizeName(name);
        if (classDb.countByTeacher(teacherId) >= CLASS_LIMIT) {
            throw ClassErrorCode.CLASS_LIMIT_REACHED.toException();
        }
        if (classDb.queryByTeacherAndName(teacherId, normalized) != null) {
            throw ClassErrorCode.CLASS_NAME_EXISTS.toException();
        }
        ClassEntity entity = new ClassEntity();
        entity.setTeacherId(teacherId);
        entity.setName(normalized);
        for (int attempt = 0; attempt < INVITE_CODE_MAX_ATTEMPTS; attempt++) {
            entity.setInviteCode(generateInviteCode());
            try {
                classDb.add(entity);
                return toTeacherSummary(entity);
            }
            catch (DuplicateKeyException e) {
                if (classDb.queryByTeacherAndName(teacherId, normalized) != null) {
                    throw ClassErrorCode.CLASS_NAME_EXISTS.toException();
                }
                entity.setId(null);
            }
        }
        throw ClassErrorCode.CLASS_LIMIT_REACHED.toException();
    }

    @Override
    public ClassSummaryDTO rename(Long teacherId, Long classId, String name) {
        ClassEntity entity = requireOwnedClass(teacherId, classId);
        String normalized = normalizeName(name);
        ClassEntity sameName = classDb.queryByTeacherAndName(teacherId, normalized);
        if (sameName != null && !sameName.getId().equals(classId)) {
            throw ClassErrorCode.CLASS_NAME_EXISTS.toException();
        }
        entity.setName(normalized);
        try {
            if (classDb.update(entity) == 0) {
                throw ClassErrorCode.CLASS_NOT_FOUND.toException();
            }
        }
        catch (DuplicateKeyException e) {
            throw ClassErrorCode.CLASS_NAME_EXISTS.toException();
        }
        return toTeacherSummary(entity);
    }

    @Override
    public void delete(Long teacherId, Long classId) {
        transactionTemplate.executeWithoutResult(status -> {
            ClassEntity entity = requireOwnedClass(teacherId, classId);
            classMemberDb.removeByClass(classId);
            homeworkClassDb.removeByClass(classId);
            for (WeeklySummaryEntity summary : weeklySummaryDb.queryByClass(classId)) {
                weeklySummaryRowDb.removeBySummary(summary.getId());
            }
            weeklySummaryDb.removeByClass(classId);
            if (classDb.remove(entity.getId()) == 0) {
                throw ClassErrorCode.CLASS_NOT_FOUND.toException();
            }
        });
    }

    @Override
    public ClassSummaryDTO regenerateInviteCode(Long teacherId, Long classId) {
        ClassEntity entity = requireOwnedClass(teacherId, classId);
        for (int attempt = 0; attempt < INVITE_CODE_MAX_ATTEMPTS; attempt++) {
            String code = generateInviteCode();
            if (classDb.queryByInviteCode(code) != null) {
                continue;
            }
            entity.setInviteCode(code);
            try {
                if (classDb.update(entity) == 0) {
                    throw ClassErrorCode.CLASS_NOT_FOUND.toException();
                }
                return toTeacherSummary(entity);
            }
            catch (DuplicateKeyException ignored) {
                // 并发生成撞码时继续尝试
            }
        }
        throw ClassErrorCode.CLASS_NOT_FOUND.toException();
    }

    @Override
    public ClassMemberDTO addPlaceholder(Long teacherId, Long classId, String displayName) {
        requireOwnedClass(teacherId, classId);
        String name = normalizeMemberName(displayName);
        if (classMemberDb.countByClass(classId) >= MEMBER_LIMIT) {
            throw ClassErrorCode.MEMBER_LIMIT_REACHED.toException();
        }
        ClassMemberEntity member = new ClassMemberEntity();
        member.setClassId(classId);
        member.setDisplayName(name);
        member.setNameSort(NameSortSupport.sortKey(name));
        member.setJoined(0);
        classMemberDb.add(member);
        return ClassConverter.toMember(member);
    }

    @Override
    public ClassMemberDTO renameMember(Long teacherId, Long classId, Long memberId, String displayName) {
        requireOwnedClass(teacherId, classId);
        ClassMemberEntity member = requireMember(classId, memberId);
        String name = normalizeMemberName(displayName);
        member.setDisplayName(name);
        member.setNameSort(NameSortSupport.sortKey(name));
        if (classMemberDb.update(member) == 0) {
            throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
        }
        return ClassConverter.toMember(member);
    }

    @Override
    public void removeMember(Long teacherId, Long classId, Long memberId) {
        requireOwnedClass(teacherId, classId);
        ClassMemberEntity member = requireMember(classId, memberId);
        transactionTemplate.executeWithoutResult(status -> {
            for (WeeklySummaryEntity summary : weeklySummaryDb.queryByClass(classId)) {
                weeklySummaryRowDb.removeBySummaryAndMember(summary.getId(), member.getId());
            }
            if (classMemberDb.remove(member.getId()) == 0) {
                throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
            }
        });
    }

    @Override
    public List<ClassSummaryDTO> listForStudent(Long userId) {
        List<ClassMemberEntity> memberships = classMemberDb.queryJoinedByUser(userId);
        if (memberships.isEmpty()) {
            return List.of();
        }
        Map<Long, ClassEntity> classes = new HashMap<>();
        for (ClassEntity entity : classDb.queryByIds(
                memberships.stream().map(ClassMemberEntity::getClassId).distinct().toList())) {
            classes.put(entity.getId(), entity);
        }
        List<ClassSummaryDTO> result = new ArrayList<>(memberships.size());
        for (ClassMemberEntity membership : memberships) {
            ClassEntity entity = classes.get(membership.getClassId());
            if (entity == null) {
                continue;
            }
            ClassSummaryDTO summary = toTeacherSummary(entity);
            summary.setPendingHomeworkCount(homeworkPendingSupport.countPending(userId, entity.getId()));
            result.add(summary);
        }
        return result;
    }

    @Override
    public JoinPreviewDTO previewJoin(String inviteCode) {
        ClassEntity entity = requireClassByInviteCode(inviteCode);
        JoinPreviewDTO preview = new JoinPreviewDTO();
        preview.setClassId(entity.getId());
        preview.setClassName(entity.getName());
        List<ClassMemberDTO> placeholders = classMemberDb.queryByClass(entity.getId()).stream()
                .filter(member -> (member.getJoined() == null || member.getJoined() == 0)
                        && member.getUserId() == null)
                .map(ClassConverter::toMember)
                .toList();
        preview.setPlaceholders(new ArrayList<>(placeholders));
        return preview;
    }

    @Override
    public JoinClassResultDTO join(Long userId, JoinClassCommand command) {
        JoinClassCommand body = command == null ? new JoinClassCommand() : command;
        ClassEntity entity = requireClassByInviteCode(body.getInviteCode());
        if (classMemberDb.queryByClassAndUser(entity.getId(), userId) != null) {
            throw ClassErrorCode.ALREADY_IN_CLASS.toException();
        }
        LocalDateTime now = LocalDateTime.now();
        ClassMemberEntity member;
        if (body.getClaimedMemberId() != null) {
            ClassMemberEntity placeholder = classMemberDb.queryById(body.getClaimedMemberId());
            if (placeholder == null || !entity.getId().equals(placeholder.getClassId())) {
                throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
            }
            if (placeholder.getUserId() != null
                    || (placeholder.getJoined() != null && placeholder.getJoined() == 1)) {
                throw ClassErrorCode.PLACEHOLDER_CLAIMED.toException();
            }
            String name = normalizeMemberName(body.getDisplayName(), placeholder.getDisplayName());
            int updated = classMemberDb.claim(placeholder.getId(), entity.getId(), userId, name,
                    NameSortSupport.sortKey(name), now);
            if (updated == 0) {
                throw ClassErrorCode.PLACEHOLDER_CLAIMED.toException();
            }
            member = classMemberDb.queryById(placeholder.getId());
        }
        else {
            String name = normalizeMemberName(body.getDisplayName());
            if (classMemberDb.countByClass(entity.getId()) >= MEMBER_LIMIT) {
                throw ClassErrorCode.MEMBER_LIMIT_REACHED.toException();
            }
            member = new ClassMemberEntity();
            member.setClassId(entity.getId());
            member.setUserId(userId);
            member.setDisplayName(name);
            member.setNameSort(NameSortSupport.sortKey(name));
            member.setJoined(1);
            member.setJoinedAt(now);
            try {
                classMemberDb.add(member);
            }
            catch (DuplicateKeyException e) {
                throw ClassErrorCode.ALREADY_IN_CLASS.toException();
            }
        }
        JoinClassResultDTO result = new JoinClassResultDTO();
        result.setClassId(entity.getId());
        result.setClassName(entity.getName());
        result.setMember(ClassConverter.toMember(member));
        return result;
    }

    private ClassEntity requireOwnedClass(Long teacherId, Long classId) {
        ClassEntity entity = classId == null ? null : classDb.queryById(classId);
        if (entity == null || teacherId == null || !teacherId.equals(entity.getTeacherId())) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        return entity;
    }

    private ClassEntity requireClassByInviteCode(String inviteCode) {
        String code = inviteCode == null ? "" : inviteCode.trim().toUpperCase(Locale.ROOT);
        ClassEntity entity = code.isEmpty() ? null : classDb.queryByInviteCode(code);
        if (entity == null) {
            throw ClassErrorCode.INVITE_CODE_INVALID.toException();
        }
        return entity;
    }

    private ClassMemberEntity requireMember(Long classId, Long memberId) {
        ClassMemberEntity member = memberId == null ? null : classMemberDb.queryById(memberId);
        if (member == null || !classId.equals(member.getClassId())) {
            throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
        }
        return member;
    }

    private ClassSummaryDTO toTeacherSummary(ClassEntity entity) {
        ClassSummaryDTO summary = ClassConverter.toSummary(entity);
        if (summary == null) {
            return null;
        }
        long total = classMemberDb.countByClass(entity.getId());
        long joined = classMemberDb.queryByClass(entity.getId()).stream()
                .filter(member -> member.getJoined() != null && member.getJoined() == 1)
                .count();
        summary.setMemberCount(total);
        summary.setJoinedCount(joined);
        WeeklySummaryEntity latest = weeklySummaryDb.queryLatestByClass(entity.getId());
        summary.setLatestSummaryStatus(latest == null ? null : latest.getStatus());
        return summary;
    }

    private void copySummary(ClassEntity entity, ClassSummaryDTO target) {
        ClassSummaryDTO summary = toTeacherSummary(entity);
        target.setId(summary.getId());
        target.setName(summary.getName());
        target.setInviteCode(summary.getInviteCode());
        target.setMemberCount(summary.getMemberCount());
        target.setJoinedCount(summary.getJoinedCount());
        target.setPendingHomeworkCount(summary.getPendingHomeworkCount());
        target.setLatestSummaryStatus(summary.getLatestSummaryStatus());
        target.setCreatedAt(summary.getCreatedAt());
    }

    private String generateInviteCode() {
        StringBuilder builder = new StringBuilder(INVITE_CODE_LENGTH);
        for (int i = 0; i < INVITE_CODE_LENGTH; i++) {
            builder.append(INVITE_CODE_CHARS.charAt(secureRandom.nextInt(INVITE_CODE_CHARS.length())));
        }
        return builder.toString();
    }

    private static String normalizeName(String name) {
        String text = name == null ? "" : name.trim();
        if (text.isEmpty() || text.length() > CLASS_NAME_MAX_LENGTH) {
            throw ClassErrorCode.CLASS_NAME_INVALID.toException();
        }
        return text;
    }

    private static String normalizeMemberName(String name) {
        String text = name == null ? "" : name.trim();
        if (text.isEmpty() || text.length() > MEMBER_NAME_MAX_LENGTH) {
            throw ClassErrorCode.MEMBER_NAME_INVALID.toException();
        }
        return text;
    }

    private static String normalizeMemberName(String name, String fallback) {
        String text = name == null ? "" : name.trim();
        if (text.isEmpty()) {
            text = fallback == null ? "" : fallback.trim();
        }
        if (text.isEmpty() || text.length() > MEMBER_NAME_MAX_LENGTH) {
            throw ClassErrorCode.MEMBER_NAME_INVALID.toException();
        }
        return text;
    }
}
