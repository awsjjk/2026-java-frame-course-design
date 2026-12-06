package com.cms.system;

import com.cms.common.annotation.RequiresPerm;
import com.cms.common.aspect.PermissionAspect;
import com.cms.common.constant.CommonConstants;
import com.cms.common.constant.Logical;
import com.cms.common.exception.ForbiddenException;
import com.cms.common.exception.UnauthorizedException;
import com.cms.common.model.LoginUser;
import com.cms.system.dto.RegisterDTO;
import com.cms.system.entity.SysMenu;
import com.cms.system.service.impl.SysMenuServiceImpl;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 模块一核心逻辑单元测试：
 * 1. 菜单权限树 O(N) 内存组装（无 N+1）
 * 2. Spring AOP PermissionAspect 权限校验（未登录 401、越权 403、OR/AND、超级管理员放行）
 * 3. JSR-303 注册参数校验
 */
public class SystemSecurityAndTreeTest {

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void testBuildMenuTreeInMemory() {
        SysMenu dir = createMenu(2L, 0L, "内容管理", "M");
        SysMenu page = createMenu(22L, 2L, "文章管理", "C");
        SysMenu btn = createMenu(224L, 22L, "文章批量操作", "F");
        SysMenu dash = createMenu(1L, 0L, "数据看板", "C");

        SysMenuServiceImpl service = new SysMenuServiceImpl();
        List<SysMenu> tree = service.buildMenuTree(Arrays.asList(dash, dir, page, btn));

        Assert.assertEquals(2, tree.size());
        Assert.assertEquals("数据看板", tree.get(0).getMenuName());
        Assert.assertEquals("内容管理", tree.get(1).getMenuName());
        Assert.assertEquals(1, tree.get(1).getChildren().size());
        Assert.assertEquals("文章管理", tree.get(1).getChildren().get(0).getMenuName());
        Assert.assertEquals(1, tree.get(1).getChildren().get(0).getChildren().size());
        Assert.assertEquals("文章批量操作", tree.get(1).getChildren().get(0).getChildren().get(0).getMenuName());
    }

    @Test(expected = UnauthorizedException.class)
    public void testPermissionAspectUnauthenticatedThrows401() throws Exception {
        PermissionAspect aspect = new PermissionAspect();
        RequiresPerm anno = DummyTarget.class.getMethod("auditMethod").getAnnotation(RequiresPerm.class);
        aspect.checkPermission(dummyJoinPoint(), anno);
    }

    @Test(expected = ForbiddenException.class)
    public void testPermissionAspectEditorForbiddenThrows403() throws Exception {
        bindSessionUser("editor", Collections.singleton("editor"), new HashSet<>(Arrays.asList("cms:article:list", "cms:article:add")));
        PermissionAspect aspect = new PermissionAspect();
        RequiresPerm anno = DummyTarget.class.getMethod("auditMethod").getAnnotation(RequiresPerm.class);
        aspect.checkPermission(dummyJoinPoint(), anno);
    }

    @Test
    public void testPermissionAspectAdminAndOrLogicalPass() throws Exception {
        PermissionAspect aspect = new PermissionAspect();
        RequiresPerm auditAnno = DummyTarget.class.getMethod("auditMethod").getAnnotation(RequiresPerm.class);
        RequiresPerm orAnno = DummyTarget.class.getMethod("orMethod").getAnnotation(RequiresPerm.class);

        // 超级管理员放行
        bindSessionUser("admin", Collections.singleton(CommonConstants.ROLE_ADMIN), Collections.emptySet());
        aspect.checkPermission(dummyJoinPoint(), auditAnno);

        // 普通用户满足 Logical.OR 放行
        bindSessionUser("userMgr", Collections.singleton("custom"), Collections.singleton("sys:user:list"));
        aspect.checkPermission(dummyJoinPoint(), orAnno);
    }

    @Test
    public void testRegisterDtoValidation() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        RegisterDTO invalid = new RegisterDTO();
        invalid.setUsername("ab"); // 少于 4 位
        invalid.setPassword("123"); // 少于 6 位
        invalid.setConfirmPassword("123");
        invalid.setNickname("");
        invalid.setEmail("not-an-email");
        invalid.setPhone("12345");

        Set<ConstraintViolation<RegisterDTO>> violations = validator.validate(invalid);
        Assert.assertTrue("应触发多条 JSR-303 校验失败", violations.size() >= 4);

        RegisterDTO valid = new RegisterDTO();
        valid.setUsername("editor_01");
        valid.setPassword("123456");
        valid.setConfirmPassword("123456");
        valid.setNickname("测试编辑");
        valid.setDeptName("采编一组");
        valid.setEmail("editor01@cms.com");
        valid.setPhone("13800138000");

        Assert.assertTrue(validator.validate(valid).isEmpty());
    }

    private SysMenu createMenu(Long id, Long parentId, String name, String type) {
        SysMenu m = new SysMenu();
        m.setId(id);
        m.setParentId(parentId);
        m.setMenuName(name);
        m.setMenuType(type);
        m.setIsVisible(1);
        return m;
    }

    private void bindSessionUser(String username, Set<String> roleKeys, Set<String> perms) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(10L);
        loginUser.setUsername(username);
        loginUser.setNickname(username);
        loginUser.setRoleKeys(roleKeys);
        loginUser.setPerms(perms);
        session.setAttribute(CommonConstants.SESSION_LOGIN_USER, loginUser);
        req.setSession(session);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
    }

    private JoinPoint dummyJoinPoint() {
        Signature sig = (Signature) Proxy.newProxyInstance(
                Signature.class.getClassLoader(),
                new Class<?>[]{Signature.class},
                (proxy, method, args) -> "toShortString".equals(method.getName()) ? "DummyTarget.auditMethod()" : null
        );
        return (JoinPoint) Proxy.newProxyInstance(
                JoinPoint.class.getClassLoader(),
                new Class<?>[]{JoinPoint.class},
                (proxy, method, args) -> "getSignature".equals(method.getName()) ? sig : null
        );
    }

    public static class DummyTarget {
        @RequiresPerm("cms:article:audit")
        public void auditMethod() {
        }

        @RequiresPerm(value = {"sys:role:list", "sys:user:list"}, logical = Logical.OR)
        public void orMethod() {
        }
    }
}
