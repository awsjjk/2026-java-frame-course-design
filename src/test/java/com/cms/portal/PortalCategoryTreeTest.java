package com.cms.portal;

import com.cms.portal.service.impl.PortalQueryServiceImpl;
import com.cms.portal.vo.PortalCategoryVO;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 门户分类树内存组装单元测试。
 * <p>
 * 验证“单条 SQL 拉取全量分类 → O(N) 内存建树”的正确性，
 * 包括多级嵌套、父分类缺失时提升为顶级、空输入等边界场景。
 */
public class PortalCategoryTreeTest {

    private final PortalQueryServiceImpl service = new PortalQueryServiceImpl();

    private PortalCategoryVO category(long id, long parentId, String name) {
        PortalCategoryVO vo = new PortalCategoryVO();
        vo.setId(id);
        vo.setParentId(parentId);
        vo.setName(name);
        return vo;
    }

    @Test
    public void testBuildMultiLevelTree() {
        List<PortalCategoryVO> flat = Arrays.asList(
                category(1, 0, "公司动态"),
                category(2, 0, "技术专栏"),
                category(4, 2, "Java 后端"),
                category(5, 2, "Web 前端"),
                category(6, 4, "SSM 实战")
        );

        List<PortalCategoryVO> roots = service.buildCategoryTree(flat);
        Assert.assertEquals(2, roots.size());
        Assert.assertEquals("公司动态", roots.get(0).getName());

        PortalCategoryVO tech = roots.get(1);
        Assert.assertEquals("技术专栏", tech.getName());
        Assert.assertEquals(2, tech.getChildren().size());
        Assert.assertEquals("Java 后端", tech.getChildren().get(0).getName());

        PortalCategoryVO java = tech.getChildren().get(0);
        Assert.assertEquals(1, java.getChildren().size());
        Assert.assertEquals("SSM 实战", java.getChildren().get(0).getName());
    }

    @Test
    public void testOrphanNodeBecomesRoot() {
        // 父分类已禁用（未出现在启用列表中）时，子分类应提升为顶级，避免导航丢项
        List<PortalCategoryVO> flat = new ArrayList<>(Arrays.asList(
                category(9, 99, "孤立分类")
        ));
        List<PortalCategoryVO> roots = service.buildCategoryTree(flat);
        Assert.assertEquals(1, roots.size());
        Assert.assertEquals(9L, roots.get(0).getId().longValue());
    }

    @Test
    public void testEmptyInput() {
        Assert.assertTrue(service.buildCategoryTree(null).isEmpty());
        Assert.assertTrue(service.buildCategoryTree(new ArrayList<>()).isEmpty());
    }

    @Test
    public void testChildrenReinitializedOnRebuild() {
        List<PortalCategoryVO> flat = Arrays.asList(category(1, 0, "根"), category(2, 1, "子"));
        List<PortalCategoryVO> first = service.buildCategoryTree(flat);
        Assert.assertEquals(1, first.get(0).getChildren().size());

        // 同一批对象重复建树不应出现重复子节点
        List<PortalCategoryVO> second = service.buildCategoryTree(flat);
        Assert.assertEquals(1, second.get(0).getChildren().size());
    }
}
