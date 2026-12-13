package cn.fish.cloud.classbuddy.boot.fixture;

import cn.fish.cloud.classbuddy.boot.config.LessonContentProperties;
import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.content.LessonContentReader;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonAudioDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonPageDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSectionDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSentenceDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 人教版三年级上册 Unit 1 本地导入读取器：从本地目录上传页图与板块范读音频到文件服务，并按清单返回页/板块。
 *
 * <p>仅用于本地联调，作为 REQ-003 A 落地前的真实课本页图来源；页图与音频文件不入 Git，
 * 放在 {@code serva.lesson-content.local-path} 指向的目录。音频由本地合成，清单内已带逐句时间轴，
 * 学生可听范读、逐句跟读并按范读时长自动提交。</p>
 */
@Service
@ConditionalOnProperty(name = "serva.lesson-content.provider", havingValue = "local-pep")
public class PepLocalLessonContentReader implements LessonContentReader {

    /** 内容清单位置 */
    private static final String MANIFEST_LOCATION = "fixtures/pep-g3-vol1-unit1.json";

    /** 页图与音频文件 id 前缀 */
    private static final String FILE_ID_PREFIX = "pep-g3-vol1-";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final FileCoreService fileCoreService;

    private final LessonContentProperties properties;

    private final LessonContentDTO lesson;

    private final Object uploadLock = new Object();

    /** 页图与音频是否已全部写入文件服务 */
    private volatile boolean assetsReady;

    public PepLocalLessonContentReader(FileCoreService fileCoreService, LessonContentProperties properties) {
        this.fileCoreService = fileCoreService;
        this.properties = properties;
        this.lesson = loadManifest();
    }

    @Override
    public List<LessonSummaryDTO> listLessons() {
        LessonSummaryDTO summary = new LessonSummaryDTO();
        summary.setLessonId(lesson.getLessonId());
        summary.setTextbookName(lesson.getTextbookName());
        summary.setUnitName(lesson.getUnitName());
        summary.setLessonTitle(lesson.getLessonTitle());
        int pageCount = lesson.getPages() == null ? 0 : lesson.getPages().size();
        int sectionCount = 0;
        if (lesson.getPages() != null) {
            for (LessonPageDTO page : lesson.getPages()) {
                sectionCount += page.getSections() == null ? 0 : page.getSections().size();
            }
        }
        summary.setPageCount(pageCount);
        summary.setSectionCount(sectionCount);
        return List.of(summary);
    }

    @Override
    public LessonContentDTO getLesson(Long lessonId) {
        if (lessonId == null || !lessonId.equals(lesson.getLessonId())) {
            throw AssignmentErrorCode.LESSON_CONTENT_NOT_FOUND.toException();
        }
        ensureAssets();
        return lesson;
    }

    /**
     * 首次读取时把本地页图与板块音频写入文件服务；已存在则跳过。
     */
    private void ensureAssets() {
        if (assetsReady) {
            return;
        }
        synchronized (uploadLock) {
            if (assetsReady) {
                return;
            }
            Path base = Paths.get(properties.getLocalPath()).toAbsolutePath().normalize();
            for (LessonPageDTO page : lesson.getPages()) {
                UploadedAsset image = upload(page.getImageFileId(), base, "课本页图");
                page.setImageFileId(image.fileId());
                page.setImageContentType("image/jpeg");
                page.setImageSize(image.size());
                for (LessonSectionDTO section : page.getSections()) {
                    LessonAudioDTO audio = section.getAudio();
                    if (audio == null || audio.getFileId() == null || audio.getFileId().isBlank()) {
                        continue;
                    }
                    UploadedAsset uploaded = upload(audio.getFileId(), base, "板块范读音频");
                    audio.setFileId(uploaded.fileId());
                    audio.setFileName(uploaded.localName());
                    audio.setContentType(hasText(audio.getContentType())
                            ? audio.getContentType() : "audio/wav");
                    audio.setSize(uploaded.size());
                    section.setHasSentenceTiming(hasSentenceTiming(section.getSentences()));
                }
            }
            assetsReady = true;
        }
    }

