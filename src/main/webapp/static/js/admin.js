/**
 * Enterprise CMS 后台公共原生 JS 工具（零第三方框架）
 * 提供 HTML 转义（防 XSS）、原生模态框开关与前端分页器渲染
 */
(function (global) {
    'use strict';

    function escapeHtml(str) {
        if (str === null || str === undefined) {
            return '';
        }
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function openModal(id) {
        var el = document.getElementById(id);
        if (el) {
            el.classList.add('open');
        }
    }

    function closeModal(id) {
        var el = document.getElementById(id);
        if (el) {
            el.classList.remove('open');
        }
    }

    /**
     * 渲染原生分页条
     * @param {string} containerId 分页容器元素 ID
     * @param {object} pageData PageResult 对象 {total, pageNum, pageSize, pages}
     * @param {function} onPageChange 页码切换回调 (targetPage) => void
     */
    function renderPagination(containerId, pageData, onPageChange) {
        var container = document.getElementById(containerId);
        if (!container) {
            return;
        }
        if (!pageData || !pageData.total || pageData.total <= 0) {
            container.innerHTML = '';
            return;
        }
        var current = Number(pageData.pageNum) || 1;
        var pages = Number(pageData.pages) || 1;
        var total = Number(pageData.total) || 0;

        var start = Math.max(1, current - 2);
        var end = Math.min(pages, start + 4);
        start = Math.max(1, end - 4);

        var html = '<div class="pagination">'
            + '<div class="pagination-info">共 <strong>' + total + '</strong> 条记录，第 <strong>' + current + '</strong> / ' + pages + ' 页</div>'
            + '<div class="pagination-btns">';

        html += '<button type="button" class="btn btn-sm" data-page="' + (current - 1) + '"' + (current <= 1 ? ' disabled' : '') + '>上一页</button>';
        for (var p = start; p <= end; p++) {
            html += '<button type="button" class="btn btn-sm' + (p === current ? ' active' : '') + '" data-page="' + p + '">' + p + '</button>';
        }
        html += '<button type="button" class="btn btn-sm" data-page="' + (current + 1) + '"' + (current >= pages ? ' disabled' : '') + '>下一页</button>';
        html += '</div></div>';

        container.innerHTML = html;
        container.querySelectorAll('button[data-page]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                if (btn.disabled) {
                    return;
                }
                var target = Number(btn.getAttribute('data-page'));
                if (target >= 1 && target <= pages && target !== current) {
                    onPageChange(target);
                }
            });
        });
    }

    // 点击遮罩层关闭原生模态框
    document.addEventListener('click', function (e) {
        if (e.target && e.target.classList && e.target.classList.contains('modal-backdrop')) {
            e.target.classList.remove('open');
        }
    });

    global.CmsAdmin = {
        escapeHtml: escapeHtml,
        openModal: openModal,
        closeModal: closeModal,
        renderPagination: renderPagination
    };
})(window);
