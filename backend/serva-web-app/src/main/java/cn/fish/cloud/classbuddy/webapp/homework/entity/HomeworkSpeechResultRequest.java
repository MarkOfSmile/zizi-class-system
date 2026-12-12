package cn.fish.cloud.classbuddy.webapp.homework.entity;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.Setter;

/**
 * 作业读/背评测结果上报请求。
 */
@Getter
@Setter
public class HomeworkSpeechResultRequest {

    /** 任务类型：2 读，3 背 */
    private Integer taskType;

    /** 课文快照 id */
    private Long lessonSnapshotId;

    /** 句序 */
    private Integer seq;

    /** 端侧评测会话 id，可选，仅用于日志留痕 */
    private String voiceId;

    /** 端侧评测结果对象，单次不超过 32KB */
    private JsonNode result;
}
