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
     * 按日期区间查询笼位。
     *
     * @param includeAll true 为员工视角，返回全部笼位（含停用、待消毒），
     *                   否则只返回可预订且区间无冲突的笼位
     */
    List<CageVO> selectAvailable(@Param("checkInDate") LocalDate checkInDate,
                                 @Param("checkOutDate") LocalDate checkOutDate,
                                 @Param("roomType") Integer roomType,
                                 @Param("includeAll") boolean includeAll);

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

    /**
     * 可用 -> 入住中，仅当当前仍为可用时生效，返回受影响行数。
     */
    int occupyCage(@Param("cageId") Long cageId);

    /**
     * 入住中 -> 待消毒，仅当当前仍为入住中时生效，返回受影响行数。
     */
    int markCageToDisinfect(@Param("cageId") Long cageId);
}
