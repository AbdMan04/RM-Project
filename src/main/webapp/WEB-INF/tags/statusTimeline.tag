<%@ tag pageEncoding="UTF-8" description="Reservation status / approval history" %>
<%@ attribute name="history" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<ol class="timeline">
    <c:forEach items="${history}" var="h">
        <li class="timeline-item timeline-${h.newStatus.badge}">
            <div class="timeline-head">
                <t:pill tone="${h.newStatus.badge}" label="${h.newStatus.label}"/>
                <time class="mono small text-muted">${h.changedAtLabel}</time>
            </div>
            <p class="timeline-actor">
                <c:out value="${h.actorLabel}"/>
                <c:if test="${not empty h.changedByRole}"><span class="text-muted">· ${h.changedByRole.label}</span></c:if>
            </p>
            <c:if test="${not empty h.reason}"><p class="timeline-reason"><c:out value="${h.reason}"/></p></c:if>
        </li>
    </c:forEach>
</ol>
