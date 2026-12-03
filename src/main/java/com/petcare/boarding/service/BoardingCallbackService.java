package com.petcare.boarding.service;

/**
 * 模块 C 暴露给模块 D 的冻结回调契约（DESIGN 第五节）。
 * <p>
 * <b>归属说明：</b>该接口由成员 C 负责实现（实现类不得注入模块 D 的任何 Service，
 * 以避免 Spring 循环依赖）。当前 main 分支尚未合并模块 C，为使模块 D 可以独立编译，
 * 这里先按冻结签名声明契约；模块 D 通过 {@code ObjectProvider} 可选注入，
 * 待成员 C 的实现类合并后自动生效，无需修改模块 D 代码。
 */
public interface BoardingCallbackService {

    /**
     * 寄养账单支付成功后，将寄养订单状态从 2（待结算）流转至 3（已完成）
     */
    void markOrderCompleted(Long boardingOrderId);
}
