package com.rms.search;

/**
 * Resource holds at least the given number of people. Meeting rooms fall back
 * to their seating capacity and laboratories to their workstation count when
 * the common capacity field is empty.
 */
public class CapacitySearchStrategy implements SearchStrategy {

    private final int minCapacity;

    public CapacitySearchStrategy(int minCapacity) {
        this.minCapacity = minCapacity;
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("COALESCE(r.capacity, mr.seating_capacity, l.available_workstations, 0) >= ?", minCapacity);
    }

    @Override
    public String describe() {
        return "Capacity ≥ " + minCapacity;
    }
}
