<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="canManageMenu" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('sys:menu:manage')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>菜单权限管理 - Enterprise CMS</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>
    <div class="admin-main">
        <jsp:include page="/WEB-INF/views/common/topbar.jsp"/>
        <main class="admin-content">
            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">菜单与按钮权限树（目录 M / 菜单 C / 按钮 F）</h2>
                    <div class="action-btns">
                        <button type="button" class="btn btn-sm" id="btnExpandAll">展开全部</button>
                        <button type="button" class="btn btn-sm" id="btnCollapseAll">折叠全部</button>
                        <button type="button" class="btn btn-sm" id="btnRefreshMenu">刷新</button>
                        <c:if test="${canManageMenu}">
                            <button type="button" class="btn btn-primary btn-sm" id="btnAddTopMenu">+ 新增顶级菜单</button>
                        </c:if>
                    </div>
                </div>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>菜单名称</th>
                            <th>类型</th>
                            <th>路由地址</th>
                            <th>权限标识 (perms)</th>
                            <th>排序</th>
                            <th>可见性</th>
                            <c:if test="${canManageMenu}">
                                <th>操作</th>
                            </c:if>
                        </tr>
                        </thead>
                        <tbody id="menuTableBody">
                        <tr><td colspan="7" style="text-align:center;color:var(--text-muted);">加载中...</td></tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</div>

<!-- 新增/编辑菜单模态框 -->
<div class="modal-backdrop" id="menuModal">
    <div class="modal-box" style="max-width:520px;">
        <div class="modal-header">
            <span id="menuModalTitle">新增菜单权限</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('menuModal')">关闭</button>
        </div>
        <form id="menuForm">
            <input type="hidden" id="editMenuId">
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label" for="fParentId">上级菜单</label>
                    <select class="form-control" id="fParentId">
                        <option value="0">顶级目录（无上级）</option>
                    </select>
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fMenuName">菜单名称 *</label>
                        <input type="text" class="form-control" id="fMenuName" required maxlength="50" placeholder="如：文章批量操作">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fMenuType">菜单类型 *</label>
                        <select class="form-control" id="fMenuType" required>
                            <option value="M">M - 目录</option>
                            <option value="C" selected>C - 页面菜单</option>
                            <option value="F">F - 按钮权限</option>
                        </select>
                    </div>
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fPath">路由地址</label>
                        <input type="text" class="form-control" id="fPath" maxlength="200" placeholder="如：/admin/sys/users">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fPerms">权限标识</label>
                        <input type="text" class="form-control" id="fPerms" maxlength="100" placeholder="如：sys:user:manage">
                    </div>
                </div>
                <div class="form-grid-2">
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="fSortOrder">排序号（升序）</label>
                        <input type="number" class="form-control" id="fSortOrder" min="0" value="0">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="fIsVisible">侧边栏可见</label>
                        <select class="form-control" id="fIsVisible">
                            <option value="1">显示</option>
                            <option value="0">隐藏（按钮权限建议隐藏）</option>
                        </select>
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('menuModal')">取消</button>
                <button type="submit" class="btn btn-primary">保存</button>
            </div>
        </form>
    </div>
</div>

