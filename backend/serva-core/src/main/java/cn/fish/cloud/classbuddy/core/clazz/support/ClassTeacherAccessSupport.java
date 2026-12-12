package cn.fish.cloud.classbuddy.core.clazz.support;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 班级教师访问判断：创建者或协作教师均视为班级教师。
 */
@Component
@RequiredArgsConstructor
public class ClassTeacherAccessSupport {

    private final ClassTeacherDb classTeacherDb;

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
