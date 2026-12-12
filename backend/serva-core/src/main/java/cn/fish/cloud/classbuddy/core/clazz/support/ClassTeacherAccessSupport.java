package cn.fish.cloud.classbuddy.core.clazz.support;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTeacherEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 班级教师访问判断：创建者或协作教师均视为班级教师。
 */
@Component
@RequiredArgsConstructor
public class ClassTeacherAccessSupport {

    private final ClassDb classDb;

    private final ClassTeacherDb classTeacherDb;

    /**
     * 查询教师创建或协作的全部未删除班级。
     *
     * @param teacherId 教师用户 id
     * @return 班级列表
     */
    public List<ClassEntity> listTeacherClasses(Long teacherId) {
        if (teacherId == null) {
            return List.of();
        }
        Map<Long, ClassEntity> classes = new LinkedHashMap<>();
        for (ClassEntity clazz : classDb.queryByTeacher(teacherId)) {
            classes.put(clazz.getId(), clazz);
        }
        List<Long> coClassIds = classTeacherDb.queryByUser(teacherId).stream()
                .map(ClassTeacherEntity::getClassId)
                .distinct()
                .toList();
        if (!coClassIds.isEmpty()) {
            for (ClassEntity clazz : classDb.queryByIds(coClassIds)) {
                classes.putIfAbsent(clazz.getId(), clazz);
            }
        }
        return List.copyOf(classes.values());
    }

    /**
     * 判断用户是否为班级教师。
     *
     * @param clazz     班级
     * @param teacherId 用户 id
     * @return 是班级教师返回 true
     */
    public boolean isClassTeacher(ClassEntity clazz, Long teacherId) {
        if (clazz == null || teacherId == null) {
            return false;
        }
        if (teacherId.equals(clazz.getTeacherId())) {
            return true;
        }
        return classTeacherDb.queryByClassAndUser(clazz.getId(), teacherId) != null;
    }
}
