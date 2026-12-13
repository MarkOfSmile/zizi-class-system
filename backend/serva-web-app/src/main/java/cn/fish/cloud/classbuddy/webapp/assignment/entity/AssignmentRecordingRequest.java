package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.Setter;

/**
 * 提交整段读/背评测结果请求。
 */
@Getter
@Setter
public class AssignmentRecordingRequest {

    /** 模式：1 读，2 背 */
    private Integer mode;

    /** SDK 原始评测结果 */
    private JsonNode result;
}
