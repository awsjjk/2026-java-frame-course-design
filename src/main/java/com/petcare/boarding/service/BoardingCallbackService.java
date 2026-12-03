package com.petcare.boarding.service;

/**
 * 模块C 提供给模块D 的入站回调契约（DESIGN 第五节，冻结不可改签名）。
 *
 * <p>模块D 在寄养账单支付成功后调用本接口把寄养订单推进为已完成。
 * 实现类需保证幂等：重复回调不应产生额外副作用。</p>
 */
public interface BoardingCallbackService {

    /**
     * 标记寄养订单已完成（仅当订单处于待结算状态时生效）。
     *
     * @param orderId 寄养订单主键
     */
    void markOrderCompleted(Long orderId);
}
