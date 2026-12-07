<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="canEdit" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:article:edit')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>历史版本 - Enterprise CMS</title>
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
                    <h2 class="card-title">文章历史版本</h2>
                    <div class="action-btns">
                        <button type="button" class="btn" id="btnBackList">返回文章列表</button>
                    </div>
                </div>
                <p class="hint-text">每次保存、提交审核、审核处理与回滚都会自动登记一个版本；回滚后正文恢复为所选版本快照。</p>
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th style="width:10%;">版本</th>
                            <th style="width:30%;">标题</th>
                            <th style="width:26%;">变更说明</th>
                            <th style="width:14%;">操作人</th>
                            <th style="width:16%;">时间</th>
                            <th style="width:14%;">操作</th>
                        </tr>
                        </thead>
                        <tbody id="historyTbody">
                        <tr>
                            <td colspan="6"><div class="empty-state">加载中...</div></td>
                        </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</div>

<div class="modal-backdrop" id="previewModal">
    <div class="modal-box" style="max-width:860px;">
        <div class="modal-header">
            <h3 id="previewTitle">版本预览</h3>
            <button type="button" class="modal-close" id="btnClosePreview">&times;</button>
        </div>
        <div class="modal-body">
            <div id="previewBody" style="max-height:60vh;overflow-y:auto;line-height:1.8;"></div>
        </div>
        <div class="modal-footer">
            <button type="button" class="btn" id="btnClosePreviewFooter">关闭</button>
        </div>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var articleId = ${empty articleId ? 'null' : articleId};
        var canEdit = ${canEdit};
        var tbody = document.getElementById('historyTbody');

        function formatTime(value) {
            return value ? CmsAdmin.escapeHtml(String(value).replace('T', ' ')) : '<span class="text-muted">—</span>';
        }

        function render(list) {
            if (!list || !list.length) {
                tbody.innerHTML = '<tr><td colspan="6"><div class="empty-state">暂无历史版本</div></td></tr>';
                return;
            }
            var html = '';
            list.forEach(function (item) {
                var actions = '<button type="button" class="btn btn-sm" data-act="preview" data-id="' + item.id + '">预览</button>';
                if (canEdit) {
                    actions += ' <button type="button" class="btn btn-sm" data-act="rollback" data-id="' + item.id + '" data-version="' + item.versionNum + '">回滚</button>';
                }
                html += '<tr>'
                    + '<td><span class="badge badge-info">v' + item.versionNum + '</span></td>'
                    + '<td>' + CmsAdmin.escapeHtml(item.title) + '</td>'
                    + '<td>' + (item.remark ? CmsAdmin.escapeHtml(item.remark) : '<span class="text-muted">—</span>') + '</td>'
                    + '<td>' + (item.createBy ? CmsAdmin.escapeHtml(item.createBy) : '<span class="text-muted">—</span>') + '</td>'
                    + '<td>' + formatTime(item.createTime) + '</td>'
                    + '<td class="action-btns">' + actions + '</td>'
                    + '</tr>';
            });
            tbody.innerHTML = html;
        }

        function loadList() {
            if (!articleId) {
                tbody.innerHTML = '<tr><td colspan="6"><div class="empty-state">缺少文章标识</div></td></tr>';
                return;
            }
            apiGet('/api/admin/articles/' + articleId + '/histories').then(function (res) {
                render(res.data || []);
            }).catch(function () {
                tbody.innerHTML = '<tr><td colspan="6"><div class="empty-state">加载失败，请刷新重试</div></td></tr>';
            });
        }

        tbody.addEventListener('click', function (e) {
            var btn = e.target.closest('button[data-act]');
            if (!btn) {
                return;
            }
            var historyId = btn.getAttribute('data-id');
            var act = btn.getAttribute('data-act');
            if (act === 'preview') {
                apiGet('/api/admin/articles/' + articleId + '/histories/' + historyId).then(function (res) {
                    var detail = res.data || {};
                    document.getElementById('previewTitle').textContent = '版本 v' + detail.versionNum + ' 预览';
                    document.getElementById('previewBody').innerHTML = detail.content || '<p class="text-muted">该版本无正文</p>';
                    CmsAdmin.openModal('previewModal');
                }).catch(function () {
                });
            } else if (act === 'rollback') {
                var version = btn.getAttribute('data-version');
                if (!window.confirm('确认回滚到版本 v' + version + '？当前正文会被覆盖，并自动登记为新版本。')) {
                    return;
                }
                apiPut('/api/admin/articles/' + articleId + '/rollback/' + historyId, {}).then(function (res) {
                    CmsToast.success(res.msg || '回滚成功');
                    loadList();
                }).catch(function () {
                });
            }
        });

        document.getElementById('btnClosePreview').addEventListener('click', function () {
            CmsAdmin.closeModal('previewModal');
        });
        document.getElementById('btnClosePreviewFooter').addEventListener('click', function () {
            CmsAdmin.closeModal('previewModal');
        });
        document.getElementById('btnBackList').addEventListener('click', function () {
            window.location.href = window.CMS_CTX + '/admin/cms/articles';
        });

        loadList();
    })();
</script>
</body>
</html>
