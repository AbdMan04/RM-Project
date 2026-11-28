<t:layout title="Usage statistics" active="statistics">
    <jsp:attribute name="scripts">
        <script src="${ctx}/webjars/chart.js/4.4.1/dist/chart.umd.js"></script>
        <script type="application/json" id="chart-data">
            {"dayLabels": ${chartDayLabels}, "dayValues": ${chartDayValues},
             "usageLabels": ${chartUsageLabels}, "usageValues": ${chartUsageValues}}
        </script>
        <script>
            (function () {
                if (!window.Chart) { return; }
                var data = JSON.parse(document.getElementById("chart-data").textContent);
                var css = getComputedStyle(document.documentElement);
                var teal = css.getPropertyValue("--teal").trim() || "#0B7A75";
                var muted = css.getPropertyValue("--muted").trim() || "#5B6873";
                var grid = "#E6EAED";
                Chart.defaults.font.family = css.getPropertyValue("--font-body");
                Chart.defaults.color = muted;
                var tooltip = { backgroundColor: "#16232E", padding: 10, cornerRadius: 6, displayColors: false,
                    titleFont: { family: css.getPropertyValue("--font-mono"), weight: "500" } };

                // one column per day: counts are small whole numbers, so columns read better than a smoothed line
                new Chart(document.getElementById("perDayChart"), {
                    type: "bar",
                    data: { labels: data.dayLabels, datasets: [{ label: "Reservations", data: data.dayValues,
                        backgroundColor: teal, hoverBackgroundColor: "#08605C", borderRadius: 4, borderSkipped: "start",
                        maxBarThickness: 14 }] },
                    options: { maintainAspectRatio: false, interaction: { mode: "index", intersect: false },
                        plugins: { legend: { display: false }, tooltip: tooltip },
                        scales: { x: { grid: { display: false }, ticks: { maxTicksLimit: 8, maxRotation: 0 } },
                                  y: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: grid }, border: { display: false } } } }
                });

                new Chart(document.getElementById("usageChart"), {
                    type: "bar",
                    data: { labels: data.usageLabels, datasets: [{ label: "Utilization", data: data.usageValues,
                        backgroundColor: teal, borderRadius: 4, borderSkipped: "start", maxBarThickness: 16 }] },
                    options: { indexAxis: "y", maintainAspectRatio: false,
                        plugins: { legend: { display: false },
                            tooltip: Object.assign({}, tooltip, { callbacks: { label: function (c) { return c.parsed.x + "% of operating hours booked"; } } }) },
                        scales: { x: { min: 0, ticks: { callback: function (v) { return v + "%"; } }, grid: { color: grid }, border: { display: false } },
                                  y: { grid: { display: false }, ticks: { autoSkip: false } } } }
                });
            })();
        </script>
    </jsp:attribute>
    <jsp:body>
        <div class="page-head">
            <div>
                <p class="eyebrow">${me.systemAdmin ? 'All departments' : fn:escapeXml(me.departmentName)}</p>
                <h1>Usage statistics</h1>
                <p>Utilization = hours booked by approved and completed reservations ÷ operating hours in the period.</p>
            </div>
            <form method="get" action="${ctx}/manage/statistics" class="d-flex flex-wrap align-items-end gap-2">
                <div><label class="form-label" for="from">From</label><input class="form-control" type="date" id="from" name="from" value="${from}"></div>
                <div><label class="form-label" for="to">To</label><input class="form-control" type="date" id="to" name="to" value="${to}"></div>
                <button class="btn btn-dark" type="submit">Update</button>
            </form>
        </div>

        <div class="stats">
            <div class="stat">
                <div class="stat-label">Requests in period</div>
                <div class="stat-value">${totalRequests}</div>
                <div class="stat-note mono">${periodLabel}</div>
            </div>
            <div class="stat stat-teal">
                <div class="stat-label">Hours booked</div>
                <div class="stat-value"><fmt:formatNumber value="${bookedHours}" maxFractionDigits="1"/></div>
            </div>
            <div class="stat">
                <div class="stat-label">Overall utilization</div>
                <div class="stat-value">${overallUtilization}%</div>
            </div>
            <div class="stat">
                <div class="stat-label">Approval rate</div>
                <div class="stat-value">${empty approvalRate ? '—' : approvalRate}${empty approvalRate ? '' : '%'}</div>
                <div class="stat-note">approved or completed ÷ decided</div>
            </div>
        </div>

        <div class="row g-4">
            <div class="col-xl-7">
                <section class="panel">
                    <div class="panel-head"><h2>Reservations per day</h2><span class="small text-muted">pending, approved and completed</span></div>
                    <div class="panel-body">
                        <div class="chart-box"><canvas id="perDayChart" role="img" aria-label="Column chart of reservations per day, ${periodLabel}"></canvas></div>
                        <details class="mt-2">
                            <summary class="small">Show as a table</summary>
                            <div class="table-panel" style="max-height: 260px">
                                <table class="table table-sm">
                                    <thead><tr><th>Date</th><th class="text-end">Reservations</th></tr></thead>
                                    <tbody>
                                    <c:forEach items="${perDay}" var="d"><c:if test="${d.value > 0}">
                                        <tr><td class="mono">${d.key}</td><td class="mono text-end">${d.value}</td></tr>
                                    </c:if></c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </details>
                    </div>
                </section>
            </div>
            <div class="col-xl-5">
                <section class="panel">
                    <div class="panel-head"><h2>All reservations by status</h2><span class="small text-muted mono">${statusTotal} total</span></div>
                    <div class="table-panel">
                        <table class="table">
                            <thead><tr><th>Status</th><th class="text-end">Count</th><th class="text-end">Share</th></tr></thead>
                            <tbody>
                            <c:forEach items="${statusCounts}" var="e">
                                <tr>
                                    <td><t:pill tone="${e.key.badge}" label="${e.key.label}"/></td>
                                    <td class="mono text-end">${e.value}</td>
                                    <td class="mono text-end"><c:choose><c:when test="${statusTotal > 0}"><fmt:formatNumber value="${e.value * 100.0 / statusTotal}" maxFractionDigits="0"/>%</c:when><c:otherwise>—</c:otherwise></c:choose></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </section>
            </div>
        </div>

        <section class="panel">
            <div class="panel-head"><h2>Utilization by resource</h2><span class="small text-muted">top 10, ${periodLabel}</span></div>
            <div class="panel-body">
                <div class="chart-box" style="height: ${usage.size() > 6 ? 340 : 240}px">
                    <canvas id="usageChart" role="img" aria-label="Bar chart of utilization per resource; the same numbers are in the table below"></canvas>
                </div>
            </div>
            <div class="table-panel border-top">
                <table class="table">
                    <thead><tr><th>Resource</th><th class="text-end">Requests</th><th class="text-end">Pending</th><th class="text-end">Approved</th>
                        <th class="text-end">Completed</th><th class="text-end">Rejected</th><th class="text-end">Cancelled</th><th class="text-end">Hours</th><th>Utilization</th></tr></thead>
                    <tbody>
                    <c:forEach items="${usage}" var="u">
                        <tr>
                            <td><a class="cell-main" href="${ctx}/manage/resources/history?id=${u.resourceId}"><c:out value="${u.resourceName}"/></a>
                                <div class="cell-sub">${u.resourceType.label} · <c:out value="${u.departmentName}"/></div></td>
                            <td class="mono text-end">${u.totalRequests}</td>
                            <td class="mono text-end">${u.pending}</td>
                            <td class="mono text-end">${u.approved}</td>
                            <td class="mono text-end">${u.completed}</td>
                            <td class="mono text-end">${u.rejected}</td>
                            <td class="mono text-end">${u.cancelled}</td>
                            <td class="mono text-end"><fmt:formatNumber value="${u.bookedHours}" maxFractionDigits="1"/></td>
                            <td style="min-width: 140px">
                                <div class="d-flex align-items-center gap-2">
                                    <div class="utilization-bar flex-grow-1" aria-hidden="true"><span style="width: ${u.utilizationPercent}%"></span></div>
                                    <span class="mono small">${u.utilizationPercent}%</span>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </jsp:body>
</t:layout>
