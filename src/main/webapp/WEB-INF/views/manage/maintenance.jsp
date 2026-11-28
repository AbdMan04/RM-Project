<t:layout title="Maintenance" active="maintenance">
    <div class="page-head">
        <div>
            <p class="eyebrow">${me.systemAdmin ? 'All departments' : fn:escapeXml(me.departmentName)}</p>
            <h1>Maintenance</h1>
            <p>During a maintenance window the resource cannot be reserved. It shows as "Under maintenance" while the work is in progress.</p>
        </div>
    </div>

    <div class="row g-4">
        <div class="col-lg-4">
            <section class="panel">
                <div class="panel-head"><h2>Schedule maintenance</h2></div>
                <div class="panel-body">
                    <form method="post" action="${ctx}/manage/maintenance/schedule" class="vstack gap-3">
                        <t:csrf/>
                        <div>
                            <label class="form-label" for="resourceId">Resource</label>
                            <select class="form-select" id="resourceId" name="resourceId" required>
                                <option value="">Choose a resource…</option>
                                <c:forEach items="${resources}" var="r">
                                    <option value="${r.id}" ${selectedResourceId == r.id ? 'selected' : ''}><c:out value="${r.name}"/></option>
                                </c:forEach>
                            </select>
                        </div>
                        <div>
                            <label class="form-label" for="start">Starts</label>
                            <input class="form-control" type="datetime-local" id="start" name="start" required value="${defaultStart}" min="${minStart}">
                        </div>
                        <div>
                            <label class="form-label" for="end">Ends</label>
                            <input class="form-control" type="datetime-local" id="end" name="end" required value="${defaultEnd}" min="${minStart}">
                        </div>
                        <div>
                            <label class="form-label" for="description">Work to be done</label>
                            <textarea class="form-control" id="description" name="description" rows="3" maxlength="500" required
                                      placeholder="e.g. Calibration and filter replacement"></textarea>
                        </div>
                        <div class="alert alert-warning small mb-0">Pending and approved reservations in this period are cancelled, and their owners see why.</div>
                        <button class="btn btn-warning" type="submit"><i class="bi bi-cone-striped"></i> Schedule maintenance</button>
                    </form>
                </div>
            </section>
        </div>
        <div class="col-lg-8">
            <section class="panel">
                <div class="panel-head"><h2>Maintenance windows</h2><span class="small text-muted mono">${windows.size()}</span></div>
                <c:choose>
                    <c:when test="${empty windows}">
                        <div class="empty-state"><i class="bi bi-wrench-adjustable"></i><h3>No maintenance scheduled</h3><p>Use the form to plan downtime for a resource.</p></div>
                    </c:when>
                    <c:otherwise>
                        <div class="table-panel">
                            <table class="table">
                                <thead><tr><th>Resource</th><th>Period</th><th>Status</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                                <tbody>
                                <c:forEach items="${windows}" var="m">
                                    <tr>
                                        <td><a class="cell-main" href="${ctx}/resources/view?id=${m.resourceId}"><c:out value="${m.resourceName}"/></a>
                                            <div class="cell-sub"><c:out value="${m.description}"/></div></td>
                                        <td class="small"><c:out value="${m.periodLabel}"/>
                                            <div class="cell-sub">by <c:out value="${empty m.scheduledByName ? '—' : m.scheduledByName}"/></div></td>
                                        <td><t:pill tone="${m.status.badge}" label="${m.status.label}"/></td>
                                        <td class="actions-cell">
                                            <c:if test="${m.active}">
                                                <form method="post" action="${ctx}/manage/maintenance/complete"><t:csrf/>
                                                    <input type="hidden" name="id" value="${m.id}">
                                                    <button class="btn btn-sm btn-outline-primary" type="submit">Mark done</button></form>
                                                <form method="post" action="${ctx}/manage/maintenance/cancel" data-confirm="Cancel this maintenance window?"><t:csrf/>
                                                    <input type="hidden" name="id" value="${m.id}">
                                                    <button class="btn btn-sm btn-outline-danger" type="submit">Cancel</button></form>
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
        </div>
    </div>
</t:layout>
