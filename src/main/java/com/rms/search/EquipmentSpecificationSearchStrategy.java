package com.rms.search;

import com.rms.db.JdbcUtil;

/**
 * Matches technical specifications of any resource type: computer specs,
 * installed software and OS, equipment model / serial number, laboratory
 * activities and meeting-room facilities.
 */
public class EquipmentSpecificationSearchStrategy implements SearchStrategy {

    private static final String[] COLUMNS = {
            "cw.specifications", "cw.installed_software", "cw.operating_system",
            "se.equipment_model", "se.serial_number", "se.required_training",
            "l.supported_activities", "mr.facilities"
    };

    private final String term;

    public EquipmentSpecificationSearchStrategy(String term) {
        this.term = term.trim();
    }

    @Override
    public void apply(SearchQuery query) {
        String like = JdbcUtil.likeContains(term);
        StringBuilder condition = new StringBuilder();
        Object[] params = new Object[COLUMNS.length];
        for (int i = 0; i < COLUMNS.length; i++) {
            if (i > 0) {
                condition.append(" OR ");
            }
            condition.append(COLUMNS[i]).append(" LIKE ?");
            params[i] = like;
        }
        query.where(condition.toString(), params);
    }

    @Override
    public String describe() {
        return "Specifications mention \"" + term + "\"";
    }
}
