package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端课文保存请求中的单句。
 */
@Getter
@Setter
public class WebAdminSentenceSaveRequest {

    /** 编辑前的句子 id，可为空 */
    private Long id;

    /** 句子文本 */
    private String text;
}
