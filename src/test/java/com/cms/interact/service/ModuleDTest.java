package com.cms.interact.service;

import static org.junit.Assert.*;

import com.cms.common.exception.BusinessException;
import com.cms.interact.dto.*;
import com.cms.interact.entity.*;
import com.cms.interact.mapper.*;
import com.cms.interact.vo.CountPointVO;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.*;
import javax.validation.Validation;
import org.junit.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public class ModuleDTest {
  @SuppressWarnings("unchecked")
  private <T> T stub(Class<T> type, java.util.function.BiFunction<String, Object[], Object> call) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(), new Class<?>[] {type}, (p, m, a) -> call.apply(m.getName(), a));
  }

  private CmsSensitiveWord word(String text, int strategy) {
    CmsSensitiveWord word = new CmsSensitiveWord();
    word.setWord(text);
    word.setStrategy(strategy);
    word.setReplaceChar("***");
    return word;
  }

  private SensitiveWordService sensitive(List<CmsSensitiveWord> words) {
    SensitiveWordService service =
        new SensitiveWordService(
            stub(SensitiveWordMapper.class, (n, a) -> words), new DataSourceTransactionManager());
    service.reload();
    return service;
  }

  @Test
  public void replacementIsCaseInsensitive() {
    assertEquals("a***b", sensitive(List.of(word("AD", 1))).filter("aAdb"));
  }

  @Test
  public void overlappingBlockCannotBeMaskedByReplacement() {
    SensitiveWordService service = sensitive(List.of(word("广告", 2), word("广告测试", 1)));
    assertThrows(BusinessException.class, () -> service.filter("广告测试"));
  }

  @Test
  public void overlappingBlockInsideReplacingWordIsBlocked() {
    SensitiveWordService service = sensitive(List.of(word("广告", 2), word("超长广告测试", 1)));
    assertThrows(BusinessException.class, () -> service.filter("超长广告测试"));
  }

  @Test
  public void trendFillsMissingDaysInOrder() {
    List<CountPointVO> filled =
        DashboardService.fillTrend(
            LocalDate.of(2026, 12, 1), 7, List.of(new CountPointVO("2026-12-03", 2L)));
    assertEquals(7, filled.size());
    assertEquals(Long.valueOf(0), filled.get(0).getValue());
    assertEquals(Long.valueOf(2), filled.get(2).getValue());
    assertEquals("2026-12-07", filled.get(6).getLabel());
  }

  @Test
  public void invalidIdsAndPaginationAreRejected() {
    assertThrows(BusinessException.class, () -> InteractValidation.ids(List.of(0L)));
    assertThrows(BusinessException.class, () -> InteractValidation.page(0, 20));
    assertThrows(BusinessException.class, () -> InteractValidation.page(1, 101));
    assertEquals(List.of(1L, 2L), InteractValidation.ids(List.of(2L, 1L, 2L)));
  }

  @Test
  public void restoreValidatesEntireBatchBeforeWriting() {
    List<String> calls = new ArrayList<>();
    InteractMapper mapper =
        stub(
            InteractMapper.class,
            (n, a) -> {
              calls.add(n);
              return n.equals("lockDeletedArticle") && a[0].equals(1L) ? 1L : null;
            });
    assertThrows(
        BusinessException.class, () -> new RecycleService(mapper).restore(List.of(1L, 2L)));
    assertFalse(calls.contains("restore"));
  }

  @Test
  public void permanentDeletesChildrenBeforeParentAndNeverMedia() {
    List<String> calls = new ArrayList<>();
    InteractMapper mapper =
        stub(
            InteractMapper.class,
            (n, a) -> {
              calls.add(n);
              if (n.equals("lockDeletedArticle")) return Long.valueOf(1);
              return Integer.valueOf(1);
            });
    assertEquals(1, new RecycleService(mapper).permanent(List.of(1L)));
    assertEquals(
        List.of(
            "lockDeletedArticle",
            "deleteArticleComments",
            "deleteHistory",
            "deleteAudits",
            "deleteArticle"),
        calls);
  }

  @Test
  public void blankAndHtmlOnlyCommentsAreRejected() {
    InteractMapper queries = stub(InteractMapper.class, (n, a) -> 1L);
    CommentSaveDTO dto = new CommentSaveDTO();
    dto.setArticleId(1L);
    dto.setNickname("访客");
    dto.setContent("<script>alert(1)</script>");
    CommentService service = new CommentService(queries, null, sensitive(List.of()));
    assertThrows(BusinessException.class, () -> service.create(dto));
  }

  @Test
  public void crossArticleReplyIsRejected() {
    CmsComment target = new CmsComment();
    target.setArticleId(2L);
    target.setStatus(1);
    CommentMapper comments = stub(CommentMapper.class, (n, a) -> target);
    InteractMapper queries = stub(InteractMapper.class, (n, a) -> 1L);
    CommentSaveDTO dto = new CommentSaveDTO();
    dto.setArticleId(1L);
    dto.setNickname("访客");
    dto.setContent("回复");
    dto.setParentId(7L);
    assertThrows(
        BusinessException.class,
        () -> new CommentService(queries, comments, sensitive(List.of())).create(dto));
  }

  @Test
  public void nestedImportDtoIsValidated() {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      SensitiveSaveDTO invalid = new SensitiveSaveDTO();
      invalid.setWord(" ");
      invalid.setStrategy(9);
      SensitiveImportDTO batch = new SensitiveImportDTO();
      batch.setWords(List.of(invalid));
      assertFalse(factory.getValidator().validate(batch).isEmpty());
    }
  }

  @Test
  public void dictionaryDoesNotRefreshBeforeTransactionCommits() {
    List<CmsSensitiveWord> words = new ArrayList<>();
    SensitiveWordMapper mapper =
        stub(
            SensitiveWordMapper.class,
            (n, a) -> {
              if (n.equals("selectList")) return new ArrayList<>(words);
              if (n.equals("insert")) {
                words.add((CmsSensitiveWord) a[0]);
                return 1;
              }
              return null;
            });
    SensitiveWordService service =
        new SensitiveWordService(mapper, new DataSourceTransactionManager());
    service.reload();
    TransactionSynchronizationManager.initSynchronization();
    try {
      SensitiveSaveDTO dto = new SensitiveSaveDTO();
      dto.setWord("广告");
      service.save(null, dto);
      assertEquals("广告", service.filter("广告"));
      assertEquals(1, TransactionSynchronizationManager.getSynchronizations().size());
      TransactionSynchronizationManager.getSynchronizations()
          .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
      assertEquals("广告", service.filter("广告"));
    } finally {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }
}
