package cn.fish.cloud.classbuddy.core.clazz;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassDetailDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberAddResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSearchItemDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTextbookDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinApplyCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinRequestDTO;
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
     * 按手机号添加班级成员：教师账号加入为协作教师，普通账号加入为学生。
     *
     * @param teacherId   操作老师用户 id（须为班级创建者）
     * @param classId     班级 id
     * @param phone       目标用户手机号
     * @param displayName 学生显示姓名，可为空；为空时使用用户昵称
     * @return 添加结果
     */
    ClassMemberAddResultDTO addMemberByPhone(Long teacherId, Long classId, String phone, String displayName);

    /**
     * 移出协作教师：仅班级创建者可操作，创建者本人不可移出。
     *
     * @param teacherId 操作老师用户 id（须为班级创建者）
     * @param classId   班级 id
     * @param userId    被移出的教师用户 id
     */
    void removeTeacher(Long teacherId, Long classId, Long userId);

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

    /**
     * 学生按班级名称搜索可申请加入的班级。
     *
     * @param userId  学生用户 id
     * @param keyword 班级名称关键字
     * @return 搜索结果列表（最多 20 条）
     */
    List<ClassSearchItemDTO> searchForStudent(Long userId, String keyword);

    /**
     * 查询学生待老师审批的入班申请。
     *
     * @param userId 学生用户 id
     * @return 待处理申请列表
     */
    List<JoinRequestDTO> listPendingJoinRequestsForStudent(Long userId);

    /**
     * 学生提交入班申请，等待老师审批。
     *
     * @param userId  学生用户 id
     * @param command 申请命令
     * @return 新建的待处理申请
     */
    JoinRequestDTO applyJoin(Long userId, JoinApplyCommand command);

    /**
     * 老师同意入班申请，将申请人加入班级。
     *
     * @param teacherId 操作老师用户 id（须为班级创建者）
     * @param classId   班级 id
     * @param requestId 申请 id
     * @return 已同意的申请
     */
    JoinRequestDTO approveJoinRequest(Long teacherId, Long classId, Long requestId);

    /**
     * 老师拒绝入班申请。
     *
     * @param teacherId 操作老师用户 id（须为班级创建者）
     * @param classId   班级 id
     * @param requestId 申请 id
     * @return 已拒绝的申请
     */
    JoinRequestDTO rejectJoinRequest(Long teacherId, Long classId, Long requestId);

    /**
     * 查询班级已导入的课本（管理端/教师端共用）。
     *
     * @param classId 班级 id
     * @return 已导入课本文列表
     */
    List<ClassTextbookDTO> listClassTextbooks(Long classId);

    /**
     * 查询学生已加入班级导入的课本文列表（按课本去重）。
     *
     * @param userId 学生用户 id
     * @param grade  年级筛选，可为空
     * @return 课本文列表
     */
    List<ClassTextbookDTO> listClassTextbooksForStudent(Long userId, Integer grade);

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
