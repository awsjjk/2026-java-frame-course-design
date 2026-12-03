package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petcare.common.constant.StatusConstants;
import com.petcare.user.mapper.PetProfileMapper;
import com.petcare.user.mapper.PetVaccineRecordMapper;
import com.petcare.user.mapper.SysAuditLogMapper;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.entity.PetVaccineRecord;
import com.petcare.user.model.entity.SysAuditLog;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.AdminDashboardVO;
import com.petcare.user.service.AdminService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台系统数据总览服务实现类。
 */
@Service
public class AdminServiceImpl implements AdminService {

    private static final int ALERT_DAYS = 30;

    private final SysUserMapper sysUserMapper;
    private final PetProfileMapper petProfileMapper;
    private final PetVaccineRecordMapper vaccineRecordMapper;
    private final SysAuditLogMapper sysAuditLogMapper;

    public AdminServiceImpl(SysUserMapper sysUserMapper,
                            PetProfileMapper petProfileMapper,
                            PetVaccineRecordMapper vaccineRecordMapper,
                            SysAuditLogMapper sysAuditLogMapper) {
        this.sysUserMapper = sysUserMapper;
        this.petProfileMapper = petProfileMapper;
        this.vaccineRecordMapper = vaccineRecordMapper;
        this.sysAuditLogMapper = sysAuditLogMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AdminDashboardVO getDashboardOverview() {
        AdminDashboardVO vo = new AdminDashboardVO();

        long totalUsers = sysUserMapper.selectCount(null);
        long activeUsers = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, StatusConstants.USER_ACTIVE));
        vo.setTotalUsers(totalUsers);
        vo.setActiveUsers(activeUsers);
        vo.setDisabledUsers(Math.max(0L, totalUsers - activeUsers));
        vo.setRoleCounts(toCountMap(sysUserMapper.countUsersGroupByRole(), "roleCode", "cnt"));

        long totalPets = petProfileMapper.selectCount(null);
        vo.setTotalPets(totalPets);
        vo.setSpeciesCounts(toCountMap(petProfileMapper.countPetsGroupBySpecies(), "species", "cnt"));

        LocalDate deadline = LocalDate.now().plusDays(ALERT_DAYS);
        long alertCount = vaccineRecordMapper.selectCount(new LambdaQueryWrapper<PetVaccineRecord>()
                .le(PetVaccineRecord::getNextDueDate, deadline));
        vo.setVaccineAlertCount(alertCount);

        long totalLogs = sysAuditLogMapper.selectCount(null);
        long successLogs = sysAuditLogMapper.selectCount(new LambdaQueryWrapper<SysAuditLog>()
                .eq(SysAuditLog::getStatus, "SUCCESS"));
        long failLogs = sysAuditLogMapper.selectCount(new LambdaQueryWrapper<SysAuditLog>()
                .eq(SysAuditLog::getStatus, "FAIL"));
        vo.setTotalAuditLogs(totalLogs);
        vo.setSuccessAuditLogs(successLogs);
        vo.setFailAuditLogs(failLogs);

        return vo;
    }

    private Map<String, Long> toCountMap(List<Map<String, Object>> rows, String keyCol, String valCol) {
        Map<String, Long> map = new LinkedHashMap<>();
        if (rows == null) {
            return map;
        }
        for (Map<String, Object> row : rows) {
            Object k = getIgnoreCase(row, keyCol);
            Object v = getIgnoreCase(row, valCol);
            if (k != null && v instanceof Number) {
                map.put(String.valueOf(k), ((Number) v).longValue());
            }
        }
        return map;
    }

    private Object getIgnoreCase(Map<String, Object> row, String targetKey) {
        if (row.containsKey(targetKey)) {
            return row.get(targetKey);
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(targetKey)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
