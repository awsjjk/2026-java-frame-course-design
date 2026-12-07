<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>审核详情 - Enterprise CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css">
    <style>
        .article-body {
            line-height: 1.9;
            padding: 8px 4px 20px;
            border-bottom: 1px dashed #e4e7ed;
            margin-bottom: 18px;
        }
        .article-body img {
            max-width: 100%;
        }
        .article-meta {
            color: #909399;
            font-size: 13px;
            margin-bottom: 14px;
        }
        .audit-timeline {
            list-style: none;
            padding: 0;
            margin: 0;
        }
        .audit-timeline li {
            position: relative;
            padding: 0 0 16px 20px;
            border-left: 2px solid #e4e7ed;
        }
        .audit-timeline li:last-child {
            border-left-color: transparent;
        }
        .audit-timeline li::before {
            content: '';
            position: absolute;
            left: -7px;
            top: 3px;
            width: 12px;
            height: 12px;
            border-radius: 50%;
            background: #c0c4cc;
        }
        .audit-timeline li.pass::before {
            background: #67c23a;
        }
        .audit-timeline li.reject::before {
            background: #f56c6c;
        }
        .audit-timeline .tl-title {
            font-weight: 600;
            margin-bottom: 3px;
        }
        .audit-timeline .tl-meta {
            color: #909399;
            font-size: 12px;
        }
        .audit-timeline .tl-remark {
            margin-top: 4px;
            color: #606266;
        }
    </style>
</head>
<body>
<div class="admin-layout">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>
    <div class="admin-main">
        <jsp:include page="/WEB-INF/views/common/topbar.jsp"/>
        <main class="admin-content">
            <div class="card">
                <div class="card-header">
                    <h2 class="card-title" id="detailTitle">审核详情</h2>
                    <div class="action-btns">
                        <button type="button" class="btn" id="btnBackAudit">返回审核台</button>
                        <button type="button" class="btn btn-danger" id="btnReject">驳回</button>
                        <button type="button" class="btn btn-primary" id="btnPass">通过并发布</button>
                    </div>
                </div>

                <div class="article-meta" id="detailMeta"></div>
                <div class="article-body" id="detailContent"><div class="empty-state">加载中...</div></div>

                <h3 style="font-size:15px;margin:0 0 12px;">审核记录</h3>
                <ul class="audit-timeline" id="auditTimeline">
                    <li><div class="tl-title">暂无记录</div></li>
                </ul>
            </div>
        </main>
    </div>
</div>

<div class="modal-backdrop" id="passModal">
    <div class="modal-box">
        <div class="modal-header">
            <h3>审核通过</h3>
            <button type="button" class="modal-close" id="btnClosePass">&times;</button>
        </div>
        <div class="modal-body">
            <div class="form-group">
                <label for="publishTime">发布时间</label>
                <input type="datetime-local" class="form-control" id="publishTime">
                <span class="form-tip">留空立即发布；选择未来时间则进入「定时待发」，由定时任务自动上线</span>
            </div>
        </div>
        <div class="modal-footer">
            <button type="button" class="btn" id="btnCancelPass">取消</button>
            <button type="button" class="btn btn-primary" id="btnConfirmPass">确认通过</button>
        </div>
    </div>
</div>

