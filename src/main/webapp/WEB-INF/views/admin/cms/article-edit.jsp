<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${pageTitle} - Enterprise CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css">
    <style>
        .editor-toolbar {
            display: flex;
            flex-wrap: wrap;
            gap: 6px;
            padding: 8px;
            border: 1px solid #dcdfe6;
            border-bottom: none;
            border-radius: 4px 4px 0 0;
            background: #f7f8fa;
        }
        .editor-area {
            min-height: 380px;
            max-height: 60vh;
            overflow-y: auto;
            padding: 14px 16px;
            border: 1px solid #dcdfe6;
            border-radius: 0 0 4px 4px;
            background: #fff;
            line-height: 1.8;
            outline: none;
        }
        .editor-area:focus {
            border-color: #409eff;
        }
        .editor-area img {
            max-width: 100%;
        }
        .form-grid {
            display: grid;
            grid-template-columns: 2fr 1fr;
            gap: 24px;
        }
        @media (max-width: 1100px) {
            .form-grid {
                grid-template-columns: 1fr;
            }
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
                    <h2 class="card-title">${pageTitle}</h2>
                    <div class="action-btns">
                        <button type="button" class="btn" id="btnBackArticle">返回列表</button>
                        <button type="button" class="btn" id="btnSaveDraft">保存草稿</button>
                        <button type="button" class="btn btn-primary" id="btnSaveAndSubmit">提交审核</button>
                    </div>
                </div>

                <div class="form-grid">
                    <div>
                        <div class="form-group">
                            <label for="articleTitle">标题 <span class="required">*</span></label>
                            <input type="text" class="form-control" id="articleTitle" maxlength="150"
                                   placeholder="请输入文章标题">
                        </div>

                        <div class="form-group">
                            <label for="articleSummary">摘要</label>
                            <textarea class="form-control" id="articleSummary" rows="3" maxlength="500"
                                      placeholder="列表页展示的摘要，建议 60~120 字"></textarea>
                        </div>

                        <div class="form-group">
                            <label>正文 <span class="required">*</span></label>
                            <div class="editor-toolbar">
                                <button type="button" class="btn btn-sm" data-cmd="bold"><b>B</b></button>
                                <button type="button" class="btn btn-sm" data-cmd="italic"><i>I</i></button>
                                <button type="button" class="btn btn-sm" data-cmd="insertUnorderedList">列表</button>
                                <button type="button" class="btn btn-sm" data-cmd="formatBlock" data-value="h3">小标题</button>
                                <button type="button" class="btn btn-sm" data-cmd="formatBlock" data-value="p">正文</button>
                                <button type="button" class="btn btn-sm" id="btnInsertLink">链接</button>
                                <button type="button" class="btn btn-sm" id="btnInsertImage">插入图片</button>
                            </div>
                            <div class="editor-area" id="articleContent" contenteditable="true"
                                 data-placeholder="在此输入正文，支持加粗、斜体、列表与小标题"></div>
                            <input type="hidden" id="articleVersion">
                        </div>
                    </div>

                    <div>
                        <div class="form-group">
                            <label for="articleCategory">所属分类 <span class="required">*</span></label>
                            <select class="form-control" id="articleCategory">
                                <option value="">请选择分类</option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label for="articleTags">标签</label>
                            <input type="text" class="form-control" id="articleTags" maxlength="200"
                                   placeholder="多个标签用英文逗号分隔">
                        </div>

                        <div class="form-group">
                            <label for="articleCover">封面图地址</label>
                            <div style="display:flex;gap:8px;align-items:center;">
                                <input type="text" class="form-control" id="articleCover" maxlength="255"
                                       placeholder="可粘贴或从媒资库选择图片地址">
                                <button type="button" class="btn btn-sm" id="btnPickCover" style="white-space:nowrap;">选图</button>
                            </div>
                            <span class="form-tip">留空则列表使用占位图</span>
                        </div>

                        <div class="form-group">
                            <label for="articleIsTop">是否置顶</label>
                            <select class="form-control" id="articleIsTop">
                                <option value="0">不置顶</option>
                                <option value="1">置顶显示</option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label for="articleExpire">过期下架时间</label>
                            <input type="datetime-local" class="form-control" id="articleExpire">
                            <span class="form-tip">留空表示长期有效</span>
                        </div>

                        <div class="form-group">
                            <label>当前状态</label>
                            <div><span class="badge badge-muted" id="articleStatusBadge">草稿</span></div>
                        </div>
                    </div>
                </div>
            </div>
        </main>
    </div>
</div>

<script src="${ctx}/static/js/request.js"></script>
<script src="${ctx}/static/js/admin.js"></script>
<script>
    (function () {
        'use strict';
        var articleId = ${empty articleId ? 'null' : articleId};
        var STATUS_LABEL = { 0: '草稿', 1: '待审核', 2: '已发布', 3: '已驳回', 4: '定时待发', 5: '已下架' };

        var titleEl = document.getElementById('articleTitle');
        var summaryEl = document.getElementById('articleSummary');
        var contentEl = document.getElementById('articleContent');
        var categoryEl = document.getElementById('articleCategory');
        var tagsEl = document.getElementById('articleTags');
        var coverEl = document.getElementById('articleCover');
        var isTopEl = document.getElementById('articleIsTop');
        var expireEl = document.getElementById('articleExpire');
        var versionEl = document.getElementById('articleVersion');
        var statusBadge = document.getElementById('articleStatusBadge');

        function loadCategories() {
            return apiGet('/api/admin/categories', { onlyEnabled: true }).then(function (res) {
                var tree = res.data || [];
                var options = ['<option value="">请选择分类</option>'];
                (function walk(nodes, depth) {
                    nodes.forEach(function (node) {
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
                categoryEl.innerHTML = options.join('');
            }).catch(function () {
            });
        }

        function fillForm(detail) {
            titleEl.value = detail.title || '';
            summaryEl.value = detail.summary || '';
            contentEl.innerHTML = detail.content || '';
            categoryEl.value = detail.categoryId ? String(detail.categoryId) : '';
            tagsEl.value = detail.tags || '';
            coverEl.value = detail.coverUrl || '';
            isTopEl.value = String(detail.isTop || 0);
            expireEl.value = detail.expireTime ? String(detail.expireTime).replace(' ', 'T').substring(0, 16) : '';
            versionEl.value = detail.version === null || detail.version === undefined ? '' : detail.version;
            statusBadge.textContent = STATUS_LABEL[Number(detail.status)] || '未知';
        }

        function loadDetail() {
            if (!articleId) {
                return;
            }
            apiGet('/api/admin/articles/' + articleId).then(function (res) {
                fillForm(res.data || {});
            }).catch(function () {
                CmsToast.error('文章加载失败');
            });
        }

        function collectPayload() {
            return {
                title: titleEl.value.trim(),
                summary: summaryEl.value.trim(),
                coverUrl: coverEl.value.trim(),
                content: contentEl.innerHTML.trim(),
                categoryId: categoryEl.value ? Number(categoryEl.value) : null,
                tags: tagsEl.value.trim(),
                isTop: Number(isTopEl.value) || 0,
                expireTime: expireEl.value ? expireEl.value.replace('T', ' ') + ':00' : null,
                version: versionEl.value === '' ? null : Number(versionEl.value)
            };
        }

        function validate(payload) {
            if (!payload.title) {
                CmsToast.warning('请填写文章标题');
                return false;
            }
            if (contentEl.textContent.trim().length === 0) {
                CmsToast.warning('请填写文章正文');
                return false;
            }
            if (!payload.categoryId) {
                CmsToast.warning('请选择所属分类');
                return false;
            }
            return true;
        }

        function save(submitAfter) {
            var payload = collectPayload();
            if (!validate(payload)) {
                return;
            }
            var promise;
            if (articleId) {
                if (payload.version === null) {
                    CmsToast.warning('缺少版本号，请刷新页面后重试');
                    return;
                }
                promise = apiPut('/api/admin/articles/' + articleId, payload);
            } else {
                promise = apiPost('/api/admin/articles', payload);
            }
            promise.then(function (res) {
                if (!articleId) {
                    articleId = res.data;
                }
                CmsToast.success(res.msg || '保存成功');
                if (submitAfter) {
                    return apiPut('/api/admin/articles/' + articleId + '/submit', {}).then(function (submitRes) {
                        CmsToast.success(submitRes.msg || '已提交审核');
                        window.location.href = window.CMS_CTX + '/admin/cms/articles';
                    });
                }
                return apiGet('/api/admin/articles/' + articleId).then(function (detailRes) {
                    fillForm(detailRes.data || {});
                });
            }).catch(function () {
            });
        }

        document.querySelectorAll('.editor-toolbar button[data-cmd]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                contentEl.focus();
                document.execCommand(btn.getAttribute('data-cmd'), false, btn.getAttribute('data-value') || null);
            });
        });

        document.getElementById('btnInsertLink').addEventListener('click', function () {
            var url = window.prompt('请输入链接地址（http/https 开头）');
            if (!url) {
                return;
            }
            if (!/^https?:\/\//i.test(url)) {
                CmsToast.warning('链接必须以 http:// 或 https:// 开头');
                return;
            }
            contentEl.focus();
            document.execCommand('createLink', false, url);
        });

        // 对接模块三媒资选图弹窗（/admin/cms/media/picker）
        var pickerTarget = 'cover';
        function openMediaPicker(target) {
            pickerTarget = target;
            window.open(window.CMS_CTX + '/admin/cms/media/picker', 'cmsMediaPicker', 'width=960,height=680');
        }

        window.CmsMediaPicker = {
            onSelect: function (payload) {
                if (!payload || !payload.url) {
                    return;
                }
                if (pickerTarget === 'content') {
                    contentEl.focus();
                    document.execCommand('insertImage', false, payload.url);
                    CmsToast.success('已插入媒资图片');
                } else {
                    coverEl.value = payload.url;
                    CmsToast.success('已选择封面图');
                }
            }
        };

        document.getElementById('btnPickCover').addEventListener('click', function () {
            openMediaPicker('cover');
        });
        document.getElementById('btnInsertImage').addEventListener('click', function () {
            openMediaPicker('content');
        });

        document.getElementById('btnSaveDraft').addEventListener('click', function () {
            save(false);
        });
        document.getElementById('btnSaveAndSubmit').addEventListener('click', function () {
            save(true);
        });
        document.getElementById('btnBackArticle').addEventListener('click', function () {
            window.location.href = window.CMS_CTX + '/admin/cms/articles';
        });

        loadCategories().then(loadDetail, loadDetail);
    })();
</script>
</body>
</html>
