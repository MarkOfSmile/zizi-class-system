package cn.fish.cloud.classbuddy.core.lesson.content;

import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonAudioDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonPageDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSectionDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSentenceDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 基于教材库的课文内容读取器：读取 {@code cs_textbook}/{@code cs_lesson}/{@code cs_lesson_sentence}。
 *
 * <p>当前教材库只保存课文级内容（文字、句子与示范音频，没有页图与人工框选），因此每篇课文映射为
 * 一页、一个覆盖整页的板块：板块编号按标题中的 Part A/B/C 或 Ready 推导，页内文字与逐句时间来自
 * 课文句子，音频来自课文示范音频。页序取课文在所属课本内的顺序，作为页面上显示的页码。</p>
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "serva.lesson-content.provider", havingValue = "textbook")
public class TextbookLessonContentReader implements LessonContentReader {

    private static final Pattern PART_PATTERN = Pattern.compile("(?i)\\bpart\\s*([a-z])\\b");

    private static final String DEFAULT_SECTION_CODE = "A";

    private static final String READY_SECTION_CODE = "R";

    private static final String DEFAULT_AUDIO_CONTENT_TYPE = "audio/mpeg";

    private final TextbookDb textbookDb;

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    @Override
    public List<LessonSummaryDTO> listLessons() {
        List<LessonSummaryDTO> result = new ArrayList<>();
        for (TextbookEntity textbook : textbookDb.queryAll()) {
            for (LessonEntity lesson : lessonDb.queryByTextbook(textbook.getId())) {
                if (!hasContent(lesson)) {
                    continue;
                }
                result.add(toSummary(textbook, lesson));
            }
        }
        return result;
    }

    @Override
    public LessonContentDTO getLesson(Long lessonId) {
        LessonEntity lesson = lessonId == null ? null : lessonDb.queryById(lessonId);
        if (lesson == null || !hasContent(lesson)) {
            throw AssignmentErrorCode.LESSON_CONTENT_NOT_FOUND.toException();
        }
        TextbookEntity textbook = textbookDb.queryById(lesson.getTextbookId());
        if (textbook == null) {
            throw AssignmentErrorCode.LESSON_CONTENT_NOT_FOUND.toException();
        }
        List<LessonSentenceDTO> sentences = loadSentences(lesson);
        String text = joinText(sentences, lesson.getContent());
        if (text.isBlank()) {
            throw AssignmentErrorCode.CONTENT_UNAVAILABLE.toException();
        }
        int pageNo = pageNoOf(lesson);

        LessonSectionDTO section = new LessonSectionDTO();
        section.setSectionId(lesson.getId());
        section.setCode(sectionCode(lesson.getTitle()));
        section.setTitle(lesson.getTitle() == null ? "" : lesson.getTitle());
        section.setSort(1);
        section.setBoxX(0D);
        section.setBoxY(0D);
        section.setBoxW(1D);
        section.setBoxH(1D);
        section.setText(text);
        section.setSentences(sentences);
        section.setHasSentenceTiming(hasSentenceTiming(sentences));
        section.setAudio(toAudio(lesson));

        LessonPageDTO page = new LessonPageDTO();
        page.setPageId(lesson.getId());
        page.setPageNo(pageNo);
        page.setSourceIndex(pageNo);
        page.setSections(new ArrayList<>(List.of(section)));

        LessonContentDTO content = new LessonContentDTO();
        content.setLessonId(lesson.getId());
        content.setTextbookName(textbook.getName());
        content.setUnitName(lesson.getUnitName());
        content.setLessonTitle(lesson.getTitle());
        content.setPages(new ArrayList<>(List.of(page)));
        return content;
    }

    /**
     * 课文是否具备可布置内容：有正文或有句子。
     */
    private static boolean hasContent(LessonEntity lesson) {
        if (lesson == null) {
            return false;
        }
        if (lesson.getContent() != null && !lesson.getContent().isBlank()) {
            return true;
        }
        return lesson.getSentenceCount() != null && lesson.getSentenceCount() > 0;
    }

