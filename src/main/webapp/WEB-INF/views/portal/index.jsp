<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <%-- SEO 关键词与站点名称均由站点配置动态注入 --%>
    <meta name="keywords" content="<c:out value='${siteConfig.site_keywords}'/>">
    <meta name="description" content="<c:out value='${siteConfig.site_description}'/>">
    <title><c:out value="${siteConfig.site_name}"/> - 首页</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <link rel="stylesheet" href="${ctx}/static/css/portal.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/common/portal-header.jsp"/>

<main>
    <!-- ==================== 原生轮播图（纯 CSS3 + ES6，无第三方组件） ==================== -->
    <section class="portal-hero">
        <div class="portal-container">
            <c:choose>
                <c:when test="${not empty banners}">
                    <div class="portal-carousel" id="portalCarousel">
                        <c:forEach var="banner" items="${banners}" varStatus="st">
                            <c:url var="bannerImg" value="${banner.configValue}"/>
                            <div class="portal-slide ${st.first ? 'active' : ''}">
                                <c:choose>
                                    <c:when test="${not empty banner.linkUrl}">
                                        <a href="${fn:escapeXml(banner.linkUrl)}" target="_blank" rel="noopener">
                                            <img src="${fn:escapeXml(bannerImg)}" alt="<c:out value='${banner.title}'/>">
                                            <span class="portal-slide-caption"><c:out value="${banner.title}"/></span>
                                        </a>
                                    </c:when>
                                    <c:otherwise>
                                        <img src="${fn:escapeXml(bannerImg)}" alt="<c:out value='${banner.title}'/>">
                                        <span class="portal-slide-caption"><c:out value="${banner.title}"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </c:forEach>
                        <c:if test="${fn:length(banners) > 1}">
                            <button type="button" class="portal-carousel-arrow prev" data-dir="-1" aria-label="上一张">‹</button>
                            <button type="button" class="portal-carousel-arrow next" data-dir="1" aria-label="下一张">›</button>
                            <div class="portal-carousel-dots" id="portalCarouselDots">
                                <c:forEach var="banner" items="${banners}" varStatus="st">
                                    <button type="button" class="portal-dot ${st.first ? 'active' : ''}" data-index="${st.index}" aria-label="第 ${st.index + 1} 张"></button>
                                </c:forEach>
                            </div>
                        </c:if>
                    </div>
                </c:when>
                <c:otherwise>
                    <%-- 未配置轮播图时的原生渐变头图，保证首屏完整 --%>
                    <div class="portal-hero-fallback">
                        <h1><c:out value="${siteConfig.site_name}"/></h1>
                        <p><c:out value="${not empty siteConfig.site_description ? siteConfig.site_description : '企业级内容管理平台 · 新闻动态与产品资讯实时发布'}"/></p>
                        <div class="portal-hero-stats">
                            <span><strong><c:out value="${publishedCount}"/></strong> 篇已发布文章</span>
                            <c:if test="${not empty navCategories}">
                                <span><strong><c:out value="${fn:length(navCategories)}"/></strong> 个内容栏目</span>
                            </c:if>
                        </div>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </section>

    <!-- ==================== 站内公告条 ==================== -->
    <c:if test="${not empty notices}">
        <div class="portal-container">
            <div class="notice-bar">
                <span class="notice-label">公告</span>
                <div class="notice-track">
                    <c:forEach var="notice" items="${notices}" varStatus="st">
                        <c:choose>
                            <c:when test="${not empty notice.linkUrl}">
                                <a class="notice-item" href="${fn:escapeXml(notice.linkUrl)}" title="<c:out value='${notice.configValue}'/>">
                                    <c:out value="${notice.title}"/>
                                </a>
                            </c:when>
                            <c:otherwise>
                                <span class="notice-item" title="<c:out value='${notice.configValue}'/>">
                                    <c:out value="${notice.title}"/>
                                </span>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${not st.last}"><i class="notice-sep">·</i></c:if>
                    </c:forEach>
                </div>
            </div>
        </div>
    </c:if>

    <div class="portal-container portal-main">
        <div class="portal-primary">
            <!-- ==================== 置顶推荐 ==================== -->
            <c:if test="${not empty featuredArticles}">
                <section class="portal-section">
                    <div class="section-head">
                        <h2 class="section-title">置顶推荐</h2>
                    </div>
                    <div class="article-grid article-grid-featured">
                        <c:forEach var="article" items="${featuredArticles}">
                            <c:url var="coverUrl" value="${article.coverUrl}"/>
                            <a class="article-card" href="${ctx}/portal/article/${article.id}">
                                <c:if test="${not empty article.coverUrl}">
                                    <div class="article-cover">
                                        <img src="${fn:escapeXml(coverUrl)}" alt="<c:out value='${article.title}'/>" loading="lazy">
                                    </div>
                                </c:if>
                                <div class="article-body">
                                    <h3 class="article-title">
                                        <span class="badge badge-danger">置顶</span>
                                        <c:out value="${article.title}"/>
                                    </h3>
                                    <p class="article-summary"><c:out value="${article.summary}"/></p>
                                    <div class="article-meta">
                                        <span class="badge badge-info"><c:out value="${article.categoryName}"/></span>
                                        <span><c:out value="${article.publishTimeText}"/></span>
                                        <span>阅读 <c:out value="${article.viewCount}"/></span>
                                    </div>
                                </div>
                            </a>
                        </c:forEach>
                    </div>
                </section>
            </c:if>

            <!-- ==================== 最新动态 ==================== -->
            <section class="portal-section">
                <div class="section-head">
                    <h2 class="section-title">最新动态</h2>
                    <c:if test="${not empty navCategories}">
                        <a class="section-more" href="${ctx}/portal/search?sort=latest">全部文章 ›</a>
                    </c:if>
                </div>
                <c:choose>
                    <c:when test="${not empty latestArticles}">
                        <div class="article-rows">
                            <c:forEach var="article" items="${latestArticles}">
                                <c:url var="coverUrl" value="${article.coverUrl}"/>
                                <a class="article-row" href="${ctx}/portal/article/${article.id}">
                                    <c:if test="${not empty article.coverUrl}">
                                        <div class="article-row-cover">
                                            <img src="${fn:escapeXml(coverUrl)}" alt="<c:out value='${article.title}'/>" loading="lazy">
                                        </div>
                                    </c:if>
                                    <div class="article-row-body">
                                        <h3 class="article-row-title"><c:out value="${article.title}"/></h3>
                                        <p class="article-row-summary"><c:out value="${article.summary}"/></p>
                                        <div class="article-meta">
                                            <span class="badge badge-info"><c:out value="${article.categoryName}"/></span>
                                            <span><c:out value="${article.authorName}"/></span>
                                            <span><c:out value="${article.publishTimeText}"/></span>
                                            <span>阅读 <c:out value="${article.viewCount}"/></span>
                                        </div>
                                    </div>
                                </a>
                            </c:forEach>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="empty-state">暂无已发布文章，敬请期待。</div>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>

        <!-- ==================== 右侧栏：热门排行 ==================== -->
        <aside class="portal-aside">
            <section class="panel">
                <div class="panel-head">
                    <h2 class="panel-title">热门排行 Top 10</h2>
                </div>
                <c:choose>
                    <c:when test="${not empty hotArticles}">
                        <ol class="hot-list">
                            <c:forEach var="article" items="${hotArticles}" varStatus="st">
                                <li class="hot-item">
                                    <span class="hot-rank ${st.index < 3 ? 'hot-rank-top' : ''}"><c:out value="${st.index + 1}"/></span>
                                    <a class="hot-title" href="${ctx}/portal/article/${article.id}">
                                        <c:out value="${article.title}"/>
                                    </a>
                                    <span class="hot-views"><c:out value="${article.viewCount}"/></span>
                                </li>
                            </c:forEach>
                        </ol>
                    </c:when>
                    <c:otherwise>
                        <div class="empty-state">暂无浏览数据</div>
                    </c:otherwise>
                </c:choose>
            </section>

            <c:if test="${not empty navCategories}">
                <section class="panel">
                    <div class="panel-head">
                        <h2 class="panel-title">内容栏目</h2>
                    </div>
                    <div class="chip-list">
                        <c:forEach var="category" items="${navCategories}">
                            <a class="chip" href="${ctx}/portal/category/${category.id}">
                                <c:out value="${category.name}"/>
                            </a>
                        </c:forEach>
                    </div>
                </section>
            </c:if>
        </aside>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/portal-footer.jsp"/>

