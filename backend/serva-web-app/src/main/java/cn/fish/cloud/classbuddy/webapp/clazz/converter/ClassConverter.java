package cn.fish.cloud.classbuddy.webapp.clazz.converter;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassDetailDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberAddResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSearchItemDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTextbookDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTeacherDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinApplyCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinPreviewDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinRequestDTO;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.AddMemberByPhoneResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassDetailResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassSearchResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassTeacherResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassTextbookResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinApplyRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinPreviewResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinRequestResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.MemberResponse;

/**
 * 班级响应转换器。
 */
public final class ClassConverter {

    private ClassConverter() {
    }

    /**
     * 班级摘要业务对象转响应。
     *
     * @param dto 班级摘要
     * @return 班级响应；入参为空时返回 null
     */
    public static ClassResponse toResponse(ClassSummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassResponse response = new ClassResponse();
        copy(dto, response);
        return response;
    }

    /**
     * 班级详情业务对象转响应。
     *
     * @param dto 班级详情
     * @return 班级详情响应；入参为空时返回 null
     */
    public static ClassDetailResponse toDetailResponse(ClassDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassDetailResponse response = new ClassDetailResponse();
        copy(dto, response);
        copyAssignmentStats(dto, response);
        response.setTeachers(dto.getTeachers() == null ? java.util.List.of()
                : dto.getTeachers().stream().map(ClassConverter::toTeacherResponse).toList());
        response.setMembers(dto.getMembers() == null ? java.util.List.of()
                : dto.getMembers().stream().map(ClassConverter::toMemberResponse).toList());
        response.setJoinRequests(dto.getJoinRequests() == null ? java.util.List.of()
                : dto.getJoinRequests().stream().map(ClassConverter::toJoinRequestResponse).toList());
        response.setTextbooks(dto.getTextbooks() == null ? java.util.List.of()
                : dto.getTextbooks().stream().map(ClassConverter::toClassTextbookResponse).toList());
        return response;
    }

    /**
     * 班级已导入课本业务对象转响应。
     *
     * @param dto 班级课本文对象
     * @return 班级课本响应；入参为空时返回 null
     */
    public static ClassTextbookResponse toClassTextbookResponse(ClassTextbookDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassTextbookResponse response = new ClassTextbookResponse();
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setGrade(dto.getGrade());
        response.setSemester(dto.getSemester());
        response.setUnitCount(dto.getUnitCount());
        response.setLessonCount(dto.getLessonCount());
        response.setImportedAt(dto.getImportedAt());
        return response;
    }

    /**
     * 班级搜索结果业务对象转响应。
     *
     * @param dto 搜索结果
     * @return 搜索响应；入参为空时返回 null
     */
    public static ClassSearchResponse toSearchResponse(ClassSearchItemDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassSearchResponse response = new ClassSearchResponse();
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setTeacherName(dto.getTeacherName());
        response.setMemberCount(dto.getMemberCount());
        response.setJoinedCount(dto.getJoinedCount());
        response.setJoinStatus(dto.getJoinStatus());
        response.setCreatedAt(dto.getCreatedAt());
        return response;
    }

    /**
     * 入班申请业务对象转响应。
     *
     * @param dto 入班申请
     * @return 入班申请响应；入参为空时返回 null
     */
    public static JoinRequestResponse toJoinRequestResponse(JoinRequestDTO dto) {
        if (dto == null) {
            return null;
        }
        JoinRequestResponse response = new JoinRequestResponse();
        response.setId(dto.getId());
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setUserId(dto.getUserId());
        response.setDisplayName(dto.getDisplayName());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        response.setStatus(dto.getStatus());
        response.setCreatedAt(dto.getCreatedAt());
        response.setReviewedAt(dto.getReviewedAt());
        return response;
    }

    /**
     * 入班申请请求转命令。
     *
     * @param request 入班申请请求
     * @return 入班申请命令
     */
    public static JoinApplyCommand toApplyCommand(JoinApplyRequest request) {
        JoinApplyCommand command = new JoinApplyCommand();
        if (request != null) {
            command.setClassId(request.getClassId());
            command.setDisplayName(request.getDisplayName());
        }
        return command;
    }

