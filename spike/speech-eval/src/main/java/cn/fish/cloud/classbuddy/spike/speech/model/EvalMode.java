package cn.fish.cloud.classbuddy.spike.speech.model;

/**
 * 评测模式：单词 / 句子 / 段落。
 */
public enum EvalMode {
    WORD,
    SENTENCE,
    PARAGRAPH;

    /** 从 manifest 字符串解析，大小写不敏感。 */
    public static EvalMode parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("evalMode is required (WORD/SENTENCE/PARAGRAPH)");
        }
        return EvalMode.valueOf(value.trim().toUpperCase());
    }
}
