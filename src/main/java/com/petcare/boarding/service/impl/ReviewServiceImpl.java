package com.petcare.boarding.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.boarding.constant.BoardingConstants;
import com.petcare.boarding.mapper.BoardingOrderMapper;
import com.petcare.boarding.mapper.ServiceReviewMapper;
import com.petcare.boarding.model.dto.ReviewCreateDTO;
import com.petcare.boarding.model.dto.ReviewReplyDTO;
import com.petcare.boarding.model.entity.BoardingOrder;
import com.petcare.boarding.model.entity.ServiceReview;
import com.petcare.boarding.model.vo.ReviewPageVO;
import com.petcare.boarding.model.vo.ReviewVO;
import com.petcare.boarding.service.ReviewService;
import com.petcare.common.constant.BizCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ServiceReviewMapper reviewMapper;
    private final BoardingOrderMapper orderMapper;

    public ReviewServiceImpl(ServiceReviewMapper reviewMapper, BoardingOrderMapper orderMapper) {
        this.reviewMapper = reviewMapper;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO createReview(ReviewCreateDTO req) {
        BoardingOrder order = orderMapper.selectById(req.getOrderId());
        if (order == null) {
            throw new BizException(BizCode.NOT_FOUND, "寄养订单不存在");
        }
        if (!UserContext.getUserId().equals(order.getOwnerId())) {
            throw new BizException(BizCode.REVIEW_NOT_ALLOWED, "只能评价自己名下的寄养订单");
        }
        if (order.getStatus() != BoardingConstants.ORDER_COMPLETED) {
            throw new BizException(BizCode.REVIEW_NOT_ALLOWED, "订单结算完成后才能评价");
        }
        long exists = reviewMapper.selectCount(new LambdaQueryWrapper<ServiceReview>()
                .eq(ServiceReview::getOrderId, req.getOrderId()));
        if (exists > 0) {
            throw new BizException(BizCode.REVIEW_ALREADY_EXISTS, "该订单已经评价过，不能重复提交");
        }

        ServiceReview review = new ServiceReview();
        review.setOrderId(req.getOrderId());
        review.setOwnerId(UserContext.getUserId());
        review.setRating(req.getRating());
        review.setContent(req.getContent() == null ? "" : req.getContent().trim());
        review.setReplyContent("");
        reviewMapper.insert(review);
        return reviewMapper.selectReviewVoById(review.getReviewId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO replyReview(Long reviewId, ReviewReplyDTO req) {
        ServiceReview review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BizException(BizCode.NOT_FOUND, "评价不存在");
        }
        review.setReplyContent(req.getReplyContent().trim());
        reviewMapper.updateById(review);
        return reviewMapper.selectReviewVoById(reviewId);
    }

    @Override
    public ReviewPageVO pageReviews(Integer pageNum, Integer pageSize, Integer rating) {
        Page<ReviewVO> page = new Page<>(pageNum == null || pageNum < 1 ? 1 : pageNum,
                pageSize == null || pageSize < 1 ? 10 : pageSize);
        IPage<ReviewVO> result = reviewMapper.selectReviewPage(page, rating);
        Double avg = reviewMapper.selectAvgRating();
        Double rounded = avg == null ? 0.0
                : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return ReviewPageVO.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords(), rounded);
    }
}
