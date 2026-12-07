<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="canAdd" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:category:add')}"/>
<c:set var="canEdit" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:category:edit')}"/>
<c:set var="canStatus" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:category:status')}"/>
<c:set var="canDelete" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:category:delete')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>内容分类 - Enterprise CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>
    <div class="admin-main">
        <jsp:include page="/WEB-INF/views/common/topbar.jsp"/>
        <main class="admin-content">
            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">内容分类</h2>
                    <div class="action-btns">
                        <c:if test="${canAdd}">
                            <button type="button" class="btn btn-primary" id="btnNewCategory">新增分类</button>
                        </c:if>
                    </div>
                </div>
                <p class="hint-text">分类支持无限级嵌套；同一父分类下名称不可重复，存在子分类或关联文章时禁止删除。</p>
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th style="width:32%;">分类名称</th>
                            <th style="width:26%;">描述</th>
                            <th style="width:10%;">排序</th>
                            <th style="width:12%;">状态</th>
                            <th style="width:20%;">操作</th>
                        </tr>
                        </thead>
                        <tbody id="categoryTbody">
                        <tr>
                            <td colspan="5"><div class="empty-state">加载中...</div></td>
                        </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</div>

<div class="modal-backdrop" id="categoryModal">
    <div class="modal-box">
        <div class="modal-header">
            <h3 id="categoryModalTitle">新增分类</h3>
            <button type="button" class="modal-close" id="btnCloseCategoryModal">&times;</button>
        </div>
        <div class="modal-body">
            <form id="categoryForm" onsubmit="return false;">
                <input type="hidden" id="categoryId">
                <div class="form-group">
                    <label for="categoryParent">父分类</label>
                    <select class="form-control" id="categoryParent">
                        <option value="0">— 作为顶级分类 —</option>
                    </select>
                </div>
                <div class="form-group">
                    <label for="categoryName">分类名称 <span class="required">*</span></label>
                    <input type="text" class="form-control" id="categoryName" maxlength="100" placeholder="如：技术资讯">
                </div>
                <div class="form-group">
                    <label for="categoryDescription">分类描述</label>
                    <textarea class="form-control" id="categoryDescription" rows="3" maxlength="300"
                              placeholder="一句话说明该分类的收录范围"></textarea>
                </div>
                <div class="form-group">
                    <label for="categorySort">排序号</label>
                    <input type="number" class="form-control" id="categorySort" value="0" min="0" max="9999">
                    <span class="form-tip">数字越小越靠前</span>
                </div>
                <div class="form-group">
                    <label for="categoryStatus">状态</label>
                    <select class="form-control" id="categoryStatus">
                        <option value="1">启用</option>
                        <option value="0">禁用</option>
                    </select>
                </div>
            </form>
        </div>
        <div class="modal-footer">
            <button type="button" class="btn" id="btnCancelCategory">取消</button>
            <button type="button" class="btn btn-primary" id="btnSaveCategory">保存</button>
        </div>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var canEdit = ${canEdit};
        var canStatus = ${canStatus};
        var canDelete = ${canDelete};

        var tbody = document.getElementById('categoryTbody');
        var parentSelect = document.getElementById('categoryParent');
        var state = { tree: [], flat: [] };

        function flatten(nodes, depth, out) {
            nodes.forEach(function (node) {
                node.depth = depth;
                out.push(node);
                if (node.children && node.children.length) {
                    flatten(node.children, depth + 1, out);
                }
            });
            return out;
        }

        function statusBadge(status) {
            return Number(status) === 1
                ? '<span class="badge badge-success">启用</span>'
                : '<span class="badge badge-muted">禁用</span>';
        }

        function render() {
            if (!state.flat.length) {
                tbody.innerHTML = '<tr><td colspan="5"><div class="empty-state">暂无分类，点击右上角「新增分类」创建第一个</div></td></tr>';
                return;
            }
            var html = '';
            state.flat.forEach(function (node) {
                var indent = node.depth > 0 ? 'padding-left:' + (16 + node.depth * 22) + 'px;' : '';
                var prefix = node.depth > 0 ? '<span class="tree-branch">└ </span>' : '';
                var actions = '';
                if (canEdit) {
                    actions += '<button type="button" class="btn btn-sm" data-act="edit" data-id="' + node.id + '">编辑</button>';
                }
                if (canStatus) {
                    actions += Number(node.status) === 1
                        ? ' <button type="button" class="btn btn-sm" data-act="disable" data-id="' + node.id + '">禁用</button>'
                        : ' <button type="button" class="btn btn-sm" data-act="enable" data-id="' + node.id + '">启用</button>';
                }
                if (canDelete) {
                    actions += ' <button type="button" class="btn btn-sm btn-danger" data-act="delete" data-id="' + node.id + '">删除</button>';
                }
                html += '<tr>'
                    + '<td style="' + indent + '">' + prefix + CmsAdmin.escapeHtml(node.name) + '</td>'
                    + '<td>' + (node.description ? CmsAdmin.escapeHtml(node.description) : '<span class="text-muted">—</span>') + '</td>'
                    + '<td>' + (node.sortOrder === null || node.sortOrder === undefined ? 0 : node.sortOrder) + '</td>'
                    + '<td>' + statusBadge(node.status) + '</td>'
                    + '<td class="action-btns">' + (actions || '<span class="text-muted">—</span>') + '</td>'
                    + '</tr>';
            });
            tbody.innerHTML = html;
        }

        function renderParentOptions(excludeId) {
            var options = ['<option value="0">— 作为顶级分类 —</option>'];
            state.flat.forEach(function (node) {
                if (excludeId && Number(node.id) === Number(excludeId)) {
                    return;
                }
                var pad = '';
                for (var i = 0; i < node.depth; i++) {
                    pad += '　　';
                }
                options.push('<option value="' + node.id + '">' + pad + CmsAdmin.escapeHtml(node.name) + '</option>');
            });
            parentSelect.innerHTML = options.join('');
        }

        function loadTree() {
            apiGet('/api/admin/categories', { onlyEnabled: false }).then(function (res) {
                state.tree = res.data || [];
                state.flat = flatten(state.tree, 0, []);
                render();
            }).catch(function () {
                tbody.innerHTML = '<tr><td colspan="5"><div class="empty-state">分类加载失败，请刷新重试</div></td></tr>';
            });
        }

        function openModal(mode, node) {
            document.getElementById('categoryModalTitle').textContent = mode === 'edit' ? '编辑分类' : '新增分类';
            document.getElementById('categoryId').value = node ? node.id : '';
            document.getElementById('categoryName').value = node ? node.name : '';
            document.getElementById('categoryDescription').value = node && node.description ? node.description : '';
            document.getElementById('categorySort').value = node && node.sortOrder !== null && node.sortOrder !== undefined ? node.sortOrder : 0;
            document.getElementById('categoryStatus').value = node ? String(node.status) : '1';
            renderParentOptions(node ? node.id : null);
            if (node && node.parentId !== null && node.parentId !== undefined) {
                parentSelect.value = String(node.parentId);
            } else {
                parentSelect.value = '0';
            }
            CmsAdmin.openModal('categoryModal');
        }

        function saveCategory() {
            var id = document.getElementById('categoryId').value;
            var name = document.getElementById('categoryName').value.trim();
            if (!name) {
                CmsToast.warning('请填写分类名称');
                return;
            }
            var payload = {
                name: name,
                parentId: Number(parentSelect.value) || 0,
                description: document.getElementById('categoryDescription').value.trim(),
                sortOrder: Number(document.getElementById('categorySort').value) || 0,
                status: Number(document.getElementById('categoryStatus').value)
            };
            var promise = id
                ? apiPut('/api/admin/categories/' + id, payload)
                : apiPost('/api/admin/categories', payload);
            promise.then(function (res) {
                CmsToast.success(res.msg || '保存成功');
                CmsAdmin.closeModal('categoryModal');
                loadTree();
            }).catch(function () {
            });
        }

        tbody.addEventListener('click', function (e) {
            var btn = e.target.closest('button[data-act]');
            if (!btn) {
                return;
            }
            var id = btn.getAttribute('data-id');
            var act = btn.getAttribute('data-act');
            var node = state.flat.filter(function (item) {
                return String(item.id) === String(id);
            })[0];

            if (act === 'edit') {
                openModal('edit', node);
            } else if (act === 'enable' || act === 'disable') {
                var next = act === 'enable' ? 1 : 0;
                apiPut('/api/admin/categories/' + id + '/status', { status: next }).then(function (res) {
                    CmsToast.success(res.msg || '操作成功');
                    loadTree();
                }).catch(function () {
                });
            } else if (act === 'delete') {
                if (!window.confirm('确认删除分类「' + (node ? node.name : '') + '」？该操作不可撤销。')) {
                    return;
                }
                apiDelete('/api/admin/categories/' + id).then(function (res) {
                    CmsToast.success(res.msg || '删除成功');
                    loadTree();
                }).catch(function () {
                });
            }
        });

        document.getElementById('btnNewCategory').addEventListener('click', function () {
            openModal('create', null);
        });
        document.getElementById('btnCloseCategoryModal').addEventListener('click', function () {
            CmsAdmin.closeModal('categoryModal');
        });
        document.getElementById('btnCancelCategory').addEventListener('click', function () {
            CmsAdmin.closeModal('categoryModal');
        });
        document.getElementById('btnSaveCategory').addEventListener('click', saveCategory);

        loadTree();
    })();
</script>
</body>
</html>
