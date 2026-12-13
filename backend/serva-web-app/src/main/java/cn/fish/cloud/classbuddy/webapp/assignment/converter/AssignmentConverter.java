package cn.fish.cloud.classbuddy.webapp.assignment.converter;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionSelection;
import cn.fish.cloud.classbuddy.core.assignment.entity.PublishAssignmentCommand;
import cn.fish.cloud.classbuddy.core.assignment.entity.UpdateAssignmentCommand;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentSaveRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentSectionRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentUpdateRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业请求转换器：请求对象转 core 命令，空值安全。
 */
public final class AssignmentConverter {

    private AssignmentConverter() {
    }

    /**
     * 发布请求转命令。
     *
     * @param request 发布请求
     * @return 发布命令
     */
    public static PublishAssignmentCommand toPublishCommand(AssignmentSaveRequest request) {
        PublishAssignmentCommand command = new PublishAssignmentCommand();
        if (request == null) {
            return command;
        }
        command.setClassIds(request.getClassIds());
        command.setSections(toSelections(request.getSections()));
        command.setReadScoreLine(request.getReadScoreLine());
        command.setReadValidCount(request.getReadValidCount());
        command.setReciteScoreLine(request.getReciteScoreLine());
        command.setOtherDescription(request.getOtherDescription());
        command.setOtherTags(request.getOtherTags());
        command.setDueAt(request.getDueAt());
        command.setTitle(request.getTitle());
        return command;
    }

    /**
     * 修改请求转命令。
     *
     * @param request 修改请求
     * @return 修改命令
     */
    public static UpdateAssignmentCommand toUpdateCommand(AssignmentUpdateRequest request) {
        UpdateAssignmentCommand command = new UpdateAssignmentCommand();
        if (request == null) {
            return command;
        }
        command.setSections(toSelections(request.getSections()));
        command.setReadScoreLine(request.getReadScoreLine());
        command.setReadValidCount(request.getReadValidCount());
        command.setReciteScoreLine(request.getReciteScoreLine());
        command.setOtherDescription(request.getOtherDescription());
        command.setOtherTags(request.getOtherTags());
        command.setDueAt(request.getDueAt());
        return command;
    }

    /**
     * 板块选择请求转命令。
     *
     * @param sections 板块选择请求
     * @return 板块选择；入参为空时返回 null
     */
    private static List<AssignmentSectionSelection> toSelections(List<AssignmentSectionRequest> sections) {
        if (sections == null) {
            return null;
        }
        List<AssignmentSectionSelection> selections = new ArrayList<>(sections.size());
        for (AssignmentSectionRequest section : sections) {
            if (section == null) {
                selections.add(null);
                continue;
            }
            AssignmentSectionSelection selection = new AssignmentSectionSelection();
            selection.setLessonId(section.getLessonId());
            selection.setPageId(section.getPageId());
            selection.setSectionId(section.getSectionId());
            selection.setRead(Boolean.TRUE.equals(section.getRead()));
            selection.setRecite(Boolean.TRUE.equals(section.getRecite()));
            selections.add(selection);
        }
        return selections;
    }
}
