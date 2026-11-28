<t:layout title="Resource categories" active="categories">
    <div class="page-head">
        <div>
            <h1>Resource categories</h1>
            <p>Categories group resources by subject (for example Chemistry or Computing). Deleting a category keeps its resources.</p>
        </div>
    </div>

    <section class="panel mb-4">
        <div class="panel-body">
            <form method="post" action="${ctx}/admin/categories/add" class="row g-2 align-items-end">
                <t:csrf/>
                <div class="col-md-4">
                    <label class="form-label" for="newName">Name</label>
                    <input class="form-control" id="newName" name="name" required maxlength="80">
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="newDescription">Description <span class="text-muted fw-normal">(optional)</span></label>
                    <input class="form-control" id="newDescription" name="description" maxlength="255">
                </div>
                <div class="col-md-2"><button class="btn btn-primary w-100" type="submit">Add</button></div>
            </form>
        </div>
    </section>

    <section class="panel">
        <div class="table-panel">
            <table class="table">
                <thead><tr><th>Name</th><th>Description</th><th class="text-end">Resources</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                <tbody>
                <c:forEach items="${categories}" var="cat">
                    <tr>
                        <td colspan="2">
                            <form method="post" action="${ctx}/admin/categories/update" class="row g-2">
                                <t:csrf/>
                                <input type="hidden" name="id" value="${cat.id}">
                                <div class="col-md-4">
                                    <label class="visually-hidden" for="cat-name-${cat.id}">Name</label>
                                    <input class="form-control form-control-sm fw-semibold" id="cat-name-${cat.id}" name="name" value="${fn:escapeXml(cat.name)}" required maxlength="80">
                                </div>
                                <div class="col-md-6">
                                    <label class="visually-hidden" for="cat-desc-${cat.id}">Description</label>
                                    <input class="form-control form-control-sm" id="cat-desc-${cat.id}" name="description" value="${fn:escapeXml(cat.description)}" maxlength="255">
                                </div>
                                <div class="col-md-2"><button class="btn btn-sm btn-outline-secondary w-100" type="submit">Save</button></div>
                            </form>
                        </td>
                        <td class="mono text-end">${cat.resourceCount}</td>
                        <td class="actions-cell">
                            <form method="post" action="${ctx}/admin/categories/delete" data-confirm="Delete this category? Its resources will have no category.">
                                <t:csrf/>
                                <input type="hidden" name="id" value="${cat.id}">
                                <button class="btn btn-sm btn-outline-danger" type="submit">Delete</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </section>
</t:layout>
