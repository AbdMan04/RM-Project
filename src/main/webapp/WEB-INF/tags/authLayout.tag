<%@ tag pageEncoding="UTF-8" description="Split layout for sign-in / registration" %>
<%@ attribute name="title" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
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
<body class="auth">
<div class="auth-grid">
    <section class="auth-panel" aria-label="About ${fn:escapeXml(appName)}">
        <a class="brand brand-lg" href="${ctx}/login"><span class="brand-mark" aria-hidden="true"></span>${fn:escapeXml(appName)}</a>
        <div class="auth-panel-copy">
            <h1 class="auth-headline">Labs, equipment and rooms, booked without the clipboard.</h1>
            <p>Find a free slot, send a request and follow it until it is approved. Laboratory staff review requests, schedule maintenance and see how every resource is used.</p>
        </div>
        <figure class="auth-rail" aria-hidden="true">
            <figcaption class="mono">LAB IT-201 · Tuesday</figcaption>
            <div class="rail rail-demo">
                <div class="rail-block rail-approved" style="left:10%;width:20%"><span>Approved</span></div>
                <div class="rail-block rail-pending" style="left:40%;width:15%"><span>Pending</span></div>
                <div class="rail-block rail-maintenance" style="left:70%;width:20%"></div>
                <div class="rail-block rail-selection" style="left:56%;width:12%"></div>
            </div>
            <div class="rail-scale mono"><span>08:00</span><span>13:00</span><span>18:00</span></div>
        </figure>
    </section>
    <main class="auth-main" id="main">
        <div class="auth-card">
            <c:if test="${not empty sessionScope.flash}">
                <c:forEach items="${sessionScope.flash}" var="m">
                    <div class="alert alert-${m.type}" role="status"><c:out value="${m.text}"/></div>
                </c:forEach>
                <c:remove var="flash" scope="session"/>
            </c:if>
            <jsp:doBody/>
        </div>
    </main>
</div>
<script src="${ctx}/webjars/bootstrap/5.3.3/js/bootstrap.bundle.min.js"></script>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
