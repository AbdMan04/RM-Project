<t:layout title="Settings" active="settings">
    <div class="page-head">
        <div>
            <h1>System settings</h1>
            <p>These rules apply to every user and take effect immediately.</p>
        </div>
    </div>

    <form method="post" action="${ctx}/admin/settings" class="panel" style="max-width: 760px">
        <t:csrf/>
        <div class="panel-body vstack gap-4">
            <c:forEach items="${settings}" var="s">
                <div class="row g-2 align-items-center">
                    <div class="col-md-7">
                        <label class="form-label mb-0" for="${s.key}">${s.label}</label>
                        <div class="form-text mt-0"><c:out value="${s.description}"/></div>
                    </div>
                    <div class="col-md-5">
                        <c:choose>
                            <c:when test="${s.numeric}">
                                <input class="form-control mono" type="number" id="${s.key}" name="${s.key}" value="${fn:escapeXml(s.value)}"
                                       min="${s.min}" max="${s.max}" required>
                            </c:when>
                            <c:otherwise>
                                <input class="form-control" id="${s.key}" name="${s.key}" value="${fn:escapeXml(s.value)}" maxlength="${s.max}"
                                    ${s.key == 'system_name' ? 'required' : ''}>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </c:forEach>
        </div>
        <div class="panel-body border-top"><button class="btn btn-primary" type="submit">Save settings</button></div>
    </form>
</t:layout>
