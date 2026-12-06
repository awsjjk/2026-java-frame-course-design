<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>用户注册 - Enterprise CMS</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/admin.css">
</head>
<body>
<div class="auth-page">
    <div class="auth-card auth-card-wide">
        <div class="auth-brand">
            <h1>注册 Enterprise CMS</h1>
            <p>新注册账号默认启用并分配「内容编辑」角色</p>
        </div>

        <form id="registerForm">
            <div class="form-grid-2">
                <div class="form-group">
                    <label class="form-label" for="regUsername">用户名 *</label>
                    <input type="text" class="form-control" id="regUsername" required
                           pattern="[a-zA-Z0-9_]{4,20}" placeholder="4~20 位字母/数字/下划线">
                </div>
                <div class="form-group">
                    <label class="form-label" for="regNickname">真实昵称 *</label>
                    <input type="text" class="form-control" id="regNickname" required maxlength="50"
                           placeholder="如：王小明">
                </div>
            </div>

            <div class="form-grid-2">
                <div class="form-group">
                    <label class="form-label" for="regPassword">登录密码 *</label>
                    <input type="password" class="form-control" id="regPassword" required
                           minlength="6" maxlength="20" placeholder="6~20 位字符">
                </div>
                <div class="form-group">
                    <label class="form-label" for="regConfirmPassword">确认密码 *</label>
                    <input type="password" class="form-control" id="regConfirmPassword" required
                           minlength="6" maxlength="20" placeholder="请再次输入密码">
                </div>
            </div>

            <div class="form-grid-2">
                <div class="form-group">
                    <label class="form-label" for="regDeptName">所属部门</label>
                    <input type="text" class="form-control" id="regDeptName" maxlength="50"
                           placeholder="如：采编二组">
                </div>
                <div class="form-group">
                    <label class="form-label" for="regPhone">手机号</label>
                    <input type="text" class="form-control" id="regPhone" maxlength="20"
                           placeholder="11 位大陆手机号（选填）">
                </div>
            </div>

            <div class="form-group">
                <label class="form-label" for="regEmail">联系邮箱</label>
                <input type="email" class="form-control" id="regEmail" maxlength="100"
                       placeholder="name@company.com（选填）">
            </div>

            <button type="submit" class="btn btn-primary" id="registerSubmitBtn" style="width:100%;padding:10px;">
                提交注册
            </button>
        </form>

        <div class="auth-footer">
            已有账号？<a href="${pageContext.request.contextPath}/admin/login">返回登录</a>
        </div>
    </div>
</div>

<script>window.CMS_CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/request.js"></script>
<script>
    (function () {
        var form = document.getElementById('registerForm');
        var btn = document.getElementById('registerSubmitBtn');

        form.addEventListener('submit', function (e) {
            e.preventDefault();
            var password = document.getElementById('regPassword').value;
            var confirmPassword = document.getElementById('regConfirmPassword').value;
            if (password !== confirmPassword) {
                CmsToast.warning('两次输入的密码不一致');
                return;
            }
            btn.disabled = true;
            btn.textContent = '正在提交...';
            apiPost('/api/auth/register', {
                username: document.getElementById('regUsername').value.trim(),
                nickname: document.getElementById('regNickname').value.trim(),
                password: password,
                confirmPassword: confirmPassword,
                deptName: document.getElementById('regDeptName').value.trim(),
                email: document.getElementById('regEmail').value.trim(),
                phone: document.getElementById('regPhone').value.trim()
            }).then(function (res) {
                CmsToast.success(res.msg || '注册成功，即将跳转登录页');
                setTimeout(function () {
                    window.location.href = window.CMS_CTX + '/admin/login';
                }, 800);
            }).catch(function () {
                btn.disabled = false;
                btn.textContent = '提交注册';
            });
        });
    })();
</script>
</body>
</html>
