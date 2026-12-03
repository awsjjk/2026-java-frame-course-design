package com.petcare.boarding.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petcare.boarding.model.dto.BoardingCheckOutDTO;
import com.petcare.boarding.model.dto.BoardingOrderCreateDTO;
import com.petcare.boarding.model.vo.BoardingOrderVO;

/**
 * 寄养订单用例接口。支付成功回调 {@link #markOrderCompleted(Long)} 继承自
 * {@link BoardingCallbackService}，与模块D 的跨模块契约保持一致。
 */
public interface BoardingOrderService extends BoardingCallbackService {

    BoardingOrderVO createOrder(BoardingOrderCreateDTO req);

    IPage<BoardingOrderVO> pageOrders(Integer pageNum, Integer pageSize, Integer status, String keyword);

    BoardingOrderVO getOrder(Long orderId);

    void cancelOrder(Long orderId);

    BoardingOrderVO checkIn(Long orderId);

    BoardingOrderVO checkOut(Long orderId, BoardingCheckOutDTO req);
}
