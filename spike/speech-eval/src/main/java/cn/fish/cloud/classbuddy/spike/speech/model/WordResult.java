package cn.fish.cloud.classbuddy.spike.speech.model;

import java.util.List;

/**
 * 单词级评测结果。
 */
public record WordResult(
        String word,
        String referenceWord,
        Double score,
        String matchTag,
        IssueType issueType,
        Integer startMs,
        Integer endMs,
        List<PhoneResult> phones) {
}