<div class="modal-backdrop" id="rejectModal">
    <div class="modal-box">
        <div class="modal-header">
            <h3>审核驳回</h3>
            <button type="button" class="modal-close" id="btnCloseReject">&times;</button>
        </div>
        <div class="modal-body">
            <div class="form-group">
                <label for="rejectRemark">驳回理由 <span class="required">*</span></label>
                <textarea class="form-control" id="rejectRemark" rows="4" maxlength="500"
                          placeholder="请说明具体问题（5~500 字），作者据此修改"></textarea>
            </div>
        </div>
        <div class="modal-footer">
            <button type="button" class="btn" id="btnCancelReject">取消</button>
            <button type="button" class="btn btn-danger" id="btnConfirmReject">确认驳回</button>
        </div>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var articleId = ${empty articleId ? 'null' : articleId};
        var STATUS_LABEL = { 0: '草稿', 1: '待审核', 2: '已发布', 3: '已驳回', 4: '定时待发', 5: '已下架' };

        function formatTime(value) {
            return value ? CmsAdmin.escapeHtml(String(value).replace('T', ' ')) : '—';
        }

        function loadDetail() {
            if (!articleId) {
                document.getElementById('detailContent').innerHTML = '<div class="empty-state">缺少文章标识</div>';
                return;
            }
            apiGet('/api/admin/audits/' + articleId).then(function (res) {
                var detail = res.data || {};
                document.getElementById('detailTitle').textContent = detail.title || '审核详情';
                document.getElementById('detailMeta').innerHTML =
                    '分类：' + (detail.categoryName ? CmsAdmin.escapeHtml(detail.categoryName) : '未分类')
                    + ' ｜ 作者：' + (detail.authorName ? CmsAdmin.escapeHtml(detail.authorName) : '—')
                    + ' ｜ 状态：' + (STATUS_LABEL[Number(detail.status)] || '未知')
                    + ' ｜ 提交时间：' + formatTime(detail.updateTime);
                document.getElementById('detailContent').innerHTML = detail.content || '<p class="text-muted">该文章无正文</p>';
            }).catch(function () {
                document.getElementById('detailContent').innerHTML = '<div class="empty-state">加载失败，请刷新重试</div>';
            });
        }

        function loadRecords() {
            if (!articleId) {
                return;
            }
            apiGet('/api/admin/audits/' + articleId + '/records').then(function (res) {
                var list = res.data || [];
                var timeline = document.getElementById('auditTimeline');
                if (!list.length) {
                    timeline.innerHTML = '<li><div class="tl-title">暂无审核记录</div></li>';
                    return;
                }
                var html = '';
                list.forEach(function (item) {
                    var pass = Number(item.auditResult) === 1;
                    html += '<li class="' + (pass ? 'pass' : 'reject') + '">'
                        + '<div class="tl-title">' + (pass ? '审核通过' : '审核驳回') + '</div>'
                        + '<div class="tl-meta">' + (item.auditorName ? CmsAdmin.escapeHtml(item.auditorName) : '—')
                        + ' · ' + formatTime(item.auditTime) + '</div>'
                        + (item.remark ? '<div class="tl-remark">' + CmsAdmin.escapeHtml(item.remark) + '</div>' : '')
                        + '</li>';
                });
                timeline.innerHTML = html;
            }).catch(function () {
            });
        }

        document.getElementById('btnPass').addEventListener('click', function () {
            document.getElementById('publishTime').value = '';
            CmsAdmin.openModal('passModal');
        });
        document.getElementById('btnConfirmPass').addEventListener('click', function () {
            var value = document.getElementById('publishTime').value;
            var payload = value ? { publishTime: value.replace('T', ' ') + ':00' } : {};
            apiPut('/api/admin/audits/' + articleId + '/pass', payload).then(function (res) {
                CmsToast.success(res.msg || '审核通过');
                CmsAdmin.closeModal('passModal');
                loadDetail();
                loadRecords();
            }).catch(function () {
            });
        });

        document.getElementById('btnReject').addEventListener('click', function () {
            document.getElementById('rejectRemark').value = '';
            CmsAdmin.openModal('rejectModal');
        });
        document.getElementById('btnConfirmReject').addEventListener('click', function () {
            var remark = document.getElementById('rejectRemark').value.trim();
            if (remark.length < 5) {
                CmsToast.warning('驳回理由至少 5 个字');
                return;
            }
            apiPut('/api/admin/audits/' + articleId + '/reject', { remark: remark }).then(function (res) {
                CmsToast.success(res.msg || '已驳回');
                CmsAdmin.closeModal('rejectModal');
                loadDetail();
                loadRecords();
            }).catch(function () {
            });
        });

        document.getElementById('btnClosePass').addEventListener('click', function () {
            CmsAdmin.closeModal('passModal');
        });
        document.getElementById('btnCancelPass').addEventListener('click', function () {
            CmsAdmin.closeModal('passModal');
        });
        document.getElementById('btnCloseReject').addEventListener('click', function () {
            CmsAdmin.closeModal('rejectModal');
        });
        document.getElementById('btnCancelReject').addEventListener('click', function () {
            CmsAdmin.closeModal('rejectModal');
        });
        document.getElementById('btnBackAudit').addEventListener('click', function () {
            window.location.href = window.CMS_CTX + '/admin/cms/audits';
        });

        loadDetail();
        loadRecords();
    })();
</script>
</body>
</html>
