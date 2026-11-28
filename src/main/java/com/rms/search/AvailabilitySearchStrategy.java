package com.rms.search;

import com.rms.model.ResourceStatus;

/** Resource has the given availability status. */
public class AvailabilitySearchStrategy implements SearchStrategy {

    private final ResourceStatus status;

    public AvailabilitySearchStrategy(ResourceStatus status) {
        this.status = status;
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.status = ?", status.name());
    }

    @Override
    public String describe() {
        return "Status: " + status.getLabel();
    }
}
