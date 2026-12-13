package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业课文页：页图与页内板块快照。
 */
@Getter
@Setter
public class AssignmentPageDTO {

    /** 书上页码 */
    private int pageNo;

    /** 页图签名直链 */
    private String pageImageUrl;

    /** 页图宽度（像素） */
    private Integer pageImageWidth;

    /** 页图高度（像素） */
    private Integer pageImageHeight;

    /** 页内板块快照（按作业内顺序） */
    private List<AssignmentSectionDTO> sections = new ArrayList<>();
}
