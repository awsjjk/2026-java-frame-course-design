package com.cms.content.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ArticleStatusEnum;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.model.LoginUser;
import com.cms.common.result.PageResult;
import com.cms.common.util.SessionUtil;
import com.cms.content.entity.CmsArticle;
import com.cms.content.entity.CmsArticleHistory;
import com.cms.content.entity.CmsAuditRecord;
import com.cms.content.mapper.CmsArticleHistoryMapper;
import com.cms.content.mapper.CmsArticleMapper;
import com.cms.content.mapper.CmsAuditRecordMapper;
import com.cms.content.service.ArticleAuditService;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleVO;
import com.cms.content.vo.AuditRecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章审核业务实现。
 * <p>
 * 审核台与编辑台共用同一张 cms_article 表，通过状态机串联：
 * 提交审核（1）→ 通过（2 立即发布 / 4 定时待发）或 驳回（3）。
 * 每次审核动作都写入 cms_audit_record，形成可追溯的时间线。
 */
@Service
public class ArticleAuditServiceImpl implements ArticleAuditService {

    /** 审核权限标识 */
    private static final String PERM_AUDIT = "cms:article:audit";

    /** cms_article_history.remark 列最大长度（VARCHAR(200)） */
    private static final int MAX_HISTORY_REMARK_LENGTH = 200;

    @Autowired
    private CmsArticleMapper cmsArticleMapper;

    @Autowired
    private CmsAuditRecordMapper cmsAuditRecordMapper;

    @Autowired
    private CmsArticleHistoryMapper cmsArticleHistoryMapper;

    @Override
    public PageResult<ArticleVO> pagePendingAudits(long pageNum, long pageSize, String keyword) {
        assertAuditPermission();
        Page<ArticleVO> page = new Page<>(Math.max(pageNum, 1L), Math.max(pageSize, 1L));
        IPage<ArticleVO> result = cmsArticleMapper.selectAuditPage(page, trimToNull(keyword));
        return PageResult.of(result);
    }

    @Override
    public ArticleDetailVO getAuditDetail(Long articleId) {
        assertAuditPermission();
        ArticleDetailVO detail = cmsArticleMapper.selectArticleDetail(articleId);
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return detail;
    }

    @Override
    public List<AuditRecordVO> listAuditRecords(Long articleId) {
        assertAuditPermission();
        return cmsAuditRecordMapper.selectAuditRecordsByArticleId(articleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long articleId, LocalDateTime publishTime) {
        assertAuditPermission();
        CmsArticle article = requirePendingArticle(articleId);

        LocalDateTime now = LocalDateTime.now();
        boolean scheduled = publishTime != null && publishTime.isAfter(now);
        Integer targetStatus = scheduled
                ? ArticleStatusEnum.SCHEDULED.getCode()
                : ArticleStatusEnum.PUBLISHED.getCode();
        LocalDateTime effectivePublishTime = scheduled ? publishTime : now;

        int rows = cmsArticleMapper.updateStatusByIdIfMatch(
                articleId, ArticleStatusEnum.PENDING_AUDIT.getCode(), targetStatus, effectivePublishTime);
        if (rows == 0) {
            throw new BusinessException("文章状态已变化，可能已被其他审核员处理");
        }

        writeAuditRecord(articleId, 1, scheduled ? "审核通过，定时于 " + publishTime + " 发布" : "审核通过");
        saveHistory(articleId, "审核通过");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long articleId, String remark) {
        assertAuditPermission();
        if (!StringUtils.hasText(remark)) {
            throw new BusinessException("驳回理由不能为空");
        }
        CmsArticle article = requirePendingArticle(articleId);

        int rows = cmsArticleMapper.updateStatusByIdIfMatch(
                articleId, ArticleStatusEnum.PENDING_AUDIT.getCode(), ArticleStatusEnum.REJECTED.getCode(), null);
        if (rows == 0) {
            throw new BusinessException("文章状态已变化，可能已被其他审核员处理");
        }

        writeAuditRecord(articleId, 0, remark.trim());
        saveHistory(articleId, "审核驳回：" + remark.trim());
    }

    // ------------------------------------------------------------------
    // 私有工具方法
    // ------------------------------------------------------------------

    private CmsArticle requirePendingArticle(Long articleId) {
        CmsArticle article = cmsArticleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (article.getStatus() == null || article.getStatus() != ArticleStatusEnum.PENDING_AUDIT.getCode()) {
            throw new BusinessException("该文章当前不在待审核状态，无法审核");
        }
        return article;
    }

    private void writeAuditRecord(Long articleId, int auditResult, String remark) {
        CmsAuditRecord record = new CmsAuditRecord();
        record.setArticleId(articleId);
        record.setAuditorId(SessionUtil.getCurrentUserId());
        record.setAuditResult(auditResult);
        record.setRemark(remark);
        record.setAuditTime(LocalDateTime.now());
        cmsAuditRecordMapper.insert(record);
    }

    private void saveHistory(Long articleId, String remark) {
        CmsArticle current = cmsArticleMapper.selectById(articleId);
        if (current == null) {
            return;
        }
        Integer maxVersion = cmsArticleHistoryMapper.selectMaxVersionNum(articleId);
        int nextVersion = (maxVersion == null ? 0 : maxVersion) + 1;

        CmsArticleHistory history = new CmsArticleHistory();
        history.setArticleId(articleId);
        history.setVersionNum(nextVersion);
        history.setTitle(current.getTitle());
        history.setSummary(current.getSummary());
        history.setCoverUrl(current.getCoverUrl());
        history.setContent(current.getContent());
        history.setRemark(truncateHistoryRemark(remark));
        history.setCreateBy(SessionUtil.getCurrentUsernameOrSystem());
        cmsArticleHistoryMapper.insert(history);
    }

    /**
     * 截断历史快照备注，避免 500 字驳回理由写入 VARCHAR(200) 触发 SQL 截断异常
     */
    private String truncateHistoryRemark(String remark) {
        if (remark == null || remark.length() <= MAX_HISTORY_REMARK_LENGTH) {
            return remark;
        }
        return remark.substring(0, MAX_HISTORY_REMARK_LENGTH - 3) + "...";
    }

    private void assertAuditPermission() {
        LoginUser loginUser = SessionUtil.getLoginUser();
        if (loginUser == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        if (!loginUser.isChiefOrAdmin() && !loginUser.hasPerm(PERM_AUDIT)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "缺少审核权限");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
