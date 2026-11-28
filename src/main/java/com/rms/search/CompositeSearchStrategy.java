package com.rms.search;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Combines several strategies; a resource must satisfy all of them (AND).
 * This is what lets users combine multiple search criteria.
 */
public class CompositeSearchStrategy implements SearchStrategy {

    private final List<SearchStrategy> strategies = new ArrayList<>();

    public CompositeSearchStrategy add(SearchStrategy strategy) {
        if (strategy != null) {
            strategies.add(strategy);
        }
        return this;
    }

    public List<SearchStrategy> getStrategies() {
        return Collections.unmodifiableList(strategies);
    }

    public boolean isEmpty() {
        return strategies.isEmpty();
    }

    @Override
    public void apply(SearchQuery query) {
        for (SearchStrategy strategy : strategies) {
            strategy.apply(query);
        }
    }

    @Override
    public String describe() {
        return strategies.stream().map(SearchStrategy::describe).collect(Collectors.joining(" AND "));
    }
}
