<c:set var="returnTo" value="${currentUrl}"/>
<t:layout title="${me.systemAdmin ? 'All reservations' : 'Reservation requests'}" active="requests">
    <div class="page-head">
        <div>
            <p class="eyebrow">${me.systemAdmin ? 'All departments' : fn:escapeXml(me.departmentName)}</p>
            <h1>${me.systemAdmin ? 'All reservations' : 'Reservation requests'}</h1>
            <p>Approving re-checks the slot, so two overlapping requests can never both be approved.</p>
        </div>
    </div>

    <nav class="tabs" aria-label="Filter by status">
        <c:forEach items="${statuses}" var="s">
            <a href="${ctx}/manage/reservations?status=${s.name}" class="${selectedStatus == s.name ? 'active' : ''}">${s.label}</a>
        </c:forEach>
        <a href="${ctx}/manage/reservations?status=ALL" class="${selectedStatus == 'ALL' ? 'active' : ''}">All</a>
    </nav>

    <form method="get" action="${ctx}/manage/reservations" class="panel mb-3">
        <input type="hidden" name="status" value="${selectedStatus}">
        <div class="panel-body row g-2 align-items-end">
            <div class="col-md-4">
                <label class="form-label" for="resourceId">Resource</label>
                <select class="form-select" id="resourceId" name="resourceId">
                    <option value="">All resources</option>
                    <c:forEach items="${resources}" var="res">
                        <option value="${res.id}" ${param.resourceId == res.id ? 'selected' : ''}><c:out value="${res.name}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-6 col-md-2">
                <label class="form-label" for="from">From</label>
                <input class="form-control" type="date" id="from" name="from" value="${fn:escapeXml(param.from)}">
            </div>
            <div class="col-6 col-md-2">
                <label class="form-label" for="to">To</label>
                <input class="form-control" type="date" id="to" name="to" value="${fn:escapeXml(param.to)}">
            </div>
            <div class="col-md-2">
                <label class="form-label" for="q">Person</label>
                <input class="form-control" id="q" name="q" value="${fn:escapeXml(param.q)}" placeholder="Name or e-mail">
            </div>
            <div class="col-md-2 d-flex gap-2">
                <button class="btn btn-dark flex-grow-1" type="submit">Filter</button>
                <a class="btn btn-outline-secondary" href="${ctx}/manage/reservations?status=${selectedStatus}" aria-label="Clear filters"><i class="bi bi-x-lg"></i></a>
            </div>
        </div>
    </form>

    <section class="panel">
        <c:choose>
            <c:when test="${empty reservations}">
                <div class="empty-state">
                    <i class="bi bi-inboxes"></i>
                    <h3>${selectedStatus == 'PENDING' ? 'No requests waiting' : 'No reservations match'}</h3>
                    <p>${selectedStatus == 'PENDING' ? 'New requests for your resources will appear here.' : 'Change the filters to see more.'}</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Requested by</th><th>Resource</th><th>When</th><th>Purpose</th><th>Status</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                        <tbody>
                        <c:forEach items="${reservations}" var="r">
                            <tr>
                                <td><a class="cell-main" href="${ctx}/manage/reservations/view?id=${r.id}"><c:out value="${r.userFullName}"/></a>
                                    <div class="cell-sub">${r.userRole.label} · <c:out value="${r.userEmail}"/></div></td>
                                <td><c:out value="${r.resourceName}"/><div class="cell-sub">${r.resourceType.label}</div></td>
                                <td><div>${r.dateLabel}</div><div class="cell-sub mono">${r.timeRange}</div></td>
                                <td>${r.purpose.label}
                                    <c:if test="${not empty r.notes}"><div class="cell-sub" title="${fn:escapeXml(r.notes)}"><i class="bi bi-chat-left-text"></i> note</div></c:if></td>
                                <td><t:pill tone="${r.status.badge}" label="${r.status.label}"/></td>
                                <td class="actions-cell">
                                    <c:if test="${r.status.name == 'PENDING'}">
                                        <form method="post" action="${ctx}/manage/reservations/approve"><t:csrf/>
                                            <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="returnTo" value="${fn:escapeXml(currentUrl)}">
                                            <button class="btn btn-sm btn-primary" type="submit">Approve</button></form>
                                        <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#reasonModal"
                                                data-action="${ctx}/manage/reservations/reject" data-id="${r.id}"
                                                data-title="Reject this request?" data-label="Rejection reason" data-submit="Reject request">Reject</button>
                                    </c:if>
                                    <c:if test="${r.status.name == 'APPROVED'}">
                                        <form method="post" action="${ctx}/manage/reservations/complete"><t:csrf/>
                                            <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="returnTo" value="${fn:escapeXml(currentUrl)}">
                                            <button class="btn btn-sm btn-outline-primary" type="submit">Mark completed</button></form>
                                        <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#reasonModal"
                                                data-action="${ctx}/manage/reservations/cancel" data-id="${r.id}"
                                                data-title="Cancel this approved reservation?" data-label="Reason for the cancellation" data-submit="Cancel reservation">Cancel</button>
                                    </c:if>
                                </td>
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
