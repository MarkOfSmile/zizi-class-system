package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 管理端课文新建/修改请求。
 */
@Getter
@Setter
public class WebAdminLessonSaveRequest {

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String title;

    /** 英文正文 */
    private String content;

    /** 最终句子列表 */
    private List<WebAdminSentenceSaveRequest> sentences;
}
