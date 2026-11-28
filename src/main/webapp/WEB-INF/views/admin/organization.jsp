<t:layout title="Faculties & departments" active="organization">
    <div class="page-head">
        <div>
            <h1>Faculties &amp; departments</h1>
            <p>A department can only be deleted when no users or resources belong to it, and a faculty only when it has no departments.</p>
        </div>
    </div>

    <section class="panel mb-4">
        <div class="panel-body">
            <form method="post" action="${ctx}/admin/organization/faculty-add" class="row g-2 align-items-end">
                <t:csrf/>
                <div class="col-md-8">
                    <label class="form-label" for="newFaculty">New faculty</label>
                    <input class="form-control" id="newFaculty" name="name" required maxlength="120" placeholder="e.g. Faculty of Pharmacy">
                </div>
                <div class="col-md-4"><button class="btn btn-primary w-100" type="submit">Add faculty</button></div>
            </form>
        </div>
    </section>

    <c:forEach items="${faculties}" var="f">
        <section class="panel">
            <div class="panel-head flex-wrap">
                <form method="post" action="${ctx}/admin/organization/faculty-update" class="d-flex gap-2 flex-grow-1" style="max-width: 520px">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${f.id}">
                    <label class="visually-hidden" for="faculty-${f.id}">Faculty name</label>
                    <input class="form-control fw-semibold" id="faculty-${f.id}" name="name" value="${fn:escapeXml(f.name)}" required maxlength="120">
                    <button class="btn btn-outline-secondary" type="submit">Rename</button>
                </form>
                <form method="post" action="${ctx}/admin/organization/faculty-delete" data-confirm="Delete this faculty?">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${f.id}">
                    <button class="btn btn-sm btn-outline-danger" type="submit" ${empty f.departments ? '' : 'disabled title="Delete its departments first"'}>Delete faculty</button>
                </form>
            </div>
            <div class="table-panel">
                <table class="table">
                    <thead><tr><th>Department</th><th class="text-end">Users</th><th class="text-end">Resources</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                    <tbody>
                    <c:forEach items="${f.departments}" var="d">
                        <tr>
                            <td>
                                <form method="post" action="${ctx}/admin/organization/department-update" class="d-flex gap-2" id="dept-form-${d.id}">
                                    <t:csrf/>
                                    <input type="hidden" name="id" value="${d.id}">
                                    <input type="hidden" name="facultyId" value="${f.id}">
                                    <label class="visually-hidden" for="dept-${d.id}">Department name</label>
                                    <input class="form-control form-control-sm" id="dept-${d.id}" name="name" value="${fn:escapeXml(d.name)}" required maxlength="120">
                                    <button class="btn btn-sm btn-outline-secondary" type="submit">Rename</button>
                                </form>
                            </td>
                            <td class="mono text-end">${d.userCount}</td>
                            <td class="mono text-end">${d.resourceCount}</td>
                            <td class="actions-cell">
                                <form method="post" action="${ctx}/admin/organization/department-delete" data-confirm="Delete this department?">
                                    <t:csrf/>
                                    <input type="hidden" name="id" value="${d.id}">
                                    <button class="btn btn-sm btn-outline-danger" type="submit"
                                        ${d.userCount + d.resourceCount > 0 ? 'disabled title="Move its users and resources first"' : ''}>Delete</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <tr>
                        <td colspan="4">
                            <form method="post" action="${ctx}/admin/organization/department-add" class="d-flex gap-2">
                                <t:csrf/>
                                <input type="hidden" name="facultyId" value="${f.id}">
                                <label class="visually-hidden" for="new-dept-${f.id}">New department</label>
                                <input class="form-control form-control-sm" id="new-dept-${f.id}" name="name" required maxlength="120" placeholder="New department name">
                                <button class="btn btn-sm btn-primary text-nowrap" type="submit">Add department</button>
                            </form>
                        </td>
                    </tr>
                    </tbody>
                </table>
            </div>
        </section>
    </c:forEach>
</t:layout>
