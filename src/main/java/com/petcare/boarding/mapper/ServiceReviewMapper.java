package com.petcare.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.boarding.model.entity.ServiceReview;
import com.petcare.boarding.model.vo.ReviewVO;
import org.apache.ibatis.annotations.Param;

public interface ServiceReviewMapper extends BaseMapper<ServiceReview> {

    /**
     * 评价分页查询，关联订单号与评价人姓名。
     */
    IPage<ReviewVO> selectReviewPage(Page<ReviewVO> page, @Param("rating") Integer rating);

    /**
     * 全部评价平均分。
     */
    Double selectAvgRating();

    /**
     * 按主键查询评价详情。
     */
    ReviewVO selectReviewVoById(@Param("reviewId") Long reviewId);
}
