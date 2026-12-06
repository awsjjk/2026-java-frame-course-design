<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="canManageUser" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('sys:user:manage')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>用户管理 - Enterprise CMS</title>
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
                    <h2 class="card-title">系统用户管理</h2>
                    <c:if test="${canManageUser}">
                        <button type="button" class="btn btn-primary" id="btnAddUser">+ 新增用户</button>
                    </c:if>
                </div>

                <!-- 筛选栏 -->
                <form id="searchForm" class="form-row">
                    <input type="text" class="form-control form-control-inline" id="qUsername" placeholder="用户名 / 昵称">
                    <input type="text" class="form-control form-control-inline" id="qDeptName" placeholder="所属部门">
                    <select class="form-control form-control-inline" id="qStatus">
                        <option value="">全部状态</option>
                        <option value="1">启用</option>
                        <option value="0">禁用</option>
                    </select>
                    <button type="submit" class="btn btn-primary">查询</button>
                    <button type="button" class="btn" id="btnResetSearch">重置</button>
                </form>

                <!-- 数据表格 -->
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>用户名</th>
                            <th>真实昵称</th>
                            <th>所属部门</th>
                            <th>已分配角色</th>
                            <th>联系信息</th>
                            <th>状态</th>
                            <th>创建时间</th>
                            <c:if test="${canManageUser}">
                                <th>操作</th>
                            </c:if>
                        </tr>
                        </thead>
                        <tbody id="userTableBody">
                        <tr><td colspan="9" style="text-align:center;color:var(--text-muted);">加载中...</td></tr>
                        </tbody>
                    </table>
                </div>
                <div id="userPagination"></div>
            </div>
        </main>
    </div>
</div>

<!-- 新增/编辑用户模态框 -->
<div class="modal-backdrop" id="userModal">
    <div class="modal-box">
        <div class="modal-header">
            <span id="userModalTitle">新增用户</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('userModal')">关闭</button>
        </div>
        <form id="userForm">
            <input type="hidden" id="editUserId">
            <div class="modal-body">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fUsername">用户名 *</label>
                        <input type="text" class="form-control" id="fUsername" required pattern="[a-zA-Z0-9_]{4,20}" placeholder="4~20 位字母/数字/下划线">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fNickname">真实昵称 *</label>
                        <input type="text" class="form-control" id="fNickname" required maxlength="50">
                    </div>
                </div>
                <div class="form-group" id="fPasswordGroup">
                    <label class="form-label" for="fPassword">初始密码 *</label>
                    <input type="password" class="form-control" id="fPassword" minlength="6" maxlength="20" placeholder="6~20 位字符">
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fDeptName">所属部门</label>
                        <input type="text" class="form-control" id="fDeptName" maxlength="50">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fStatus">账号状态</label>
                        <select class="form-control" id="fStatus">
                            <option value="1">启用</option>
                            <option value="0">禁用</option>
                        </select>
                    </div>
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fEmail">邮箱</label>
                        <input type="email" class="form-control" id="fEmail" maxlength="100">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fPhone">手机号</label>
                        <input type="text" class="form-control" id="fPhone" maxlength="20">
                    </div>
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label class="form-label">分配角色</label>
                    <div class="checkbox-group" id="userFormRoles"></div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('userModal')">取消</button>
                <button type="submit" class="btn btn-primary">保存</button>
            </div>
        </form>
    </div>
</div>

<!-- 分配角色模态框 -->
<div class="modal-backdrop" id="roleAssignModal">
    <div class="modal-box" style="max-width:440px;">
        <div class="modal-header">
            <span id="roleAssignTitle">分配角色</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('roleAssignModal')">关闭</button>
        </div>
        <form id="roleAssignForm">
            <input type="hidden" id="assignUserId">
            <div class="modal-body">
                <div class="checkbox-group" id="assignRoleCheckboxes"></div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('roleAssignModal')">取消</button>
                <button type="submit" class="btn btn-primary">确认分配</button>
            </div>
        </form>
    </div>
