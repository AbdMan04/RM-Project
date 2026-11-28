<c:set var="editing" value="${not empty resource}"/>
<c:set var="pageTitle" value="${editing ? 'Edit ' += resource.name : 'New ' += fn:toLowerCase(type.label)}"/>
<c:set var="cancelUrl" value="${editing ? '/resources/view?id=' += resource.id : '/manage/resources'}"/>
<t:layout title="${pageTitle}" active="manage-resources">
    <a class="back-link" href="${ctx}${editing ? cancelUrl : '/manage/resources/new'}"><i class="bi bi-arrow-left"></i> ${editing ? 'Back to the resource' : 'Choose another type'}</a>
    <div class="page-head">
        <div>
            <p class="eyebrow"><i class="bi ${type.icon}"></i> ${type.label}</p>
            <h1><c:out value="${pageTitle}"/></h1>
        </div>
    </div>

    <c:if test="${not empty errors}">
        <div class="alert alert-danger" role="alert">
            <p class="fw-semibold mb-1">Please fix the following:</p>
            <ul class="mb-0 ps-3"><c:forEach items="${errors}" var="e"><li><c:out value="${e}"/></li></c:forEach></ul>
            <c:if test="${not editing}"><p class="mb-0 mt-2 small">If you selected an image, select it again.</p></c:if>
        </div>
    </c:if>

    <form method="post" enctype="multipart/form-data"
          action="${ctx}/manage/resources/${editing ? 'edit' : 'new'}" class="vstack gap-4">
        <t:csrf/>
        <input type="hidden" name="type" value="${type.name}">
        <c:if test="${editing}"><input type="hidden" name="id" value="${resource.id}"></c:if>

        <section class="panel">
            <div class="panel-body row g-3">
                <h2 class="fieldset-title col-12">General</h2>
                <div class="col-md-8">
                    <label class="form-label" for="name">Resource name</label>
                    <input class="form-control" id="name" name="name" required maxlength="120" value="${fn:escapeXml(form.name)}">
                </div>
                <div class="col-md-4">
                    <label class="form-label" for="category_id">Category</label>
                    <select class="form-select" id="category_id" name="category_id">
                        <option value="">No category</option>
                        <c:forEach items="${categories}" var="cat">
                            <option value="${cat.id}" ${cat.id == form.category_id ? 'selected' : ''}><c:out value="${cat.name}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-12">
                    <label class="form-label" for="description">Description</label>
                    <textarea class="form-control" id="description" name="description" rows="3" maxlength="2000"><c:out value="${form.description}"/></textarea>
                </div>
                <c:choose>
                    <c:when test="${me.systemAdmin}">
                        <t:facultyDepartment faculties="${faculties}" facultyName="faculty_id" departmentName="department_id"
                                             facultyValue="${form.faculty_id}" departmentValue="${form.department_id}" required="true"/>
                    </c:when>
                    <c:otherwise>
                        <div class="col-12">
                            <span class="form-label d-block">Faculty / department</span>
                            <p class="mb-0"><c:out value="${me.departmentName}"/> <span class="text-muted small">- resources you add belong to your department</span></p>
                            <input type="hidden" name="department_id" value="${me.departmentId}">
                        </div>
                    </c:otherwise>
                </c:choose>
                <div class="col-md-8">
                    <label class="form-label" for="location">Location</label>
                    <input class="form-control" id="location" name="location" required maxlength="160" value="${fn:escapeXml(form.location)}"
                           placeholder="Building, floor, room">
                </div>
                <div class="col-md-4">
                    <label class="form-label" for="capacity">Capacity <span class="text-muted fw-normal">(if applicable)</span></label>
                    <input class="form-control" type="number" min="1" max="10000" id="capacity" name="capacity" value="${fn:escapeXml(form.capacity)}">
                </div>
            </div>
        </section>

        <section class="panel">
            <div class="panel-body row g-3">
                <h2 class="fieldset-title col-12">Availability and access</h2>
                <div class="col-sm-6 col-md-3">
                    <label class="form-label" for="open_time">Opens at</label>
                    <input class="form-control" type="time" id="open_time" name="open_time" required value="${fn:escapeXml(form.open_time)}">
                </div>
                <div class="col-sm-6 col-md-3">
                    <label class="form-label" for="close_time">Closes at</label>
                    <input class="form-control" type="time" id="close_time" name="close_time" required value="${fn:escapeXml(form.close_time)}">
                </div>
                <c:choose>
                    <c:when test="${not editing}">
                        <div class="col-md-6">
                            <label class="form-label" for="status">Availability status</label>
                            <select class="form-select" id="status" name="status">
                                <c:forEach items="${manualStatuses}" var="s">
                                    <option value="${s.name}" ${form.status == s.name ? 'selected' : ''}>${s.label}</option>
                                </c:forEach>
                            </select>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="col-md-6">
                            <span class="form-label d-block">Availability status</span>
                            <t:pill tone="${resource.status.badge}" label="${resource.status.label}"/>
                            <span class="small text-muted ms-1">Change it from the resource page.</span>
                        </div>
                    </c:otherwise>
                </c:choose>
                <div class="col-md-6">
                    <label class="form-label" for="access_level">Who can see and reserve it</label>
                    <select class="form-select" id="access_level" name="access_level">
                        <c:forEach items="${accessLevels}" var="a">
                            <option value="${a.name}" ${form.access_level == a.name ? 'selected' : ''}>${a.label}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-md-6 d-flex align-items-end">
                    <div class="form-check mb-2">
                        <input class="form-check-input" type="checkbox" id="own_department_only" name="own_department_only"
                            ${not empty form.own_department_only ? 'checked' : ''}>
                        <label class="form-check-label" for="own_department_only">Only users of this department</label>
                    </div>
                </div>
            </div>
        </section>

        <section class="panel">
            <div class="panel-body row g-3">
                <h2 class="fieldset-title col-12">${type.label} details</h2>
                <c:choose>
                    <c:when test="${type.name == 'LABORATORY'}">
                        <div class="col-md-4">
                            <label class="form-label" for="lab_number">Laboratory number</label>
                            <input class="form-control mono" id="lab_number" name="lab_number" required maxlength="30" value="${fn:escapeXml(form.lab_number)}">
                        </div>
                        <div class="col-md-5">
                            <label class="form-label" for="supervisor">Laboratory supervisor</label>
                            <input class="form-control" id="supervisor" name="supervisor" required maxlength="120" value="${fn:escapeXml(form.supervisor)}">
                        </div>
                        <div class="col-md-3">
                            <label class="form-label" for="available_workstations">Available workstations</label>
                            <input class="form-control" type="number" min="0" max="1000" id="available_workstations" name="available_workstations" required
                                   value="${fn:escapeXml(form.available_workstations)}">
                        </div>
                        <div class="col-12">
                            <label class="form-label" for="supported_activities">Supported activities</label>
                            <textarea class="form-control" id="supported_activities" name="supported_activities" rows="2" maxlength="2000"><c:out value="${form.supported_activities}"/></textarea>
                        </div>
                    </c:when>
                    <c:when test="${type.name == 'COMPUTER_WORKSTATION'}">
                        <div class="col-md-8">
                            <label class="form-label" for="specifications">Computer specifications</label>
                            <textarea class="form-control" id="specifications" name="specifications" rows="2" required maxlength="2000"
                                      placeholder="CPU, memory, GPU, storage"><c:out value="${form.specifications}"/></textarea>
                        </div>
                        <div class="col-md-4">
                            <label class="form-label" for="operating_system">Operating system</label>
                            <input class="form-control" id="operating_system" name="operating_system" required maxlength="80" value="${fn:escapeXml(form.operating_system)}">
                        </div>
                        <div class="col-12">
                            <label class="form-label" for="installed_software">Installed software</label>
                            <textarea class="form-control" id="installed_software" name="installed_software" rows="2" maxlength="2000"><c:out value="${form.installed_software}"/></textarea>
                        </div>
                    </c:when>
                    <c:when test="${type.name == 'SCIENTIFIC_EQUIPMENT'}">
                        <div class="col-md-6">
                            <label class="form-label" for="equipment_model">Equipment model</label>
                            <input class="form-control" id="equipment_model" name="equipment_model" required maxlength="120" value="${fn:escapeXml(form.equipment_model)}">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label" for="serial_number">Serial number</label>
                            <input class="form-control mono" id="serial_number" name="serial_number" required maxlength="80" value="${fn:escapeXml(form.serial_number)}">
                        </div>
                        <div class="col-12">
                            <label class="form-label" for="usage_instructions">Usage instructions</label>
                            <textarea class="form-control" id="usage_instructions" name="usage_instructions" rows="3" maxlength="4000"><c:out value="${form.usage_instructions}"/></textarea>
                        </div>
                        <div class="col-12">
                            <label class="form-label" for="required_training">Required training / authorization</label>
                            <textarea class="form-control" id="required_training" name="required_training" rows="2" maxlength="2000"><c:out value="${form.required_training}"/></textarea>
                        </div>
                        <div class="col-12">
                            <div class="form-check">
                                <input class="form-check-input" type="checkbox" id="authorization_required" name="authorization_required"
                                    ${not empty form.authorization_required ? 'checked' : ''} aria-describedby="authHelp">
                                <label class="form-check-label" for="authorization_required">Students need an authorization before they can see and reserve it</label>
                            </div>
                            <div class="form-text" id="authHelp">Grant authorizations under Training authorizations once a student has completed the training.</div>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="col-md-4">
                            <label class="form-label" for="room_number">Room number</label>
                            <input class="form-control mono" id="room_number" name="room_number" required maxlength="30" value="${fn:escapeXml(form.room_number)}">
                        </div>
                        <div class="col-md-4">
                            <label class="form-label" for="seating_capacity">Seating capacity</label>
                            <input class="form-control" type="number" min="1" max="10000" id="seating_capacity" name="seating_capacity" required
                                   value="${fn:escapeXml(form.seating_capacity)}">
                        </div>
                        <div class="col-12">
                            <label class="form-label" for="facilities">Available facilities</label>
                            <textarea class="form-control" id="facilities" name="facilities" rows="2" maxlength="2000"
                                      placeholder="Projector, whiteboard, video conferencing…"><c:out value="${form.facilities}"/></textarea>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </section>

        <section class="panel">
            <div class="panel-body row g-3 align-items-start">
                <h2 class="fieldset-title col-12">Image</h2>
                <div class="col-md-7">
                    <label class="form-label" for="image">${editing and resource.hasImage ? 'Replace the image' : 'Upload an image'} <span class="text-muted fw-normal">(optional)</span></label>
                    <input class="form-control" type="file" id="image" name="image" accept="image/jpeg,image/png,image/gif"
                           data-max-bytes="5242880" data-feedback="imageFeedback" data-preview="imagePreview" aria-describedby="imageHelp">
                    <div class="form-text" id="imageHelp">JPG, PNG or GIF, at most 5 MB.</div>
                    <div class="small text-danger mt-1" id="imageFeedback" aria-live="polite"></div>
                    <c:if test="${editing and resource.hasImage}">
                        <div class="form-check mt-2">
                            <input class="form-check-input" type="checkbox" id="remove_image" name="remove_image">
                            <label class="form-check-label" for="remove_image">Remove the current image</label>
                        </div>
                    </c:if>
                </div>
                <div class="col-md-5">
                    <c:if test="${editing and resource.hasImage}">
                        <t:resourceThumb resource="${resource}" size="hero"/>
                    </c:if>
                    <img id="imagePreview" class="thumb thumb-hero mt-2" alt="Preview of the selected image" hidden>
                </div>
            </div>
        </section>

        <div class="d-flex gap-2">
            <button class="btn btn-primary" type="submit">${editing ? 'Save changes' : 'Create resource'}</button>
            <a class="btn btn-outline-secondary" href="${ctx}${cancelUrl}">Cancel</a>
        </div>
    </form>
</t:layout>
