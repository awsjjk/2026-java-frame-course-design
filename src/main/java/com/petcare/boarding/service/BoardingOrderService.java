package com.petcare.boarding.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petcare.boarding.model.dto.BoardingCheckOutDTO;
import com.petcare.boarding.model.dto.BoardingOrderCreateDTO;
import com.petcare.boarding.model.vo.BoardingOrderVO;

public interface BoardingOrderService {

    BoardingOrderVO createOrder(BoardingOrderCreateDTO req);

    IPage<BoardingOrderVO> pageOrders(Integer pageNum, Integer pageSize, Integer status, String keyword);

    BoardingOrderVO getOrder(Long orderId);

    void cancelOrder(Long orderId);

    BoardingOrderVO checkIn(Long orderId);

    BoardingOrderVO checkOut(Long orderId, BoardingCheckOutDTO req);

    /**
     * 账单支付完成回调入口，由模块D 在账单结清后调用。
     */
    void markOrderCompleted(Long orderId);
}