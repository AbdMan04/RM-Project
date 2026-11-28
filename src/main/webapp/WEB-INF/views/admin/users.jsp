<t:layout title="Users" active="users">
    <div class="page-head">
        <div>
            <h1>Users</h1>
            <p>Blocked users are signed out at once and cannot sign in until they are unblocked.</p>
        </div>
        <div class="page-actions"><a class="btn btn-primary" href="${ctx}/admin/users/new"><i class="bi bi-person-plus"></i> Add a user</a></div>
    </div>

    <div class="stats">
        <c:forEach items="${roleCounts}" var="e">
            <a class="stat" href="${ctx}/admin/users?role=${e.key.name}">
                <div class="stat-label">${e.key.label}</div>
                <div class="stat-value">${e.value}</div>
            </a>
        </c:forEach>
    </div>

    <form method="get" action="${ctx}/admin/users" class="panel mb-3">
        <div class="panel-body row g-2 align-items-end">
            <div class="col-md-5">
                <label class="form-label" for="q">Search</label>
                <input class="form-control" id="q" name="q" value="${fn:escapeXml(param.q)}" placeholder="Name, e-mail or university ID">
            </div>
            <div class="col-md-3">
                <label class="form-label" for="role">Role</label>
                <select class="form-select" id="role" name="role">
                    <option value="">Any role</option>
                    <c:forEach items="${roles}" var="r"><option value="${r.name}" ${param.role == r.name ? 'selected' : ''}>${r.label}</option></c:forEach>
                </select>
            </div>
            <div class="col-md-2">
                <label class="form-label" for="status">Account</label>
                <select class="form-select" id="status" name="status">
                    <option value="">Any</option>
                    <c:forEach items="${userStatuses}" var="s"><option value="${s.name}" ${param.status == s.name ? 'selected' : ''}>${s.label}</option></c:forEach>
                </select>
            </div>
            <div class="col-md-2 d-flex gap-2">
                <button class="btn btn-dark flex-grow-1" type="submit">Filter</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/users" aria-label="Clear filters"><i class="bi bi-x-lg"></i></a>
            </div>
        </div>
    </form>

    <section class="panel">
        <c:choose>
            <c:when test="${empty users}"><div class="empty-state"><i class="bi bi-people"></i><h3>No users match</h3><p>Change the search or filters.</p></div></c:when>
            <c:otherwise>
                <div class="table-panel">
                    <table class="table">
                        <thead><tr><th>Name</th><th>University ID</th><th>Role</th><th>Department</th><th>Account</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                        <tbody>
                        <c:forEach items="${users}" var="u">
                            <tr>
                                <td><span class="cell-main"><c:out value="${u.fullName}"/></span><div class="cell-sub"><c:out value="${u.email}"/></div></td>
                                <td class="mono"><c:out value="${u.universityId}"/></td>
                                <td>${u.role.label}</td>
                                <td><c:out value="${u.departmentName}"/><div class="cell-sub"><c:out value="${u.facultyName}"/></div></td>
                                <td><t:pill tone="${u.status.badge}" label="${u.status.label}"/></td>
                                <td class="actions-cell">
                                    <a class="btn btn-sm btn-outline-secondary" href="${ctx}/admin/users/edit?id=${u.id}">Edit</a>
                                    <c:if test="${u.id != me.id}">
                                        <form method="post" action="${ctx}/admin/users/${u.blocked ? 'unblock' : 'block'}"
                                              ${u.blocked ? '' : 'data-confirm="Block this account? The user is signed out immediately."'}>
                                            <t:csrf/>
                                            <input type="hidden" name="id" value="${u.id}">
                                            <input type="hidden" name="returnTo" value="${fn:escapeXml(currentUrl)}">
                                            <button class="btn btn-sm ${u.blocked ? 'btn-outline-primary' : 'btn-outline-secondary'}" type="submit">${u.blocked ? 'Unblock' : 'Block'}</button>
                                        </form>
                                        <form method="post" action="${ctx}/admin/users/delete"
                                              data-confirm="Delete ${fn:escapeXml(u.fullName)} and all of their reservations? This cannot be undone.">
                                            <t:csrf/>
                                            <input type="hidden" name="id" value="${u.id}">
                                            <input type="hidden" name="returnTo" value="${fn:escapeXml(currentUrl)}">
                                            <button class="btn btn-sm btn-outline-danger" type="submit" aria-label="Delete ${fn:escapeXml(u.fullName)}"><i class="bi bi-trash"></i></button>
                                        </form>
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
</t:layout>
