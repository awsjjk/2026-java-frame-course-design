package com.petcare.finance.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.finance.model.dto.BillPayDTO;
import com.petcare.finance.model.vo.BillDetailVO;
import com.petcare.finance.model.vo.BillVO;
import com.petcare.finance.service.BillService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bills")
public class BillController {

    private final BillService billService;

    public BillController(BillService billService) {
        this.billService = billService;
    }

    /**
     * D06 账单分页查询：宠主仅能看到本人账单，员工可按支付状态与业务来源筛选
     */
    @GetMapping
    public Result<PageResult<BillVO>> listBills(
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(required = false) Integer bizType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        Long ownerFilter = RoleCode.OWNER.equals(UserContext.getRoleCode()) ? UserContext.getUserId() : null;
        return Result.success(billService.listBills(ownerFilter, payStatus, bizType, keyword, pageNum, pageSize));
    }

    /**
     * D07 账单详情（级联返回全部费用明细）
     */
    @GetMapping("/{billId}")
    public Result<BillDetailVO> getBillDetail(@PathVariable Long billId) {
        return Result.success(billService.getBillDetail(billId, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * D08 支付核销（幂等；寄养账单支付成功后回调模块 C 完成订单）
     */
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "账单支付核销")
    @PostMapping("/{billId}/pay")
    public Result<BillDetailVO> payBill(@PathVariable Long billId,
                                        @Validated @RequestBody BillPayDTO dto) {
        return Result.success(billService.payBill(billId, dto.getPayMethod(),
                UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * D09 作废未支付账单（仅管理员）
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "作废未支付账单")
    @PutMapping("/{billId}/void")
    public Result<Void> voidBill(@PathVariable Long billId) {
        billService.voidBill(billId);
        return Result.success();
    }
}
