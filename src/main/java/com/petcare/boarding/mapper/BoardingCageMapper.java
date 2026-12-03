package com.petcare.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petcare.boarding.model.entity.BoardingCage;
import com.petcare.boarding.model.vo.CageVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface BoardingCageMapper extends BaseMapper<BoardingCage> {

    /**
     * 加行锁读取笼位，C04 撞笼检测在同一事务内串行化。
     */
    BoardingCage selectForUpdate(@Param("cageId") Long cageId);

    /**
     * 查询指定日期区间内仍可预订的笼位。
     */
    List<CageVO> selectAvailable(@Param("checkInDate") LocalDate checkInDate,
                                 @Param("checkOutDate") LocalDate checkOutDate,
                                 @Param("roomType") Integer roomType);

    /**
     * 统计笼位在指定区间内的有效订单冲突数（待入住、寄养中）。
     */
    int countDateConflict(@Param("cageId") Long cageId,
                          @Param("checkInDate") LocalDate checkInDate,
                          @Param("checkOutDate") LocalDate checkOutDate);

    /**
     * 查询笼位详情。
     */
    CageVO selectCageVoById(@Param("cageId") Long cageId);
}
