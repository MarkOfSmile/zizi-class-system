package cn.fish.cloud.classbuddy.webapp.common;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.UserErrorCode;
import cn.fish.cloud.classbuddy.core.user.UserCoreService;
import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 老师权限守卫。
 *
 * <p>老师身份不写入 JWT，由老师接口在每次请求时显式调用 {@link #requireTeacher()} 查库校验，
 * 避免令牌有效期内的撤权不生效。用户不存在与非老师统一返回 11004，不暴露账号存在性。</p>
 */
@Component
@RequiredArgsConstructor
public class TeacherGuard {

    private final UserCoreService userCoreService;

    /**
     * 校验当前登录用户为老师。
     *
     * <p>非老师、用户不存在或已删除均抛出 11004「无老师权限」。</p>
     */
    public void requireTeacher() {
        Long userId = CurrentUser.id();
        UserDTO user;
        try {
            user = userCoreService.queryById(userId);
        }
        catch (BusinessException e) {
            throw UserErrorCode.TEACHER_REQUIRED.toException();
        }
        if (!user.isTeacher()) {
            throw UserErrorCode.TEACHER_REQUIRED.toException();
        }
    }
}
