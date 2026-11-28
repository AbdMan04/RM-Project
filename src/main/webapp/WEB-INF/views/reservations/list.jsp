<c:set var="returnTo" value="/reservations"/>
<t:layout title="My reservations" active="reservations">
    <div class="page-head">
        <div>
            <h1>My reservations</h1>
            <p>You can cancel a pending or approved reservation any time before it starts.</p>
        </div>
        <div class="page-actions"><a class="btn btn-primary" href="${ctx}/resources"><i class="bi bi-plus-lg"></i> New reservation</a></div>
    </div>

    <section class="panel">
        <div class="panel-head"><h2>Upcoming</h2><span class="small text-muted mono">${upcoming.size()}</span></div>
        <c:choose>
            <c:when test="${empty upcoming}">
                <div class="empty-state">
                    <i class="bi bi-calendar2-plus"></i>
                    <h3>Nothing booked yet</h3>
                    <p>Find a free lab, workstation, instrument or room and send a request.</p>
                    <a class="btn btn-outline-primary" href="${ctx}/resources">Find a resource</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Resource</th><th>Date</th><th>Time</th><th>Purpose</th><th>Status</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                        <tbody>
                        <c:forEach items="${upcoming}" var="r">
                            <tr>
                                <td><a class="cell-main" href="${ctx}/reservations/view?id=${r.id}"><c:out value="${r.resourceName}"/></a>
                                    <div class="cell-sub">${r.resourceType.label} · <c:out value="${r.resourceLocation}"/></div></td>
                                <td>${r.dateLabel}</td>
                                <td class="mono">${r.timeRange}</td>
                                <td>${r.purpose.label}</td>
                                <td><t:pill tone="${r.status.badge}" label="${r.status.label}"/></td>
                                <td class="actions-cell">
                                    <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#reasonModal"
                                            data-action="${ctx}/reservations/cancel" data-id="${r.id}" data-required="false"
                                            data-title="Cancel this reservation?" data-label="Reason (optional)" data-submit="Cancel reservation">Cancel</button>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="panel">
        <div class="panel-head">
            <h2>History</h2>
            <form method="get" action="${ctx}/reservations" class="d-flex align-items-center gap-2">
                <label class="small text-muted" for="statusFilter">Show</label>
                <select class="form-select form-select-sm w-auto" id="statusFilter" name="status" onchange="this.form.submit()">
                    <option value="">All statuses</option>
                    <c:forEach items="${statuses}" var="s">
                        <option value="${s.name}" ${statusFilter == s ? 'selected' : ''}>${s.label}</option>
                    </c:forEach>
                </select>
                <noscript><button class="btn btn-sm btn-outline-secondary" type="submit">Show</button></noscript>
            </form>
        </div>
        <c:choose>
            <c:when test="${empty history}">
                <div class="panel-body text-muted">No past reservations${empty statusFilter ? '' : ' with this status'}.</div>
            </c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Resource</th><th>Date</th><th>Time</th><th>Status</th><th>Reason</th></tr></thead>
                        <tbody>
                        <c:forEach items="${history}" var="r">
                            <tr>
                                <td><a class="cell-main" href="${ctx}/reservations/view?id=${r.id}"><c:out value="${r.resourceName}"/></a>
                                    <div class="cell-sub">${r.purpose.label}</div></td>
                                <td>${r.dateLabel}</td>
                                <td class="mono">${r.timeRange}</td>
                                <td><t:pill tone="${r.status.badge}" label="${r.status.label}"/></td>
                                <td class="small"><c:out value="${r.statusReason}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <%@ include file="/WEB-INF/views/common/reason-modal.jspf" %>
</t:layout>
