package cn.fish.cloud.classbuddy.spike.speech.model;

/**
 * 词级问题类型。OK 不放这里：ground truth 的 OK 表示"该词应被判定为正确"。
 */
public enum IssueType {
    NONE,
    MISREAD,
    MISSING,
    EXTRA,
    PRONUNCIATION,
    UNKNOWN
}