    /**
     * 把本地资源写入文件服务并返回确定性文件 id、文件名与大小。
     */
    private UploadedAsset upload(String rawFileId, Path base, String label) {
        String localName = localName(rawFileId);
        Path file = base.resolve(localName);
        if (!Files.isRegularFile(file)) {
            throw new BusinessException(AssignmentErrorCode.CONTENT_UNAVAILABLE.getCode(),
                    label + "未找到：" + file);
        }
        String fileId = FILE_ID_PREFIX + localName;
        long size;
        try {
            size = Files.size(file);
            if (!fileCoreService.exists(fileId)) {
                try (InputStream input = Files.newInputStream(file)) {
                    fileCoreService.upload(input, fileId, size);
                }
            }
        }
        catch (IOException e) {
            throw new BusinessException(AssignmentErrorCode.CONTENT_UNAVAILABLE.getCode(),
                    label + "读取失败：" + file, e);
        }
        return new UploadedAsset(fileId, localName, size);
    }

    /**
     * 句子是否全部带起止时间。
     */
    private static boolean hasSentenceTiming(List<LessonSentenceDTO> sentences) {
        if (sentences == null || sentences.isEmpty()) {
            return false;
        }
        for (LessonSentenceDTO sentence : sentences) {
            if (sentence == null || sentence.getStartMs() == null || sentence.getEndMs() == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * 从清单/已上传文件 id 中还原本地文件名。
     */
    private static String localName(String fileId) {
        if (fileId == null || fileId.isBlank()) {
            throw new BusinessException(AssignmentErrorCode.CONTENT_UNAVAILABLE.getCode(), "教材资源文件名为空");
        }
        return fileId.startsWith(FILE_ID_PREFIX) ? fileId.substring(FILE_ID_PREFIX.length()) : fileId;
    }

    /**
     * 读取内容清单。
     */
    private static LessonContentDTO loadManifest() {
        ClassPathResource resource = new ClassPathResource(MANIFEST_LOCATION);
        try (InputStream input = resource.getInputStream()) {
            Manifest manifest = OBJECT_MAPPER.readValue(input, Manifest.class);
            if (manifest.getLessons() == null || manifest.getLessons().isEmpty()) {
                throw new IllegalStateException("教材内容清单为空：" + MANIFEST_LOCATION);
            }
            LessonContentDTO content = manifest.getLessons().get(0);
            validate(content);
            return content;
        }
        catch (IOException e) {
            throw new IllegalStateException("读取教材内容清单失败：" + MANIFEST_LOCATION, e);
        }
    }

    /**
     * 清单结构校验：页与板块至少各一条。
     */
    private static void validate(LessonContentDTO content) {
        if (content.getPages() == null || content.getPages().isEmpty()) {
            throw new IllegalStateException("教材内容清单没有页：" + MANIFEST_LOCATION);
        }
        for (LessonPageDTO page : content.getPages()) {
            if (page.getSections() == null || page.getSections().isEmpty()) {
                throw new IllegalStateException("教材内容清单的页没有板块：" + page.getPageNo());
            }
            for (LessonSectionDTO section : page.getSections()) {
                if (section.getText() == null || section.getText().isBlank()) {
                    throw new IllegalStateException("教材内容清单的板块没有文字：" + section.getSectionId());
                }
            }
        }
    }

    /**
     * 已写入文件服务的本地资源。
     *
     * @param fileId    文件服务中的文件 id
     * @param localName 本地文件名
     * @param size      字节数
     */
    private record UploadedAsset(String fileId, String localName, long size) {
    }

    /**
     * 清单包装：一个文件可包含多篇课文。
     */
    @Getter
    @Setter
    public static class Manifest {

        private List<LessonContentDTO> lessons;
    }
}
