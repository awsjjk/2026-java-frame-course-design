<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>轮播与公告 - Enterprise CMS</title>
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
                    <h2 class="card-title">轮播图与站内公告</h2>
                    <div class="action-btns">
                        <a class="btn" href="${ctx}/" target="_blank">查看门户</a>
                        <button type="button" class="btn btn-primary" id="btnAddBanner">+ 新增</button>
                    </div>
                </div>

                <div class="form-row">
                    <div class="tab-group" id="bannerTypeTabs">
                        <button type="button" class="tab-btn active" data-type="">全部</button>
                        <button type="button" class="tab-btn" data-type="banner">轮播图</button>
                        <button type="button" class="tab-btn" data-type="notice">站内公告</button>
                    </div>
                    <input type="text" class="form-control form-control-inline" id="bannerKeyword"
                           placeholder="标题 / 内容关键词" maxlength="100">
                    <select class="form-control form-control-inline" id="bannerStatus">
                        <option value="">全部状态</option>
                        <option value="1">启用</option>
                        <option value="0">停用</option>
                    </select>
                    <button type="button" class="btn btn-primary" id="btnSearchBanner">查询</button>
                    <button type="button" class="btn" id="btnResetBanner">重置</button>
                </div>

                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>类型</th>
                            <th>预览</th>
                            <th>标题</th>
                            <th>跳转链接</th>
                            <th>排序</th>
                            <th>状态</th>
                            <th>更新时间</th>
                            <th>操作</th>
                        </tr>
                        </thead>
                        <tbody id="bannerTableBody">
                        <tr><td colspan="9" style="text-align:center;color:var(--text-muted);">加载中...</td></tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</div>

