<c:set var="editing" value="${not empty editUser}"/>
<t:layout title="${editing ? 'Edit user' : 'Add a user'}" active="users">
    <a class="back-link" href="${ctx}/admin/users"><i class="bi bi-arrow-left"></i> Users</a>
    <div class="page-head">
        <div>
            <h1>${editing ? 'Edit user' : 'Add a user'}</h1>
            <p>${editing ? 'Leave the password empty to keep the current one.' : 'Use this to create laboratory administrator and system administrator accounts.'}</p>
        </div>
    </div>

    <c:if test="${not empty errors}">
        <div class="alert alert-danger" role="alert">
            <ul class="mb-0 ps-3"><c:forEach items="${errors}" var="e"><li><c:out value="${e}"/></li></c:forEach></ul>
        </div>
    </c:if>

    <form method="post" action="${ctx}/admin/users/${editing ? 'edit' : 'new'}" class="panel">
        <t:csrf/>
        <c:if test="${editing}"><input type="hidden" name="id" value="${editUser.id}"></c:if>
        <div class="panel-body row g-3">
            <div class="col-md-6">
                <label class="form-label" for="fullName">Full name</label>
                <input class="form-control" id="fullName" name="fullName" required maxlength="100" value="${fn:escapeXml(form.fullName)}">
            </div>
            <div class="col-md-6">
                <label class="form-label" for="email">E-mail</label>
                <input class="form-control" type="email" id="email" name="email" required maxlength="150" value="${fn:escapeXml(form.email)}">
            </div>
            <div class="col-md-6">
                <label class="form-label" for="universityId">University ID</label>
                <input class="form-control mono" id="universityId" name="universityId" required maxlength="20" value="${fn:escapeXml(form.universityId)}">
            </div>
            <div class="col-md-6">
                <label class="form-label" for="role">Role</label>
                <select class="form-select" id="role" name="role" required aria-describedby="roleHelp">
                    <c:forEach items="${roles}" var="r"><option value="${r.name}" ${form.role == r.name ? 'selected' : ''}>${r.label}</option></c:forEach>
                </select>
                <div class="form-text" id="roleHelp">Laboratory administrators manage the resources of their department.</div>
            </div>
            <t:facultyDepartment faculties="${faculties}" facultyName="facultyId" departmentName="departmentId"
                                 facultyValue="${form.facultyId}" departmentValue="${form.departmentId}" required="true"/>
            <div class="col-md-6">
                <label class="form-label" for="password">${editing ? 'New password' : 'Password'}</label>
                <input class="form-control" type="password" id="password" name="password" ${editing ? '' : 'required'} minlength="8" maxlength="72" autocomplete="new-password">
                <div class="form-text">At least 8 characters, with a letter and a digit.</div>
            </div>
        </div>
        <div class="panel-body border-top d-flex gap-2">
            <button class="btn btn-primary" type="submit">${editing ? 'Save changes' : 'Create account'}</button>
            <a class="btn btn-outline-secondary" href="${ctx}/admin/users">Cancel</a>
        </div>
    </form>
</t:layout>
