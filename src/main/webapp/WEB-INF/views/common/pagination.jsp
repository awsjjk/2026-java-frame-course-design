<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 原生 JSP 服务端分页组件（需传入 pageResult 对象及 pageBaseUrl） --%>
<c:if test="${not empty pageResult && pageResult.total > 0}">
    <div class="pagination">
        <div class="pagination-info">
            共 <strong><c:out value="${pageResult.total}"/></strong> 条记录，
            第 <strong><c:out value="${pageResult.pageNum}"/></strong> / <c:out value="${pageResult.pages}"/> 页
        </div>
        <div class="pagination-btns">
            <c:choose>
                <c:when test="${pageResult.pageNum > 1}">
                    <a class="btn btn-sm" href="${pageBaseUrl}pageNum=${pageResult.pageNum - 1}">上一页</a>
                </c:when>
                <c:otherwise>
                    <button type="button" class="btn btn-sm" disabled>上一页</button>
                </c:otherwise>
            </c:choose>
            <c:forEach var="p" begin="1" end="${pageResult.pages}">
                <a class="btn btn-sm ${p == pageResult.pageNum ? 'active' : ''}"
                   href="${pageBaseUrl}pageNum=${p}">
                    <c:out value="${p}"/>
                </a>
            </c:forEach>
            <c:choose>
                <c:when test="${pageResult.pageNum < pageResult.pages}">
                    <a class="btn btn-sm" href="${pageBaseUrl}pageNum=${pageResult.pageNum + 1}">下一页</a>
                </c:when>
                <c:otherwise>
                    <button type="button" class="btn btn-sm" disabled>下一页</button>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</c:if>
