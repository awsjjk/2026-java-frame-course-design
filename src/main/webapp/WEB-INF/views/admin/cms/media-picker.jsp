<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>从媒资库选择图片 - Enterprise CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css">
</head>
<body class="picker-body">
<header class="picker-head">
    <strong class="picker-title">从媒资库选择图片</strong>
    <div class="picker-tools">
        <input type="text" class="form-control form-control-inline" id="pickerKeyword"
               placeholder="搜索文件名" maxlength="100">
        <button type="button" class="btn btn-sm btn-primary" id="pickerSearchBtn">搜索</button>
        <button type="button" class="btn btn-sm" id="pickerCancelBtn">关闭</button>
    </div>
</header>

<main class="picker-main">
    <p class="picker-hint">仅展示图片素材（jpg / jpeg / png / gif / webp）。点击卡片即可将图片地址回填到调用页面。</p>
    <div class="media-grid picker-grid" id="pickerGrid">
        <div class="empty-state">加载中...</div>
    </div>
    <div id="pickerPagination"></div>
</main>

<script>window.CMS_CTX = '${ctx}';</script>
<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var ctx = window.CMS_CTX;
        var state = { pageNum: 1, pageSize: 18, keyword: '' };

        var grid = document.getElementById('pickerGrid');

        function choose(item) {
            var payload = { id: item.id, url: item.fileUrl, name: item.fileName };
            if (window.opener && window.opener.CmsMediaPicker
                && typeof window.opener.CmsMediaPicker.onSelect === 'function') {
                window.opener.CmsMediaPicker.onSelect(payload);
                window.close();
                return;
            }
            var fullUrl = ctx + item.fileUrl;
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(fullUrl).then(function () {
                    CmsToast.success('当前非弹窗模式，图片地址已复制');
                }).catch(function () {
                    CmsToast.info('图片地址：' + fullUrl);
                });
            } else {
                CmsToast.info('图片地址：' + fullUrl);
            }
        }

        function load(pageNum) {
            state.pageNum = pageNum || 1;
            apiGet('/api/admin/media/page', {
                fileType: 'image',
                keyword: state.keyword,
                pageNum: state.pageNum,
                pageSize: state.pageSize
            }).then(function (res) {
                var data = res.data || {};
                var records = data.records || [];
                if (!records.length) {
                    grid.innerHTML = '<div class="empty-state">暂无可选图片，请先在媒资库上传。</div>';
                } else {
                    grid.innerHTML = records.map(function (item) {
                        return '<button type="button" class="picker-card" data-id="' + item.id + '" data-url="'
                            + CmsAdmin.escapeHtml(item.fileUrl) + '" data-name="' + CmsAdmin.escapeHtml(item.fileName) + '">'
                            + '<img src="' + CmsAdmin.escapeHtml(ctx + item.fileUrl) + '" alt="'
                            + CmsAdmin.escapeHtml(item.fileName) + '" loading="lazy">'
                            + '<span class="picker-card-name">' + CmsAdmin.escapeHtml(item.fileName) + '</span>'
                            + '</button>';
                    }).join('');
                    grid.querySelectorAll('.picker-card').forEach(function (card) {
                        card.addEventListener('click', function () {
                            choose({
                                id: Number(card.getAttribute('data-id')),
                                fileUrl: card.getAttribute('data-url'),
                                fileName: card.getAttribute('data-name')
                            });
                        });
                    });
                }
                CmsAdmin.renderPagination('pickerPagination', data, load);
            }).catch(function () {
                grid.innerHTML = '<div class="empty-state">图片加载失败</div>';
            });
        }

        document.getElementById('pickerSearchBtn').addEventListener('click', function () {
            state.keyword = document.getElementById('pickerKeyword').value.trim();
            load(1);
        });
        document.getElementById('pickerKeyword').addEventListener('keydown', function (e) {
            if (e.key === 'Enter') {
                state.keyword = document.getElementById('pickerKeyword').value.trim();
                load(1);
            }
        });
        document.getElementById('pickerCancelBtn').addEventListener('click', function () {
            window.close();
        });

        load(1);
    })();
</script>
</body>
</html>
