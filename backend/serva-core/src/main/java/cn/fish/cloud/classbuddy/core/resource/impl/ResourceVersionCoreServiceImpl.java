package cn.fish.cloud.classbuddy.core.resource.impl;

import cn.fish.cloud.classbuddy.core.resource.ResourceVersionCoreService;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTextbookEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * 资源版本核心服务实现：按固定顺序拼接数据行后计算 SHA-256。
 */
@Service
@RequiredArgsConstructor
public class ResourceVersionCoreServiceImpl implements ResourceVersionCoreService {

    private static final String HASH_ALGORITHM = "SHA-256";

    private static final char LINE_SEPARATOR = '\n';

    private static final char FIELD_SEPARATOR = '|';

    private static final String TEXTBOOK_LABEL = "TB";

    private static final String LESSON_LABEL = "LS";

    private static final String SENTENCE_LABEL = "SE";

    private static final String CLASS_TEXTBOOK_LABEL = "CT";

    private final TextbookDb textbookDb;

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final ClassTextbookDb classTextbookDb;

    @Override
    public String currentVersion() {
        StringBuilder fingerprint = new StringBuilder();
        appendTextbooks(fingerprint);
        appendLessons(fingerprint);
        appendSentences(fingerprint);
        appendClassTextbooks(fingerprint);
        return sha256(fingerprint.toString());
    }

    /**
     * 拼接课本行：id、更新时间。
     */
    private void appendTextbooks(StringBuilder fingerprint) {
        List<TextbookEntity> rows = new ArrayList<>(textbookDb.queryAll());
        rows.sort(Comparator.comparing(TextbookEntity::getId,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        for (TextbookEntity row : rows) {
            appendLine(fingerprint, TEXTBOOK_LABEL, text(row.getId()), text(row.getUpdatedAt()));
        }
    }

    /**
     * 拼接课文行：id、更新时间、音频文件 id；替换音频即改变版本。
     */
    private void appendLessons(StringBuilder fingerprint) {
        List<LessonEntity> rows = new ArrayList<>(lessonDb.queryAllActive());
        rows.sort(Comparator.comparing(LessonEntity::getId,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        for (LessonEntity row : rows) {
            appendLine(fingerprint, LESSON_LABEL, text(row.getId()), text(row.getUpdatedAt()),
                    text(row.getAudioFileId()));
        }
    }

    /**
     * 拼接句子行：id、更新时间。
     */
    private void appendSentences(StringBuilder fingerprint) {
        List<LessonSentenceEntity> rows = new ArrayList<>(lessonSentenceDb.queryAllActive());
        rows.sort(Comparator.comparing(LessonSentenceEntity::getId,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        for (LessonSentenceEntity row : rows) {
            appendLine(fingerprint, SENTENCE_LABEL, text(row.getId()), text(row.getUpdatedAt()));
        }
    }

    /**
     * 拼接班级课本关联行：id、更新时间；管理端导入或移除班级课本后版本变化。
     */
    private void appendClassTextbooks(StringBuilder fingerprint) {
        List<ClassTextbookEntity> rows = new ArrayList<>(classTextbookDb.queryAllActive());
        rows.sort(Comparator.comparing(ClassTextbookEntity::getId,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        for (ClassTextbookEntity row : rows) {
            appendLine(fingerprint, CLASS_TEXTBOOK_LABEL, text(row.getId()), text(row.getUpdatedAt()));
        }
    }

    private static void appendLine(StringBuilder fingerprint, String label, String... fields) {
        fingerprint.append(label);
        for (String field : fields) {
            fingerprint.append(FIELD_SEPARATOR).append(field);
        }
        fingerprint.append(LINE_SEPARATOR);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 算法不可用", e);
        }
    }
}
