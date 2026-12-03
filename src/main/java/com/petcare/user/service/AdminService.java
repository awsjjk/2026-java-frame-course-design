package com.petcare.user.service;

import com.petcare.user.model.vo.AdminDashboardVO;

/**
 * 后台系统数据总览服务接口。
 */
public interface AdminService {

    /**
     * 聚合统计系统用户、角色分布、宠物档案与物种分布、30 天免疫预警及操作审计日志指标。
     *
     * @return 后台数据总览看板视图
     */
    AdminDashboardVO getDashboardOverview();
}
