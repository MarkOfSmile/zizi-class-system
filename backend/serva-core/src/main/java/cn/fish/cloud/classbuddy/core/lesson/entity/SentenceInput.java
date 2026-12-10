package cn.fish.cloud.classbuddy.core.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课文保存请求中的单句输入。
 *
 * <p>{@code id} 为编辑前的句子 id，用于保留已有时间轴；为空表示新增句子。</p>
 */
@Getter
@Setter
public class SentenceInput {

    /** 编辑前的句子 id，可为空 */
    private Long id;

    /** 句子文本 */
    private String text;
}