</div>

<!-- 重置密码模态框 -->
<div class="modal-backdrop" id="resetPwdModal">
    <div class="modal-box" style="max-width:400px;">
        <div class="modal-header">
            <span id="resetPwdTitle">重置密码</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('resetPwdModal')">关闭</button>
        </div>
        <form id="resetPwdForm">
            <input type="hidden" id="resetPwdUserId">
            <div class="modal-body">
                <div class="form-group" style="margin-bottom:0;">
                    <label class="form-label" for="resetNewPwd">新密码（6~20 位）*</label>
                    <input type="password" class="form-control" id="resetNewPwd" required minlength="6" maxlength="20" placeholder="请输入新密码">
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('resetPwdModal')">取消</button>
                <button type="submit" class="btn btn-warning">确认重置</button>
            </div>
        </form>
    </div>
</div>

<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script src="${pageContext.request.contextPath}/static/js/admin.js"></script>
<script>
    (function () {
        var canManage = ${canManageUser ? 'true' : 'false'};
        var currentUserId = ${sessionScope.CMS_LOGIN_USER.userId};
        var currentPage = 1;
        var allRoles = [];
        var esc = CmsAdmin.escapeHtml;

        function loadAllRoles() {
            return apiGet('/api/admin/roles/all').then(function (res) {
                allRoles = res.data || [];
            }).catch(function () {
                allRoles = [];
            });
        }

        function renderRoleCheckboxes(containerId, selectedIds) {
            var container = document.getElementById(containerId);
            if (!container) return;
            var selSet = {};
            (selectedIds || []).forEach(function (id) { selSet[id] = true; });
            container.innerHTML = allRoles.map(function (r) {
                var checked = selSet[r.id] ? ' checked' : '';
                return '<label class="checkbox-item">'
                    + '<input type="checkbox" value="' + r.id + '"' + checked + '> '
                    + esc(r.roleName) + ' <span style="color:var(--text-muted);">(' + esc(r.roleKey) + ')</span>'
                    + '</label>';
            }).join('') || '<span style="color:var(--text-muted);">暂无可用角色</span>';
        }

        function getCheckedRoleIds(containerId) {
            var ids = [];
            document.querySelectorAll('#' + containerId + ' input[type="checkbox"]:checked').forEach(function (cb) {
                ids.push(Number(cb.value));
            });
            return ids;
        }

        function loadUsers(pageNum) {
            currentPage = pageNum || 1;
            var params = {
                pageNum: currentPage,
                pageSize: 10,
                username: document.getElementById('qUsername').value.trim(),
                deptName: document.getElementById('qDeptName').value.trim(),
                status: document.getElementById('qStatus').value
            };
            apiGet('/api/admin/users', params).then(function (res) {
                var pageData = res.data || {};
                var list = pageData.records || [];
                var tbody = document.getElementById('userTableBody');
                if (list.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="' + (canManage ? 9 : 8) + '" style="text-align:center;color:var(--text-muted);">暂无匹配的用户记录</td></tr>';
                } else {
                    tbody.innerHTML = list.map(function (u) {
                        var roleHtml = (u.roles || []).map(function (r) {
                            return '<span class="badge badge-info" style="margin-right:4px;">' + esc(r.roleName) + '</span>';
                        }).join('') || '<span class="badge badge-muted">未分配</span>';

                        var statusBadge = u.status === 1
                            ? '<span class="badge badge-success">启用</span>'
                            : '<span class="badge badge-danger">禁用</span>';

                        var contact = [u.phone, u.email].filter(Boolean).map(esc).join('<br>') || '-';
                        var isSelf = (u.id === currentUserId);
                        var isBuiltInAdmin = (u.username === 'admin');

                        var actionTd = '';
                        if (canManage) {
                            var toggleStatus = u.status === 1 ? 0 : 1;
                            var toggleLabel = u.status === 1 ? '禁用' : '启用';
                            actionTd = '<td><div class="action-btns">'
                                + '<button type="button" class="btn btn-sm" data-act="edit" data-id="' + u.id + '">编辑</button>'
                                + '<button type="button" class="btn btn-sm" data-act="roles" data-id="' + u.id + '" data-name="' + esc(u.username) + '">分配角色</button>'
                                + '<button type="button" class="btn btn-sm" data-act="pwd" data-id="' + u.id + '" data-name="' + esc(u.username) + '">重置密码</button>'
                                + (!isSelf && !isBuiltInAdmin
                                    ? '<button type="button" class="btn btn-sm" data-act="status" data-id="' + u.id + '" data-status="' + toggleStatus + '">' + toggleLabel + '</button>'
                                    + '<button type="button" class="btn btn-sm btn-danger" data-act="delete" data-id="' + u.id + '" data-name="' + esc(u.username) + '">删除</button>'
                                    : '')
                                + '</div></td>';
                        }

                        return '<tr>'
                            + '<td>' + u.id + '</td>'
                            + '<td><strong>' + esc(u.username) + '</strong>' + (isSelf ? ' <span class="badge badge-muted">我</span>' : '') + '</td>'
                            + '<td>' + esc(u.nickname) + '</td>'
                            + '<td>' + esc(u.deptName || '-') + '</td>'
                            + '<td>' + roleHtml + '</td>'
                            + '<td style="font-size:12px;">' + contact + '</td>'
                            + '<td>' + statusBadge + '</td>'
                            + '<td style="font-size:12px;white-space:nowrap;">' + esc(u.createTime || '-') + '</td>'
                            + actionTd
                            + '</tr>';
                    }).join('');
                }
                CmsAdmin.renderPagination('userPagination', pageData, loadUsers);
            }).catch(function () {});
        }

        document.getElementById('searchForm').addEventListener('submit', function (e) {
            e.preventDefault();
            loadUsers(1);
        });

        document.getElementById('btnResetSearch').addEventListener('click', function () {
            document.getElementById('qUsername').value = '';
            document.getElementById('qDeptName').value = '';
            document.getElementById('qStatus').value = '';
            loadUsers(1);
        });

        var btnAdd = document.getElementById('btnAddUser');
        if (btnAdd) {
            btnAdd.addEventListener('click', function () {
                document.getElementById('userModalTitle').textContent = '新增用户';
                document.getElementById('editUserId').value = '';
                document.getElementById('userForm').reset();
                document.getElementById('fUsername').disabled = false;
                document.getElementById('fPasswordGroup').style.display = '';
                document.getElementById('fPassword').required = true;
                renderRoleCheckboxes('userFormRoles', []);
                CmsAdmin.openModal('userModal');
            });
        }

        document.getElementById('userTableBody').addEventListener('click', function (e) {
            var btn = e.target.closest('button[data-act]');
            if (!btn) return;
            var act = btn.getAttribute('data-act');
            var id = Number(btn.getAttribute('data-id'));
            var name = btn.getAttribute('data-name') || '';

            if (act === 'edit') {
                apiGet('/api/admin/users/' + id).then(function (res) {
                    var u = res.data;
                    document.getElementById('userModalTitle').textContent = '编辑用户：' + u.username;
                    document.getElementById('editUserId').value = u.id;
                    document.getElementById('fUsername').value = u.username || '';
                    document.getElementById('fUsername').disabled = true;
                    document.getElementById('fPasswordGroup').style.display = 'none';
                    document.getElementById('fPassword').required = false;
                    document.getElementById('fNickname').value = u.nickname || '';
                    document.getElementById('fDeptName').value = u.deptName || '';
                    document.getElementById('fEmail').value = u.email || '';
                    document.getElementById('fPhone').value = u.phone || '';
                    document.getElementById('fStatus').value = String(u.status);
                    renderRoleCheckboxes('userFormRoles', u.roleIds || []);
                    CmsAdmin.openModal('userModal');
                }).catch(function () {});
            } else if (act === 'roles') {
                apiGet('/api/admin/users/' + id).then(function (res) {
                    document.getElementById('roleAssignTitle').textContent = '分配角色：' + name;
                    document.getElementById('assignUserId').value = id;
                    renderRoleCheckboxes('assignRoleCheckboxes', (res.data && res.data.roleIds) || []);
                    CmsAdmin.openModal('roleAssignModal');
                }).catch(function () {});
            } else if (act === 'pwd') {
                document.getElementById('resetPwdTitle').textContent = '重置密码：' + name;
                document.getElementById('resetPwdUserId').value = id;
                document.getElementById('resetNewPwd').value = '';
                CmsAdmin.openModal('resetPwdModal');
            } else if (act === 'status') {
                var newStatus = Number(btn.getAttribute('data-status'));
                apiPut('/api/admin/users/' + id + '/status', { status: newStatus }).then(function (res) {
                    CmsToast.success(res.msg || '状态已更新');
                    loadUsers(currentPage);
                }).catch(function () {});
            } else if (act === 'delete') {
                if (!window.confirm('确认逻辑删除用户 [' + name + '] 吗？')) return;
                apiDelete('/api/admin/users/' + id).then(function (res) {
                    CmsToast.success(res.msg || '用户已删除');
                    loadUsers(currentPage);
                }).catch(function () {});
            }
        });

        document.getElementById('userForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var editId = document.getElementById('editUserId').value;
            var roleIds = getCheckedRoleIds('userFormRoles');
            if (!editId) {
                apiPost('/api/admin/users', {
                    username: document.getElementById('fUsername').value.trim(),
                    password: document.getElementById('fPassword').value,
                    nickname: document.getElementById('fNickname').value.trim(),
                    deptName: document.getElementById('fDeptName').value.trim(),
                    email: document.getElementById('fEmail').value.trim(),
                    phone: document.getElementById('fPhone').value.trim(),
                    status: Number(document.getElementById('fStatus').value),
                    roleIds: roleIds
                }).then(function (res) {
                    CmsToast.success(res.msg || '创建成功');
                    CmsAdmin.closeModal('userModal');
                    loadUsers(1);
                }).catch(function () {});
            } else {
                apiPut('/api/admin/users/' + editId, {
                    nickname: document.getElementById('fNickname').value.trim(),
                    deptName: document.getElementById('fDeptName').value.trim(),
                    email: document.getElementById('fEmail').value.trim(),
                    phone: document.getElementById('fPhone').value.trim(),
                    status: Number(document.getElementById('fStatus').value),
                    roleIds: roleIds
                }).then(function (res) {
                    CmsToast.success(res.msg || '更新成功');
                    CmsAdmin.closeModal('userModal');
                    loadUsers(currentPage);
                }).catch(function () {});
            }
        });

        document.getElementById('roleAssignForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var uid = document.getElementById('assignUserId').value;
            var roleIds = getCheckedRoleIds('assignRoleCheckboxes');
            apiPut('/api/admin/users/' + uid + '/roles', { roleIds: roleIds }).then(function (res) {
                CmsToast.success(res.msg || '角色分配成功');
                CmsAdmin.closeModal('roleAssignModal');
                loadUsers(currentPage);
            }).catch(function () {});
        });

        document.getElementById('resetPwdForm').addEventListener('submit', function (e) {
            e.preventDefault();
            var uid = document.getElementById('resetPwdUserId').value;
            var newPassword = document.getElementById('resetNewPwd').value;
            apiPut('/api/admin/users/' + uid + '/reset-password', { newPassword: newPassword }).then(function (res) {
                CmsToast.success(res.msg || '密码已重置');
                CmsAdmin.closeModal('resetPwdModal');
            }).catch(function () {});
        });

        loadAllRoles().then(function () {
            loadUsers(1);
        });
    })();
</script>
</body>
</html>