<!-- 新增 / 编辑轮播图与公告 -->
<div class="modal-backdrop" id="bannerModal">
    <div class="modal-box" style="max-width:620px;">
        <div class="modal-header">
            <span id="bannerModalTitle">新增轮播图 / 公告</span>
            <button type="button" class="btn btn-sm" onclick="CmsAdmin.closeModal('bannerModal')">关闭</button>
        </div>
        <form id="bannerForm" onsubmit="return false;">
            <input type="hidden" id="bannerId">
            <div class="modal-body">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fBannerType">类型 *</label>
                        <select class="form-control" id="fBannerType">
                            <option value="banner">轮播图</option>
                            <option value="notice">站内公告</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fBannerStatus">状态</label>
                        <select class="form-control" id="fBannerStatus">
                            <option value="1">启用</option>
                            <option value="0">停用</option>
                        </select>
                    </div>
                </div>

                <div class="form-group">
                    <label class="form-label" for="fBannerTitle">标题 *</label>
                    <input type="text" class="form-control" id="fBannerTitle" maxlength="150"
                           placeholder="轮播图标题或公告标题" required>
                </div>

                <div class="form-group" id="bannerImageGroup">
                    <label class="form-label" for="fBannerImage">轮播图片 *</label>
                    <div class="image-input-row">
                        <input type="text" class="form-control" id="fBannerImage"
                               placeholder="/uploads/... 或 https://" maxlength="255">
                        <button type="button" class="btn" id="btnPickBannerImage">从媒资库选择</button>
                    </div>
                    <div class="image-preview">
                        <img id="bannerImagePreview" src="" alt="轮播图预览">
                    </div>
                </div>

                <div class="form-group" id="bannerContentGroup" hidden>
                    <label class="form-label" for="fBannerContent">公告内容 *</label>
                    <textarea class="form-control" id="fBannerContent" rows="4" maxlength="2000"
                              placeholder="公告正文（纯文本，入库前自动去除 HTML 标签）"></textarea>
                </div>

                <div class="form-grid-2">
                    <div class="form-group">
                        <label class="form-label" for="fBannerLink">跳转链接</label>
                        <input type="text" class="form-control" id="fBannerLink" maxlength="255"
                               placeholder="可为空，例如 /portal/article/1">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="fBannerSort">排序号（升序）</label>
                        <input type="number" class="form-control" id="fBannerSort" min="0" max="9999" value="0">
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" onclick="CmsAdmin.closeModal('bannerModal')">取消</button>
                <button type="button" class="btn btn-primary" id="btnSaveBanner">保存</button>
            </div>
        </form>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var ctx = window.CMS_CTX;
        var state = { type: '', keyword: '', status: '', records: [] };

        var tbody = document.getElementById('bannerTableBody');
        var typeSelect = document.getElementById('fBannerType');
        var imageGroup = document.getElementById('bannerImageGroup');
        var contentGroup = document.getElementById('bannerContentGroup');
        var imageInput = document.getElementById('fBannerImage');
        var imagePreview = document.getElementById('bannerImagePreview');

        function previewSrc(value) {
            if (!value) {
                return '';
            }
            return value.indexOf('http') === 0 ? value : ctx + value;
        }

        function typeBadge(type) {
            return type === 'banner'
                ? '<span class="badge badge-info">轮播图</span>'
                : '<span class="badge badge-warning">站内公告</span>';
        }

        function previewCell(item) {
            if (item.type === 'banner') {
                return '<img class="table-thumb" src="' + CmsAdmin.escapeHtml(previewSrc(item.configValue))
                    + '" alt="' + CmsAdmin.escapeHtml(item.title || '') + '" loading="lazy">';
            }
            return '<span class="cell-clamp" title="' + CmsAdmin.escapeHtml(item.configValue || '') + '">'
                + CmsAdmin.escapeHtml(item.configValue || '') + '</span>';
        }

        function render() {
            if (!state.records.length) {
                tbody.innerHTML = '<tr><td colspan="9" style="text-align:center;color:var(--text-muted);">暂无数据</td></tr>';
                return;
            }
            tbody.innerHTML = state.records.map(function (item) {
                var statusBtnText = item.status === 1 ? '停用' : '启用';
                var nextStatus = item.status === 1 ? 0 : 1;
                return '<tr>'
                    + '<td>' + item.id + '</td>'
                    + '<td>' + typeBadge(item.type) + '</td>'
                    + '<td>' + previewCell(item) + '</td>'
                    + '<td>' + CmsAdmin.escapeHtml(item.title || '') + '</td>'
                    + '<td>' + (item.linkUrl
                        ? '<a href="' + CmsAdmin.escapeHtml(item.linkUrl) + '" target="_blank" rel="noopener">'
                            + CmsAdmin.escapeHtml(item.linkUrl) + '</a>'
                        : '<span class="muted">-</span>') + '</td>'
                    + '<td>' + (item.sortOrder == null ? 0 : item.sortOrder) + '</td>'
                    + '<td>' + (item.status === 1
                        ? '<span class="badge badge-success">启用</span>'
                        : '<span class="badge badge-muted">停用</span>') + '</td>'
                    + '<td>' + CmsAdmin.escapeHtml(item.updateTime || '') + '</td>'
                    + '<td><div class="action-btns">'
                    + '<button type="button" class="btn btn-sm" data-edit="' + item.id + '">编辑</button>'
                    + '<button type="button" class="btn btn-sm" data-toggle="' + item.id + '" data-status="' + nextStatus + '">'
                        + statusBtnText + '</button>'
                    + '<button type="button" class="btn btn-sm btn-danger" data-delete="' + item.id + '">删除</button>'
                    + '</div></td>'
                    + '</tr>';
            }).join('');
            bindRowEvents();
        }

        function bindRowEvents() {
            tbody.querySelectorAll('[data-edit]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var item = findById(btn.getAttribute('data-edit'));
                    if (item) {
                        openModal(item);
                    }
                });
            });
            tbody.querySelectorAll('[data-toggle]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var id = btn.getAttribute('data-toggle');
                    var status = Number(btn.getAttribute('data-status'));
                    apiPut('/api/admin/banners/' + id + '/status', { status: status }).then(function (res) {
                        CmsToast.success(res.msg || '状态已更新');
                        load();
                    }).catch(function () {
                    });
                });
            });
            tbody.querySelectorAll('[data-delete]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    if (!window.confirm('确定删除该条配置？删除后门户将不再展示。')) {
                        return;
                    }
                    apiDelete('/api/admin/banners/' + btn.getAttribute('data-delete')).then(function (res) {
                        CmsToast.success(res.msg || '删除成功');
                        load();
                    }).catch(function () {
                    });
                });
            });
        }

        function findById(id) {
            var target = String(id);
            for (var i = 0; i < state.records.length; i++) {
                if (String(state.records[i].id) === target) {
                    return state.records[i];
                }
            }
            return null;
        }

        function toggleTypeFields() {
            var isBanner = typeSelect.value === 'banner';
            imageGroup.hidden = !isBanner;
            contentGroup.hidden = isBanner;
        }

        function openModal(item) {
            document.getElementById('bannerId').value = item ? item.id : '';
            document.getElementById('bannerModalTitle').textContent = item ? '编辑轮播图 / 公告' : '新增轮播图 / 公告';
            typeSelect.value = item ? item.type : 'banner';
            document.getElementById('fBannerTitle').value = item ? (item.title || '') : '';
            imageInput.value = item && item.type === 'banner' ? (item.configValue || '') : '';
            document.getElementById('fBannerContent').value = item && item.type === 'notice' ? (item.configValue || '') : '';
            document.getElementById('fBannerLink').value = item ? (item.linkUrl || '') : '';
            document.getElementById('fBannerSort').value = item && item.sortOrder != null ? item.sortOrder : 0;
            document.getElementById('fBannerStatus').value = item ? String(item.status) : '1';
            imagePreview.src = item && item.type === 'banner' ? previewSrc(item.configValue) : '';
            toggleTypeFields();
            CmsAdmin.openModal('bannerModal');
        }

        function load() {
            apiGet('/api/admin/banners', {
                type: state.type,
                keyword: state.keyword,
                status: state.status
            }).then(function (res) {
                state.records = res.data || [];
                render();
            }).catch(function () {
                tbody.innerHTML = '<tr><td colspan="9" style="text-align:center;color:var(--text-muted);">加载失败</td></tr>';
            });
        }

        typeSelect.addEventListener('change', toggleTypeFields);

        imageInput.addEventListener('input', function () {
            imagePreview.src = previewSrc(imageInput.value.trim());
        });

        document.getElementById('btnPickBannerImage').addEventListener('click', function () {
            window.CmsMediaPicker = {
                onSelect: function (payload) {
                    imageInput.value = payload.url;
                    imagePreview.src = previewSrc(payload.url);
                }
            };
            window.open(ctx + '/admin/cms/media/picker', 'cmsMediaPicker',
                'width=960,height=680,scrollbars=yes,resizable=yes');
        });

        document.getElementById('btnAddBanner').addEventListener('click', function () {
            openModal(null);
        });

        document.getElementById('btnSaveBanner').addEventListener('click', function () {
            var id = document.getElementById('bannerId').value;
            var type = typeSelect.value;
            var payload = {
                type: type,
                title: document.getElementById('fBannerTitle').value.trim(),
                configValue: type === 'banner' ? imageInput.value.trim()
                    : document.getElementById('fBannerContent').value.trim(),
                linkUrl: document.getElementById('fBannerLink').value.trim(),
                sortOrder: Number(document.getElementById('fBannerSort').value || 0),
                status: Number(document.getElementById('fBannerStatus').value)
            };
            if (!payload.title) {
                CmsToast.warning('请填写标题');
                return;
            }
            if (!payload.configValue) {
                CmsToast.warning(type === 'banner' ? '请选择轮播图片' : '请填写公告内容');
                return;
            }
            var request = id
                ? apiPut('/api/admin/banners/' + id, payload)
                : apiPost('/api/admin/banners', payload);
            request.then(function (res) {
                CmsToast.success(res.msg || '保存成功');
                CmsAdmin.closeModal('bannerModal');
                load();
            }).catch(function () {
            });
        });

        document.getElementById('bannerTypeTabs').addEventListener('click', function (e) {
            var btn = e.target.closest('.tab-btn');
            if (!btn) {
                return;
            }
            document.querySelectorAll('#bannerTypeTabs .tab-btn').forEach(function (item) {
                item.classList.remove('active');
            });
            btn.classList.add('active');
            state.type = btn.getAttribute('data-type');
            load();
        });

        document.getElementById('btnSearchBanner').addEventListener('click', function () {
            state.keyword = document.getElementById('bannerKeyword').value.trim();
            state.status = document.getElementById('bannerStatus').value;
            load();
        });

        document.getElementById('btnResetBanner').addEventListener('click', function () {
            document.getElementById('bannerKeyword').value = '';
            document.getElementById('bannerStatus').value = '';
            state.keyword = '';
            state.status = '';
            load();
        });

        load();
    })();
</script>
</body>
</html>
