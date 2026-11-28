<t:layout title="Find resources" active="resources">
    <div class="page-head">
        <div>
            <h1>Find resources</h1>
            <p>Combine any filters. Use "free between" to see only resources you can request for that time.</p>
        </div>
    </div>

    <c:forEach items="${criteria.errors}" var="e">
        <div class="alert alert-warning" role="status"><c:out value="${e}"/></div>
    </c:forEach>

    <div class="row g-4">
        <div class="col-lg-4 col-xl-3">
            <form method="get" action="${ctx}/resources" class="panel filter-panel" aria-label="Search filters">
                <div class="panel-body">
                    <div class="filter-section">
                        <label class="filter-section-title" for="q">Name</label>
                        <input class="form-control" id="q" name="q" value="${fn:escapeXml(criteria.name)}" placeholder="e.g. chemistry lab" maxlength="100">
                    </div>

                    <div class="filter-section">
                        <label class="filter-section-title" for="type">Type</label>
                        <select class="form-select" id="type" name="type">
                            <option value="">Any type</option>
                            <c:forEach items="${types}" var="t">
                                <option value="${t.name}" ${criteria.type == t ? 'selected' : ''}>${t.label}</option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-section">
                        <p class="filter-section-title">Faculty / department</p>
                        <div class="row g-2">
                            <t:facultyDepartment faculties="${faculties}" facultyName="facultyId" departmentName="departmentId"
                                                 facultyValue="${criteria.facultyId}" departmentValue="${criteria.departmentId}"
                                                 anyLabel="Any" colClass="col-12"/>
                        </div>
                    </div>

                    <div class="filter-section">
                        <label class="filter-section-title" for="location">Location</label>
                        <input class="form-control" id="location" name="location" value="${fn:escapeXml(criteria.location)}" placeholder="Building, floor or room" maxlength="100">
                    </div>

                    <div class="filter-section">
                        <label class="filter-section-title" for="status">Availability</label>
                        <select class="form-select" id="status" name="status">
                            <option value="">Any status</option>
                            <c:forEach items="${statuses}" var="s">
                                <option value="${s.name}" ${criteria.status == s ? 'selected' : ''}>${s.label}</option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-section">
                        <p class="filter-section-title">Free between</p>
                        <label class="visually-hidden" for="date">Date</label>
                        <input class="form-control mb-2" type="date" id="date" name="date" value="${criteria.dateValue}" min="${today}">
                        <div class="d-flex gap-2 align-items-center time-pair">
                            <label class="visually-hidden" for="start">From</label>
                            <input class="form-control" type="time" id="start" name="start" value="${criteria.startValue}">
                            <span class="text-muted">–</span>
                            <label class="visually-hidden" for="end">To</label>
                            <input class="form-control" type="time" id="end" name="end" value="${criteria.endValue}">
                        </div>
                    </div>

                    <div class="filter-section">
                        <label class="filter-section-title" for="minCapacity">Minimum capacity</label>
                        <input class="form-control" type="number" min="1" id="minCapacity" name="minCapacity" value="${criteria.minCapacity}" placeholder="People">
                    </div>

                    <div class="filter-section">
                        <label class="filter-section-title" for="spec">Specifications</label>
                        <input class="form-control" id="spec" name="spec" value="${fn:escapeXml(criteria.specification)}" placeholder="e.g. GPU, MATLAB, projector" maxlength="100">
                    </div>

                    <div class="d-flex gap-2 mt-4">
                        <button class="btn btn-primary flex-grow-1" type="submit">Apply filters</button>
                        <a class="btn btn-outline-secondary" href="${ctx}/resources">Clear</a>
                    </div>
                </div>
            </form>
        </div>

        <div class="col-lg-8 col-xl-9">
            <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-2">
                <span class="result-count">${resources.size()} ${resources.size() == 1 ? 'resource' : 'resources'}</span>
            </div>
            <c:if test="${not empty activeFilters}">
                <div class="chips" aria-label="Active filters">
                    <c:forEach items="${activeFilters}" var="f"><span class="chip"><c:out value="${f}"/></span></c:forEach>
                </div>
            </c:if>

            <c:choose>
                <c:when test="${empty resources}">
                    <div class="panel empty-state">
                        <i class="bi bi-search"></i>
                        <h3>No resources match these filters</h3>
                        <p>Remove a filter or try another time slot.</p>
                        <a class="btn btn-outline-primary" href="${ctx}/resources">Clear all filters</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="card-grid">
                        <c:forEach items="${resources}" var="r"><t:resourceCard resource="${r}"/></c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</t:layout>
