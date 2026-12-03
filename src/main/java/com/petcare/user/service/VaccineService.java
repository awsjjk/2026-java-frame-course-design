package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.VaccineCreateDTO;
import com.petcare.user.model.vo.VaccineRecordVO;

/**
 * 宠物免疫与驱虫记录服务接口。
 */
public interface VaccineService {

    /**
     * 录入一条宠物免疫或驱虫接种记录。
     *
     * @param dto        接种参数
     * @param operatorId 操作医生或工作人员 ID
     * @return 录入后的记录视图（含到期倒计时元数据）
     */
    VaccineRecordVO createVaccine(VaccineCreateDTO dto, Long operatorId);

    /**
     * 分页查询免疫驱虫记录（宠主仅可查看本人名下宠物）。
     *
     * @param petId         指定宠物 ID（可选）
     * @param pageNum       当前页码
     * @param pageSize      每页条数
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     * @return 免疫记录分页结果
     */
    PageResult<VaccineRecordVO> listVaccines(Long petId, long pageNum, long pageSize, Long currentUserId, String currentRole);

    /**
     * 分页查询未来 30 天内到期或已超期的免疫预警记录。
     *
     * @param pageNum       当前页码
     * @param pageSize      每页条数
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     * @return 预警记录分页结果
     */
    PageResult<VaccineRecordVO> listAlerts(long pageNum, long pageSize, Long currentUserId, String currentRole);
}
