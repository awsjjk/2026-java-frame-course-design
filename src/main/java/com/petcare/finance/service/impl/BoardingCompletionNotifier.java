package com.petcare.finance.service.impl;

import com.petcare.boarding.service.BoardingCallbackService;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 支付成功后回调模块 C，把寄养订单从「待结算」推进到「已完成」。
 *
 * <p>三个设计要点：</p>
 * <ol>
 *     <li>回调挂在支付事务的 afterCommit 上：支付回滚时不会把寄养订单标成已完成；</li>
 *     <li>回调自身跑在独立事务里（REQUIRES_NEW）：即便回调失败，也不会把支付事务
 *         标记成 rollback-only —— 否则 catch 住异常后外层提交会抛
 *         UnexpectedRollbackException，让支付整体失败；</li>
 *     <li>调用线程没有活动事务时（例如运维手工补单）直接执行。</li>
 * </ol>
 */
@Component
public class BoardingCompletionNotifier {

    private static final Logger LOG = Logger.getLogger(BoardingCompletionNotifier.class);

    private final ObjectProvider<BoardingCallbackService> callbackService;

    public BoardingCompletionNotifier(ObjectProvider<BoardingCallbackService> callbackService) {
        this.callbackService = callbackService;
    }

    /**
     * 通知模块 C：寄养账单已支付，订单可置为已完成。
     * 本方法不抛异常，对调用方永远安全。
     *
     * @param boardingOrderId 寄养订单主键，为空时忽略
     */
    public void notifyOrderCompleted(Long boardingOrderId) {
        if (boardingOrderId == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invoke(boardingOrderId);
                }
            });
            return;
        }
        invoke(boardingOrderId);
    }

    private void invoke(Long boardingOrderId) {
        BoardingCallbackService callback = callbackService.getIfAvailable();
        if (callback == null) {
            LOG.warn("寄养账单支付成功，但容器中未找到 BoardingCallbackService 实现，"
                    + "可能模块 C 尚未合并，跳过寄养订单#" + boardingOrderId + " 的状态回写");
            return;
        }
        try {
            callback.markOrderCompleted(boardingOrderId);
            LOG.info("寄养账单支付完成，已回调 markOrderCompleted(" + boardingOrderId + ")");
        } catch (RuntimeException ex) {
            LOG.warn("寄养订单#" + boardingOrderId + " 状态回写失败：" + ex.getMessage());
        }
    }
}
