package com.rms.search;

/**
 * <h2>Strategy pattern - Strategy interface</h2>
 *
 * <p>One interchangeable way of filtering resources. Each concrete strategy
 * contributes its own condition to the {@link SearchQuery}; the
 * {@link ResourceSearchService} (the context) runs whichever strategy it is
 * given without knowing what it does. Strategies are combined with
 * {@link CompositeSearchStrategy} so users can mix several criteria.</p>
 */
public interface SearchStrategy {

    /** Adds this strategy's filter condition (and parameters) to the query. */
    void apply(SearchQuery query);

    /** Short human-readable description, shown as an "active filter" chip. */
    String describe();
}
