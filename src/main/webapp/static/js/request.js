/**
 * Enterprise CMS 原生 ES6 fetch 请求封装（零第三方框架）
 * 自动拼接上下文路径、携带 Session Cookie，并统一处理 401/403/409 状态码与 Toast 提示
 */
(function (global) {
    'use strict';

    /** 获取应用上下文路径（可在 JSP 中通过 window.CMS_CTX 注入，默认自动推断） */
    function getContextPath() {
        if (typeof global.CMS_CTX === 'string') {
            return global.CMS_CTX;
        }
        return '';
    }

    /** 原生全局 Toast 提示 */
    function showToast(message, type) {
        type = type || 'info';
        var container = document.getElementById('cms-toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'cms-toast-container';
            document.body.appendChild(container);
        }
        var toast = document.createElement('div');
        toast.className = 'cms-toast cms-toast-' + type;
        toast.textContent = message;
        container.appendChild(toast);

        requestAnimationFrame(function () {
            toast.classList.add('show');
        });

        setTimeout(function () {
            toast.classList.remove('show');
            setTimeout(function () {
                if (toast.parentNode) {
                    toast.parentNode.removeChild(toast);
                }
            }, 220);
        }, 3000);
    }

    /** 构造带 Query 参数的完整 URL */
    function buildUrl(url, params) {
        var fullUrl = url.startsWith('http') ? url : (getContextPath() + url);
        if (!params || typeof params !== 'object') {
            return fullUrl;
        }
        var query = new URLSearchParams();
        Object.keys(params).forEach(function (key) {
            var val = params[key];
            if (val !== undefined && val !== null && val !== '') {
                query.append(key, String(val));
            }
        });
        var qs = query.toString();
        if (!qs) {
            return fullUrl;
        }
        return fullUrl + (fullUrl.indexOf('?') === -1 ? '?' : '&') + qs;
    }

    /** 核心 fetch 请求方法 */
    async function request(method, url, options) {
        options = options || {};
        var fullUrl = buildUrl(url, options.params);
        var headers = Object.assign({
            'Accept': 'application/json',
            'X-Requested-With': 'XMLHttpRequest'
        }, options.headers || {});

        var fetchOpts = {
            method: method,
            credentials: 'same-origin',
            headers: headers
        };

        if (options.body !== undefined && options.body !== null) {
            if (options.body instanceof FormData) {
                fetchOpts.body = options.body;
            } else {
                headers['Content-Type'] = 'application/json;charset=UTF-8';
                fetchOpts.body = JSON.stringify(options.body);
            }
        }

        var response;
        try {
            response = await fetch(fullUrl, fetchOpts);
        } catch (networkErr) {
            showToast('网络连接失败，请检查服务是否启动', 'error');
            throw networkErr;
        }

        var result;
        try {
            result = await response.json();
        } catch (parseErr) {
            result = { code: response.status, msg: '服务器响应格式异常', data: null };
        }

        if (response.status === 401 || result.code === 401) {
            showToast(result.msg || '登录已过期，请重新登录', 'warning');
            setTimeout(function () {
                global.location.href = getContextPath() + '/admin/login';
            }, 600);
            return Promise.reject(result);
        }

        if (response.status === 403 || result.code === 403) {
            showToast(result.msg || '权限不足，拒绝执行该操作', 'error');
            return Promise.reject(result);
        }

        if (response.status === 409 || result.code === 409) {
            showToast(result.msg || '数据已被他人修改（乐观锁冲突），请刷新页面后重试', 'warning');
            return Promise.reject(result);
        }

        if (!response.ok || result.code !== 200) {
            if (!options.silent) {
                showToast(result.msg || '操作失败', 'error');
            }
            return Promise.reject(result);
        }

        return result;
    }

    global.CmsToast = {
        success: function (msg) { showToast(msg, 'success'); },
        error:   function (msg) { showToast(msg, 'error'); },
        warning: function (msg) { showToast(msg, 'warning'); },
        info:    function (msg) { showToast(msg, 'info'); }
    };

    global.apiGet = function (url, params, options) {
        return request('GET', url, Object.assign({}, options, { params: params }));
    };

    global.apiPost = function (url, body, options) {
        return request('POST', url, Object.assign({}, options, { body: body }));
    };

    global.apiPut = function (url, body, options) {
        return request('PUT', url, Object.assign({}, options, { body: body }));
    };

    global.apiDelete = function (url, body, options) {
        return request('DELETE', url, Object.assign({}, options, { body: body }));
    };

    global.apiUpload = function (url, formData, options) {
        return request('POST', url, Object.assign({}, options, { body: formData }));
    };
})(window);
