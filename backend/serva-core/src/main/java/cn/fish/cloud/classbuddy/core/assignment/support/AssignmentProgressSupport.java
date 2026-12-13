package cn.fish.cloud.classbuddy.core.assignment.support;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentOtherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentRecordingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentRecordingEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 学生作业进度支持：读有效次数、背达标、读/背完成与其它作业状态。
 *
 * <p>进度不在作业表冗余存储，按录音记录实时聚合；老师改总分后再次计算即生效。</p>
 */
@Component
@RequiredArgsConstructor
public class AssignmentProgressSupport {

    /** 读模式 */
    public static final int MODE_READ = 1;

    /** 背模式 */
    public static final int MODE_RECITE = 2;

    /** 默认分数线 */
    private static final int DEFAULT_SCORE_LINE = 60;

    /** 默认读有效次数 */
    private static final int DEFAULT_READ_VALID_COUNT = 1;

    private final AssignmentRecordingDb assignmentRecordingDb;

    private final AssignmentOtherDb assignmentOtherDb;

    /**
     * 统计某学生在作业各板块的有效读次数。
     *
     * <p>一次查询读模式录音，按板块聚合当前总分（老师改分优先）不低于读分数线的条数。</p>
     *
     * @param assignment 作业实体
     * @param userId     学生用户 id
     * @return 板块 id 到有效读次数；无有效录音的板块不在 Map 中
     */
    public Map<Long, Integer> readValidCounts(AssignmentEntity assignment, Long userId) {
        Map<Long, Integer> counts = new HashMap<>();
        if (assignment == null || assignment.getId() == null || userId == null) {
            return counts;
        }
        int scoreLine = scoreLine(assignment.getReadScoreLine());
        for (AssignmentRecordingEntity recording : safeList(assignmentRecordingDb
                .queryByAssignmentAndUserAndMode(assignment.getId(), userId, MODE_READ))) {
            if (recording != null && recording.getSectionId() != null && currentScore(recording) >= scoreLine) {
                counts.merge(recording.getSectionId(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * 统计某学生已达标的背诵板块。
     *
     * @param assignment 作业实体
     * @param userId     学生用户 id
     * @return 已达标的板块 id 集合
     */
    public Set<Long> recitePassedSections(AssignmentEntity assignment, Long userId) {
        Set<Long> passed = new HashSet<>();
        if (assignment == null || assignment.getId() == null || userId == null) {
            return passed;
        }
        int scoreLine = scoreLine(assignment.getReciteScoreLine());
        for (AssignmentRecordingEntity recording : safeList(assignmentRecordingDb
                .queryByAssignmentAndUserAndMode(assignment.getId(), userId, MODE_RECITE))) {
            if (recording != null && recording.getSectionId() != null && currentScore(recording) >= scoreLine) {
                passed.add(recording.getSectionId());
            }
        }
        return passed;
    }

    /**
     * 读是否完成：全部选读板块的有效读次数都达到作业要求的有效次数。
     *
     * @param assignment 作业实体
     * @param sections   作业板块
     * @param counts     板块 id 到有效读次数
     * @return 无选读板块或全部达标返回 true
     */
    public boolean readCompleted(AssignmentEntity assignment, List<AssignmentSectionEntity> sections,
                                 Map<Long, Integer> counts) {
        int required = readValidCount(assignment);
        for (AssignmentSectionEntity section : safeList(sections)) {
            if (section == null || !readEnabled(section)) {
                continue;
            }
            int valid = counts == null || section.getId() == null ? 0
                    : counts.getOrDefault(section.getId(), 0);
            if (valid < required) {
                return false;
            }
        }
        return true;
    }

    /**
     * 背是否完成：全部选背板块都已达标。
     *
     * @param assignment 作业实体
     * @param sections   作业板块
     * @param passed     已达标的板块 id 集合
     * @return 无选背板块或全部达标返回 true
     */
    public boolean reciteCompleted(AssignmentEntity assignment, List<AssignmentSectionEntity> sections,
                                   Set<Long> passed) {
        for (AssignmentSectionEntity section : safeList(sections)) {
            if (section == null || !reciteEnabled(section)) {
                continue;
            }
            if (passed == null || section.getId() == null || !passed.contains(section.getId())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 作业是否待完成：读未完成、背未完成或其它作业未提交。
     *
     * @param assignment 作业实体
     * @param sections   作业板块
     * @param userId     学生用户 id
     * @return 任一任务未完成返回 true
     */
    public boolean isPending(AssignmentEntity assignment, List<AssignmentSectionEntity> sections, Long userId) {
        Map<Long, Integer> counts = readValidCounts(assignment, userId);
        Set<Long> passed = recitePassedSections(assignment, userId);
        return !readCompleted(assignment, sections, counts)
                || !reciteCompleted(assignment, sections, passed)
                || otherStatus(assignment == null ? null : assignment.getId(), userId) == 0;
    }

    /**
     * 其它作业状态。
     *
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 状态：0 未提交，1 待批改，2 通过，3 不通过；无记录返回 0
     */
    public int otherStatus(Long assignmentId, Long userId) {
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignmentId, userId);
        return other == null || other.getStatus() == null ? 0 : other.getStatus();
    }

    /**
     * 其它作业人工分。
     *
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 人工分；无记录或未批改返回 null
     */
    public Integer otherScore(Long assignmentId, Long userId) {
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignmentId, userId);
        return other == null ? null : other.getManualScore();
    }

    /**
     * 当前总分：老师改分优先，否则取系统总分。
     *
     * @param recording 录音记录
     * @return 当前总分；无记录返回 0
     */
    public int currentScore(AssignmentRecordingEntity recording) {
        if (recording == null) {
            return 0;
        }
        Integer teacherScore = recording.getTeacherScore();
        if (teacherScore != null) {
            return teacherScore;
        }
        return recording.getSystemScore() == null ? 0 : recording.getSystemScore();
    }

    /**
     * 某板块当前有效读次数。
     *
     * @param assignment 作业实体
     * @param userId     学生用户 id
     * @param sectionId  板块 id
     * @return 有效读次数
     */
    public int readValidCountForSection(AssignmentEntity assignment, Long userId, Long sectionId) {
        if (sectionId == null) {
            return 0;
        }
        return readValidCounts(assignment, userId).getOrDefault(sectionId, 0);
    }

    /**
     * 作业要求的读有效次数。
     *
     * @param assignment 作业实体
     * @return 有效次数（默认 1）
     */
    public int readValidCount(AssignmentEntity assignment) {
        if (assignment == null || assignment.getReadValidCount() == null) {
            return DEFAULT_READ_VALID_COUNT;
        }
        return assignment.getReadValidCount();
    }

    /**
     * 读分数线。
     *
     * @param assignment 作业实体
     * @return 分数线（默认 60）
     */
    public int readScoreLine(AssignmentEntity assignment) {
        return assignment == null ? DEFAULT_SCORE_LINE : scoreLine(assignment.getReadScoreLine());
    }

    /**
     * 背分数线。
     *
     * @param assignment 作业实体
     * @return 分数线（默认 60）
     */
    public int reciteScoreLine(AssignmentEntity assignment) {
        return assignment == null ? DEFAULT_SCORE_LINE : scoreLine(assignment.getReciteScoreLine());
    }

    private static int scoreLine(Integer value) {
        return value == null ? DEFAULT_SCORE_LINE : value;
    }

    private static boolean readEnabled(AssignmentSectionEntity section) {
        return section.getReadEnabled() != null && section.getReadEnabled() == 1;
    }

    private static boolean reciteEnabled(AssignmentSectionEntity section) {
        return section.getReciteEnabled() != null && section.getReciteEnabled() == 1;
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }
}
