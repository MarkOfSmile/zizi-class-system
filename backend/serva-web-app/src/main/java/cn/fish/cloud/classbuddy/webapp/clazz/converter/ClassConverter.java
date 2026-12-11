package cn.fish.cloud.classbuddy.webapp.clazz.converter;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassDetailDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassMemberDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassCommand;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinClassResultDTO;
import cn.fish.cloud.classbuddy.core.clazz.entity.JoinPreviewDTO;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassDetailResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinPreviewResponse;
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
        response.setMembers(dto.getMembers() == null ? java.util.List.of()
                : dto.getMembers().stream().map(ClassConverter::toMemberResponse).toList());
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
        response.setCreatedAt(dto.getCreatedAt());
    }
}