    /**
     * 班级教师业务对象转响应。
     *
     * @param dto 班级教师
     * @return 班级教师响应；入参为空时返回 null
     */
    public static ClassTeacherResponse toTeacherResponse(ClassTeacherDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassTeacherResponse response = new ClassTeacherResponse();
        response.setUserId(dto.getUserId());
        response.setDisplayName(dto.getDisplayName());
        response.setPhone(dto.getPhone());
        response.setOwner(dto.isOwner());
        return response;
    }

    /**
     * 按手机号添加成员结果转响应。
     *
     * @param dto 添加结果
     * @return 添加响应；入参为空时返回 null
     */
    public static AddMemberByPhoneResponse toAddMemberResponse(ClassMemberAddResultDTO dto) {
        if (dto == null) {
            return null;
        }
        AddMemberByPhoneResponse response = new AddMemberByPhoneResponse();
        response.setType(dto.getType());
        response.setTeacher(toTeacherResponse(dto.getTeacher()));
        response.setMember(toMemberResponse(dto.getMember()));
        return response;
    }

    /**
     * 成员业务对象转响应。
     *
     * @param dto 成员业务对象
     * @return 成员响应；入参为空时返回 null
     */
    public static MemberResponse toMemberResponse(ClassMemberDTO dto) {
        if (dto == null) {
            return null;
        }
        MemberResponse response = new MemberResponse();
        response.setId(dto.getId());
        response.setUserId(dto.getUserId());
        response.setDisplayName(dto.getDisplayName());
        response.setJoined(dto.isJoined());
        response.setJoinedAt(dto.getJoinedAt());
        response.setPendingHomework(dto.isPendingHomework());
        return response;
    }

    /**
     * 加入预览业务对象转响应。
     *
     * @param dto 预览业务对象
     * @return 预览响应；入参为空时返回 null
     */
    public static JoinPreviewResponse toPreviewResponse(JoinPreviewDTO dto) {
        if (dto == null) {
            return null;
        }
        JoinPreviewResponse response = new JoinPreviewResponse();
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setPlaceholders(dto.getPlaceholders() == null ? java.util.List.of()
                : dto.getPlaceholders().stream().map(ClassConverter::toMemberResponse).toList());
        return response;
    }

    /**
     * 加入结果业务对象转响应。
     *
     * @param dto 加入结果
     * @return 加入响应；入参为空时返回 null
     */
    public static JoinClassResponse toJoinResponse(JoinClassResultDTO dto) {
        if (dto == null) {
            return null;
        }
        JoinClassResponse response = new JoinClassResponse();
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setMember(toMemberResponse(dto.getMember()));
        return response;
    }

    /**
     * 加入请求转命令。
     *
     * @param request 加入请求
     * @return 加入命令
     */
    public static JoinClassCommand toCommand(JoinClassRequest request) {
        JoinClassCommand command = new JoinClassCommand();
        if (request != null) {
            command.setInviteCode(request.getInviteCode());
            command.setDisplayName(request.getDisplayName());
            command.setClaimedMemberId(request.getClaimedMemberId());
        }
        return command;
    }

    private static void copy(ClassSummaryDTO dto, ClassResponse response) {
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setInviteCode(dto.getInviteCode());
        response.setMemberCount(dto.getMemberCount());
        response.setJoinedCount(dto.getJoinedCount());
        response.setPendingHomeworkCount(dto.getPendingHomeworkCount());
        response.setLatestSummaryStatus(dto.getLatestSummaryStatus());
        response.setOwner(dto.isOwner());
        response.setCreatedAt(dto.getCreatedAt());
    }

    /**
     * 班级详情专有作业概况字段复制。
     *
     * @param dto      班级详情
     * @param response 班级详情响应
     */
    private static void copyAssignmentStats(ClassDetailDTO dto, ClassDetailResponse response) {
        response.setAssignmentCount(dto.getAssignmentCount());
        response.setPendingCount(dto.getPendingCount());
        response.setLatestAssignmentAt(dto.getLatestAssignmentAt());
    }
}
