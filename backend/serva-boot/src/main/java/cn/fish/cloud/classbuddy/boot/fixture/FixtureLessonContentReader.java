package cn.fish.cloud.classbuddy.boot.fixture;

import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.content.LessonContentReader;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonAudioDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonPageDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSectionDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 教材内容夹具实现：从 classpath 读取固定课文，并把页图/音频以确定性文件 id 写入文件服务。
 *
 * <p>仅用于本地联调与自动化测试，REQ-003 教材页/板块能力落地后删除。
 * 资源首次访问时写入，线程安全且只写入一次。</p>
 */
@Service
@ConditionalOnProperty(name = "serva.lesson-content.provider", havingValue = "fixture")
public class FixtureLessonContentReader implements LessonContentReader {

    /** 课文内容夹具位置 */
    private static final String FIXTURE_LOCATION = "fixtures/lesson-content.json";

    /** 页图/音频资源目录 */
    private static final String RESOURCE_ROOT = "fixtures/";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final FileCoreService fileCoreService;

    private final LessonContentDTO lesson;

    private final List<FixtureResource> resources;

    private final Object uploadLock = new Object();

    /** 资源是否已全部写入 */
    private volatile boolean resourcesReady;

    public FixtureLessonContentReader(FileCoreService fileCoreService) {
        this.fileCoreService = fileCoreService;
        this.lesson = loadLesson();
        this.resources = collectResources(lesson);
    }

    @Override
    public List<LessonSummaryDTO> listLessons() {
        ensureResources();
        return List.of(toSummary(lesson));
    }

    @Override
    public LessonContentDTO getLesson(Long lessonId) {
        if (lessonId == null || !lessonId.equals(lesson.getLessonId())) {
            throw AssignmentErrorCode.LESSON_CONTENT_NOT_FOUND.toException();
        }
        ensureResources();
        return lesson;
    }

    /**
     * 首次访问时把夹具资源写入文件服务；已存在则跳过。
     */
    private void ensureResources() {
        if (resourcesReady) {
            return;
        }
        synchronized (uploadLock) {
            if (resourcesReady) {
                return;
            }
            for (FixtureResource resource : resources) {
                if (fileCoreService.exists(resource.fileId())) {
                    continue;
                }
                ClassPathResource fixture = new ClassPathResource(RESOURCE_ROOT + resource.fileId());
                try (InputStream inputStream = fixture.getInputStream()) {
                    fileCoreService.upload(inputStream, resource.fileId(), fixture.contentLength());
                }
                catch (IOException e) {
                    throw new IllegalStateException("写入教材内容夹具资源失败：" + resource.fileId(), e);
                }
            }
            resourcesReady = true;
        }
    }

    /**
     * 读取夹具 JSON，并用实际资源大小覆盖 JSON 中的大小。
     *
     * @return 课文内容
     */
    private static LessonContentDTO loadLesson() {
        ClassPathResource resource = new ClassPathResource(FIXTURE_LOCATION);
        try (InputStream inputStream = resource.getInputStream()) {
            LessonContentDTO content = OBJECT_MAPPER.readValue(inputStream, LessonContentDTO.class);
            fillResourceSizes(content);
            return content;
        }
        catch (IOException e) {
            throw new IllegalStateException("读取教材内容夹具失败：" + FIXTURE_LOCATION, e);
        }
    }

    /**
     * 把页图与音频的实际文件大小写回 DTO，避免 JSON 与资源文件漂移。
     *
     * @param content 课文内容
     */
    private static void fillResourceSizes(LessonContentDTO content) {
        if (content.getPages() == null) {
            return;
        }
        for (LessonPageDTO page : content.getPages()) {
            if (page.getImageFileId() != null) {
                page.setImageSize(resourceSize(page.getImageFileId()));
            }
            if (page.getSections() == null) {
                continue;
            }
            for (LessonSectionDTO section : page.getSections()) {
                LessonAudioDTO audio = section.getAudio();
                if (audio != null && audio.getFileId() != null) {
                    audio.setSize(resourceSize(audio.getFileId()));
                }
            }
        }
    }

    /**
     * 收集课文引用到的全部页图与音频文件 id。
     *
     * @param content 课文内容
     * @return 资源列表（按引用顺序去重）
     */
    private static List<FixtureResource> collectResources(LessonContentDTO content) {
        Map<String, FixtureResource> collected = new LinkedHashMap<>();
        if (content.getPages() == null) {
            return List.of();
        }
        for (LessonPageDTO page : content.getPages()) {
            if (page.getImageFileId() != null) {
                collected.put(page.getImageFileId(), new FixtureResource(page.getImageFileId()));
            }
            if (page.getSections() == null) {
                continue;
            }
            for (LessonSectionDTO section : page.getSections()) {
                LessonAudioDTO audio = section.getAudio();
                if (audio != null && audio.getFileId() != null) {
                    collected.put(audio.getFileId(), new FixtureResource(audio.getFileId()));
                }
            }
        }
        return List.copyOf(collected.values());
    }

    /**
     * 读取 classpath 资源大小。
     *
     * @param fileId 资源文件 id
     * @return 字节数
     */
    private static long resourceSize(String fileId) {
        ClassPathResource resource = new ClassPathResource(RESOURCE_ROOT + fileId);
        try {
            if (!resource.exists()) {
                throw new IllegalStateException("教材内容夹具资源不存在：" + fileId);
            }
            return resource.contentLength();
        }
        catch (IOException e) {
            throw new IllegalStateException("读取教材内容夹具资源失败：" + fileId, e);
        }
    }

    /**
     * 由课文内容生成摘要。
     *
     * @param content 课文内容
     * @return 课文摘要
     */
    private static LessonSummaryDTO toSummary(LessonContentDTO content) {
        int pageCount = content.getPages() == null ? 0 : content.getPages().size();
        int sectionCount = 0;
        if (content.getPages() != null) {
            for (LessonPageDTO page : content.getPages()) {
                sectionCount += page.getSections() == null ? 0 : page.getSections().size();
            }
        }
        LessonSummaryDTO summary = new LessonSummaryDTO();
        summary.setLessonId(content.getLessonId());
        summary.setTextbookName(content.getTextbookName());
        summary.setUnitName(content.getUnitName());
        summary.setLessonTitle(content.getLessonTitle());
        summary.setPageCount(pageCount);
        summary.setSectionCount(sectionCount);
        return summary;
    }

    /**
     * 夹具资源：确定性文件 id。
     *
     * @param fileId 文件 id
     */
    private record FixtureResource(String fileId) {
    }
}
