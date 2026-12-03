package com.petcare.boarding.controller;

import com.petcare.boarding.model.dto.ReviewCreateDTO;
import com.petcare.boarding.model.dto.ReviewReplyDTO;
import com.petcare.boarding.model.vo.ReviewPageVO;
import com.petcare.boarding.model.vo.ReviewVO;
import com.petcare.boarding.service.ReviewService;
import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    @RequireRole({RoleCode.OWNER})
    @AuditLog(module = "BOARDING", action = "提交服务评价")
    public Result<ReviewVO> create(@Valid @RequestBody ReviewCreateDTO req) {
        return Result.success(reviewService.createReview(req));
    }

    @PutMapping("/{reviewId}/reply")
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "回复服务评价")
    public Result<ReviewVO> reply(@PathVariable Long reviewId, @Valid @RequestBody ReviewReplyDTO req) {
        return Result.success(reviewService.replyReview(reviewId, req));
    }

    @GetMapping
    public Result<ReviewPageVO> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                     @RequestParam(defaultValue = "10") Integer pageSize,
                                     @RequestParam(required = false) Integer rating) {
        return Result.success(reviewService.pageReviews(pageNum, pageSize, rating));
    }
}