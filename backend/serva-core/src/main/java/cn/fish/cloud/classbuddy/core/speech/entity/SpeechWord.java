package cn.fish.cloud.classbuddy.core.speech.entity;

/**
 * 单词级评测结果。
 *
 * @param word          识别到的单词
 * @param referenceWord 参考文本中的单词
 * @param score         单词得分；无法判定时为 null
 * @param matchTag      厂商原始匹配标记；无厂商信息时为 null
 * @param issueType     问题类型
 */
public record SpeechWord(
        String word,
        String referenceWord,
        Double score,
        String matchTag,
        IssueType issueType) {
}