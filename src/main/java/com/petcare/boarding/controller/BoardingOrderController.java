package com.petcare.boarding.controller;

import com.petcare.boarding.model.dto.BoardingCheckOutDTO;
import com.petcare.boarding.model.dto.BoardingOrderCreateDTO;
import com.petcare.boarding.model.vo.BoardingOrderVO;
import com.petcare.boarding.service.BoardingOrderService;
import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.PageResult;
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
@RequestMapping("/api/boarding-orders")
public class BoardingOrderController {

    private final BoardingOrderService orderService;

    public BoardingOrderController(BoardingOrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF})
    @AuditLog(module = "BOARDING", action = "创建寄养预约")
    public Result<BoardingOrderVO> create(@Valid @RequestBody BoardingOrderCreateDTO req) {
        return Result.success(orderService.createOrder(req));
    }

    @GetMapping
    public Result<PageResult<BoardingOrderVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                    @RequestParam(defaultValue = "10") Integer pageSize,
                                                    @RequestParam(required = false) Integer status,
                                                    @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(orderService.pageOrders(pageNum, pageSize, status, keyword)));
    }

    @GetMapping("/{orderId}")
    public Result<BoardingOrderVO> detail(@PathVariable Long orderId) {
        return Result.success(orderService.getOrder(orderId));
    }

    @PutMapping("/{orderId}/cancel")
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "取消寄养预约")
    public Result<BoardingOrderVO> cancel(@PathVariable Long orderId) {
        orderService.cancelOrder(orderId);
        return Result.success(orderService.getOrder(orderId));
    }

    @PutMapping("/{orderId}/check-in")
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "办理寄养入住")
    public Result<BoardingOrderVO> checkIn(@PathVariable Long orderId) {
        return Result.success(orderService.checkIn(orderId));
    }

    @PutMapping("/{orderId}/check-out")
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "办理寄养退房")
    public Result<BoardingOrderVO> checkOut(@PathVariable Long orderId,
                                            @RequestBody(required = false) BoardingCheckOutDTO req) {
        return Result.success(orderService.checkOut(orderId, req));
    }
}