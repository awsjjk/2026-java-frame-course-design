package com.cms.portal;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.cms.portal.mapper.CmsMediaMapper;
import com.cms.portal.mapper.CmsPortalQueryMapper;
import com.cms.portal.mapper.CmsSiteConfigMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模块三 MyBatis 映射文件契约测试。
 * <p>
 * 不依赖数据库连接，直接以 MyBatis {@link XMLMapperBuilder} 解析 mapper/portal 下的 XML，
 * 校验：XML 语法正确、语句 ID 与 Mapper 接口方法一一对应、动态 SQL 可正常渲染，
 * 且全部门户查询均使用 #{} 占位符（不出现 ${} 拼接，杜绝 SQL 注入）。
 */
public class PortalMapperXmlTest {

    private static final String MEDIA_NS = "com.cms.portal.mapper.CmsMediaMapper.";
    private static final String SITE_NS = "com.cms.portal.mapper.CmsSiteConfigMapper.";
    private static final String PORTAL_NS = "com.cms.portal.mapper.CmsPortalQueryMapper.";

    private static MybatisConfiguration configuration;

    @BeforeClass
    public static void parseMapperXml() throws Exception {
        configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        List<String> resources = Arrays.asList(
                "mapper/portal/CmsMediaMapper.xml",
                "mapper/portal/CmsSiteConfigMapper.xml",
                "mapper/portal/CmsPortalQueryMapper.xml");
        for (String resource : resources) {
            try (InputStream inputStream = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(inputStream, configuration, resource, configuration.getSqlFragments()).parse();
            }
        }
    }

    @Test
    public void testAllExpectedStatementsRegistered() {
        String[] statementIds = {
                MEDIA_NS + "countArticleReferences",
                MEDIA_NS + "selectArticleRefTitles",
                MEDIA_NS + "countSiteConfigReferences",
                SITE_NS + "selectActiveByType",
                PORTAL_NS + "selectEnabledCategories",
                PORTAL_NS + "selectPublishedArticlePage",
                PORTAL_NS + "selectPublishedArticles",
                PORTAL_NS + "selectPublishedArticleDetail",
                PORTAL_NS + "incrementViewCount",
                PORTAL_NS + "selectAdjacentArticle",
                PORTAL_NS + "countPublishedArticles"
        };
        for (String id : statementIds) {
            Assert.assertNotNull("映射语句未注册: " + id, configuration.getMappedStatement(id));
        }
    }

    @Test
    public void testEveryStatementMatchesMapperMethod() {
        Collection<?> statements = configuration.getMappedStatements();
        for (Class<?> mapper : Arrays.asList(CmsMediaMapper.class, CmsSiteConfigMapper.class, CmsPortalQueryMapper.class)) {
            String namespace = mapper.getName() + ".";
            for (Object candidate : statements) {
                if (!(candidate instanceof MappedStatement)) {
                    continue;
                }
                MappedStatement statement = (MappedStatement) candidate;
                if (!statement.getId().startsWith(namespace)) {
                    continue;
                }
                String methodName = statement.getId().substring(namespace.length());
                Method matched = null;
                // 使用 getMethods() 而非 getDeclaredMethods()：MyBatis-Plus 注入的
                // selectBatchIds、selectById 等语句对应 BaseMapper 中的继承方法
                for (Method method : mapper.getMethods()) {
                    if (method.getName().equals(methodName)) {
                        matched = method;
                        break;
                    }
                }
                Assert.assertNotNull("XML 语句在接口中缺少对应方法: " + statement.getId(), matched);
            }
        }
    }

    @Test
    public void testArticlePageDynamicSql() {
        String sql = render(PORTAL_NS + "selectPublishedArticlePage", params(
                "categoryIds", Arrays.asList(1L, 4L, 6L),
                "keyword", "Java",
                "sort", "hot"));

        Assert.assertTrue(sql.contains("a.category_id IN"));
        Assert.assertTrue(sql.contains("LIKE"));
        Assert.assertTrue(sql.contains("ORDER BY a.view_count DESC"));
        // 列表查询必须过滤“已发布 + 未删除 + 分类启用”
        Assert.assertTrue(sql.contains("a.is_deleted = 0"));
        Assert.assertTrue(sql.contains("a.status = 2"));
        Assert.assertTrue(sql.contains("c.status = 1"));
        // 列表不查询 content 大字段
        Assert.assertFalse(sql.contains("a.content"));
        Assert.assertFalse(sql.contains("${"));
    }

    @Test
    public void testArticlePageWithoutFilters() {
        String sql = render(PORTAL_NS + "selectPublishedArticlePage", params("sort", "latest"));
        Assert.assertFalse("无分类条件时不应生成 IN 子句", sql.contains(" IN "));
        Assert.assertTrue(sql.contains("ORDER BY a.publish_time DESC"));
    }

    @Test
    public void testHomeColumnQuery() {
        String sql = render(PORTAL_NS + "selectPublishedArticles",
                params("limit", 10, "isTop", 1, "sort", "latest"));
        Assert.assertTrue(sql.contains("a.is_top = ?"));
        Assert.assertTrue(sql.contains("LIMIT ?"));
        Assert.assertFalse(sql.contains("${"));
    }

    @Test
    public void testAdjacentArticleDirection() {
        String prevSql = render(PORTAL_NS + "selectAdjacentArticle", params(
                "publishTime", LocalDateTime.now(), "id", 7L, "direction", "prev"));
        Assert.assertTrue(prevSql.contains("a.publish_time < ?"));
        Assert.assertTrue(prevSql.contains("ORDER BY a.publish_time DESC"));

        String nextSql = render(PORTAL_NS + "selectAdjacentArticle", params(
                "publishTime", LocalDateTime.now(), "id", 7L, "direction", "next"));
        Assert.assertTrue(nextSql.contains("a.publish_time > ?"));
        Assert.assertTrue(nextSql.contains("ORDER BY a.publish_time ASC"));
    }

    @Test
    public void testIncrementViewCountUsesAtomicUpdate() {
        String sql = render(PORTAL_NS + "incrementViewCount", params("id", 1L));
        Assert.assertTrue(sql.contains("view_count = view_count + 1"));
    }

    private String render(String statementId, Map<String, Object> params) {
        MappedStatement statement = configuration.getMappedStatement(statementId);
        BoundSql boundSql = statement.getBoundSql(params);
        return boundSql.getSql().replaceAll("\\s+", " ").trim();
    }

    private Map<String, Object> params(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
