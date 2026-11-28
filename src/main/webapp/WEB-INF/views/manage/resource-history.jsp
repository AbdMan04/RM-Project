<c:set var="r" value="${resource}"/>
<t:layout title="History of ${r.name}" active="manage-resources">
    <a class="back-link" href="${ctx}/resources/view?id=${r.id}"><i class="bi bi-arrow-left"></i> Back to the resource</a>
    <div class="page-head">
        <div>
            <p class="eyebrow"><span class="mono"><c:out value="${r.assetCode}"/></span> · ${r.type.label}</p>
            <h1>Reservation history</h1>
            <p><c:out value="${r.name}"/> · all reservations ever made for this resource.</p>
        </div>
    </div>

    <div class="stats">
        <c:forEach items="${counts}" var="e">
            <div class="stat">
                <div class="stat-label">${e.key.label}</div>
                <div class="stat-value">${e.value}</div>
            </div>
        </c:forEach>
        <div class="stat stat-teal">
            <div class="stat-label">Hours booked</div>
            <div class="stat-value"><fmt:formatNumber value="${bookedHours}" maxFractionDigits="1"/></div>
            <div class="stat-note">approved + completed</div>
        </div>
    </div>

    <section class="panel">
        <div class="panel-head"><h2>Reservations</h2><span class="small text-muted mono">${reservations.size()}</span></div>
        <c:choose>
            <c:when test="${empty reservations}"><div class="panel-body text-muted">This resource has not been reserved yet.</div></c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>#</th><th>Requested by</th><th>Date</th><th>Time</th><th>Purpose</th><th>Status</th></tr></thead>
                        <tbody>
                        <c:forEach items="${reservations}" var="v">
                            <tr>
                                <td class="mono"><a href="${ctx}/manage/reservations/view?id=${v.id}">${v.id}</a></td>
                                <td><span class="cell-main"><c:out value="${v.userFullName}"/></span><div class="cell-sub">${v.userRole.label}</div></td>
                                <td>${v.dateLabel}</td>
                                <td class="mono">${v.timeRange}</td>
                                <td>${v.purpose.label}</td>
                                <td><t:pill tone="${v.status.badge}" label="${v.status.label}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="panel">
        <div class="panel-head"><h2>Maintenance</h2><a class="small" href="${ctx}/manage/maintenance?resourceId=${r.id}">Schedule maintenance</a></div>
        <c:choose>
            <c:when test="${empty maintenance}"><div class="panel-body text-muted">No maintenance has been scheduled for this resource.</div></c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Period</th><th>Work</th><th>Scheduled by</th><th>Status</th></tr></thead>
                        <tbody>
                        <c:forEach items="${maintenance}" var="m">
                            <tr>
                                <td class="small"><c:out value="${m.periodLabel}"/></td>
                                <td><c:out value="${m.description}"/></td>
                                <td><c:out value="${m.scheduledByName}"/></td>
                                <td><t:pill tone="${m.status.badge}" label="${m.status.label}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</t:layout>
