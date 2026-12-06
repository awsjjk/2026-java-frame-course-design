<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="canManageRole" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('sys:role:manage')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>角色管理 - Enterprise CMS</title>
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
                    <h2 class="card-title">系统角色与权限管理</h2>
                    <c:if test="${canManageRole}">
                        <button type="button" class="btn btn-primary" id="btnAddRole">+ 新增角色</button>
                    </c:if>
                </div>

                <form id="searchForm" class="form-row">
                    <input type="text" class="form-control form-control-inline" id="qRoleName" placeholder="角色名称">
                    <input type="text" class="form-control form-control-inline" id="qRoleKey" placeholder="角色标识">
                    <button type="submit" class="btn btn-primary">查询</button>
                    <button type="button" class="btn" id="btnResetSearch">重置</button>
                </form>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>角色名称</th>
                            <th>角色标识</th>
                            <th>绑定用户数</th>
                            <th>备注说明</th>
                            <th>创建时间</th>
                            <c:if test="${canManageRole}">
                                <th>操作</th>
                            </c:if>
                        </tr>
                        </thead>
                        <tbody id="roleTableBody">
                        <tr><td colspan="7" style="text-align:center;color:var(--text-muted);">加载中...</td></tr>
                        </tbody>
                    </table>
                </div>
                <div id="rolePagination"></div>
            </div>
        </main>
    </div>
</div>

<!-- 新增/编辑角色模态框 -->
<div class="modal-backdrop" id="roleModal">
    <div class="modal-box" style="max-width:480px;">
        <div class="modal-header">
            <span id="roleModalTitle">新增角色</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('roleModal')">关闭</button>
        </div>
        <form id="roleForm">
            <input type="hidden" id="editRoleId">
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label" for="fRoleName">角色名称 *</label>
                    <input type="text" class="form-control" id="fRoleName" required maxlength="50" placeholder="如：专栏审核员">
                </div>
                <div class="form-group">
                    <label class="form-label" for="fRoleKey">角色标识 *</label>
                    <input type="text" class="form-control" id="fRoleKey" required pattern="[a-zA-Z0-9_]{2,50}" placeholder="如：column_auditor">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label class="form-label" for="fRemark">备注</label>
                    <textarea class="form-control" id="fRemark" rows="3" maxlength="200" placeholder="角色职责说明"></textarea>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('roleModal')">取消</button>
                <button type="submit" class="btn btn-primary">保存</button>
            </div>
        </form>
    </div>
</div>

<!-- 角色分配树形菜单权限模态框 -->
<div class="modal-backdrop" id="menuAssignModal">
    <div class="modal-box">
        <div class="modal-header">
            <span id="menuAssignTitle">分配菜单与按钮权限</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('menuAssignModal')">关闭</button>
        </div>
        <form id="menuAssignForm">
            <input type="hidden" id="assignRoleId">
            <div class="modal-body">
                <div class="form-row" style="margin-bottom:10px;">
                    <button type="button" class="btn btn-sm" id="btnCheckAllMenus">全选</button>
                    <button type="button" class="btn btn-sm" id="btnUncheckAllMenus">全不选</button>
                </div>
                <div class="perm-tree-box" id="menuPermTree"></div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('menuAssignModal')">取消</button>
                <button type="submit" class="btn btn-primary">保存权限</button>
            </div>
        </form>
    </div>
</div>

