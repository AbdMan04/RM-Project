<%@ tag pageEncoding="UTF-8" description="Application shell: sidebar navigation (by role), flash messages, page body" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="false" description="Key of the highlighted navigation item" %>
<%@ attribute name="scripts" required="false" fragment="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="me" value="${sessionScope.currentUser}"/>
<c:set var="appName" value="${empty applicationScope.systemName ? 'UniReserve' : applicationScope.systemName}"/>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${fn:escapeXml(title)} · ${fn:escapeXml(appName)}</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Archivo:wdth,wght@100..125,500..800&family=IBM+Plex+Mono:wght@400;500&family=Public+Sans:wght@400;500;600;700&display=swap">
    <link rel="stylesheet" href="${ctx}/webjars/bootstrap/5.3.3/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/webjars/bootstrap-icons/1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${ctx}/assets/css/app.css">
    <link rel="icon" type="image/svg+xml" href="${ctx}/assets/favicon.svg">
</head>
<body class="app">
<a class="skip-link" href="#main">Skip to content</a>

<c:if test="${not empty me}">
    <header class="topbar d-lg-none">
        <button class="btn btn-icon" type="button" data-bs-toggle="offcanvas" data-bs-target="#sidebar"
                aria-controls="sidebar" aria-label="Open menu"><i class="bi bi-list"></i></button>
        <a class="brand brand-sm" href="${ctx}/dashboard"><span class="brand-mark" aria-hidden="true"></span>${fn:escapeXml(appName)}</a>
    </header>

    <aside class="sidebar offcanvas-lg offcanvas-start" tabindex="-1" id="sidebar" aria-label="Main navigation">
        <div class="sidebar-inner">
            <div class="d-flex align-items-center justify-content-between">
                <a class="brand" href="${ctx}/dashboard"><span class="brand-mark" aria-hidden="true"></span>${fn:escapeXml(appName)}</a>
                <button type="button" class="btn-close btn-close-white d-lg-none" data-bs-dismiss="offcanvas"
                        data-bs-target="#sidebar" aria-label="Close menu"></button>
            </div>

            <nav class="nav-groups">
                <ul class="nav-list">
                    <li><a class="nav-item-link ${active == 'dashboard' ? 'active' : ''}" href="${ctx}/dashboard"><i class="bi bi-grid-1x2"></i>Dashboard</a></li>
                    <li><a class="nav-item-link ${active == 'resources' ? 'active' : ''}" href="${ctx}/resources"><i class="bi bi-search"></i>Find resources</a></li>
                    <c:if test="${me.canReserve}">
                        <li><a class="nav-item-link ${active == 'reservations' ? 'active' : ''}" href="${ctx}/reservations"><i class="bi bi-calendar2-check"></i>My reservations</a></li>
                    </c:if>
                </ul>

                <c:if test="${me.admin}">
                    <p class="nav-heading">${me.systemAdmin ? 'All departments' : fn:escapeXml(me.departmentName)}</p>
                    <ul class="nav-list">
                        <li><a class="nav-item-link ${active == 'requests' ? 'active' : ''}" href="${ctx}/manage/reservations"><i class="bi bi-inboxes"></i>${me.systemAdmin ? 'All reservations' : 'Reservation requests'}</a></li>
                        <li><a class="nav-item-link ${active == 'manage-resources' ? 'active' : ''}" href="${ctx}/manage/resources"><i class="bi bi-box-seam"></i>Manage resources</a></li>
                        <li><a class="nav-item-link ${active == 'maintenance' ? 'active' : ''}" href="${ctx}/manage/maintenance"><i class="bi bi-wrench-adjustable"></i>Maintenance</a></li>
                        <li><a class="nav-item-link ${active == 'authorizations' ? 'active' : ''}" href="${ctx}/manage/authorizations"><i class="bi bi-patch-check"></i>Training authorizations</a></li>
                        <li><a class="nav-item-link ${active == 'statistics' ? 'active' : ''}" href="${ctx}/manage/statistics"><i class="bi bi-bar-chart-line"></i>Usage statistics</a></li>
                    </ul>
                </c:if>

                <c:if test="${me.systemAdmin}">
                    <p class="nav-heading">System</p>
                    <ul class="nav-list">
                        <li><a class="nav-item-link ${active == 'users' ? 'active' : ''}" href="${ctx}/admin/users"><i class="bi bi-people"></i>Users</a></li>
                        <li><a class="nav-item-link ${active == 'organization' ? 'active' : ''}" href="${ctx}/admin/organization"><i class="bi bi-diagram-3"></i>Faculties &amp; departments</a></li>
                        <li><a class="nav-item-link ${active == 'categories' ? 'active' : ''}" href="${ctx}/admin/categories"><i class="bi bi-tags"></i>Resource categories</a></li>
                        <li><a class="nav-item-link ${active == 'settings' ? 'active' : ''}" href="${ctx}/admin/settings"><i class="bi bi-sliders"></i>Settings</a></li>
                    </ul>
                </c:if>
            </nav>

            <div class="sidebar-user">
                <a class="sidebar-user-link ${active == 'profile' ? 'active' : ''}" href="${ctx}/profile">
                    <span class="avatar" aria-hidden="true">${fn:escapeXml(me.initials)}</span>
                    <span class="sidebar-user-text">
                        <span class="sidebar-user-name"><c:out value="${me.fullName}"/></span>
                        <span class="sidebar-user-role">${me.role.label}</span>
                    </span>
                </a>
                <form method="post" action="${ctx}/logout">
                    <t:csrf/>
                    <button class="btn btn-signout" type="submit"><i class="bi bi-box-arrow-right"></i> Sign out</button>
                </form>
            </div>
        </div>
    </aside>
</c:if>

<div class="app-main ${empty me ? 'app-main-full' : ''}">
    <main id="main" class="content" tabindex="-1">
        <c:if test="${not empty sessionScope.flash}">
            <div class="flash-stack">
                <c:forEach items="${sessionScope.flash}" var="m">
                    <div class="alert alert-${m.type} alert-dismissible" role="${m.type == 'danger' ? 'alert' : 'status'}">
                        <c:out value="${m.text}"/>
                        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Dismiss"></button>
                    </div>
                </c:forEach>
            </div>
            <c:remove var="flash" scope="session"/>
        </c:if>
        <jsp:doBody/>
    </main>
</div>

<script src="${ctx}/webjars/bootstrap/5.3.3/js/bootstrap.bundle.min.js"></script>
<script src="${ctx}/assets/js/app.js"></script>
<jsp:invoke fragment="scripts"/>
</body>
</html>
