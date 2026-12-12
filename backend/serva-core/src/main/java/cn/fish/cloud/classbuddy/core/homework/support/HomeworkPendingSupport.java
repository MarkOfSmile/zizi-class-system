package cn.fish.cloud.classbuddy.core.homework.support;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 学生待完成作业统计。
 */
@Component
@RequiredArgsConstructor
public class HomeworkPendingSupport {

    /** 单次扫描页大小 */
    private static final long SCAN_PAGE_SIZE = 100;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final HomeworkDb homeworkDb;

    private final HomeworkTaskSupport homeworkTaskSupport;

    /**
     * 统计学生在某班待完成作业数；非本班成员返回 0。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @return 待完成数
     */
    public long countPending(Long userId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        ClassMemberEntity member = clazz == null || userId == null ? null
                : classMemberDb.queryByClassAndUser(classId, userId);
        if (member == null || member.getJoined() == null || member.getJoined() != 1) {
            return 0;
        }
        long pageNum = 1;
        long pending = 0;
        long total = homeworkDb.countVisible(classId, member.getJoinedAt());
        while (true) {
            List<HomeworkEntity> homeworks = homeworkDb.queryVisiblePage(classId, member.getJoinedAt(), pageNum,
                    SCAN_PAGE_SIZE);
            for (HomeworkEntity homework : homeworks) {
                if (isPending(homework, userId)) {
                    pending++;
                }
            }
            if (homeworks.isEmpty() || pageNum * SCAN_PAGE_SIZE >= total) {
                break;
            }
            pageNum++;
        }
        return pending;
    }

    /**
     * 判断学生在某班是否存在待完成作业；非本班成员返回 false。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @return 存在待完成作业返回 true
     */
    public boolean hasPending(Long userId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        ClassMemberEntity member = clazz == null || userId == null ? null
                : classMemberDb.queryByClassAndUser(classId, userId);
        if (member == null || member.getJoined() == null || member.getJoined() != 1) {
            return false;
        }
        long pageNum = 1;
        long total = homeworkDb.countVisible(classId, member.getJoinedAt());
        while (true) {
            List<HomeworkEntity> homeworks = homeworkDb.queryVisiblePage(classId, member.getJoinedAt(), pageNum,
                    SCAN_PAGE_SIZE);
            for (HomeworkEntity homework : homeworks) {
                if (isPending(homework, userId)) {
                    return true;
                }
            }
            if (homeworks.isEmpty() || pageNum * SCAN_PAGE_SIZE >= total) {
                return false;
            }
            pageNum++;
        }
    }

    private boolean isPending(HomeworkEntity homework, Long userId) {
        List<cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity> lessons =
                homeworkTaskSupport.lessons(homework.getId());
        var listen = homeworkTaskSupport.listenTask(homework, lessons, userId);
        if (!listen.getLessons().isEmpty() && listen.getStatus() != 2) {
            return true;
        }
        var read = homeworkTaskSupport.task(homework, lessons, userId, HomeworkTaskSupport.TASK_READ);
        if (read.getStatus() != 2 || read.getAttemptedSentences() < read.getTotalSentences()) {
            return true;
        }
        var recite = homeworkTaskSupport.task(homework, lessons, userId, HomeworkTaskSupport.TASK_RECITE);
        if (recite.getStatus() != 2 || recite.getAttemptedSentences() < recite.getTotalSentences()) {
            return true;
        }
        Integer writingStatus = homeworkTaskSupport.writing(homework, userId).getStatus();
        return writingStatus == null || (writingStatus != HomeworkTaskSupport.WRITING_PENDING
                && writingStatus != HomeworkTaskSupport.WRITING_PASSED);
    }
}
