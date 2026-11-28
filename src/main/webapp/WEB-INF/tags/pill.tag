<%@ tag pageEncoding="UTF-8" description="Status pill (tone = success | warning | danger | secondary | primary | dark | info)" %>
<%@ attribute name="tone" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<span class="pill pill-${fn:escapeXml(tone)}"><span class="pill-dot" aria-hidden="true"></span>${fn:escapeXml(label)}</span>
