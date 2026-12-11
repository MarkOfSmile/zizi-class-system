package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 班级详情响应：摘要字段 + 名单。
 */
@Getter
@Setter
public class ClassDetailResponse extends ClassResponse {

    /** 成员名单（含待加入占位） */
    private List<MemberResponse> members = new ArrayList<>();
}
