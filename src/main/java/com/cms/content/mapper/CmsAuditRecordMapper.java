package com.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.content.entity.CmsAuditRecord;
import com.cms.content.vo.AuditRecordVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文章审核记录 Mapper
 */
public interface CmsAuditRecordMapper extends BaseMapper<CmsAuditRecord> {

    /**
     * 查询指定文章的完整审核时间线（按审核时间升序）
     */
    List<AuditRecordVO> selectAuditRecordsByArticleId(@Param("articleId") Long articleId);
}
