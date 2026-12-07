package com.cms.content.service;

import com.cms.common.result.PageResult;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleVO;
import com.cms.content.vo.AuditRecordVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章审核业务接口（审核台）
 */
public interface ArticleAuditService {

    /**
     * 待审核文章分页（状态固定为 1 待审核，按提交时间升序，先到先审）
     */
    PageResult<ArticleVO> pagePendingAudits(long pageNum, long pageSize, String keyword);

    /**
     * 审核详情（含正文与分类 / 作者信息）
     */
    ArticleDetailVO getAuditDetail(Long articleId);

    /**
     * 查询文章的完整审核时间线
     */
    List<AuditRecordVO> listAuditRecords(Long articleId);

    /**
     * 审核通过。
     * <p>
     * publishTime 为空或早于当前时间时立即发布；晚于当前时间则进入定时待发，
     * 由模块四的定时任务在到点后自动上线。
     */
    void pass(Long articleId, LocalDateTime publishTime);

    /**
     * 审核驳回（驳回理由必填，文章回到已驳回状态，作者可修改后重新提交）
     */
    void reject(Long articleId, String remark);
}
