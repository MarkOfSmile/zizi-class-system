package cn.fish.cloud.classbuddy.core.homework.support;

import cn.fish.cloud.classbuddy.core.clazz.support.ClassTeacherAccessSupport;
import cn.fish.cloud.classbuddy.core.errorcode.HomeworkErrorCode;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业访问校验：学生可见性与老师归属。
 */
@Component
@RequiredArgsConstructor
public class HomeworkAccessSupport {

    private final HomeworkDb homeworkDb;

    private final HomeworkClassDb homeworkClassDb;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final ClassTeacherAccessSupport classTeacherAccessSupport;

    /**
     * 查询未删除作业，不存在返回 16001。
     *
     * @param homeworkId 作业 id
     * @return 作业实体
     */
    public HomeworkEntity requireHomework(Long homeworkId) {
        HomeworkEntity homework = homeworkId == null ? null : homeworkDb.queryById(homeworkId);
        if (homework == null) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        return homework;
    }

    /**
     * 校验老师对作业的归属。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @return 作业实体
     */
    public HomeworkEntity requireOwnedHomework(Long teacherId, Long homeworkId) {
        HomeworkEntity homework = requireHomework(homeworkId);
        if (teacherId == null || !teacherId.equals(homework.getTeacherId())) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        return homework;
    }

    /**
     * 校验老师是作业任一目标班级的教师（创建者或协作教师）。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @return 作业实体
     */
    public HomeworkEntity requireTeacherHomework(Long teacherId, Long homeworkId) {
        HomeworkEntity homework = requireHomework(homeworkId);
        if (!isClassTeacherOfHomework(homework, teacherId)) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        return homework;
    }

    /**
     * 判断老师是否为作业任一目标班级的教师。
     *
     * @param homework  作业
     * @param teacherId 老师用户 id
     * @return 是返回 true
     */
    public boolean isClassTeacherOfHomework(HomeworkEntity homework, Long teacherId) {
        if (homework == null || teacherId == null) {
            return false;
        }
        for (ClassEntity clazz : targetClasses(homework.getId())) {
            if (classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 校验学生对该作业可见：属于目标班级当前成员且加入时间不晚于发布时间。
     *
     * @param homework   作业
     * @param userId     学生用户 id
     * @return 命中的班级成员
     */
    public ClassMemberEntity requireVisibleMember(HomeworkEntity homework, Long userId) {
        if (userId == null) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        for (ClassEntity clazz : targetClasses(homework.getId())) {
            ClassMemberEntity member = classMemberDb.queryByClassAndUser(clazz.getId(), userId);
            if (member == null || member.getJoined() == null || member.getJoined() != 1) {
                continue;
            }
            if (member.getJoinedAt() != null
                    && homework.getPublishedAt() != null
                    && homework.getPublishedAt().isBefore(member.getJoinedAt())) {
                continue;
            }
            return member;
        }
        throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
    }

    /**
     * 查询作业目标班级（未删除）。
     *
     * @param homeworkId 作业 id
     * @return 班级列表
     */
    public List<ClassEntity> targetClasses(Long homeworkId) {
        List<HomeworkClassEntity> targets = homeworkClassDb.queryByHomework(homeworkId);
        if (targets.isEmpty()) {
            return List.of();
        }
        List<ClassEntity> classes = classDb.queryByIds(
                targets.stream().map(HomeworkClassEntity::getClassId).distinct().toList());
        List<ClassEntity> result = new ArrayList<>(classes.size());
        for (HomeworkClassEntity target : targets) {
            for (ClassEntity clazz : classes) {
                if (clazz.getId().equals(target.getClassId())) {
                    result.add(clazz);
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 判断作业是否仍发给该班级。
     *
     * @param homeworkId 作业 id
     * @param classId    班级 id
     * @return 是返回 true
     */
    public boolean targetsClass(Long homeworkId, Long classId) {
        return homeworkClassDb.queryByHomeworkAndClass(homeworkId, classId) != null;
    }
}
