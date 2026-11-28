package com.rms.search;

import com.rms.model.ResourceType;

/** Resource is of the given type. */
public class TypeSearchStrategy implements SearchStrategy {

    private final ResourceType type;

    public TypeSearchStrategy(ResourceType type) {
        this.type = type;
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.resource_type = ?", type.name());
    }

    @Override
    public String describe() {
        return "Type: " + type.getLabel();
    }
}
