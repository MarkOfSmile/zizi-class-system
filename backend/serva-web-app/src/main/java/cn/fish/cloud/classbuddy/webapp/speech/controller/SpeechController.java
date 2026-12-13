package cn.fish.cloud.classbuddy.webapp.speech.controller;

import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.speech.converter.SpeechConverter;
import cn.fish.cloud.classbuddy.webapp.speech.entity.ReadingResultResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechCredentialResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechResultRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 端侧语音评测接口：签发凭证与解析手机上报的评测结果。
 */
@RestController
@RequestMapping("/api/v1/speech")
@RequiredArgsConstructor
public class SpeechController extends BaseController {

    private final SpeechCoreService speechCoreService;

    /**
     * 申请端侧评测凭证。
     *
     * @return mock 标记，或 STS 临时凭证与评测参数
     */
    @PostMapping("/credentials")
    public ResponseResult<SpeechCredentialResponse> credentials() {
        return result(SpeechConverter.toCredentialResponse(
                speechCoreService.credential(CurrentUser.id())));
    }

    /**
     * 解析个人跟读的一次评测结果。
     *
     * @param request 参考句与 SDK 原始结果
     * @return 分数、问题词与多读处数
     */
    @PostMapping("/results")
    public ResponseResult<ReadingResultResponse> parseResult(
            @RequestBody(required = false) SpeechResultRequest request) {
        SpeechResultRequest body = request == null ? new SpeechResultRequest() : request;
        String rawResult = body.getResult() == null ? null : body.getResult().toString();
        SpeechEvaluationDTO evaluation = speechCoreService.parseResult(body.getReferenceText(), rawResult,
                SpeechPurpose.SENTENCE);
        SpeechReportDTO report = speechCoreService.parseReport(body.getReferenceText(), rawResult);
        ReadingResultResponse response = SpeechConverter.toReadingResultResponse(evaluation);
        response.setReport(report);
        return result(response);
    }
}
