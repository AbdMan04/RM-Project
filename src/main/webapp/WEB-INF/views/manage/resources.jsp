<t:layout title="Manage resources" active="manage-resources">
    <div class="page-head">
        <div>
            <p class="eyebrow">${me.systemAdmin ? 'All departments' : fn:escapeXml(me.departmentName)}</p>
            <h1>Manage resources</h1>
            <p>Create, edit, activate or deactivate resources, and open their reservation history.</p>
        </div>
        <div class="page-actions"><a class="btn btn-primary" href="${ctx}/manage/resources/new"><i class="bi bi-plus-lg"></i> Add a resource</a></div>
    </div>

    <form method="get" action="${ctx}/manage/resources" class="panel mb-3">
        <div class="panel-body row g-2 align-items-end">
            <div class="col-md-4">
                <label class="form-label" for="q">Name</label>
                <input class="form-control" id="q" name="q" value="${fn:escapeXml(criteria.name)}" placeholder="Search by name">
            </div>
            <div class="col-md-3">
                <label class="form-label" for="type">Type</label>
                <select class="form-select" id="type" name="type">
                    <option value="">Any type</option>
                    <c:forEach items="${types}" var="t"><option value="${t.name}" ${criteria.type == t ? 'selected' : ''}>${t.label}</option></c:forEach>
                </select>
            </div>
            <div class="col-md-3">
                <label class="form-label" for="status">Status</label>
                <select class="form-select" id="status" name="status">
                    <option value="">Any status</option>
                    <c:forEach items="${statuses}" var="s"><option value="${s.name}" ${criteria.status == s ? 'selected' : ''}>${s.label}</option></c:forEach>
                </select>
            </div>
            <div class="col-md-2 d-flex gap-2">
                <button class="btn btn-dark flex-grow-1" type="submit">Filter</button>
                <a class="btn btn-outline-secondary" href="${ctx}/manage/resources" aria-label="Clear filters"><i class="bi bi-x-lg"></i></a>
            </div>
        </div>
    </form>

    <section class="panel">
        <c:choose>
            <c:when test="${empty resources}">
                <div class="empty-state">
                    <i class="bi bi-box-seam"></i>
                    <h3>No resources found</h3>
                    <p>Add the first laboratory, workstation, instrument or meeting room.</p>
                    <a class="btn btn-outline-primary" href="${ctx}/manage/resources/new">Add a resource</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Resource</th><th>Type</th><th>Department</th><th>Hours</th><th>Status</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                        <tbody>
                        <c:forEach items="${resources}" var="r">
                            <tr>
                                <td><a class="cell-main" href="${ctx}/resources/view?id=${r.id}"><c:out value="${r.name}"/></a>
                                    <div class="cell-sub mono"><c:out value="${r.assetCode}"/></div></td>
                                <td><i class="bi ${r.type.icon} text-muted"></i> ${r.type.label}</td>
                                <td><c:out value="${r.departmentName}"/></td>
                                <td class="mono small">${r.operatingHours}</td>
                                <td><t:pill tone="${r.status.badge}" label="${r.status.label}"/></td>
                                <td class="actions-cell">
                                    <a class="btn btn-sm btn-outline-secondary" href="${ctx}/manage/resources/edit?id=${r.id}">Edit</a>
                                    <a class="btn btn-sm btn-outline-secondary" href="${ctx}/manage/resources/history?id=${r.id}">History</a>
                                    <c:choose>
                                        <c:when test="${r.status.name == 'INACTIVE'}">
                                            <form method="post" action="${ctx}/manage/resources/status"><t:csrf/>
                                                <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="status" value="AVAILABLE">
                                                <input type="hidden" name="returnTo" value="/manage/resources">
                                                <button class="btn btn-sm btn-outline-primary" type="submit">Activate</button></form>
                                        </c:when>
                                        <c:otherwise>
                                            <form method="post" action="${ctx}/manage/resources/status"><t:csrf/>
                                                <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="status" value="INACTIVE">
                                                <input type="hidden" name="returnTo" value="/manage/resources">
                                                <button class="btn btn-sm btn-outline-secondary" type="submit">Deactivate</button></form>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</t:layout>
