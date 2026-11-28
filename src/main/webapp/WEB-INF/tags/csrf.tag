<%@ tag pageEncoding="UTF-8" description="Hidden CSRF token field - include in every POST form" %>
<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
