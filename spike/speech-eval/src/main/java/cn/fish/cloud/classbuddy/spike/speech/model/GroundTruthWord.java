package cn.fish.cloud.classbuddy.spike.speech.model;

/**
 * 人工标注的 ground truth 词。type=OK 表示该词应被正确识别与发音。
 */
public record GroundTruthWord(
        String word,
        String type) {

    public static final String TYPE_OK = "OK";
    public static final String TYPE_MISREAD = "MISREAD";
    public static final String TYPE_MISSING = "MISSING";
    public static final String TYPE_EXTRA = "EXTRA";
    public static final String TYPE_PRONUNCIATION = "PRONUNCIATION";

    /** 是否为错词（type != OK）。 */
    public boolean isError() {
        return type != null && !TYPE_OK.equalsIgnoreCase(type);
    }

    /** 转成 IssueType；OK/未知字符串映射为 UNKNOWN（调用方按需处理）。 */
    public IssueType issueType() {
        if (type == null) {
            return IssueType.UNKNOWN;
        }
        return switch (type.toUpperCase()) {
            case TYPE_MISREAD -> IssueType.MISREAD;
            case TYPE_MISSING -> IssueType.MISSING;
            case TYPE_EXTRA -> IssueType.EXTRA;
            case TYPE_PRONUNCIATION -> IssueType.PRONUNCIATION;
            default -> IssueType.UNKNOWN;
        };
    }
}
