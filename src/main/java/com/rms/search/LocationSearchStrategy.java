package com.rms.search;

import com.rms.db.JdbcUtil;

/** Resource location contains the given text (building, floor, room...). */
public class LocationSearchStrategy implements SearchStrategy {

    private final String term;

    public LocationSearchStrategy(String term) {
        this.term = term.trim();
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.location LIKE ?", JdbcUtil.likeContains(term));
    }

    @Override
    public String describe() {
        return "Location contains \"" + term + "\"";
    }
}
