package com.petcare.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.finance.model.entity.StockLog;
import com.petcare.finance.model.vo.StockLogVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

public interface StockLogMapper extends BaseMapper<StockLog> {

    /**
     * 出入库流水分页检索（D05）
     */
    IPage<StockLogVO> selectLogPage(Page<StockLogVO> page,
                                    @Param("itemId") Long itemId,
                                    @Param("changeType") Integer changeType,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);
}
