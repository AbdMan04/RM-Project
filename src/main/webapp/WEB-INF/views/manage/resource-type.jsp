<t:layout title="Add a resource" active="manage-resources">
    <a class="back-link" href="${ctx}/manage/resources"><i class="bi bi-arrow-left"></i> Manage resources</a>
    <div class="page-head">
        <div>
            <h1>What are you adding?</h1>
            <p>Each type has its own details. The type cannot be changed later.</p>
        </div>
    </div>
    <div class="type-choice">
        <c:forEach items="${types}" var="t">
            <a class="type-option" href="${ctx}/manage/resources/new?type=${t.name}">
                <i class="bi ${t.icon}" aria-hidden="true"></i>
                <strong>${t.label}</strong>
                <c:choose>
                    <c:when test="${t.name == 'LABORATORY'}"><span>Lab number, supervisor, workstations and supported activities.</span></c:when>
                    <c:when test="${t.name == 'COMPUTER_WORKSTATION'}"><span>Hardware specifications, installed software and operating system.</span></c:when>
                    <c:when test="${t.name == 'SCIENTIFIC_EQUIPMENT'}"><span>Model, serial number, usage instructions and required training.</span></c:when>
                    <c:otherwise><span>Room number, seating capacity and available facilities.</span></c:otherwise>
                </c:choose>
            </a>
        </c:forEach>
    </div>
</t:layout>
