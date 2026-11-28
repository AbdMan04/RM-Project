<t:layout title="Training authorizations" active="authorizations">
    <div class="page-head">
        <div>
            <h1>Training authorizations</h1>
            <p>Equipment that requires training is hidden from students until you authorize them here. Faculty members can always see it.</p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty equipment}">
            <div class="panel empty-state">
                <i class="bi bi-patch-check"></i>
                <h3>No equipment requires an authorization</h3>
                <p>Tick "Students need an authorization" when you add or edit scientific equipment.</p>
                <a class="btn btn-outline-primary" href="${ctx}/manage/resources?type=SCIENTIFIC_EQUIPMENT">Open scientific equipment</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row g-4">
                <div class="col-lg-4">
                    <nav class="panel" aria-label="Equipment">
                        <div class="panel-head"><h2>Equipment</h2></div>
                        <div class="list-group list-group-flush">
                            <c:forEach items="${equipment}" var="e">
                                <a class="list-group-item list-group-item-action ${selected.id == e.id ? 'active' : ''}"
                                   href="${ctx}/manage/authorizations?resourceId=${e.id}" ${selected.id == e.id ? 'aria-current="true"' : ''}>
                                    <span class="d-block fw-semibold"><c:out value="${e.name}"/></span>
                                    <span class="small mono"><c:out value="${e.assetCode}"/></span>
                                </a>
                            </c:forEach>
                        </div>
                    </nav>
                </div>
                <div class="col-lg-8">
                    <section class="panel">
                        <div class="panel-head"><h2><c:out value="${selected.name}"/></h2></div>
                        <div class="panel-body">
                            <p class="small text-muted mb-1">Required training</p>
                            <p><c:out value="${empty selected.requiredTraining ? '—' : selected.requiredTraining}"/></p>
                            <form method="post" action="${ctx}/manage/authorizations/grant" class="row g-2 align-items-end">
                                <t:csrf/>
                                <input type="hidden" name="resourceId" value="${selected.id}">
                                <div class="col-sm-8">
                                    <label class="form-label" for="identifier">Student e-mail or university ID</label>
                                    <input class="form-control" id="identifier" name="identifier" required maxlength="150" placeholder="e.g. 20210003">
                                </div>
                                <div class="col-sm-4"><button class="btn btn-primary w-100" type="submit">Authorize student</button></div>
                            </form>
                        </div>
                        <c:choose>
                            <c:when test="${empty authorizations}"><div class="panel-body border-top text-muted">No students are authorized yet.</div></c:when>
                            <c:otherwise>
                                <div class="table-panel border-top">
                                    <table class="table">
                                        <thead><tr><th>Student</th><th>University ID</th><th>Authorized</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                                        <tbody>
                                        <c:forEach items="${authorizations}" var="a">
                                            <tr>
                                                <td><span class="cell-main"><c:out value="${a.userFullName}"/></span><div class="cell-sub"><c:out value="${a.userEmail}"/></div></td>
                                                <td class="mono"><c:out value="${a.universityId}"/></td>
                                                <td class="small">${a.grantedAtLabel}<div class="cell-sub">by <c:out value="${empty a.grantedByName ? '—' : a.grantedByName}"/></div></td>
                                                <td class="actions-cell">
                                                    <form method="post" action="${ctx}/manage/authorizations/revoke" data-confirm="Remove this authorization? The student will no longer see the equipment.">
                                                        <t:csrf/>
                                                        <input type="hidden" name="resourceId" value="${selected.id}"><input type="hidden" name="userId" value="${a.userId}">
                                                        <button class="btn btn-sm btn-outline-danger" type="submit">Remove</button>
                                                    </form>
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
        </c:otherwise>
    </c:choose>
</t:layout>
