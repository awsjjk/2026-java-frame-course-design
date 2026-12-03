package com.petcare.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.boarding.model.entity.BoardingOrder;
import com.petcare.boarding.model.vo.BoardingOrderVO;
import org.apache.ibatis.annotations.Param;

public interface BoardingOrderMapper extends BaseMapper<BoardingOrder> {

    /**
     * 订单分页查询，关联笼位编号、宠物名与宠主姓名。
     */
    IPage<BoardingOrderVO> selectOrderPage(Page<BoardingOrderVO> page,
                                           @Param("ownerId") Long ownerId,
                                           @Param("status") Integer status,
                                           @Param("keyword") String keyword);

    /**
     * 按主键查询订单详情（含关联展示字段）。
     */
    BoardingOrderVO selectOrderVoById(@Param("orderId") Long orderId);

    /**
     * 解析宠物档案归属的宠主ID，用于前台代下单时确认订单归属。
     */
    Long selectPetOwnerId(@Param("petId") Long petId);
}
