<c:set var="r" value="${resource}"/>
<t:layout title="${r.name}" active="${canManage ? 'manage-resources' : 'resources'}">
    <a class="back-link" href="${ctx}/${canManage ? 'manage/resources' : 'resources'}"><i class="bi bi-arrow-left"></i> ${canManage ? 'All managed resources' : 'Back to search'}</a>

    <div class="page-head">
        <div>
            <p class="eyebrow"><span class="mono"><c:out value="${r.assetCode}"/></span> · ${r.type.label}</p>
            <h1><c:out value="${r.name}"/></h1>
            <p class="d-flex flex-wrap align-items-center gap-2 mb-0">
                <t:pill tone="${r.status.badge}" label="${r.status.label}"/>
                <span><i class="bi bi-geo-alt"></i> <c:out value="${r.location}"/></span>
            </p>
        </div>
        <c:if test="${canManage}">
            <div class="page-actions">
                <a class="btn btn-outline-secondary" href="${ctx}/manage/resources/edit?id=${r.id}"><i class="bi bi-pencil"></i> Edit</a>
                <a class="btn btn-outline-secondary" href="${ctx}/manage/resources/history?id=${r.id}"><i class="bi bi-clock-history"></i> Reservation history</a>
                <a class="btn btn-outline-secondary" href="${ctx}/manage/maintenance?resourceId=${r.id}"><i class="bi bi-wrench-adjustable"></i> Schedule maintenance</a>
            </div>
        </c:if>
    </div>

    <c:if test="${canManage}">
        <section class="panel mb-4">
            <div class="panel-body d-flex flex-wrap align-items-center gap-3">
                <form method="post" action="${ctx}/manage/resources/status" class="d-flex flex-wrap align-items-center gap-2">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <input type="hidden" name="returnTo" value="/resources/view?id=${r.id}">
                    <label class="form-label mb-0" for="statusSelect">Availability</label>
                    <select class="form-select form-select-sm w-auto" id="statusSelect" name="status">
                        <c:forEach items="${manualStatuses}" var="s">
                            <option value="${s.name}" ${r.status == s ? 'selected' : ''}>${s.label}</option>
                        </c:forEach>
                    </select>
                    <button class="btn btn-sm btn-dark" type="submit">Change status</button>
                </form>
                <span class="text-muted small">"Under maintenance" is set automatically by the maintenance schedule.</span>
                <form method="post" action="${ctx}/manage/resources/delete" class="ms-auto"
                      data-confirm="Delete &quot;${fn:escapeXml(r.name)}&quot; and its reservation history? This cannot be undone.">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <input type="hidden" name="returnTo" value="/resources/view?id=${r.id}">
                    <button class="btn btn-sm btn-outline-danger" type="submit"><i class="bi bi-trash"></i> Delete resource</button>
                </form>
            </div>
        </section>
    </c:if>

    <div class="row g-4">
        <div class="col-lg-7">
            <t:resourceThumb resource="${r}" size="hero"/>
            <c:if test="${not empty r.description}">
                <p class="mt-3 mb-0" style="white-space: pre-line"><c:out value="${r.description}"/></p>
            </c:if>

            <section class="panel mt-4">
                <div class="panel-head"><h2>Details</h2></div>
                <div class="panel-body">
                    <dl class="spec-list">
                        <dt>Type</dt><dd>${r.type.label}</dd>
                        <dt>Faculty / department</dt><dd><c:out value="${r.facultyName}"/> · <c:out value="${r.departmentName}"/></dd>
                        <dt>Category</dt><dd><c:out value="${empty r.categoryName ? '—' : r.categoryName}"/></dd>
                        <dt>Location</dt><dd><c:out value="${r.location}"/></dd>
                        <dt>Capacity</dt><dd class="mono">${empty r.capacity ? '—' : r.capacity}</dd>
                        <dt>Operating hours</dt><dd class="mono">${r.operatingHours} daily</dd>
                        <dt>Who can reserve</dt>
                        <dd>${r.accessLevel.label}<c:if test="${r.ownDepartmentOnly}">, <c:out value="${r.departmentName}"/> only</c:if></dd>
                        <c:forEach items="${r.specificAttributes}" var="a">
                            <dt><c:out value="${a.key}"/></dt><dd><c:out value="${empty a.value ? '—' : a.value}"/></dd>
                        </c:forEach>
                    </dl>
                </div>
            </section>
        </div>

        <div class="col-lg-5">
            <section class="panel" id="book">
                <div class="panel-head"><h2>${me.canReserve ? 'Request a reservation' : 'Bookings by day'}</h2></div>
                <div class="panel-body">
                    <form method="post" action="${ctx}/reservations/create" class="vstack gap-3" id="booking-form">
                        <t:csrf/>
                        <input type="hidden" name="resourceId" value="${r.id}">
                        <div>
                            <label class="form-label" for="date">Date</label>
                            <input class="form-control" type="date" id="date" name="date" required value="${selectedDate}"
                                   min="${today}" max="${maxDate}" data-reload-date>
                        </div>

                        <div class="rail-wrap">
                            <div class="rail" id="day-rail" data-open="${r.openTime}" data-close="${r.closeTime}" data-date="${selectedDate}"
                                 data-start-input="start" data-end-input="end" data-hint="slot-hint"
                                 role="img" aria-label="Day overview for ${selectedDateLabel}: operating hours ${r.operatingHours}">
                                <c:forEach items="${takenSlots}" var="s">
                                    <div class="rail-block ${s.status.name == 'APPROVED' ? 'rail-approved' : 'rail-pending'}"
                                         data-start="${s.startTime}" data-end="${s.endTime}" title="${s.timeRange} · ${s.status.label}">
                                        <span>${s.status.name == 'APPROVED' ? 'Booked' : 'Pending'}</span></div>
                                </c:forEach>
                                <c:forEach items="${maintenance}" var="m">
                                    <div class="rail-block rail-maintenance" hidden data-start-dt="${m.startDateTime}" data-end-dt="${m.endDateTime}"
                                         title="Maintenance: ${fn:escapeXml(m.periodLabel)}"></div>
                                </c:forEach>
                            </div>
                            <div class="rail-scale mono" data-rail-scale="day-rail"><span>${r.openTimeLabel}</span><span>${r.closeTimeLabel}</span></div>
                            <div class="rail-legend">
                                <span><i class="k-approved"></i>Booked</span>
                                <span><i class="k-pending"></i>Pending approval</span>
                                <span><i class="k-maintenance"></i>Maintenance</span>
                                <c:if test="${me.canReserve}"><span><i class="k-selection"></i>Your request</span></c:if>
                            </div>
                        </div>

                        <c:choose>
                            <c:when test="${empty takenSlots}"><p class="small text-muted mb-0">Nothing is booked on ${selectedDateLabel}.</p></c:when>
                            <c:otherwise>
                                <div class="small">
                                    <span class="text-muted">Taken on ${selectedDateLabel}:</span>
                                    <c:forEach items="${takenSlots}" var="s" varStatus="st">
                                        <span class="mono">${s.timeRange}</span> (${fn:toLowerCase(s.status.label)})${st.last ? '' : ', '}
                                    </c:forEach>
                                </div>
                            </c:otherwise>
                        </c:choose>

                        <c:choose>
                            <c:when test="${not me.canReserve}">
                                <p class="text-muted small mb-0">Only students and faculty members can request reservations.</p>
                            </c:when>
                            <c:when test="${not r.bookable}">
                                <div class="alert alert-warning mb-0">This resource is ${fn:toLowerCase(r.status.label)} and is not accepting requests.</div>
                            </c:when>
                            <c:otherwise>
                                <div class="row g-2">
                                    <div class="col-6">
                                        <label class="form-label" for="start">Start</label>
                                        <input class="form-control" type="time" id="start" name="start" required step="900"
                                               min="${r.openTimeLabel}" max="${r.closeTimeLabel}" value="${fn:escapeXml(param.start)}">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="end">End</label>
                                        <input class="form-control" type="time" id="end" name="end" required step="900"
                                               min="${r.openTimeLabel}" max="${r.closeTimeLabel}" value="${fn:escapeXml(param.end)}">
                                    </div>
                                </div>
                                <p class="slot-hint mb-0" id="slot-hint" aria-live="polite"></p>
                                <div>
                                    <label class="form-label" for="purpose">Purpose</label>
                                    <select class="form-select" id="purpose" name="purpose" required>
                                        <c:forEach items="${purposes}" var="p">
                                            <option value="${p.name}" ${param.purpose == p.name ? 'selected' : ''}>${p.label}</option>
                                        </c:forEach>
                                    </select>
                                </div>
                                <div>
                                    <label class="form-label" for="notes">Notes for the lab staff <span class="text-muted fw-normal">(optional)</span></label>
                                    <textarea class="form-control" id="notes" name="notes" rows="2" maxlength="500"></textarea>
                                </div>
                                <p class="small text-muted mb-0">Up to ${maxHours} hours, within ${r.operatingHours}. Your request stays
                                    <strong>pending</strong> until the laboratory staff approve it.</p>
                                <button class="btn btn-primary w-100" type="submit">Request reservation</button>
                            </c:otherwise>
                        </c:choose>
                    </form>
                </div>
            </section>

            <c:if test="${not empty maintenance}">
                <section class="panel">
                    <div class="panel-head"><h2>Planned maintenance</h2></div>
                    <div class="panel-body">
                        <ul class="list-unstyled mb-0 vstack gap-2">
                            <c:forEach items="${maintenance}" var="m">
                                <li>
                                    <div class="d-flex justify-content-between gap-2">
                                        <span class="fw-semibold"><c:out value="${m.periodLabel}"/></span>
                                        <t:pill tone="${m.status.badge}" label="${m.status.label}"/>
                                    </div>
                                    <div class="small text-muted"><c:out value="${m.description}"/></div>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </section>
            </c:if>
        </div>
    </div>
</t:layout>
