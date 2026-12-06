<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 后台顶部导航条（含退出登录与个人修改密码弹窗） --%>
<header class="admin-topbar">
    <div class="topbar-title">
        <c:out value="${not empty pageTitle ? pageTitle : '内容管理后台'}"/>
    </div>
    <div class="topbar-actions">
        <a href="${pageContext.request.contextPath}/" target="_blank">查看门户</a>
        <span>
            当前用户：<strong><c:out value="${sessionScope.CMS_LOGIN_USER.nickname}"/></strong>
            (<c:out value="${sessionScope.CMS_LOGIN_USER.username}"/>)
        </span>
        <button type="button" class="btn btn-sm" id="cmsChangePwdBtn">修改密码</button>
        <button type="button" class="btn btn-sm" id="cmsLogoutBtn">退出登录</button>
    </div>
</header>

<!-- 个人修改密码原生模态框 -->
<div class="modal-backdrop" id="cmsChangePwdModal">
    <div class="modal-box" style="max-width:420px;">
        <div class="modal-header">
            <span>修改个人密码</span>
            <button type="button" class="btn btn-sm" id="cmsClosePwdModalBtn">关闭</button>
        </div>
        <form id="cmsChangePwdForm">
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label" for="cpOldPwd">原密码</label>
                    <input type="password" class="form-control" id="cpOldPwd" required placeholder="请输入当前密码">
                </div>
                <div class="form-group">
                    <label class="form-label" for="cpNewPwd">新密码（6~20 位）</label>
                    <input type="password" class="form-control" id="cpNewPwd" required minlength="6" maxlength="20" placeholder="请输入新密码">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label class="form-label" for="cpConfirmPwd">确认新密码</label>
                    <input type="password" class="form-control" id="cpConfirmPwd" required minlength="6" maxlength="20" placeholder="请再次输入新密码">
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn" id="cmsCancelPwdModalBtn">取消</button>
                <button type="submit" class="btn btn-primary">确认修改</button>
            </div>
        </form>
    </div>
</div>

<script>
    window.CMS_CTX = '${pageContext.request.contextPath}';
    (function () {
        var logoutBtn = document.getElementById('cmsLogoutBtn');
        if (logoutBtn) {
            logoutBtn.addEventListener('click', function () {
                if (typeof apiPost === 'function') {
                    apiPost('/api/auth/logout').then(function () {
                        window.location.href = window.CMS_CTX + '/admin/login';
                    }).catch(function () {
                        window.location.href = window.CMS_CTX + '/admin/login';
                    });
                } else {
                    window.location.href = window.CMS_CTX + '/admin/login';
                }
            });
        }

        var modal = document.getElementById('cmsChangePwdModal');
        var openBtn = document.getElementById('cmsChangePwdBtn');
        var closeBtn = document.getElementById('cmsClosePwdModalBtn');
        var cancelBtn = document.getElementById('cmsCancelPwdModalBtn');
        var form = document.getElementById('cmsChangePwdForm');

        function closePwdModal() {
            if (modal) {
                modal.classList.remove('open');
            }
            if (form) {
                form.reset();
            }
        }

        if (openBtn && modal) {
            openBtn.addEventListener('click', function () {
                modal.classList.add('open');
            });
        }
        if (closeBtn) closeBtn.addEventListener('click', closePwdModal);
        if (cancelBtn) cancelBtn.addEventListener('click', closePwdModal);

        if (form) {
            form.addEventListener('submit', function (e) {
                e.preventDefault();
                var oldPassword = document.getElementById('cpOldPwd').value;
                var newPassword = document.getElementById('cpNewPwd').value;
                var confirmPassword = document.getElementById('cpConfirmPwd').value;
                if (newPassword !== confirmPassword) {
                    if (window.CmsToast) CmsToast.warning('两次输入的新密码不一致');
                    return;
                }
                apiPut('/api/auth/password', {
                    oldPassword: oldPassword,
                    newPassword: newPassword,
                    confirmPassword: confirmPassword
                }).then(function (res) {
                    if (window.CmsToast) CmsToast.success(res.msg || '密码修改成功，请重新登录');
                    closePwdModal();
                    setTimeout(function () {
                        window.location.href = window.CMS_CTX + '/admin/login';
                    }, 800);
                }).catch(function () {});
            });
        }
    })();
</script>
