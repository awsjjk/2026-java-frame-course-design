<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="canAdd" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:article:add')}"/>
<c:set var="canEdit" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:article:edit')}"/>
<c:set var="canDelete" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:article:delete')}"/>
<c:set var="canBatch" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:article:batch')}"/>
<c:set var="canAudit" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_LOGIN_USER.chiefOrAdmin || sessionScope.CMS_USER_PERMS.contains('cms:article:audit')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>文章管理 - Enterprise CMS</title>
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
                    <h2 class="card-title">文章管理</h2>
                    <div class="action-btns">
                        <c:if test="${canBatch}">
                            <button type="button" class="btn" id="btnBatchOffline">批量下架</button>
                        </c:if>
                        <c:if test="${canAudit and canBatch}">
                            <button type="button" class="btn" id="btnBatchPublish">批量发布</button>
                        </c:if>
                        <c:if test="${canBatch and canDelete}">
                            <button type="button" class="btn btn-danger" id="btnBatchDelete">批量删除</button>
                        </c:if>
                        <c:if test="${canAdd}">
                            <button type="button" class="btn btn-primary" id="btnNewArticle">新建文章</button>
                        </c:if>
                    </div>
                </div>

                <form class="form-row" id="articleSearchForm" onsubmit="return false;">
                    <input type="text" class="form-control form-control-inline" id="qKeyword"
                           placeholder="标题 / 摘要 / 作者" maxlength="100" style="width:200px;">
                    <select class="form-control form-control-inline" id="qCategory" style="width:170px;">
                        <option value="">全部分类</option>
                    </select>
                    <select class="form-control form-control-inline" id="qStatus" style="width:130px;">
                        <option value="">全部状态</option>
                        <option value="0">草稿</option>
                        <option value="1">待审核</option>
                        <option value="2">已发布</option>
                        <option value="3">已驳回</option>
                        <option value="4">定时待发</option>
                        <option value="5">已下架</option>
                    </select>
                    <input type="datetime-local" class="form-control form-control-inline" id="qStartTime" style="width:190px;" title="创建时间起">
                    <input type="datetime-local" class="form-control form-control-inline" id="qEndTime" style="width:190px;" title="创建时间止">
                    <select class="form-control form-control-inline" id="qSortField" style="width:130px;">
                        <option value="">默认排序</option>
                        <option value="publishTime">发布时间</option>
                        <option value="viewCount">浏览量</option>
                        <option value="createTime">创建时间</option>
                        <option value="updateTime">更新时间</option>
                    </select>
                    <button type="button" class="btn btn-primary" id="btnSearchArticle">查询</button>
                    <button type="button" class="btn" id="btnResetArticle">重置</button>
                </form>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th style="width:36px;"><input type="checkbox" id="checkAll"></th>
                            <th>标题</th>
                            <th style="width:12%;">分类</th>
                            <th style="width:10%;">作者</th>
                            <th style="width:10%;">状态</th>
                            <th style="width:8%;">浏览</th>
                            <th style="width:16%;">发布时间</th>
                            <th style="width:16%;">操作</th>
                        </tr>
                        </thead>
                        <tbody id="articleTbody">
                        <tr>
                            <td colspan="8"><div class="empty-state">加载中...</div></td>
                        </tr>
                        </tbody>
                    </table>
                </div>
                <div id="articlePagination"></div>
            </div>
        </main>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var canEdit = ${canEdit};
        var canDelete = ${canDelete};
        var state = { pageNum: 1, pageSize: 10, selected: new Set(), categoryMap: {} };

        var STATUS_LABEL = { 0: '草稿', 1: '待审核', 2: '已发布', 3: '已驳回', 4: '定时待发', 5: '已下架' };
        var STATUS_CLASS = { 0: 'badge-muted', 1: 'badge-warning', 2: 'badge-success', 3: 'badge-danger', 4: 'badge-info', 5: 'badge-muted' };

        var tbody = document.getElementById('articleTbody');

        function statusBadge(status) {
            var key = Number(status);
            var label = STATUS_LABEL[key] || '未知';
            var cls = STATUS_CLASS[key] || 'badge-muted';
            return '<span class="badge ' + cls + '">' + label + '</span>';
        }

        function formatTime(value) {
            if (!value) {
                return '<span class="text-muted">—</span>';
            }
            return CmsAdmin.escapeHtml(String(value).replace('T', ' '));
        }

        function loadCategories() {
            return apiGet('/api/admin/categories', { onlyEnabled: false }).then(function (res) {
                var tree = res.data || [];
                var select = document.getElementById('qCategory');
                var options = ['<option value="">全部分类</option>'];
                (function walk(nodes, depth) {
                    nodes.forEach(function (node) {
                        state.categoryMap[node.id] = node.name;
                        var pad = '';
                        for (var i = 0; i < depth; i++) {
                            pad += '　　';
                        }
                        options.push('<option value="' + node.id + '">' + pad + CmsAdmin.escapeHtml(node.name) + '</option>');
                        if (node.children && node.children.length) {
                            walk(node.children, depth + 1);
                        }
                    });
                })(tree, 0);
                select.innerHTML = options.join('');
            }).catch(function () {
            });
        }

        function localDateTimeValue(id) {
            var value = document.getElementById(id).value;
            return value ? value.replace('T', ' ') + ':00' : '';
        }

        function buildParams() {
            return {
                pageNum: state.pageNum,
                pageSize: state.pageSize,
                keyword: document.getElementById('qKeyword').value.trim(),
                categoryId: document.getElementById('qCategory').value,
                status: document.getElementById('qStatus').value,
                startTime: localDateTimeValue('qStartTime'),
                endTime: localDateTimeValue('qEndTime'),
                sortField: document.getElementById('qSortField').value,
                sortDir: document.getElementById('qSortField').value ? 'desc' : ''
            };
        }

        function renderRows(page) {
            var records = page.records || [];
            if (!records.length) {
                tbody.innerHTML = '<tr><td colspan="8"><div class="empty-state">没有符合条件的文章</div></td></tr>';
                return;
            }
            var html = '';
            records.forEach(function (item) {
                var checked = state.selected.has(item.id) ? ' checked' : '';
                var title = CmsAdmin.escapeHtml(item.title);
                if (Number(item.isTop) === 1) {
                    title = '<span class="badge badge-info">置顶</span> ' + title;
                }
                var actions = '';
                if (canEdit) {
                    actions += '<a class="link" href="' + window.CMS_CTX + '/admin/cms/articles/edit?id=' + item.id + '">编辑</a>';
                    if (Number(item.status) === 0 || Number(item.status) === 3) {
                        actions += ' <a class="link" href="javascript:void(0)" data-act="submit" data-id="' + item.id + '">提交审核</a>';
                    } else if (Number(item.status) === 1) {
                        actions += ' <a class="link" href="javascript:void(0)" data-act="withdraw" data-id="' + item.id + '">撤回审核</a>';
                    }
                    actions += ' <a class="link" href="' + window.CMS_CTX + '/admin/cms/articles/history?articleId=' + item.id + '">历史</a>';
                }
                if (canDelete) {
                    actions += ' <a class="link link-danger" href="javascript:void(0)" data-act="delete" data-id="' + item.id + '">删除</a>';
                }
                html += '<tr>'
                    + '<td><input type="checkbox" class="row-check" data-id="' + item.id + '"' + checked + '></td>'
                    + '<td>' + title + '</td>'
                    + '<td>' + (item.categoryName ? CmsAdmin.escapeHtml(item.categoryName) : '<span class="text-muted">未分类</span>') + '</td>'
                    + '<td>' + (item.authorName ? CmsAdmin.escapeHtml(item.authorName) : '<span class="text-muted">—</span>') + '</td>'
                    + '<td>' + statusBadge(item.status) + '</td>'
                    + '<td>' + (item.viewCount || 0) + '</td>'
                    + '<td>' + formatTime(item.publishTime) + '</td>'
                    + '<td class="action-btns">' + (actions || '<span class="text-muted">—</span>') + '</td>'
                    + '</tr>';
            });
            tbody.innerHTML = html;
        }

        function loadArticles() {
            var params = buildParams();
            apiGet('/api/admin/articles', params).then(function (res) {
                var page = res.data || {};
                renderRows(page);
                CmsAdmin.renderPagination('articlePagination', page, function (target) {
                    state.pageNum = target;
                    loadArticles();
                });
            }).catch(function () {
                tbody.innerHTML = '<tr><td colspan="8"><div class="empty-state">加载失败，请稍后重试</div></td></tr>';
            });
        }

        function selectedIds() {
            return Array.from(state.selected);
        }

        function batchAction(url, label) {
            var ids = selectedIds();
            if (!ids.length) {
                CmsToast.warning('请先勾选要操作的文章');
                return;
            }
            if (!window.confirm('确认' + label + '选中的 ' + ids.length + ' 篇文章？')) {
                return;
            }
            apiPost(url, { ids: ids }).then(function (res) {
                CmsToast.success(res.msg || (label + '成功'));
                state.selected.clear();
                document.getElementById('checkAll').checked = false;
                loadArticles();
            }).catch(function () {
            });
        }

        tbody.addEventListener('change', function (e) {
            var box = e.target.closest('input.row-check');
            if (!box) {
                return;
            }
            var id = Number(box.getAttribute('data-id'));
            if (box.checked) {
                state.selected.add(id);
            } else {
                state.selected.delete(id);
            }
        });

        tbody.addEventListener('click', function (e) {
            var link = e.target.closest('a[data-act]');
            if (!link) {
                return;
            }
            var id = link.getAttribute('data-id');
            var act = link.getAttribute('data-act');
            if (act === 'submit') {
                apiPut('/api/admin/articles/' + id + '/submit', {}).then(function (res) {
                    CmsToast.success(res.msg || '已提交审核');
                    loadArticles();
                }).catch(function () {
                });
            } else if (act === 'withdraw') {
                apiPut('/api/admin/articles/' + id + '/withdraw', {}).then(function (res) {
                    CmsToast.success(res.msg || '已撤回审核');
                    loadArticles();
                }).catch(function () {
                });
            } else if (act === 'delete') {
                if (!window.confirm('确认删除该文章？删除后进入回收站。')) {
                    return;
                }
                apiDelete('/api/admin/articles/' + id).then(function (res) {
                    CmsToast.success(res.msg || '删除成功');
                    loadArticles();
                }).catch(function () {
                });
            }
        });

        document.getElementById('checkAll').addEventListener('change', function (e) {
            var checked = e.target.checked;
            tbody.querySelectorAll('input.row-check').forEach(function (box) {
                box.checked = checked;
                var id = Number(box.getAttribute('data-id'));
                if (checked) {
                    state.selected.add(id);
                } else {
                    state.selected.delete(id);
                }
            });
        });

        document.getElementById('btnSearchArticle').addEventListener('click', function () {
            state.pageNum = 1;
            state.selected.clear();
            loadArticles();
        });
        document.getElementById('btnResetArticle').addEventListener('click', function () {
            document.getElementById('qKeyword').value = '';
            document.getElementById('qCategory').value = '';
            document.getElementById('qStatus').value = '';
            document.getElementById('qStartTime').value = '';
            document.getElementById('qEndTime').value = '';
            document.getElementById('qSortField').value = '';
            state.pageNum = 1;
            state.selected.clear();
            loadArticles();
        });
        document.getElementById('btnBatchOffline').addEventListener('click', function () {
            batchAction('/api/admin/articles/batch-offline', '下架');
        });
        document.getElementById('btnBatchPublish').addEventListener('click', function () {
            batchAction('/api/admin/articles/batch-publish', '发布');
        });
        document.getElementById('btnBatchDelete').addEventListener('click', function () {
            batchAction('/api/admin/articles/batch-delete', '删除');
        });
        document.getElementById('btnNewArticle').addEventListener('click', function () {
            window.location.href = window.CMS_CTX + '/admin/cms/articles/edit';
        });

        loadCategories().then(loadArticles, loadArticles);
    })();
</script>
</body>
</html>
