<%@ tag pageEncoding="UTF-8" description="Linked faculty / department selects (department options are filtered by faculty in app.js)" %>
<%@ attribute name="faculties" required="true" type="java.util.List" %>
<%@ attribute name="facultyName" required="true" %>
<%@ attribute name="departmentName" required="true" %>
<%@ attribute name="facultyValue" required="false" %>
<%@ attribute name="departmentValue" required="false" %>
<%@ attribute name="required" required="false" type="java.lang.Boolean" %>
<%@ attribute name="anyLabel" required="false" description="If set, adds an empty 'any' option (search forms)" %>
<%@ attribute name="colClass" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="col" value="${empty colClass ? 'col-md-6' : colClass}"/>
<div class="${col}">
    <label class="form-label" for="${facultyName}-select">Faculty</label>
    <select class="form-select" id="${facultyName}-select" name="${facultyName}" data-faculty-select
            data-department-target="${departmentName}-select" ${required ? 'required' : ''}>
        <option value="">${empty anyLabel ? 'Choose a faculty…' : fn:escapeXml(anyLabel)}</option>
        <c:forEach items="${faculties}" var="f">
            <option value="${f.id}" ${f.id == facultyValue ? 'selected' : ''}><c:out value="${f.name}"/></option>
        </c:forEach>
    </select>
</div>
<div class="${col}">
    <label class="form-label" for="${departmentName}-select">Department</label>
    <select class="form-select" id="${departmentName}-select" name="${departmentName}" ${required ? 'required' : ''}>
        <option value="" data-faculty="">${empty anyLabel ? 'Choose a department…' : fn:escapeXml(anyLabel)}</option>
        <c:forEach items="${faculties}" var="f">
            <c:forEach items="${f.departments}" var="d">
                <option value="${d.id}" data-faculty="${f.id}" ${d.id == departmentValue ? 'selected' : ''}><c:out value="${d.name}"/></option>
            </c:forEach>
        </c:forEach>
    </select>
</div>