<script>
    (function () {
        'use strict';
        var carousel = document.getElementById('portalCarousel');
        if (!carousel) {
            return;
        }
        var slides = Array.prototype.slice.call(carousel.querySelectorAll('.portal-slide'));
        var dots = Array.prototype.slice.call(carousel.querySelectorAll('.portal-dot'));
        if (slides.length <= 1) {
            return;
        }
        var current = 0;
        var timer = null;

        function show(index) {
            if (index < 0) {
                index = slides.length - 1;
            }
            if (index >= slides.length) {
                index = 0;
            }
            slides.forEach(function (slide, i) {
                slide.classList.toggle('active', i === index);
            });
            dots.forEach(function (dot, i) {
                dot.classList.toggle('active', i === index);
            });
            current = index;
        }

        function play() {
            stop();
            timer = window.setInterval(function () {
                show(current + 1);
            }, 5000);
        }

        function stop() {
            if (timer) {
                window.clearInterval(timer);
                timer = null;
            }
        }

        dots.forEach(function (dot) {
            dot.addEventListener('click', function () {
                show(Number(dot.getAttribute('data-index')) || 0);
                play();
            });
        });
        carousel.querySelectorAll('.portal-carousel-arrow').forEach(function (arrow) {
            arrow.addEventListener('click', function () {
                show(current + Number(arrow.getAttribute('data-dir')));
                play();
            });
        });
        carousel.addEventListener('mouseenter', stop);
        carousel.addEventListener('mouseleave', play);
        play();
    })();
</script>
</body>
</html>
