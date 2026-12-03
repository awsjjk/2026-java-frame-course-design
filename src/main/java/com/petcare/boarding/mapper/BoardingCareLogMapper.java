package com.petcare.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petcare.boarding.model.entity.BoardingCareLog;
import com.petcare.boarding.model.vo.CareLogVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BoardingCareLogMapper extends BaseMapper<BoardingCareLog> {

    /**
     * 按订单查询照护日志，日期倒序。
     */
    List<CareLogVO> selectLogsByOrderId(@Param("orderId") Long orderId);

    /**
     * 按主键查询单条照护日志，返回结构与列表一致。
     */
    CareLogVO selectLogVoById(@Param("logId") Long logId);
}
