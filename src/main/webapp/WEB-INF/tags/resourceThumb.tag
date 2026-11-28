<%@ tag pageEncoding="UTF-8" description="Resource image, or a graph-paper placeholder with the type icon" %>
<%@ attribute name="resource" required="true" type="com.rms.model.Resource" %>
<%@ attribute name="size" required="false" description="card | hero" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:choose>
    <c:when test="${resource.hasImage}">
        <img class="thumb thumb-${empty size ? 'card' : size}" src="${pageContext.request.contextPath}/images/${fn:escapeXml(resource.imagePath)}"
             alt="Photo of ${fn:escapeXml(resource.name)}" loading="lazy">
    </c:when>
    <c:otherwise>
        <div class="thumb thumb-${empty size ? 'card' : size} thumb-placeholder" aria-hidden="true">
            <i class="bi ${resource.type.icon}"></i>
        </div>
    </c:otherwise>
</c:choose>
