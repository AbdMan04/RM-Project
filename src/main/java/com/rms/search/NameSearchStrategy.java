package com.rms.search;

import com.rms.db.JdbcUtil;

/** Resource name contains the given text (case-insensitive). */
public class NameSearchStrategy implements SearchStrategy {

    private final String term;

    public NameSearchStrategy(String term) {
        this.term = term.trim();
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.name LIKE ?", JdbcUtil.likeContains(term));
    }

    @Override
    public String describe() {
        return "Name contains \"" + term + "\"";
    }
}
