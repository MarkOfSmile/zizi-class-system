package cn.fish.cloud.classbuddy.core.operations;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTextbookDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDetailDTO;

import java.util.List;

/**
 * 管理端编排服务：跨用户/班级子域的分页查询与不可逆操作。
 *
 * <p>不感知具体端；班级改名、邀请码与删除复用 {@code ClazzCoreService} 的既有校验，
 * 由本服务传入班级实际所属老师。</p>
 */
public interface OperationsCoreService {

    /**
     * 用户分页列表。
     *
     * @param keyword  手机号/昵称模糊关键字，可为空
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数，1~100
     * @return 用户分页
     */
    PageData<ManagedUserDTO> listUsers(String keyword, long pageNum, long pageSize);

    /**
     * 用户详情：基础信息、所在班级名称与任教班级名称。
     *
     * @param userId 用户 id
     * @return 用户详情
     */
    ManagedUserDetailDTO userDetail(Long userId);

    /**
     * 设置或取消教师标记。
     *
     * @param userId  用户 id
     * @param teacher true 设为老师，false 取消老师
     * @return 更新后的用户
     */
    ManagedUserDTO setTeacher(Long userId, boolean teacher);

    /**
     * 删除用户：逻辑删除用户及其班级成员关系，历史练习与作业结果保留。
     *
     * @param userId 用户 id
     */
    void deleteUser(Long userId);

    /**
     * 全部班级分页列表。
     *
     * @param keyword  班级名/老师手机号/老师昵称模糊关键字，可为空
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数，1~100
     * @return 班级分页
     */
    PageData<ManagedClassDTO> listClasses(String keyword, long pageNum, long pageSize);

    /**
     * 班级详情与成员列表。
     *
     * @param classId 班级 id
     * @return 班级详情
     */
    ManagedClassDetailDTO classDetail(Long classId);

    /**
     * 修改班级名称，复用老师侧名称校验。
     *
     * @param classId 班级 id
     * @param name    新名称
     * @return 更新后的班级
     */
    ManagedClassDTO renameClass(Long classId, String name);

    /**
     * 重新生成邀请码，旧码立即失效。
     *
     * @param classId 班级 id
     * @return 更新后的班级
     */
    ManagedClassDTO regenerateInviteCode(Long classId);

    /**
     * 删除班级，沿用老师删班级联语义。
     *
     * @param classId 班级 id
     */
    void deleteClass(Long classId);
    /**
     * 管理端选择课本导入班级；已导入的课本跳过。
     *
     * @param classId     班级 id
     * @param textbookIds 课本 id 列表
     * @return 导入后的班级课本文列表
     */
    List<ClassTextbookDTO> importClassTextbooks(Long classId, List<Long> textbookIds);

    /**
     * 管理端从班级移除已导入的课本。
     *
     * @param classId    班级 id
     * @param textbookId 课本 id
     */
    void removeClassTextbook(Long classId, Long textbookId);
}
