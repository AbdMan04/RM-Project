<t:authLayout title="Create an account">
    <h2>Create an account</h2>
    <p class="lead-sm">For students and faculty members. Laboratory staff accounts are created by the system administrator.</p>

    <c:if test="${not empty errors}">
        <div class="alert alert-danger" role="alert">
            <p class="fw-semibold mb-1">Please fix the following:</p>
            <ul class="mb-0 ps-3"><c:forEach items="${errors}" var="e"><li><c:out value="${e}"/></li></c:forEach></ul>
        </div>
    </c:if>

    <form method="post" action="${ctx}/register" class="row g-3">
        <t:csrf/>
        <fieldset class="col-12">
            <legend class="form-label">I am a</legend>
            <div class="d-flex gap-4">
                <c:forEach items="${roles}" var="r" varStatus="st">
                    <div class="form-check">
                        <input class="form-check-input" type="radio" name="role" id="role-${r.name}" value="${r.name}" required
                            ${param.role == r.name or (empty param.role and st.first) ? 'checked' : ''}>
                        <label class="form-check-label" for="role-${r.name}">${r.label}</label>
                    </div>
                </c:forEach>
            </div>
        </fieldset>
        <div class="col-12">
            <label class="form-label" for="fullName">Full name</label>
            <input class="form-control" id="fullName" name="fullName" required maxlength="100" autocomplete="name"
                   value="${fn:escapeXml(param.fullName)}">
        </div>
        <div class="col-md-7">
            <label class="form-label" for="email">University e-mail</label>
            <input class="form-control" type="email" id="email" name="email" required maxlength="150" autocomplete="email"
                   value="${fn:escapeXml(param.email)}" aria-describedby="emailHelp">
            <c:if test="${not empty emailDomain}">
                <div class="form-text" id="emailHelp">Must end with <span class="mono">@${fn:escapeXml(emailDomain)}</span></div>
            </c:if>
        </div>
        <div class="col-md-5">
            <label class="form-label" for="universityId">University ID</label>
            <input class="form-control mono" id="universityId" name="universityId" required maxlength="20" pattern="[A-Za-z0-9\-]{4,20}"
                   value="${fn:escapeXml(param.universityId)}">
        </div>
        <t:facultyDepartment faculties="${faculties}" facultyName="facultyId" departmentName="departmentId"
                             facultyValue="${param.facultyId}" departmentValue="${param.departmentId}" required="true"/>
        <div class="col-md-6">
            <label class="form-label" for="password">Password</label>
            <input class="form-control" type="password" id="password" name="password" required minlength="8" maxlength="72"
                   autocomplete="new-password" aria-describedby="pwHelp">
            <div class="form-text" id="pwHelp">At least 8 characters, with a letter and a digit.</div>
        </div>
        <div class="col-md-6">
            <label class="form-label" for="confirmPassword">Repeat password</label>
            <input class="form-control" type="password" id="confirmPassword" name="confirmPassword" required minlength="8"
                   maxlength="72" autocomplete="new-password">
        </div>
        <div class="col-12">
            <button class="btn btn-primary btn-lg w-100" type="submit">Create account</button>
        </div>
    </form>
    <p class="mt-4 mb-0">Already registered? <a href="${ctx}/login">Sign in</a></p>
</t:authLayout>
