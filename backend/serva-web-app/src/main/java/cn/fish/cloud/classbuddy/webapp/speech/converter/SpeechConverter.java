package cn.fish.cloud.classbuddy.webapp.speech.converter;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechErrorWordResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechEvaluationResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechWordStatusResponse;

import java.util.List;

/**
 * 语音评测结果转换器。
 */
public final class SpeechConverter {

    private SpeechConverter() {
    }

    /**
     * 评测业务对象转响应。
     *
     * @param dto 评测业务对象
     * @return 评测响应；入参为空时返回 null
     */
    public static SpeechEvaluationResponse toResponse(SpeechEvaluationDTO dto) {
        if (dto == null) {
            return null;
        }
        SpeechEvaluationResponse response = new SpeechEvaluationResponse();
        response.setScore(dto.getScore());
        response.setErrorWords(dto.getErrorWords() == null ? List.of()
                : dto.getErrorWords().stream().map(SpeechConverter::toWordResponse).toList());
        response.setWords(dto.getWords() == null ? List.of()
                : dto.getWords().stream().map(SpeechConverter::toStatusResponse).toList());
        return response;
    }

    private static SpeechWordStatusResponse toStatusResponse(SpeechWordStatusDTO dto) {
        if (dto == null) {
            return null;
        }
        SpeechWordStatusResponse response = new SpeechWordStatusResponse();
        response.setWord(dto.getWord());
        response.setStatus(dto.getStatus());
        return response;
    }

    private static SpeechErrorWordResponse toWordResponse(SpeechErrorWordDTO dto) {
        if (dto == null) {
            return null;
        }
        SpeechErrorWordResponse response = new SpeechErrorWordResponse();
        response.setWord(dto.getWord());
        response.setType(dto.getType());
        return response;
    }
}
