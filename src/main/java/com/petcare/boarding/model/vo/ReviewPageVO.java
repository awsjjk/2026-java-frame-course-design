package com.petcare.boarding.model.vo;

import java.util.List;

/**
 * 评价分页结果。前端在分页对象顶层读取 avgRating，故此处单独承载平均分。
 */
public class ReviewPageVO {

    private Long total;
    private Long pageNum;
    private Long pageSize;
    private List<ReviewVO> list;
    private Double avgRating;

    public static ReviewPageVO of(long total, long pageNum, long pageSize, List<ReviewVO> list, Double avgRating) {
        ReviewPageVO vo = new ReviewPageVO();
        vo.total = total;
        vo.pageNum = pageNum;
        vo.pageSize = pageSize;
        vo.list = list;
        vo.avgRating = avgRating;
        return vo;
    }

    public Long getTotal() { return total; }
    public Long getPageNum() { return pageNum; }
    public Long getPageSize() { return pageSize; }
    public List<ReviewVO> getList() { return list; }
    public Double getAvgRating() { return avgRating; }
}
