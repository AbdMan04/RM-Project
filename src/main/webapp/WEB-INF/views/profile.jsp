<t:layout title="My profile" active="profile">
    <div class="page-head">
        <div>
            <p class="eyebrow">${user.role.label}</p>
            <h1>My profile</h1>
            <p>Your e-mail, university ID and role can only be changed by the system administrator.</p>
        </div>
    </div>

    <div class="row g-4">
        <div class="col-lg-7">
            <section class="panel">
                <div class="panel-head"><h2>Personal details</h2></div>
                <div class="panel-body">
                    <dl class="spec-list mb-4">
                        <dt>E-mail</dt><dd class="mono"><c:out value="${user.email}"/></dd>
                        <dt>University ID</dt><dd class="mono"><c:out value="${user.universityId}"/></dd>
                        <dt>Member since</dt><dd>${user.createdAtLabel}</dd>
                    </dl>
                    <form method="post" action="${ctx}/profile" class="row g-3">
                        <t:csrf/>
                        <input type="hidden" name="action" value="profile">
                        <div class="col-12">
                            <label class="form-label" for="fullName">Full name</label>
                            <input class="form-control" id="fullName" name="fullName" required maxlength="100"
                                   value="${fn:escapeXml(user.fullName)}" autocomplete="name">
                        </div>
                        <t:facultyDepartment faculties="${faculties}" facultyName="facultyId" departmentName="departmentId"
                                             facultyValue="${user.facultyId}" departmentValue="${user.departmentId}" required="true"/>
                        <div class="col-12"><button class="btn btn-primary" type="submit">Save changes</button></div>
                    </form>
                </div>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="panel">
                <div class="panel-head"><h2>Change password</h2></div>
                <div class="panel-body">
                    <form method="post" action="${ctx}/profile" class="vstack gap-3">
                        <t:csrf/>
                        <input type="hidden" name="action" value="password">
                        <div>
                            <label class="form-label" for="currentPassword">Current password</label>
                            <input class="form-control" type="password" id="currentPassword" name="currentPassword" required autocomplete="current-password">
                        </div>
                        <div>
                            <label class="form-label" for="newPassword">New password</label>
                            <input class="form-control" type="password" id="newPassword" name="newPassword" required minlength="8" maxlength="72" autocomplete="new-password">
                            <div class="form-text">At least 8 characters, with a letter and a digit.</div>
                        </div>
                        <div>
                            <label class="form-label" for="confirmPassword">Repeat new password</label>
                            <input class="form-control" type="password" id="confirmPassword" name="confirmPassword" required minlength="8" maxlength="72" autocomplete="new-password">
                        </div>
                        <div><button class="btn btn-outline-primary" type="submit">Change password</button></div>
                    </form>
                </div>
            </section>
        </div>
    </div>
</t:layout>
