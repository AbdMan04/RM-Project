<t:authLayout title="Sign in">
    <h2>Sign in</h2>
    <p class="lead-sm">Use your university e-mail address and password.</p>

    <c:if test="${not empty error}"><div class="alert alert-danger" role="alert"><c:out value="${error}"/></div></c:if>
    <c:if test="${not empty info}"><div class="alert alert-info" role="status"><c:out value="${info}"/></div></c:if>

    <form method="post" action="${ctx}/login" class="vstack gap-3">
        <t:csrf/>
        <input type="hidden" name="next" value="${fn:escapeXml(param.next)}">
        <div>
            <label class="form-label" for="email">University e-mail</label>
            <input class="form-control form-control-lg" type="email" id="email" name="email" required autocomplete="username"
                   value="${fn:escapeXml(email)}" autofocus>
        </div>
        <div>
            <label class="form-label" for="password">Password</label>
            <input class="form-control form-control-lg" type="password" id="password" name="password" required
                   autocomplete="current-password">
        </div>
        <button class="btn btn-primary btn-lg w-100" type="submit">Sign in</button>
    </form>

    <p class="mt-4 mb-0">No account yet? <a href="${ctx}/register">Create one</a></p>

    <div class="demo-accounts">
        <p class="mb-1"><strong>Sample accounts</strong> - password <code>Password@123</code></p>
        <ul class="list-unstyled mb-0 mono small">
            <li>admin@university.edu <span class="text-muted">· system admin</span></li>
            <li>labadmin.se@university.edu <span class="text-muted">· lab admin</span></li>
            <li>rana.saleh@university.edu <span class="text-muted">· faculty</span></li>
            <li>omar.khalil@university.edu <span class="text-muted">· student</span></li>
        </ul>
    </div>
</t:authLayout>
