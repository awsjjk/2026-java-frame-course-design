package com.petcare.user.model.vo;

import java.util.Map;

/**
 * 后台系统数据总览看板视图对象。
 */
public class AdminDashboardVO {

    private long totalUsers;
    private long activeUsers;
    private long disabledUsers;
    private Map<String, Long> roleCounts;
    private long totalPets;
    private Map<String, Long> speciesCounts;
    private long vaccineAlertCount;
    private long totalAuditLogs;
    private long successAuditLogs;
    private long failAuditLogs;

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public void setActiveUsers(long activeUsers) {
        this.activeUsers = activeUsers;
    }

    public long getDisabledUsers() {
        return disabledUsers;
    }

    public void setDisabledUsers(long disabledUsers) {
        this.disabledUsers = disabledUsers;
    }

    public Map<String, Long> getRoleCounts() {
        return roleCounts;
    }

    public void setRoleCounts(Map<String, Long> roleCounts) {
        this.roleCounts = roleCounts;
    }

    public long getTotalPets() {
        return totalPets;
    }

    public void setTotalPets(long totalPets) {
        this.totalPets = totalPets;
    }

    public Map<String, Long> getSpeciesCounts() {
        return speciesCounts;
    }

    public void setSpeciesCounts(Map<String, Long> speciesCounts) {
        this.speciesCounts = speciesCounts;
    }

    public long getVaccineAlertCount() {
        return vaccineAlertCount;
    }

    public void setVaccineAlertCount(long vaccineAlertCount) {
        this.vaccineAlertCount = vaccineAlertCount;
    }

    public long getTotalAuditLogs() {
        return totalAuditLogs;
    }

    public void setTotalAuditLogs(long totalAuditLogs) {
        this.totalAuditLogs = totalAuditLogs;
    }

    public long getSuccessAuditLogs() {
        return successAuditLogs;
    }

    public void setSuccessAuditLogs(long successAuditLogs) {
        this.successAuditLogs = successAuditLogs;
    }

    public long getFailAuditLogs() {
        return failAuditLogs;
    }

    public void setFailAuditLogs(long failAuditLogs) {
        this.failAuditLogs = failAuditLogs;
    }
}
