package com.rms.search;

/** Matches a single resource id (used to fetch one resource through the access scope). */
public class ResourceIdSearchStrategy implements SearchStrategy {

    private final int resourceId;

    public ResourceIdSearchStrategy(int resourceId) {
        this.resourceId = resourceId;
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.id = ?", resourceId);
    }

    @Override
    public String describe() {
        return "Resource #" + resourceId;
    }
}
