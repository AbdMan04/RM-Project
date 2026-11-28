<c:set var="r" value="${reservation}"/>
<c:set var="returnTo" value="/manage/reservations/view?id=${r.id}"/>
<t:layout title="Reservation #${r.id}" active="requests">
    <a class="back-link" href="${ctx}/manage/reservations"><i class="bi bi-arrow-left"></i> Reservation requests</a>
    <div class="page-head">
        <div>
            <p class="eyebrow">Reservation #${r.id} · requested ${r.createdAtLabel}</p>
            <h1><c:out value="${r.resourceName}"/></h1>
            <p class="mb-0"><t:pill tone="${r.status.badge}" label="${r.status.label}"/></p>
        </div>
        <div class="page-actions">
            <a class="btn btn-outline-secondary" href="${ctx}/resources/view?id=${r.resourceId}&date=${r.reservationDate}">Day overview</a>
            <c:if test="${r.status.name == 'PENDING'}">
                <form method="post" action="${ctx}/manage/reservations/approve"><t:csrf/>
                    <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="returnTo" value="${returnTo}">
                    <button class="btn btn-primary" type="submit">Approve</button></form>
                <button type="button" class="btn btn-outline-danger" data-bs-toggle="modal" data-bs-target="#reasonModal"
                        data-action="${ctx}/manage/reservations/reject" data-id="${r.id}"
                        data-title="Reject this request?" data-label="Rejection reason" data-submit="Reject request">Reject</button>
            </c:if>
            <c:if test="${r.status.name == 'APPROVED'}">
                <form method="post" action="${ctx}/manage/reservations/complete"><t:csrf/>
                    <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="returnTo" value="${returnTo}">
                    <button class="btn btn-outline-primary" type="submit">Mark completed</button></form>
                <button type="button" class="btn btn-outline-danger" data-bs-toggle="modal" data-bs-target="#reasonModal"
                        data-action="${ctx}/manage/reservations/cancel" data-id="${r.id}"
                        data-title="Cancel this approved reservation?" data-label="Reason for the cancellation" data-submit="Cancel reservation">Cancel</button>
            </c:if>
        </div>
    </div>

    <div class="row g-4">
        <div class="col-lg-7">
            <section class="panel">
                <div class="panel-head"><h2>Request</h2></div>
                <div class="panel-body">
                    <dl class="spec-list">
                        <dt>Requested by</dt><dd><c:out value="${r.userFullName}"/> · ${r.userRole.label}<br><span class="mono small"><c:out value="${r.userEmail}"/></span></dd>
                        <dt>Date</dt><dd>${r.dateLabel}</dd>
                        <dt>Time</dt><dd class="mono">${r.timeRange}</dd>
                        <dt>Resource</dt><dd>${r.resourceType.label} · <c:out value="${r.resourceLocation}"/></dd>
                        <dt>Purpose</dt><dd>${r.purpose.label}</dd>
                        <dt>Notes</dt><dd><c:out value="${empty r.notes ? '—' : r.notes}"/></dd>
                        <c:if test="${not empty r.statusReason}"><dt>Reason</dt><dd><c:out value="${r.statusReason}"/></dd></c:if>
                    </dl>
                </div>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="panel">
                <div class="panel-head"><h2>Approval history</h2></div>
                <div class="panel-body"><t:statusTimeline history="${history}"/></div>
            </section>
        </div>
    </div>

    <%@ include file="/WEB-INF/views/common/reason-modal.jspf" %>
</t:layout>
