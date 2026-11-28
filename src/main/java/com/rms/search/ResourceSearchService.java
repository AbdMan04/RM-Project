package com.rms.search;

import com.rms.dao.DepartmentDao;
import com.rms.dao.FacultyDao;
import com.rms.dao.ResourceDao;
import com.rms.db.Db;
import com.rms.model.Department;
import com.rms.model.Faculty;
import com.rms.model.Resource;
import com.rms.model.SessionUser;

import java.util.List;
import java.util.Optional;

/**
 * <h2>Strategy pattern - Context</h2>
 *
 * <p>Executes any {@link SearchStrategy} against the database. The context
 * does not know which filters are involved: it asks the strategy to add its
 * conditions to a {@link SearchQuery} and runs the resulting prepared
 * statement. {@link #buildStrategy} turns the search form into a
 * {@link CompositeSearchStrategy} that always includes the viewer's
 * {@link AccessScopeStrategy}.</p>
 */
public class ResourceSearchService {

    private final ResourceDao resourceDao = new ResourceDao();
    private final FacultyDao facultyDao = new FacultyDao();
    private final DepartmentDao departmentDao = new DepartmentDao();

    /** Runs the given strategy and returns the matching resources. */
    public List<Resource> search(SearchStrategy strategy) {
        SearchQuery query = new SearchQuery();
        strategy.apply(query);
        return Db.withConnection(c -> resourceDao.search(c, query));
    }

    /** Builds the combined strategy for the search form criteria and the viewer's role. */
    public CompositeSearchStrategy buildStrategy(SearchCriteria criteria, SessionUser viewer) {
        CompositeSearchStrategy strategy = new CompositeSearchStrategy();
        strategy.add(new AccessScopeStrategy(viewer));

        if (criteria.getName() != null) {
            strategy.add(new NameSearchStrategy(criteria.getName()));
        }
        if (criteria.getType() != null) {
            strategy.add(new TypeSearchStrategy(criteria.getType()));
        }
        if (criteria.getDepartmentId() != null) {
            String label = Db.withConnection(c -> departmentDao.findById(c, criteria.getDepartmentId()))
                    .map(Department::getName).orElse("#" + criteria.getDepartmentId());
            strategy.add(new FacultyDepartmentSearchStrategy(null, criteria.getDepartmentId(), label));
        } else if (criteria.getFacultyId() != null) {
            String label = Db.withConnection(c -> facultyDao.findById(c, criteria.getFacultyId()))
                    .map(Faculty::getName).orElse("#" + criteria.getFacultyId());
            strategy.add(new FacultyDepartmentSearchStrategy(criteria.getFacultyId(), null, label));
        }
        if (criteria.getLocation() != null) {
            strategy.add(new LocationSearchStrategy(criteria.getLocation()));
        }
        if (criteria.getStatus() != null) {
            strategy.add(new AvailabilitySearchStrategy(criteria.getStatus()));
        }
        if (criteria.isDateTimeSearch()) {
            strategy.add(new DateTimeSearchStrategy(criteria.getDate(), criteria.getStartTime(), criteria.getEndTime()));
        }
        if (criteria.getMinCapacity() != null) {
            strategy.add(new CapacitySearchStrategy(criteria.getMinCapacity()));
        }
        if (criteria.getSpecification() != null) {
            strategy.add(new EquipmentSpecificationSearchStrategy(criteria.getSpecification()));
        }
        return strategy;
    }

    public List<Resource> search(SearchCriteria criteria, SessionUser viewer) {
        return search(buildStrategy(criteria, viewer));
    }

    /** Descriptions of the user-chosen filters (the access scope is implicit, so it is left out). */
    public List<String> describeFilters(CompositeSearchStrategy strategy) {
        return strategy.getStrategies().stream()
                .filter(s -> !(s instanceof AccessScopeStrategy))
                .map(SearchStrategy::describe)
                .toList();
    }

    /** A single resource, only if the viewer is allowed to access it. */
    public Optional<Resource> findVisible(int resourceId, SessionUser viewer) {
        CompositeSearchStrategy strategy = new CompositeSearchStrategy()
                .add(new AccessScopeStrategy(viewer))
                .add(new ResourceIdSearchStrategy(resourceId));
        return search(strategy).stream().findFirst();
    }
}
