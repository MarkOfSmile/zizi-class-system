package cn.fish.cloud.classbuddy.core.summary.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 周汇总纠正项：标记或问题词。
 */
@Getter
@Setter
public class SummaryCorrectionDTO {

    /** 类型：FLAG / WORD */
    private String kind;

    /** 标记：LISTEN_UNFINISHED / UNFINISHED / NOT_JOINED */
    private String flag;

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING */
    private String type;

    /**
     * 构造标记项。
     *
     * @param flag 标记
     * @return 纠正项
     */
    public static SummaryCorrectionDTO flag(String flag) {
        SummaryCorrectionDTO dto = new SummaryCorrectionDTO();
        dto.setKind("FLAG");
        dto.setFlag(flag);
        return dto;
    }

    /**
     * 构造问题词项。
     *
     * @param word 问题词
     * @param type 问题类型
     * @return 纠正项
     */
    public static SummaryCorrectionDTO word(String word, String type) {
        SummaryCorrectionDTO dto = new SummaryCorrectionDTO();
        dto.setKind("WORD");
        dto.setWord(word);
        dto.setType(type);
        return dto;
    }
}
