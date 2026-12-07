<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="canUpload" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:media:upload')}"/>
<c:set var="canDelete" value="${sessionScope.CMS_LOGIN_USER.admin || sessionScope.CMS_USER_PERMS.contains('cms:media:delete')}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>媒资素材库 - Enterprise CMS</title>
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
                    <h2 class="card-title">统一媒资素材库</h2>
                    <div class="action-btns">
                        <c:if test="${canDelete}">
                            <button type="button" class="btn" id="btnBatchDeleteMedia">批量删除</button>
                        </c:if>
                        <c:if test="${canUpload}">
                            <button type="button" class="btn btn-primary" id="btnUploadMedia">上传素材</button>
                        </c:if>
                    </div>
                </div>

                <c:if test="${canUpload}">
                    <%-- 原生拖拽上传区：支持点击选择与拖拽释放 --%>
                    <div class="upload-dropzone" id="uploadDropzone">
                        <strong>点击或拖拽文件到此处上传</strong>
                        <p>仅允许 jpg/jpeg/png/gif/webp（≤10MB）、pdf（≤20MB）、mp4（≤100MB）；相同文件自动 MD5 秒传</p>
                        <input type="file" id="mediaFileInput" multiple hidden
                               accept=".jpg,.jpeg,.png,.gif,.webp,.pdf,.mp4">
                    </div>
                </c:if>

                <form class="form-row" id="mediaSearchForm" onsubmit="return false;">
                    <select class="form-control form-control-inline" id="qFileType">
                        <option value="">全部类型</option>
                        <option value="image">图片</option>
                        <option value="pdf">文档 PDF</option>
                        <option value="video">视频</option>
                    </select>
                    <input type="text" class="form-control form-control-inline" id="qMediaGroup"
                           placeholder="素材分组" maxlength="50">
                    <input type="text" class="form-control form-control-inline" id="qFileName"
                           placeholder="文件名关键词" maxlength="100">
                    <button type="button" class="btn btn-primary" id="btnSearchMedia">查询</button>
                    <button type="button" class="btn" id="btnResetMedia">重置</button>
                </form>

                <div class="media-grid" id="mediaGrid">
                    <div class="empty-state">加载中...</div>
                </div>
                <div id="mediaPagination"></div>
            </div>
        </main>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var ctx = window.CMS_CTX;
        var canDelete = ${canDelete};
        var state = { pageNum: 1, pageSize: 12, fileType: '', group: '', keyword: '', selected: new Set() };

        var grid = document.getElementById('mediaGrid');
        var fileInput = document.getElementById('mediaFileInput');
        var dropzone = document.getElementById('uploadDropzone');

        function renderCard(item) {
            var active = state.selected.has(item.id) ? ' checked' : '';
            var thumb;
            if (item.image) {
                thumb = '<img class="media-thumb" src="' + CmsAdmin.escapeHtml(ctx + item.fileUrl) + '" alt="' + CmsAdmin.escapeHtml(item.fileName) + '" loading="lazy">';
            } else {
                thumb = '<div class="media-thumb media-thumb-file">' + CmsAdmin.escapeHtml((item.fileType || 'file').toUpperCase()) + '</div>';
            }
            var actions = '<div class="media-actions">'
                + '<button type="button" class="btn btn-sm" data-copy="' + CmsAdmin.escapeHtml(item.fileUrl) + '">复制链接</button>'
                + (canDelete
                    ? '<button type="button" class="btn btn-sm btn-danger" data-delete="' + item.id + '">删除</button>'
                    : '')
                + '</div>';
            var checkbox = canDelete
                ? '<label class="media-select"><input type="checkbox" data-select="' + item.id + '"' + active + '>选择</label>'
                : '';
            return '<div class="media-card">'
                + checkbox
                + thumb
                + '<div class="media-name" title="' + CmsAdmin.escapeHtml(item.fileName) + '">' + CmsAdmin.escapeHtml(item.fileName) + '</div>'
                + '<div class="media-info">'
                + '<span class="badge badge-muted">' + CmsAdmin.escapeHtml(item.fileType) + '</span>'
                + '<span>' + CmsAdmin.escapeHtml(item.fileSizeText) + '</span>'
                + '</div>'
                + '<div class="media-info muted">'
                + '<span>' + CmsAdmin.escapeHtml(item.createBy || '-') + '</span>'
                + '<span>' + CmsAdmin.escapeHtml(item.createTime || '') + '</span>'
                + '</div>'
                + actions
                + '</div>';
        }

        function loadMedia(pageNum) {
            state.pageNum = pageNum || 1;
            apiGet('/api/admin/media/page', {
                fileType: state.fileType,
                group: state.group,
                keyword: state.keyword,
                pageNum: state.pageNum,
                pageSize: state.pageSize
            }).then(function (res) {
                var data = res.data || {};
                var records = data.records || [];
                if (!records.length) {
                    grid.innerHTML = '<div class="empty-state">暂无素材，请先上传。</div>';
                } else {
                    grid.innerHTML = records.map(renderCard).join('');
                    bindCardEvents();
                }
                CmsAdmin.renderPagination('mediaPagination', data, loadMedia);
            }).catch(function () {
                grid.innerHTML = '<div class="empty-state">素材加载失败</div>';
            });
        }

        function bindCardEvents() {
            grid.querySelectorAll('[data-delete]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var id = btn.getAttribute('data-delete');
                    if (!window.confirm('确定删除该素材？被文章或站点配置引用时将拒绝删除。')) {
                        return;
                    }
                    apiDelete('/api/admin/media/' + id).then(function (res) {
                        CmsToast.success(res.msg || '删除成功');
                        loadMedia(state.pageNum);
                    }).catch(function () {
                    });
                });
            });
            grid.querySelectorAll('[data-copy]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var url = ctx + btn.getAttribute('data-copy');
                    if (navigator.clipboard && navigator.clipboard.writeText) {
                        navigator.clipboard.writeText(url).then(function () {
                            CmsToast.success('素材链接已复制');
                        }).catch(function () {
                            CmsToast.warning('复制失败，链接：' + url);
                        });
                    } else {
                        CmsToast.info('素材链接：' + url);
                    }
                });
            });
            grid.querySelectorAll('[data-select]').forEach(function (box) {
                box.addEventListener('change', function () {
                    var id = Number(box.getAttribute('data-select'));
                    if (box.checked) {
                        state.selected.add(id);
                    } else {
                        state.selected.delete(id);
                    }
                });
            });
        }

        function uploadFiles(files) {
            if (!files || !files.length) {
                return;
            }
            var groupInput = document.getElementById('qMediaGroup');
            var group = groupInput ? groupInput.value.trim() : '';
            var chain = Promise.resolve();
            Array.prototype.forEach.call(files, function (file) {
                chain = chain.then(function () {
                    var formData = new FormData();
                    formData.append('file', file);
                    if (group) {
                        formData.append('group', group);
                    }
                    return apiUpload('/api/admin/media/upload', formData).then(function (res) {
                        var data = res.data || {};
                        if (data.instantUpload) {
                            CmsToast.info('秒传命中：' + (data.fileName || file.name) + '（复用已有素材）');
                        } else {
                            CmsToast.success('上传成功：' + (data.fileName || file.name));
                        }
                    }).catch(function () {
                    });
                });
            });
            chain.then(function () {
                loadMedia(1);
            });
        }

        state.selected = state.selected || new Set();

        document.getElementById('btnSearchMedia').addEventListener('click', function () {
            state.fileType = document.getElementById('qFileType').value;
            state.group = document.getElementById('qMediaGroup').value.trim();
            state.keyword = document.getElementById('qFileName').value.trim();
            loadMedia(1);
        });

        document.getElementById('btnResetMedia').addEventListener('click', function () {
            document.getElementById('qFileType').value = '';
            document.getElementById('qMediaGroup').value = '';
            document.getElementById('qFileName').value = '';
            state.fileType = '';
            state.group = '';
            state.keyword = '';
            loadMedia(1);
        });

        if (fileInput) {
            document.getElementById('btnUploadMedia').addEventListener('click', function () {
                fileInput.click();
            });
            fileInput.addEventListener('change', function () {
                uploadFiles(fileInput.files);
                fileInput.value = '';
            });
        }

        if (dropzone) {
            ['dragenter', 'dragover'].forEach(function (evt) {
                dropzone.addEventListener(evt, function (e) {
                    e.preventDefault();
                    dropzone.classList.add('dragover');
                });
            });
            ['dragleave', 'drop'].forEach(function (evt) {
                dropzone.addEventListener(evt, function (e) {
                    e.preventDefault();
                    dropzone.classList.remove('dragover');
                });
            });
            dropzone.addEventListener('drop', function (e) {
                if (e.dataTransfer && e.dataTransfer.files) {
                    uploadFiles(e.dataTransfer.files);
                }
            });
            dropzone.addEventListener('click', function () {
                fileInput.click();
            });
        }

        var batchBtn = document.getElementById('btnBatchDeleteMedia');
        if (batchBtn) {
            batchBtn.addEventListener('click', function () {
                if (!state.selected.size) {
                    CmsToast.warning('请先勾选需要删除的素材');
                    return;
                }
                if (!window.confirm('确定删除已勾选的 ' + state.selected.size + ' 个素材？')) {
                    return;
                }
                apiDelete('/api/admin/media/batch', Array.from(state.selected)).then(function (res) {
                    CmsToast.success(res.msg || '批量删除成功');
                    state.selected.clear();
                    loadMedia(1);
                }).catch(function () {
                });
            });
        }

        loadMedia(1);
    })();
</script>
</body>
</html>
