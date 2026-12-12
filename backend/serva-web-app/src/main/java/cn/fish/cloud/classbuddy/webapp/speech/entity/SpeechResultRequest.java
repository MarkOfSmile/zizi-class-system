package cn.fish.cloud.classbuddy.webapp.speech.entity;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.Setter;

/**
 * 个人跟读评测结果上报请求。
 */
@Getter
@Setter
public class SpeechResultRequest {

    /** 参考句 */
    private String referenceText;

    /** SDK 原始评测结果 */
    private JsonNode result;
}