    private static LessonSummaryDTO toSummary(TextbookEntity textbook, LessonEntity lesson) {
        LessonSummaryDTO summary = new LessonSummaryDTO();
        summary.setLessonId(lesson.getId());
        summary.setTextbookId(textbook.getId());
        summary.setTextbookName(textbook.getName());
        summary.setGrade(textbook.getGrade());
        summary.setSemester(textbook.getSemester());
        summary.setUnitName(lesson.getUnitName());
        summary.setUnitSort(lesson.getUnitSort());
        summary.setLessonTitle(lesson.getTitle());
        summary.setPageCount(1);
        summary.setSectionCount(1);
        return summary;
    }

    /**
     * 读取课文句子并转为教材句子；无句子时返回空列表。
     */
    private List<LessonSentenceDTO> loadSentences(LessonEntity lesson) {
        List<LessonSentenceDTO> result = new ArrayList<>();
        List<LessonSentenceEntity> rows = lessonSentenceDb.queryByLesson(lesson.getId());
        int index = 1;
        for (LessonSentenceEntity row : rows) {
            if (row == null || row.getText() == null || row.getText().isBlank()) {
                continue;
            }
            int seq = row.getSeq() == null || row.getSeq() <= 0 ? index : row.getSeq();
            LessonSentenceDTO sentence = new LessonSentenceDTO();
            sentence.setSeq(seq);
            sentence.setLineNo(seq);
            sentence.setRoleName(null);
            sentence.setText(row.getText());
            sentence.setStartMs(row.getStartMs());
            sentence.setEndMs(row.getEndMs());
            result.add(sentence);
            index++;
        }
        return result;
    }

    /**
     * 拼接句子文字；无句子时退回课文正文。
     */
    private static String joinText(List<LessonSentenceDTO> sentences, String content) {
        if (!sentences.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            for (LessonSentenceDTO sentence : sentences) {
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(sentence.getText().trim());
            }
            return builder.toString();
        }
        return content == null ? "" : content.trim();
    }

    /**
     * 页序：课文在所属课本全部未删除课文中的顺序（从 1 开始）。
     */
    private int pageNoOf(LessonEntity lesson) {
        List<LessonEntity> lessons = lessonDb.queryByTextbook(lesson.getTextbookId());
        for (int i = 0; i < lessons.size(); i++) {
            if (lesson.getId().equals(lessons.get(i).getId())) {
                return i + 1;
            }
        }
        return 1;
    }

    /**
     * 板块编号：优先取标题中的 Part A/B/C，其次 Ready 记为 R，其余记为 A。
     */
    private static String sectionCode(String title) {
        if (title == null || title.isBlank()) {
            return DEFAULT_SECTION_CODE;
        }
        Matcher matcher = PART_PATTERN.matcher(title);
        if (matcher.find()) {
            return matcher.group(1).toUpperCase(Locale.ROOT);
        }
        if (title.toLowerCase(Locale.ROOT).contains("ready")) {
            return READY_SECTION_CODE;
        }
        return DEFAULT_SECTION_CODE;
    }

    /**
     * 句子是否全部带起止时间。
     */
    private static boolean hasSentenceTiming(List<LessonSentenceDTO> sentences) {
        if (sentences == null || sentences.isEmpty()) {
            return false;
        }
        for (LessonSentenceDTO sentence : sentences) {
            if (sentence.getStartMs() == null || sentence.getEndMs() == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 取课文示范音频元数据；无音频返回 null。
     */
    private static LessonAudioDTO toAudio(LessonEntity lesson) {
        if (lesson.getAudioFileId() == null || lesson.getAudioFileId().isBlank()) {
            return null;
        }
        LessonAudioDTO audio = new LessonAudioDTO();
        audio.setFileId(lesson.getAudioFileId());
        audio.setFileName(lesson.getAudioFileName());
        audio.setContentType(hasText(lesson.getAudioContentType())
                ? lesson.getAudioContentType() : DEFAULT_AUDIO_CONTENT_TYPE);
        audio.setSize(lesson.getAudioSize());
        audio.setDurationMs(lesson.getAudioDurationMs());
        return audio;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
