package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 加入班级预览响应。
 */
@Getter
@Setter
public class JoinPreviewResponse {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 可认领占位姓名 */
    private List<MemberResponse> placeholders = new ArrayList<>();
}
