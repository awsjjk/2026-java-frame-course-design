package com.cms.interact.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.common.util.DfaFilterUtil;
import com.cms.interact.dto.SensitiveSaveDTO;
import com.cms.interact.entity.CmsSensitiveWord;
import com.cms.interact.mapper.SensitiveWordMapper;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** D 模块维护的双 DFA 快照：先扫描全部拦截词，避免长替换词掩盖短拦截词。 */
@Service
public class SensitiveWordService implements InitializingBean {
  private static final Logger LOG = LoggerFactory.getLogger(SensitiveWordService.class);
  private final SensitiveWordMapper mapper;
  private final TransactionTemplate refreshTransaction;
  private volatile Snapshot snapshot = new Snapshot(new DfaFilterUtil(), new DfaFilterUtil());

  private record Snapshot(DfaFilterUtil block, DfaFilterUtil replace) {}

  public SensitiveWordService(
      SensitiveWordMapper mapper, PlatformTransactionManager transactionManager) {
    this.mapper = mapper;
    this.refreshTransaction = new TransactionTemplate(transactionManager);
    this.refreshTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    this.refreshTransaction.setReadOnly(true);
  }

  @Override
  public void afterPropertiesSet() {
    try {
      reload();
    } catch (Exception ex) {
      LOG.warn("启动阶段加载敏感词库失败，已降级为空规则快照，待数据库就绪后自动刷新: {}", ex.getMessage());
    }
  }

  public synchronized void reload() {
    List<DfaFilterUtil.WordRule> blocks = new ArrayList<>();
    List<DfaFilterUtil.WordRule> replacements = new ArrayList<>();
    for (CmsSensitiveWord word : mapper.selectList(null)) {
      DfaFilterUtil.WordRule rule =
          new DfaFilterUtil.WordRule(word.getWord(), word.getReplaceChar(), word.getStrategy());
      if (word.getStrategy() == 2) {
        blocks.add(rule);
      } else {
        replacements.add(rule);
      }
    }
    DfaFilterUtil block = new DfaFilterUtil();
    DfaFilterUtil replace = new DfaFilterUtil();
    block.reload(blocks);
    replace.reload(replacements);
    snapshot = new Snapshot(block, replace);
  }

  public String filter(String text) {
    Snapshot current = snapshot;
    if (current.block.filter(text).isBlocked()) {
      throw new BusinessException("内容含禁止词，请修改后重试");
    }
    return current.replace.filter(text).getFilteredText();
  }

  public PageResult<CmsSensitiveWord> list(String keyword, int page, int size) {
    InteractValidation.page(page, size);
    QueryWrapper<CmsSensitiveWord> query = new QueryWrapper<>();
    query.like(keyword != null && !keyword.isBlank(), "word", keyword).orderByDesc("id");
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<CmsSensitiveWord> result =
        mapper.selectPage(
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size), query);
    return PageResult.of(result);
  }

  @Transactional(rollbackFor = Exception.class)
  public Long save(Long id, SensitiveSaveDTO dto) {
    CmsSensitiveWord entity = validated(dto);
    entity.setId(id);
    if (id != null && mapper.selectById(id) == null) {
      throw new BusinessException(ResultCode.NOT_FOUND, "词条不存在");
    }
    try {
      if (id == null) {
        mapper.insert(entity);
      } else {
        mapper.updateById(entity);
      }
    } catch (DuplicateKeyException e) {
      throw new BusinessException("敏感词已存在");
    }
    refreshAfterCommit();
    return entity.getId();
  }

  @Transactional(rollbackFor = Exception.class)
  public void delete(Long id) {
    if (mapper.deleteById(id) != 1) {
      throw new BusinessException(ResultCode.NOT_FOUND, "词条不存在");
    }
    refreshAfterCommit();
  }

  @Transactional(rollbackFor = Exception.class)
  public int importWords(List<SensitiveSaveDTO> words) {
    if (words == null || words.isEmpty() || words.size() > 500) {
      throw new BusinessException("一次导入 1 至 500 个词条");
    }
    Set<String> seen = new HashSet<>();
    for (SensitiveSaveDTO dto : words) {
      CmsSensitiveWord entity = validated(dto);
      if (!seen.add(entity.getWord().toLowerCase(Locale.ROOT))) {
        throw new BusinessException("导入内容存在重复词条");
      }
      try {
        mapper.insert(entity);
      } catch (DuplicateKeyException e) {
        throw new BusinessException("词条已存在，导入已全部撤销：" + entity.getWord());
      }
    }
    refreshAfterCommit();
    return words.size();
  }

  private CmsSensitiveWord validated(SensitiveSaveDTO dto) {
    if (dto == null) {
      throw new BusinessException("词条不能为空");
    }
    String word = InteractValidation.text(dto.getWord(), 100, "敏感词");
    if (dto.getStrategy() == null || (dto.getStrategy() != 1 && dto.getStrategy() != 2)) {
      throw new BusinessException("策略必须为 1 替换或 2 拦截");
    }
    String replacement =
        dto.getReplaceChar() == null || dto.getReplaceChar().isBlank()
            ? "***"
            : dto.getReplaceChar().trim();
    if (replacement.length() > 20) {
      throw new BusinessException("替换字符不能超过 20 字");
    }
    CmsSensitiveWord result = new CmsSensitiveWord();
    result.setWord(word);
    result.setReplaceChar(replacement);
    result.setStrategy(dto.getStrategy());
    return result;
  }

  private void refreshAfterCommit() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              // 原事务资源尚未解绑；新事务读取已提交的最新词库，避免并发刷新覆盖。
              reloadCommitted();
            }
          });
    } else {
      reload();
    }
  }

  private synchronized void reloadCommitted() {
    // 提交回调仍绑定旧事务资源；使用独立事务读取已提交数据并整体切换快照。
    refreshTransaction.executeWithoutResult(status -> reload());
  }
}
