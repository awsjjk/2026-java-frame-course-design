package com.petcare.finance.service.impl;

import org.apache.log4j.Logger;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;

/**
 * 寄养账单支付成功后的跨模块回调。
 * <p>
 * DESIGN 第五节把回调契约 {@code BoardingCallbackService} 定义在成员 C 的
 * {@code com.petcare.boarding.service} 包中，由成员 C 提供。为了避免模块 D 在 C 合并前
 * 重复声明该接口、导致 add/add 合并冲突，这里按“方法契约”做可选绑定：
 * 容器中存在 {@code markOrderCompleted(Long)} 方法的 Bean 时调用；不存在时只记录告警。
 * C 的接口实现合并后自动生效，模块 D 不需要再改代码；联调完成后可替换为直接注入
 * {@code BoardingCallbackService}。
 */
@Component
public class BoardingCompletionNotifier {

    private static final Logger LOG = Logger.getLogger(BoardingCompletionNotifier.class);
    private static final String CALLBACK_METHOD = "markOrderCompleted";

    private final ListableBeanFactory beanFactory;

    public BoardingCompletionNotifier(ListableBeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    public void notifyOrderCompleted(Long boardingOrderId) {
        for (String beanName : beanFactory.getBeanDefinitionNames()) {
            Class<?> beanType = beanFactory.getType(beanName, false);
            if (beanType == null) {
                continue;
            }
            Method method;
            try {
                method = beanType.getMethod(CALLBACK_METHOD, Long.class);
            } catch (NoSuchMethodException ex) {
                continue;
            }
            Object bean = beanFactory.getBean(beanName);
            ReflectionUtils.invokeMethod(method, bean, boardingOrderId);
            LOG.info("寄养账单支付完成，已回调 " + beanName + ".markOrderCompleted("
                    + boardingOrderId + ")");
            return;
        }
        LOG.warn("寄养账单支付成功，但容器中未找到 markOrderCompleted(Long) 回调 Bean，"
                + "可能模块 C 尚未合并，跳过寄养订单#" + boardingOrderId + " 的状态回写");
    }
}
