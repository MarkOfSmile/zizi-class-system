package cn.fish.cloud.classbuddy.web.response;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class PageParamView implements Serializable {

    @Serial
    private static final long serialVersionUID = 7441552405745764825L;
    /**
     * 当前页码
     */
    private long pageNumber;
    /**
     * 每页记录数
     */
    private long pageSize;
    /**
     * 总记录数
     */
    private long total;
    /**
     * 总页数
     */
    private long totalPage;
}
