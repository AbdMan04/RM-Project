<t:layout title="Dashboard" active="dashboard">
    <div class="page-head">
        <div>
            <p class="eyebrow">${me.role.label}<c:if test="${not me.systemAdmin}"> · <c:out value="${me.departmentName}"/></c:if></p>
            <h1>Hello, <c:out value="${me.firstName}"/></h1>
        </div>
        <div class="page-actions">
            <c:choose>
                <c:when test="${me.canReserve}">
                    <a class="btn btn-primary" href="${ctx}/resources"><i class="bi bi-search"></i> Find a resource</a>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-primary" href="${ctx}/manage/resources/new"><i class="bi bi-plus-lg"></i> Add a resource</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:choose>
        <%-- ============================================== students & faculty --%>
        <c:when test="${me.canReserve}">
            <div class="stats">
                <a class="stat stat-caution" href="${ctx}/reservations">
                    <div class="stat-label">Waiting for approval</div>
                    <div class="stat-value">${pendingCount}</div>
                </a>
                <a class="stat stat-teal" href="${ctx}/reservations">
                    <div class="stat-label">Approved, upcoming</div>
                    <div class="stat-value">${approvedUpcomingCount}</div>
                </a>
                <a class="stat" href="${ctx}/reservations">
                    <div class="stat-label">All my reservations</div>
                    <div class="stat-value">${totalCount}</div>
                </a>
            </div>

            <div class="row g-4">
                <div class="col-lg-7">
                    <section class="panel">
                        <div class="panel-head"><h2>Coming up</h2><a href="${ctx}/reservations" class="small">All reservations</a></div>
                        <c:choose>
                            <c:when test="${empty upcoming}">
                                <div class="empty-state">
                                    <i class="bi bi-calendar2-plus"></i>
                                    <h3>No upcoming reservations</h3>
                                    <p>Search for a lab, workstation, instrument or room and request a time slot.</p>
                                    <a class="btn btn-outline-primary" href="${ctx}/resources">Find a resource</a>
                                </div>
                            </c:when>
                            <c:otherwise>
                                <div class="table-panel">
                                    <table class="table">
                                        <thead><tr><th>Resource</th><th>When</th><th>Status</th></tr></thead>
                                        <tbody>
                                        <c:forEach items="${upcoming}" var="r">
                                            <tr>
                                                <td><a class="cell-main" href="${ctx}/reservations/view?id=${r.id}"><c:out value="${r.resourceName}"/></a>
                                                    <div class="cell-sub"><c:out value="${r.resourceLocation}"/></div></td>
                                                <td><div>${r.dateLabel}</div><div class="cell-sub mono">${r.timeRange}</div></td>
                                                <td><t:pill tone="${r.status.badge}" label="${r.status.label}"/></td>
                                            </tr>
                                        </c:forEach>
                                        </tbody>
                                    </table>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </section>
                </div>
                <div class="col-lg-5">
                    <section class="panel">
                        <div class="panel-head"><h2>Latest decisions</h2></div>
                        <div class="panel-body">
                            <c:choose>
                                <c:when test="${empty recentDecisions}">
                                    <p class="text-muted mb-0">Approvals and rejections of your requests will appear here.</p>
                                </c:when>
                                <c:otherwise>
                                    <ul class="list-unstyled mb-0 vstack gap-3">
                                        <c:forEach items="${recentDecisions}" var="r">
                                            <li>
                                                <div class="d-flex justify-content-between gap-2">
                                                    <a href="${ctx}/reservations/view?id=${r.id}" class="fw-semibold"><c:out value="${r.resourceName}"/></a>
                                                    <t:pill tone="${r.status.badge}" label="${r.status.label}"/>
                                                </div>
                                                <div class="small text-muted">${r.dateLabel} · <span class="mono">${r.timeRange}</span></div>
                                                <c:if test="${not empty r.statusReason}"><div class="small mt-1"><c:out value="${r.statusReason}"/></div></c:if>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </section>
                </div>
            </div>
        </c:when>

        <%-- ============================================== administrators --%>
        <c:otherwise>
            <div class="stats">
                <a class="stat stat-caution" href="${ctx}/manage/reservations">
                    <div class="stat-label">Requests to review</div>
                    <div class="stat-value">${pendingCount}</div>
                </a>
                <a class="stat" href="${ctx}/manage/resources">
                    <div class="stat-label">${me.systemAdmin ? 'Resources' : 'Resources you manage'}</div>
                    <div class="stat-value">${resourceCount}</div>
                </a>
                <a class="stat" href="${ctx}/manage/maintenance">
                    <div class="stat-label">Open maintenance</div>
                    <div class="stat-value">${activeMaintenanceCount}</div>
                </a>
                <c:if test="${me.systemAdmin}">
                    <a class="stat" href="${ctx}/admin/users">
                        <div class="stat-label">Users</div>
                        <div class="stat-value">${userTotal}</div>
                        <div class="stat-note">${blockedCount} blocked</div>
                    </a>
                </c:if>
            </div>

            <div class="row g-4">
                <div class="col-lg-7">
                    <section class="panel">
                        <div class="panel-head"><h2>Waiting for a decision</h2><a class="small" href="${ctx}/manage/reservations">Open the queue</a></div>
                        <c:choose>
                            <c:when test="${empty pendingPreview}">
                                <div class="empty-state"><i class="bi bi-check2-circle"></i><h3>All caught up</h3><p>There are no pending requests.</p></div>
                            </c:when>
                            <c:otherwise>
                                <div class="table-panel">
                                    <table class="table">
                                        <thead><tr><th>Requested by</th><th>Resource</th><th>When</th></tr></thead>
                                        <tbody>
                                        <c:forEach items="${pendingPreview}" var="r">
                                            <tr>
                                                <td><a class="cell-main" href="${ctx}/manage/reservations/view?id=${r.id}"><c:out value="${r.userFullName}"/></a>
                                                    <div class="cell-sub">${r.userRole.label} · ${r.purpose.label}</div></td>
                                                <td><c:out value="${r.resourceName}"/></td>
                                                <td><div>${r.dateLabel}</div><div class="cell-sub mono">${r.timeRange}</div></td>
                                            </tr>
                                        </c:forEach>
                                        </tbody>
                                    </table>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </section>
                </div>
                <div class="col-lg-5">
                    <section class="panel">
                        <div class="panel-head"><h2>Today</h2><span class="small text-muted mono">${todayApproved.size()} approved</span></div>
                        <div class="panel-body">
                            <c:choose>
                                <c:when test="${empty todayApproved}"><p class="text-muted mb-0">No approved reservations today.</p></c:when>
                                <c:otherwise>
                                    <ul class="list-unstyled mb-0 vstack gap-2">
                                        <c:forEach items="${todayApproved}" var="r">
                                            <li class="d-flex gap-3">
                                                <span class="mono small text-muted" style="min-width: 6.5rem">${r.timeRange}</span>
                                                <span><a href="${ctx}/manage/reservations/view?id=${r.id}"><c:out value="${r.resourceName}"/></a>
                                                    <span class="small text-muted d-block"><c:out value="${r.userFullName}"/></span></span>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </section>
                    <section class="panel">
                        <div class="panel-head"><h2>All reservations by status</h2></div>
                        <div class="panel-body">
                            <dl class="spec-list">
                                <c:forEach items="${statusCounts}" var="e">
                                    <dt><t:pill tone="${e.key.badge}" label="${e.key.label}"/></dt>
                                    <dd class="mono text-end">${e.value}</dd>
                                </c:forEach>
                            </dl>
                        </div>
                    </section>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