<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script src="${pageContext.request.contextPath}/static/js/admin.js"></script>
<script>
    (function () {
        var canManage = ${canManageRole ? 'true' : 'false'};
        var currentPage = 1;
        var menuTreeCache = [];
        var esc = CmsAdmin.escapeHtml;

        function typeBadge(t) {
            if (t === 'M') return '<span class="badge badge-info">目录</span>';
            if (t === 'C') return '<span class="badge badge-success">菜单</span>';
            return '<span class="badge badge-warning">按钮</span>';
        }

        function renderPermNodes(nodes, selectedMap) {
            if (!nodes || nodes.length === 0) return '';
            return nodes.map(function (n) {
                var checked = selectedMap[n.id] ? ' checked' : '';
                var permsText = n.perms ? ' <code style="font-size:11px;color:var(--text-muted);">' + esc(n.perms) + '</code>' : '';
                var childrenHtml = (n.children && n.children.length > 0)
                    ? '<div class="perm-tree-children">' + renderPermNodes(n.children, selectedMap) + '</div>'
                    : '';
                return '<div class="perm-tree-node" data-node-id="' + n.id + '" data-parent-id="' + (n.parentId || 0) + '">'
                    + '<label class="checkbox-item">'
                    + '<input type="checkbox" class="perm-cb" value="' + n.id + '" data-parent="' + (n.parentId || 0) + '"' + checked + '> '
                    + typeBadge(n.menuType) + ' ' + esc(n.menuName) + permsText
                    + '</label>'
                    + childrenHtml
                    + '</div>';
            }).join('');
        }

        function loadMenuTree() {
            return apiGet('/api/admin/menus/tree').then(function (res) {
                menuTreeCache = res.data || [];
            }).catch(function () {
                menuTreeCache = [];
            });
        }

        function loadRoles(pageNum) {
            currentPage = pageNum || 1;
            apiGet('/api/admin/roles', {
                pageNum: currentPage,
                pageSize: 10,
                roleName: document.getElementById('qRoleName').value.trim(),
                roleKey: document.getElementById('qRoleKey').value.trim()
            }).then(function (res) {
                var pageData = res.data || {};
                var list = pageData.records || [];
                var tbody = document.getElementById('roleTableBody');
                if (list.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="' + (canManage ? 7 : 6) + '" style="text-align:center;color:var(--text-muted);">暂无角色记录</td></tr>';
                } else {
                    tbody.innerHTML = list.map(function (r) {
                        var isBuiltInAdmin = (r.roleKey === 'admin');
                        var actionTd = '';
                        if (canManage) {
                            actionTd = '<td><div class="action-btns">'
                                + '<button type="button" class="btn btn-sm" data-act="edit" data-id="' + r.id + '">编辑</button>'
                                + '<button type="button" class="btn btn-sm btn-primary" data-act="menus" data-id="' + r.id + '" data-name="' + esc(r.roleName) + '">分配权限</button>'
                                + (!isBuiltInAdmin
                                    ? '<button type="button" class="btn btn-sm btn-danger" data-act="delete" data-id="' + r.id + '" data-name="' + esc(r.roleName) + '">删除</button>'
                                    : '')
                                + '</div></td>';
                        }
                        return '<tr>'
                            + '<td>' + r.id + '</td>'
                            + '<td><strong>' + esc(r.roleName) + '</strong></td>'
                            + '<td><code>' + esc(r.roleKey) + '</code></td>'
                            + '<td><span class="badge badge-info">' + (r.userCount || 0) + ' 人</span></td>'
                            + '<td>' + esc(r.remark || '-') + '</td>'
                            + '<td style="font-size:12px;white-space:nowrap;">' + esc(r.createTime || '-') + '</td>'
                            + actionTd
                            + '</tr>';
                    }).join('');
                }
                CmsAdmin.renderPagination('rolePagination', pageData, loadRoles);
            }).catch(function () {});
        }

        document.getElementById('searchForm').addEventListener('submit', function (e) {
            e.preventDefault();
            loadRoles(1);
        });

        document.getElementById('btnResetSearch').addEventListener('click', function () {
            document.getElementById('qRoleName').value = '';
            document.getElementById('qRoleKey').value = '';
            loadRoles(1);
        });

        var btnAdd = document.getElementById('btnAddRole');
        if (btnAdd) {
            btnAdd.addEventListener('click', function () {
                document.getElementById('roleModalTitle').textContent = '新增角色';
                document.getElementById('editRoleId').value = '';
                document.getElementById('roleForm').reset();
                document.getElementById('fRoleKey').readOnly = false;
                CmsAdmin.openModal('roleModal');
            });
        }

        // 权限树父子联动勾选
        document.getElementById('menuPermTree').addEventListener('change', function (e) {
            if (!e.target.classList.contains('perm-cb')) return;
            var cb = e.target;
            var nodeDiv = cb.closest('.perm-tree-node');
            // 向下联动：勾选或取消父节点时同步所有子节点
            if (nodeDiv) {
                nodeDiv.querySelectorAll('.perm-cb').forEach(function (childCb) {
                    childCb.checked = cb.checked;
                });
            }
            // 向上联动：勾选子节点时自动勾选祖先节点
            if (cb.checked) {
                var parentId = cb.getAttribute('data-parent');
                while (parentId && parentId !== '0') {
                    var parentCb = document.querySelector('#menuPermTree .perm-cb[value="' + parentId + '"]');
                    if (!parentCb) break;
                    parentCb.checked = true;
                    parentId = parentCb.getAttribute('data-parent');
                }
            }
        });

        document.getElementById('btnCheckAllMenus').addEventListener('click', function () {
            document.querySelectorAll('#menuPermTree .perm-cb').forEach(function (cb) { cb.checked = true; });
        });
        document.getElementById('btnUncheckAllMenus').addEventListener('click', function () {
            document.querySelectorAll('#menuPermTree .perm-cb').forEach(function (cb) { cb.checked = false; });
        });

        document.getElementById('roleTableBody').addEventListener('click', function (e) {
            var btn = e.target.closest('button[data-act]');
            if (!btn) return;
            var act = btn.getAttribute('data-act');
            var id = Number(btn.getAttribute('data-id'));
            var name = btn.getAttribute('data-name') || '';

            if (act === 'edit') {
                apiGet('/api/admin/roles/' + id).then(function (res) {
                    var r = res.data;
                    document.getElementById('roleModalTitle').textContent = '编辑角色：' + r.roleName;
                    document.getElementById('editRoleId').value = r.id;
                    document.getElementById('fRoleName').value = r.roleName || '';
                    document.getElementById('fRoleKey').value = r.roleKey || '';
                    document.getElementById('fRoleKey').readOnly = (r.roleKey === 'admin');
                    document.getElementById('fRemark').value = r.remark || '';
                    CmsAdmin.openModal('roleModal');
                }).catch(function () {});
            } else if (act === 'menus') {
                Promise.all([
                    menuTreeCache.length ? Promise.resolve() : loadMenuTree(),
                    apiGet('/api/admin/roles/' + id)
                ]).then(function (results) {
                    var roleDetail = results[1].data || {};
                    var selectedMap = {};
                    (roleDetail.menuIds || []).forEach(function (mid) { selectedMap[mid] = true; });
                    document.getElementById('menuAssignTitle').textContent = '分配菜单与按钮权限：' + name;
                    document.getElementById('assignRoleId').value = id;
                    document.getElementById('menuPermTree').innerHTML = renderPermNodes(menuTreeCache, selectedMap);
                    CmsAdmin.openModal('menuAssignModal');
                }).catch(function () {});
            } else if (act === 'delete') {
                if (!window.confirm('确认删除角色 [' + name + '] 吗？')) return;
                apiDelete('/api/admin/roles/' + id).then(function (res) {
                    CmsToast.success(res.msg || '角色已删除');
                    loadRoles(currentPage);
                }).catch(function () {});
            }
        });

        document.getElementById('roleForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var editId = document.getElementById('editRoleId').value;
            var payload = {
                roleName: document.getElementById('fRoleName').value.trim(),
                roleKey: document.getElementById('fRoleKey').value.trim(),
                remark: document.getElementById('fRemark').value.trim()
            };
            var req = editId ? apiPut('/api/admin/roles/' + editId, payload) : apiPost('/api/admin/roles', payload);
            req.then(function (res) {
                CmsToast.success(res.msg || '保存成功');
                CmsAdmin.closeModal('roleModal');
                loadRoles(editId ? currentPage : 1);
            }).catch(function () {});
        });

        document.getElementById('menuAssignForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var roleId = document.getElementById('assignRoleId').value;
            var menuIds = [];
            document.querySelectorAll('#menuPermTree .perm-cb:checked').forEach(function (cb) {
                menuIds.push(Number(cb.value));
            });
            apiPut('/api/admin/roles/' + roleId + '/menus', { menuIds: menuIds }).then(function (res) {
                CmsToast.success(res.msg || '权限已保存');
                CmsAdmin.closeModal('menuAssignModal');
            }).catch(function () {});
        });

        loadRoles(1);
    })();
</script>
</body>
</html>
