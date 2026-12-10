package cn.fish.cloud.classbuddy.core.audio.entity;

import java.util.List;

/**
 * 句子时间轴自动定位结果。
 *
 * @param timings       每句起止时间，按句序排列
 * @param estimatedCount 使用字符占比兜底确定边界的句子数；0 表示全部由停顿检测得到
 */
public record SentenceAlignment(List<SentenceTiming> timings, int estimatedCount) {

    /**
     * 空结果：输入不合法或音频过短时返回，由调用方决定错误处理。
     *
     * @return 空定位结果
     */
    public static SentenceAlignment empty() {
        return new SentenceAlignment(List.of(), 0);
    }
}