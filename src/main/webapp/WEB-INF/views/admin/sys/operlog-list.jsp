<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>操作审计日志 - Enterprise CMS</title>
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
                    <h2 class="card-title">Spring AOP 操作审计日志</h2>
                    <span class="badge badge-info">自动脱敏密码字段</span>
                </div>

                <form id="searchForm" class="form-row">
                    <input type="text" class="form-control form-control-inline" id="qOperUser" placeholder="操作人账号">
                    <input type="text" class="form-control form-control-inline" id="qModule" placeholder="操作模块（如 用户管理）">
                    <select class="form-control form-control-inline" id="qStatus" style="min-width:120px;">
                        <option value="">全部结果</option>
                        <option value="1">成功</option>
                        <option value="0">失败</option>
                    </select>
                    <input type="date" class="form-control form-control-inline" id="qStartTime" title="开始日期">
                    <span style="color:var(--text-muted);">至</span>
                    <input type="date" class="form-control form-control-inline" id="qEndTime" title="结束日期">
                    <button type="submit" class="btn btn-primary">检索</button>
                    <button type="button" class="btn" id="btnResetSearch">重置</button>
                </form>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>模块</th>
                            <th>动作</th>
                            <th>操作人</th>
                            <th>请求方式与路径</th>
                            <th>客户端 IP</th>
                            <th>状态</th>
                            <th>耗时</th>
                            <th>操作时间</th>
                            <th>详情</th>
                        </tr>
                        </thead>
                        <tbody id="logTableBody">
                        <tr><td colspan="10" style="text-align:center;color:var(--text-muted);">加载中...</td></tr>
                        </tbody>
                    </table>
                </div>
                <div id="logPagination"></div>
            </div>
        </main>
    </div>
</div>

<!-- 日志详情模态框 -->
<div class="modal-backdrop" id="logDetailModal">
    <div class="modal-box" style="max-width:640px;">
        <div class="modal-header">
            <span>操作日志详情</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('logDetailModal')">关闭</button>
        </div>
        <div class="modal-body" id="logDetailBody"></div>
        <div class="modal-footer">
            <button type="button" class="btn btn-primary" onclick="CmsAdmin.closeModal('logDetailModal')">关闭</button>
        </div>
    </div>
</div>

<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script src="${pageContext.request.contextPath}/static/js/admin.js"></script>
<script>
    (function () {
        var currentPage = 1;
        var esc = CmsAdmin.escapeHtml;

        function loadLogs(pageNum) {
            currentPage = pageNum || 1;
            apiGet('/api/admin/operlogs', {
                pageNum: currentPage,
                pageSize: 15,
                operUser: document.getElementById('qOperUser').value.trim(),
                module: document.getElementById('qModule').value.trim(),
                status: document.getElementById('qStatus').value,
                startTime: document.getElementById('qStartTime').value,
                endTime: document.getElementById('qEndTime').value
            }).then(function (res) {
                var pageData = res.data || {};
                var list = pageData.records || [];
                var tbody = document.getElementById('logTableBody');
                if (list.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="10" style="text-align:center;color:var(--text-muted);">暂无操作日志记录</td></tr>';
                } else {
                    tbody.innerHTML = list.map(function (item) {
                        var statusBadge = item.status === 1
                            ? '<span class="badge badge-success">成功</span>'
                            : '<span class="badge badge-danger">失败</span>';
                        return '<tr>'
                            + '<td>' + item.id + '</td>'
                            + '<td>' + esc(item.module || '-') + '</td>'
                            + '<td>' + esc(item.action || '-') + '</td>'
                            + '<td><strong>' + esc(item.operUser || '-') + '</strong></td>'
                            + '<td style="font-size:12px;"><span class="badge badge-muted">' + esc(item.reqMethod || '') + '</span> <code>' + esc(item.reqUrl || '-') + '</code></td>'
                            + '<td style="font-size:12px;">' + esc(item.operIp || '-') + '</td>'
                            + '<td>' + statusBadge + '</td>'
                            + '<td style="white-space:nowrap;">' + (item.costTime != null ? item.costTime + ' ms' : '-') + '</td>'
                            + '<td style="font-size:12px;white-space:nowrap;">' + esc(item.createTime || '-') + '</td>'
                            + '<td><button type="button" class="btn btn-sm" data-log-id="' + item.id + '">查看</button></td>'
                            + '</tr>';
                    }).join('');
                }
                CmsAdmin.renderPagination('logPagination', pageData, loadLogs);
            }).catch(function () {});
        }

        document.getElementById('searchForm').addEventListener('submit', function (e) {
            e.preventDefault();
            loadLogs(1);
        });

        document.getElementById('btnResetSearch').addEventListener('click', function () {
            document.getElementById('qOperUser').value = '';
            document.getElementById('qModule').value = '';
            document.getElementById('qStatus').value = '';
            document.getElementById('qStartTime').value = '';
            document.getElementById('qEndTime').value = '';
            loadLogs(1);
        });

        document.getElementById('logTableBody').addEventListener('click', function (e) {
            var btn = e.target.closest('button[data-log-id]');
            if (!btn) return;
            var id = Number(btn.getAttribute('data-log-id'));
            apiGet('/api/admin/operlogs/' + id).then(function (res) {
                var d = res.data || {};
                var html = '<div class="form-grid-2" style="margin-bottom:12px;font-size:13px;">'
                    + '<div><strong>操作模块：</strong>' + esc(d.module || '-') + '</div>'
                    + '<div><strong>操作动作：</strong>' + esc(d.action || '-') + '</div>'
                    + '<div><strong>操作人：</strong>' + esc(d.operUser || '-') + '</div>'
                    + '<div><strong>客户端 IP：</strong>' + esc(d.operIp || '-') + '</div>'
                    + '<div><strong>请求接口：</strong><code>' + esc((d.reqMethod || '') + ' ' + (d.reqUrl || '')) + '</code></div>'
                    + '<div><strong>执行耗时：</strong>' + (d.costTime != null ? d.costTime + ' ms' : '-') + '</div>'
                    + '<div><strong>执行状态：</strong>' + (d.status === 1 ? '成功' : '失败') + '</div>'
                    + '<div><strong>操作时间：</strong>' + esc(d.createTime || '-') + '</div>'
                    + '</div>'
                    + '<div class="form-group"><label class="form-label">请求参数（已自动脱敏）</label>'
                    + '<pre class="code-pre">' + esc(d.reqParam || '(无参数)') + '</pre></div>';
                if (d.errorMsg) {
                    html += '<div class="form-group" style="margin-bottom:0;"><label class="form-label" style="color:var(--danger);">异常摘要</label>'
                        + '<pre class="code-pre" style="background:#450a0a;color:#fecaca;">' + esc(d.errorMsg) + '</pre></div>';
                }
                document.getElementById('logDetailBody').innerHTML = html;
                CmsAdmin.openModal('logDetailModal');
            }).catch(function () {});
        });

        loadLogs(1);
    })();
</script>
</body>
</html>
