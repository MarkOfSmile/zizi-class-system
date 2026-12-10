package cn.fish.cloud.classbuddy.webapp.speech.controller;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.speech.converter.SpeechConverter;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechEvaluationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 句子语音评测接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/speech")
@RequiredArgsConstructor
public class SpeechEvaluationController extends BaseController {

    private static final String TEMP_PREFIX = "speech-upload-";

    private static final String TEMP_DEFAULT_SUFFIX = ".tmp";

    private final SpeechCoreService speechCoreService;

    /**
     * 上传单句录音并执行评测。
     *
     * @param lessonId      课文 id
     * @param sentenceSeq   句子序号
     * @param referenceText 参考文本
     * @param audio         录音文件
     * @return 分数与问题词
     */
    @PostMapping(value = "/evaluations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseResult<SpeechEvaluationResponse> evaluate(@RequestParam(required = false) Long lessonId,
                                                             @RequestParam(required = false) Integer sentenceSeq,
                                                             @RequestParam(required = false) String referenceText,
                                                             @RequestPart(value = "audio", required = false)
                                                             MultipartFile audio) {
        if (audio == null || audio.isEmpty()) {
            throw SpeechErrorCode.AUDIO_EMPTY.toException();
        }
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(TEMP_PREFIX, suffixOf(audio.getOriginalFilename()));
            try (InputStream inputStream = audio.getInputStream()) {
                Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            SpeechEvaluationDTO result = speechCoreService.evaluate(CurrentUser.id(), lessonId, sentenceSeq,
                    referenceText, tempFile, audio.getOriginalFilename(), audio.getContentType(), audio.getSize());
            return result(SpeechConverter.toResponse(result));
        }
        catch (IOException e) {
            throw new BusinessException(SpeechErrorCode.AUDIO_PROCESS_FAILED.getCode(),
                    SpeechErrorCode.AUDIO_PROCESS_FAILED.getMessage(), e);
        }
        finally {
            deleteTempFile(tempFile);
        }
    }

    /**
     * 取原文件扩展名作为临时文件后缀；无扩展名或含非法字符时使用 .tmp。
     */
    private static String suffixOf(String fileName) {
        if (fileName == null) {
            return TEMP_DEFAULT_SUFFIX;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return TEMP_DEFAULT_SUFFIX;
        }
        String suffix = fileName.substring(dot).replaceAll("[^A-Za-z0-9.]", "");
        return suffix.length() <= 1 ? TEMP_DEFAULT_SUFFIX : suffix;
    }

    private static void deleteTempFile(Path tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        }
        catch (IOException e) {
            log.warn("删除评测录音临时文件失败，file={}", tempFile, e);
        }
    }
}
