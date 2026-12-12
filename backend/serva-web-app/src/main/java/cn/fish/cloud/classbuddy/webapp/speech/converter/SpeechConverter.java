package cn.fish.cloud.classbuddy.webapp.speech.converter;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.webapp.speech.entity.ReadingResultResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechCredentialResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechErrorWordResponse;

import java.util.List;

/**
 * 语音评测响应转换器。
 */
public final class SpeechConverter {

    private SpeechConverter() {
    }

    /**
     * 评测凭证业务对象转响应。
     *
     * @param dto 评测凭证业务对象
     * @return 评测凭证响应；入参为空时返回 null
     */
    public static SpeechCredentialResponse toCredentialResponse(SpeechCredentialDTO dto) {
        if (dto == null) {
            return null;
        }
        SpeechCredentialResponse response = new SpeechCredentialResponse();
        response.setMode(dto.getMode());
        response.setAppId(dto.getAppId());
        response.setSecretId(dto.getSecretId());
        response.setSecretKey(dto.getSecretKey());
        response.setToken(dto.getToken());
        response.setExpiredAt(dto.getExpiredAt());
        response.setScoreCoeff(dto.getScoreCoeff());
        response.setEngineType(dto.getEngineType());
        response.setEvalMode(dto.getEvalMode());
        return response;
    }

    /**
     * 个人跟读解析结果转响应；逐词状态不返回前端。
     *
     * @param dto 评测业务对象
     * @return 解析结果响应；入参为空时返回 null
     */
    public static ReadingResultResponse toReadingResultResponse(SpeechEvaluationDTO dto) {
        if (dto == null) {
            return null;
        }
        ReadingResultResponse response = new ReadingResultResponse();
        response.setScore(dto.getScore());
        response.setErrorWords(toErrorWords(dto.getErrorWords()));
        response.setExtraCount(dto.getExtraCount());
        return response;
    }

    private static List<SpeechErrorWordResponse> toErrorWords(List<SpeechErrorWordDTO> dtos) {
        if (dtos == null) {
            return List.of();
        }
        return dtos.stream().map(SpeechConverter::toErrorWord).toList();
    }

    private static SpeechErrorWordResponse toErrorWord(SpeechErrorWordDTO dto) {
        if (dto == null) {
            return null;
        }
        SpeechErrorWordResponse response = new SpeechErrorWordResponse();
        response.setWord(dto.getWord());
        response.setType(dto.getType());
        return response;
    }
}