<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script src="${pageContext.request.contextPath}/static/js/admin.js"></script>
<script>
    (function () {
        var canManage = ${canManageMenu ? 'true' : 'false'};
        var menuTreeData = [];
        var collapsedMap = {};
        var esc = CmsAdmin.escapeHtml;

        function typeBadge(t) {
            if (t === 'M') return '<span class="badge badge-info">目录</span>';
            if (t === 'C') return '<span class="badge badge-success">菜单</span>';
            return '<span class="badge badge-warning">按钮</span>';
        }

        function buildParentOptions(nodes, depth, excludeId, list) {
            (nodes || []).forEach(function (n) {
                if (n.id === excludeId) return;
                if (n.menuType !== 'F') {
                    var prefix = depth > 0 ? (new Array(depth + 1).join('── ') + ' ') : '';
                    list.push('<option value="' + n.id + '">' + prefix + esc(n.menuName) + ' (' + esc(n.menuType) + ')</option>');
                }
                if (n.children && n.children.length > 0) {
                    buildParentOptions(n.children, depth + 1, excludeId, list);
                }
            });
        }

        function fillParentSelect(selectedParentId, excludeId) {
            var options = ['<option value="0">顶级目录（无上级）</option>'];
            buildParentOptions(menuTreeData, 0, excludeId, options);
            var sel = document.getElementById('fParentId');
            sel.innerHTML = options.join('');
            sel.value = String(selectedParentId || 0);
        }

        function flattenVisibleRows(nodes, depth, rows) {
            (nodes || []).forEach(function (n) {
                var hasChildren = n.children && n.children.length > 0;
                var isCollapsed = !!collapsedMap[n.id];
                var indent = depth * 22;
                var toggleHtml = hasChildren
                    ? '<button type="button" class="tree-toggle" data-toggle-id="' + n.id + '">' + (isCollapsed ? '+' : '-') + '</button>'
                    : '<span style="display:inline-block;width:24px;"></span>';

                var actionTd = '';
                if (canManage) {
                    actionTd = '<td><div class="action-btns">'
                        + (n.menuType !== 'F'
                            ? '<button type="button" class="btn btn-sm" data-act="addChild" data-id="' + n.id + '" data-type="' + esc(n.menuType) + '">新增子项</button>'
                            : '')
                        + '<button type="button" class="btn btn-sm" data-act="edit" data-id="' + n.id + '">编辑</button>'
                        + '<button type="button" class="btn btn-sm btn-danger" data-act="delete" data-id="' + n.id + '" data-name="' + esc(n.menuName) + '">删除</button>'
                        + '</div></td>';
                }

                rows.push('<tr>'
                    + '<td style="padding-left:' + (12 + indent) + 'px;">' + toggleHtml + '<strong>' + esc(n.menuName) + '</strong></td>'
                    + '<td>' + typeBadge(n.menuType) + '</td>'
                    + '<td>' + (n.path ? '<code>' + esc(n.path) + '</code>' : '-') + '</td>'
                    + '<td>' + (n.perms ? '<code>' + esc(n.perms) + '</code>' : '-') + '</td>'
                    + '<td>' + (n.sortOrder != null ? n.sortOrder : 0) + '</td>'
                    + '<td>' + (n.isVisible === 1 ? '<span class="badge badge-success">显示</span>' : '<span class="badge badge-muted">隐藏</span>') + '</td>'
                    + actionTd
                    + '</tr>');

                if (hasChildren && !isCollapsed) {
                    flattenVisibleRows(n.children, depth + 1, rows);
                }
            });
        }

        function renderMenuTable() {
            var tbody = document.getElementById('menuTableBody');
            var rows = [];
            flattenVisibleRows(menuTreeData, 0, rows);
            if (rows.length === 0) {
                tbody.innerHTML = '<tr><td colspan="' + (canManage ? 7 : 6) + '" style="text-align:center;color:var(--text-muted);">暂无菜单权限数据</td></tr>';
            } else {
                tbody.innerHTML = rows.join('');
            }
        }

        function loadMenuTree() {
            apiGet('/api/admin/menus/tree').then(function (res) {
                menuTreeData = res.data || [];
                renderMenuTable();
            }).catch(function () {});
        }

        function setAllCollapsed(nodes, collapsed) {
            (nodes || []).forEach(function (n) {
                if (n.children && n.children.length > 0) {
                    collapsedMap[n.id] = collapsed;
                    setAllCollapsed(n.children, collapsed);
                }
            });
        }

        document.getElementById('btnExpandAll').addEventListener('click', function () {
            setAllCollapsed(menuTreeData, false);
            renderMenuTable();
        });
        document.getElementById('btnCollapseAll').addEventListener('click', function () {
            setAllCollapsed(menuTreeData, true);
            renderMenuTable();
        });
        document.getElementById('btnRefreshMenu').addEventListener('click', loadMenuTree);

        var btnAddTop = document.getElementById('btnAddTopMenu');
        if (btnAddTop) {
            btnAddTop.addEventListener('click', function () {
                document.getElementById('menuModalTitle').textContent = '新增顶级菜单';
                document.getElementById('editMenuId').value = '';
                document.getElementById('menuForm').reset();
                fillParentSelect(0, null);
                document.getElementById('fMenuType').value = 'M';
                document.getElementById('fIsVisible').value = '1';
                CmsAdmin.openModal('menuModal');
            });
        }

        document.getElementById('menuTableBody').addEventListener('click', function (e) {
            var toggleBtn = e.target.closest('button[data-toggle-id]');
            if (toggleBtn) {
                var tid = Number(toggleBtn.getAttribute('data-toggle-id'));
                collapsedMap[tid] = !collapsedMap[tid];
                renderMenuTable();
                return;
            }
            var btn = e.target.closest('button[data-act]');
            if (!btn) return;
            var act = btn.getAttribute('data-act');
            var id = Number(btn.getAttribute('data-id'));
            var name = btn.getAttribute('data-name') || '';

            if (act === 'addChild') {
                var parentType = btn.getAttribute('data-type');
                document.getElementById('menuModalTitle').textContent = '新增子级菜单/按钮';
                document.getElementById('editMenuId').value = '';
                document.getElementById('menuForm').reset();
                fillParentSelect(id, null);
                document.getElementById('fMenuType').value = (parentType === 'C') ? 'F' : 'C';
                document.getElementById('fIsVisible').value = (parentType === 'C') ? '0' : '1';
                CmsAdmin.openModal('menuModal');
            } else if (act === 'edit') {
                apiGet('/api/admin/menus/' + id).then(function (res) {
                    var m = res.data;
                    document.getElementById('menuModalTitle').textContent = '编辑菜单：' + m.menuName;
                    document.getElementById('editMenuId').value = m.id;
                    fillParentSelect(m.parentId || 0, m.id);
                    document.getElementById('fMenuName').value = m.menuName || '';
                    document.getElementById('fMenuType').value = m.menuType || 'C';
                    document.getElementById('fPath').value = m.path || '';
                    document.getElementById('fPerms').value = m.perms || '';
                    document.getElementById('fSortOrder').value = m.sortOrder != null ? m.sortOrder : 0;
                    document.getElementById('fIsVisible').value = String(m.isVisible != null ? m.isVisible : 1);
                    CmsAdmin.openModal('menuModal');
                }).catch(function () {});
            } else if (act === 'delete') {
                if (!window.confirm('确认删除菜单权限 [' + name + '] 吗？')) return;
                apiDelete('/api/admin/menus/' + id).then(function (res) {
                    CmsToast.success(res.msg || '删除成功');
                    loadMenuTree();
                }).catch(function () {});
            }
        });

        document.getElementById('menuForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var editId = document.getElementById('editMenuId').value;
            var payload = {
                parentId: Number(document.getElementById('fParentId').value) || 0,
                menuName: document.getElementById('fMenuName').value.trim(),
                menuType: document.getElementById('fMenuType').value,
                path: document.getElementById('fPath').value.trim(),
                perms: document.getElementById('fPerms').value.trim(),
                sortOrder: Number(document.getElementById('fSortOrder').value) || 0,
                isVisible: Number(document.getElementById('fIsVisible').value)
            };
            var req = editId ? apiPut('/api/admin/menus/' + editId, payload) : apiPost('/api/admin/menus', payload);
            req.then(function (res) {
                CmsToast.success(res.msg || '保存成功');
                CmsAdmin.closeModal('menuModal');
                loadMenuTree();
            }).catch(function () {});
        });

        loadMenuTree();
    })();
</script>
</body>
</html>
