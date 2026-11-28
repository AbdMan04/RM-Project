<%@ tag pageEncoding="UTF-8" description="Inventory-tag style card for a resource" %>
<%@ attribute name="resource" required="true" type="com.rms.model.Resource" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="r" value="${resource}"/>
<article class="tag-card">
    <a class="stretched-link" href="${pageContext.request.contextPath}/resources/view?id=${r.id}"
       aria-label="View ${r.name}"></a>
    <div class="tag-card-head">
        <span class="asset-code"><c:out value="${r.assetCode}"/></span>
        <t:pill tone="${r.status.badge}" label="${r.status.label}"/>
    </div>
    <t:resourceThumb resource="${r}"/>
    <div class="tag-card-body">
        <p class="eyebrow"><i class="bi ${r.type.icon}" aria-hidden="true"></i> ${r.type.label}</p>
        <h3 class="tag-card-title"><c:out value="${r.name}"/></h3>
        <p class="tag-card-meta"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${r.location}"/></p>
        <dl class="tag-card-facts">
            <div><dt>Hours</dt><dd class="mono">${r.operatingHours}</dd></div>
            <div><dt>Capacity</dt><dd class="mono">${empty r.effectiveCapacity ? '—' : r.effectiveCapacity}</dd></div>
            <div><dt>Dept.</dt><dd><c:out value="${r.departmentName}"/></dd></div>
        </dl>
        <c:if test="${r.accessLevel.name == 'FACULTY_ONLY' or r.ownDepartmentOnly or r.authorizationRequired}">
            <p class="tag-card-flags">
                <c:if test="${r.accessLevel.name == 'FACULTY_ONLY'}"><span class="flag">Faculty only</span></c:if>
                <c:if test="${r.ownDepartmentOnly}"><span class="flag">Own department only</span></c:if>
                <c:if test="${r.authorizationRequired}"><span class="flag flag-caution">Training required</span></c:if>
            </p>
        </c:if>
    </div>
</article>
