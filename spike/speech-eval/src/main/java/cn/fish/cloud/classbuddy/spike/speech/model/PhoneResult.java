package cn.fish.cloud.classbuddy.spike.speech.model;

/**
 * 音素级评测结果。
 */
public record PhoneResult(
        String phone,
        String referencePhone,
        Double score,
        IssueType issueType) {
}
