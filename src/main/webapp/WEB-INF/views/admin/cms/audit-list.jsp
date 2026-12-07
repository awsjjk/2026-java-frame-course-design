<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>内容审核 - Enterprise CMS</title>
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
                    <h2 class="card-title">内容审核</h2>
                </div>
                <p class="hint-text">按提交时间升序排队，先提交先审核；通过后可选立即发布或指定定时上线。</p>
                <form class="form-row" id="auditSearchForm" onsubmit="return false;">
                    <input type="text" class="form-control form-control-inline" id="qKeyword"
                           placeholder="标题 / 摘要 / 作者" maxlength="100" style="width:240px;">
                    <button type="button" class="btn btn-primary" id="btnSearchAudit">查询</button>
                    <button type="button" class="btn" id="btnResetAudit">重置</button>
                </form>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>标题</th>
                            <th style="width:12%;">分类</th>
                            <th style="width:11%;">作者</th>
                            <th style="width:16%;">提交时间</th>
                            <th style="width:12%;">操作</th>
                        </tr>
                        </thead>
                        <tbody id="auditTbody">
                        <tr>
                            <td colspan="5"><div class="empty-state">加载中...</div></td>
                        </tr>
                        </tbody>
                    </table>
                </div>
                <div id="auditPagination"></div>
            </div>
        </main>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var state = { pageNum: 1, pageSize: 10 };
        var tbody = document.getElementById('auditTbody');

        function formatTime(value) {
            return value ? CmsAdmin.escapeHtml(String(value).replace('T', ' ')) : '<span class="text-muted">—</span>';
        }

        function loadList() {
            var params = {
                pageNum: state.pageNum,
                pageSize: state.pageSize,
                keyword: document.getElementById('qKeyword').value.trim()
            };
            apiGet('/api/admin/audits', params).then(function (res) {
                var page = res.data || {};
                var records = page.records || [];
                if (!records.length) {
                    tbody.innerHTML = '<tr><td colspan="5"><div class="empty-state">当前没有待审核文章</div></td></tr>';
                } else {
                    var html = '';
                    records.forEach(function (item) {
                        html += '<tr>'
                            + '<td>' + CmsAdmin.escapeHtml(item.title) + '</td>'
                            + '<td>' + (item.categoryName ? CmsAdmin.escapeHtml(item.categoryName) : '<span class="text-muted">未分类</span>') + '</td>'
                            + '<td>' + (item.authorName ? CmsAdmin.escapeHtml(item.authorName) : '<span class="text-muted">—</span>') + '</td>'
                            + '<td>' + formatTime(item.updateTime) + '</td>'
                            + '<td class="action-btns">'
                            + '<a class="link" href="' + window.CMS_CTX + '/admin/cms/audits/' + item.id + '">去审核</a>'
                            + '</td>'
                            + '</tr>';
                    });
                    tbody.innerHTML = html;
                }
                CmsAdmin.renderPagination('auditPagination', page, function (target) {
                    state.pageNum = target;
                    loadList();
                });
            }).catch(function () {
                tbody.innerHTML = '<tr><td colspan="5"><div class="empty-state">加载失败，请刷新重试</div></td></tr>';
            });
        }

        document.getElementById('btnSearchAudit').addEventListener('click', function () {
            state.pageNum = 1;
            loadList();
        });
        document.getElementById('btnResetAudit').addEventListener('click', function () {
            document.getElementById('qKeyword').value = '';
            state.pageNum = 1;
            loadList();
        });

        loadList();
    })();
</script>
</body>
</html>
