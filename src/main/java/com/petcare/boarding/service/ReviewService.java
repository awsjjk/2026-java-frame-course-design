package com.petcare.boarding.service;

import com.petcare.boarding.model.dto.ReviewCreateDTO;
import com.petcare.boarding.model.dto.ReviewReplyDTO;
import com.petcare.boarding.model.vo.ReviewPageVO;
import com.petcare.boarding.model.vo.ReviewVO;

public interface ReviewService {

    ReviewVO createReview(ReviewCreateDTO req);

    ReviewVO replyReview(Long reviewId, ReviewReplyDTO req);

    ReviewPageVO pageReviews(Integer pageNum, Integer pageSize, Integer rating);
}