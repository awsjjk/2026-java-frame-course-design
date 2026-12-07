<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>站点配置 - Enterprise CMS</title>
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
                    <h2 class="card-title">站点信息配置</h2>
                    <div class="action-btns">
                        <a class="btn" href="${ctx}/" target="_blank">查看门户</a>
                        <a class="btn" href="${ctx}/admin/cms/banners">轮播与公告管理</a>
                        <button type="button" class="btn btn-primary" id="btnSaveSiteConfig">保存配置</button>
                    </div>
                </div>

                <p class="form-hint">
                    站点名称、Logo、版权、ICP 备案与 SEO 关键词会实时作用于企业门户的头部、底部与页面元信息；
                    Logo 建议从统一媒资库中选择，避免外链失效。
                </p>

                <form id="siteConfigForm" onsubmit="return false;">
                    <div id="configFields" class="config-fields">
                        <div class="empty-state">加载中...</div>
                    </div>
                </form>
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
        var fieldsBox = document.getElementById('configFields');

        function previewSrc(value) {
            if (!value) {
                return '';
            }
            return value.indexOf('http') === 0 ? value : ctx + value;
        }

        function renderField(item) {
            var key = item.configKey;
            var id = 'cfg_' + key;
            var value = item.configValue == null ? '' : item.configValue;
            var control;
            if (item.inputType === 'image') {
                control = '<div class="image-input-row">'
                    + '<input type="text" class="form-control" id="' + id + '" data-key="' + CmsAdmin.escapeHtml(key)
                    + '" data-image="1" value="' + CmsAdmin.escapeHtml(value) + '" placeholder="/uploads/... 或 https://">'
                    + '<button type="button" class="btn" data-pick="' + id + '">从媒资库选择</button>'
                    + '</div>'
                    + '<div class="image-preview"><img id="preview_' + key + '" src="'
                    + CmsAdmin.escapeHtml(previewSrc(value)) + '" alt="Logo 预览"></div>';
            } else if (item.inputType === 'textarea') {
                control = '<textarea class="form-control" id="' + id + '" data-key="' + CmsAdmin.escapeHtml(key)
                    + '" rows="3" maxlength="2000">' + CmsAdmin.escapeHtml(value) + '</textarea>';
            } else {
                control = '<input type="text" class="form-control" id="' + id + '" data-key="' + CmsAdmin.escapeHtml(key)
                    + '" value="' + CmsAdmin.escapeHtml(value) + '" maxlength="2000">';
            }
            return '<div class="form-group config-field">'
                + '<label class="form-label" for="' + id + '">' + CmsAdmin.escapeHtml(item.title) + '</label>'
                + control
                + '</div>';
        }

        function bindImageInputs() {
            fieldsBox.querySelectorAll('input[data-image]').forEach(function (input) {
                var key = input.getAttribute('data-key');
                input.addEventListener('input', function () {
                    var img = document.getElementById('preview_' + key);
                    if (img) {
                        img.src = previewSrc(input.value.trim());
                    }
                });
            });
            fieldsBox.querySelectorAll('[data-pick]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var inputId = btn.getAttribute('data-pick');
                    window.CmsMediaPicker = {
                        onSelect: function (payload) {
                            var input = document.getElementById(inputId);
                            if (!input) {
                                return;
                            }
                            input.value = payload.url;
                            var key = input.getAttribute('data-key');
                            var img = document.getElementById('preview_' + key);
                            if (img) {
                                img.src = previewSrc(payload.url);
                            }
                        }
                    };
                    window.open(ctx + '/admin/cms/media/picker', 'cmsMediaPicker',
                        'width=960,height=680,scrollbars=yes,resizable=yes');
                });
            });
        }

        function loadConfig() {
            apiGet('/api/admin/site/config').then(function (res) {
                var items = res.data || [];
                if (!items.length) {
                    fieldsBox.innerHTML = '<div class="empty-state">暂无站点配置项</div>';
                    return;
                }
                fieldsBox.innerHTML = items.map(renderField).join('');
                bindImageInputs();
            }).catch(function () {
                fieldsBox.innerHTML = '<div class="empty-state">站点配置加载失败</div>';
            });
        }

        document.getElementById('btnSaveSiteConfig').addEventListener('click', function () {
            var configs = {};
            fieldsBox.querySelectorAll('[data-key]').forEach(function (input) {
                configs[input.getAttribute('data-key')] = input.value;
            });
            if (!Object.keys(configs).length) {
                CmsToast.warning('没有可保存的配置项');
                return;
            }
            apiPut('/api/admin/site/config', { configs: configs }).then(function (res) {
                CmsToast.success(res.msg || '站点配置已保存');
            }).catch(function () {
            });
        });

        loadConfig();
    })();
</script>
</body>
</html>
