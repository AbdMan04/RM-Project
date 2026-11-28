<%@ page isErrorPage="true" %>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="message" value="${requestScope['jakarta.servlet.error.message']}"/>
<c:choose>
    <c:when test="${code == 403}"><c:set var="heading" value="You don't have access to this page"/></c:when>
    <c:when test="${code == 404}"><c:set var="heading" value="This page or record doesn't exist"/></c:when>
    <c:when test="${code == 405}"><c:set var="heading" value="This action isn't available here"/></c:when>
    <c:when test="${code == 400}"><c:set var="heading" value="The request could not be processed"/></c:when>
    <c:otherwise><c:set var="heading" value="Something went wrong on our side"/></c:otherwise>
</c:choose>
<t:layout title="${heading}">
    <div class="panel">
        <div class="panel-body py-5 text-center">
            <p class="error-code">Error ${empty code ? 500 : code}</p>
            <h1 class="mb-3"><c:out value="${heading}"/></h1>
            <c:choose>
                <c:when test="${(code == 403 or code == 404 or code == 400) and not empty message}">
                    <p class="text-muted mx-auto" style="max-width: 52ch"><c:out value="${message}"/></p>
                </c:when>
                <c:when test="${code == 500 or empty code}">
                    <p class="text-muted mx-auto" style="max-width: 52ch">The error has been logged. Try again, and if it keeps happening, contact the system administrator.</p>
                </c:when>
            </c:choose>
            <div class="d-flex justify-content-center gap-2 mt-4">
                <a class="btn btn-outline-secondary" href="javascript:history.back()">Go back</a>
                <a class="btn btn-primary" href="${ctx}/${empty me ? 'login' : 'dashboard'}">${empty me ? 'Sign in' : 'Open the dashboard'}</a>
            </div>
        </div>
    </div>
</t:layout>
