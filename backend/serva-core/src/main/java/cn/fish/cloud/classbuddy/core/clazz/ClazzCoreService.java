package cn.fish.cloud.classbuddy.core.clazz;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassDetailDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinPreviewDTO;

import java.util.List;

/**
 * 班级核心服务：老师建班/名单管理、学生加入与班级列表。
 */
public interface ClazzCoreService {

    /**
     * 老师班级列表。
     *
     * @param teacherId 老师用户 id
     * @return 班级摘要列表
     */
    List<ClassSummaryDTO> listForTeacher(Long teacherId);

    /**
     * 老师班级详情与名单。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @return 班级详情
     */
    ClassDetailDTO detailForTeacher(Long teacherId, Long classId);

    /**
     * 新建班级。
     *
     * @param teacherId 老师用户 id
     * @param name      班级名称
     * @return 新建后的班级摘要
     */
    ClassSummaryDTO create(Long teacherId, String name);

    /**
     * 修改班级名称。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @param name      新名称
     * @return 修改后的班级摘要
     */
    ClassSummaryDTO rename(Long teacherId, Long classId, String name);

    /**
     * 删除班级：班级与成员逻辑删除，学生端不再可见。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     */
    void delete(Long teacherId, Long classId);

    /**
     * 重新生成邀请码，旧码立即失效。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @return 修改后的班级摘要（含新邀请码）
     */
    ClassSummaryDTO regenerateInviteCode(Long teacherId, Long classId);

    /**
     * 添加待加入占位学生。
     *
     * @param teacherId   老师用户 id
     * @param classId     班级 id
     * @param displayName 学生姓名
     * @return 新建成员
     */
    ClassMemberDTO addPlaceholder(Long teacherId, Long classId, String displayName);

    /**
     * 修改成员显示姓名。
     *
     * @param teacherId   老师用户 id
     * @param classId     班级 id
     * @param memberId    成员 id
     * @param displayName 新姓名
     * @return 修改后的成员
     */
    ClassMemberDTO renameMember(Long teacherId, Long classId, Long memberId, String displayName);

    /**
     * 移出成员：成员逻辑删除，名单/汇总不再展示。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @param memberId  成员 id
     */
    void removeMember(Long teacherId, Long classId, Long memberId);

    /**
     * 学生已加入班级列表。
     *
     * @param userId 学生用户 id
     * @return 班级摘要列表（含待完成作业数）
     */
    List<ClassSummaryDTO> listForStudent(Long userId);

    /**
     * 按邀请码预览班级与可认领占位姓名。
     *
     * @param inviteCode 邀请码
     * @return 预览结果
     */
    JoinPreviewDTO previewJoin(String inviteCode);

    /**
     * 学生凭邀请码加入班级或认领占位姓名。
     *
     * @param userId  学生用户 id
     * @param command 加入命令
     * @return 加入结果
     */
    JoinClassResultDTO join(Long userId, JoinClassCommand command);
}
