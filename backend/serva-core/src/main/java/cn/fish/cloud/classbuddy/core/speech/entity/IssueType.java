package cn.fish.cloud.classbuddy.core.speech.entity;

/**
 * 单词评测问题类型。
 */
public enum IssueType {

    /** 无问题 */
    NONE,

    /** 读错 */
    MISREAD,

    /** 漏读 */
    MISSING,

    /** 多读 */
    EXTRA,

    /** 无法判定 */
    UNKNOWN
}