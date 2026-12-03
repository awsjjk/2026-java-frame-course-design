package com.petcare.finance.service.impl;

import com.petcare.boarding.service.BoardingCallbackService;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 寄养账单支付成功后的跨模块回调。
 * <p>
 * DESIGN 第五节把回调契约 {@code BoardingCallbackService} 定义在成员 C 的
 * {@code com.petcare.boarding.service} 包中，由成员 C 提供实现。这里按接口做可选注入：
 * 容器中存在实现时调用；模块 C 尚未合并、接口缺失时只记录告警，不影响支付主流程。
 */
@Component
public class BoardingCompletionNotifier {

    private static final Logger LOG = Logger.getLogger(BoardingCompletionNotifier.class);

    private final ObjectProvider<BoardingCallbackService> callbackService;

    public BoardingCompletionNotifier(ObjectProvider<BoardingCallbackService> callbackService) {
        this.callbackService = callbackService;
    }

    public void notifyOrderCompleted(Long boardingOrderId) {
        BoardingCallbackService callback = callbackService.getIfAvailable();
        if (callback == null) {
            LOG.warn("寄养账单支付成功，但容器中未找到 BoardingCallbackService 实现，"
                    + "可能模块 C 尚未合并，跳过寄养订单#" + boardingOrderId + " 的状态回写");
            return;
        }
        try {
            callback.markOrderCompleted(boardingOrderId);
        } catch (RuntimeException ex) {
            // 回调方自身失败不应中断支付流程
            LOG.warn("寄养订单#" + boardingOrderId + " 状态回写失败：" + ex.getMessage());
            return;
        }
        LOG.info("寄养账单支付完成，已回调 markOrderCompleted(" + boardingOrderId + ")");
    }
}
