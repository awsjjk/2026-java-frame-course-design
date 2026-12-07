<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>文章评论 - Enterprise CMS</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/interact/interact.css"></head>
<body><main class="d-comment-page"><a href="${pageContext.request.contextPath}/">Enterprise CMS 门户</a><h1>文章评论</h1>
<p>围绕文章交流观点，留言会自动进行敏感词检查。</p><a id="d-back-article">返回文章正文</a>
<div id="cms-comment-mount"></div></main>
<script>window.CMS_CTX='${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/interact/comments.js"></script></body></html>
