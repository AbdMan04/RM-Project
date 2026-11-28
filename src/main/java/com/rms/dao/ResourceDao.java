package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.factory.ResourceFactoryProvider;
import com.rms.factory.ResultSetFieldSource;
import com.rms.model.ComputerWorkstation;
import com.rms.model.Laboratory;
import com.rms.model.MeetingRoom;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.ScientificEquipment;
import com.rms.search.SearchQuery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Persistence for resources. Rows are turned back into objects with the
 * same {@link com.rms.factory.ResourceFactory} used by the create form, so the
 * Factory Method is the only place resource objects are instantiated.
 */
public class ResourceDao {

    static final String SELECT = """
            SELECT r.id, r.name, r.description, r.resource_type, r.category_id, c.name AS category_name,
                   r.department_id, d.name AS department_name, d.faculty_id, f.name AS faculty_name,
                   r.location, r.capacity, r.status, r.open_time, r.close_time, r.image_path,
                   r.access_level, r.own_department_only, r.created_by, r.created_at, r.updated_at,
                   l.lab_number, l.supervisor, l.available_workstations, l.supported_activities,
                   cw.specifications, cw.installed_software, cw.operating_system,
                   se.equipment_model, se.serial_number, se.usage_instructions, se.required_training,
                   se.authorization_required,
                   mr.room_number, mr.seating_capacity, mr.facilities
            FROM resources r
            JOIN departments d ON d.id = r.department_id
            JOIN faculties f ON f.id = d.faculty_id
            LEFT JOIN resource_categories c ON c.id = r.category_id
            LEFT JOIN laboratories l ON l.resource_id = r.id
            LEFT JOIN computer_workstations cw ON cw.resource_id = r.id
            LEFT JOIN scientific_equipment se ON se.resource_id = r.id
            LEFT JOIN meeting_rooms mr ON mr.resource_id = r.id
            """;

    /** Runs a query built by search strategies. */
    public List<Resource> search(Connection c, SearchQuery query) throws SQLException {
        String sql = SELECT + query.whereClause() + " ORDER BY r.name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, query.getParameters());
            try (ResultSet rs = ps.executeQuery()) {
                List<Resource> list = new ArrayList<>();
                ResultSetFieldSource source = new ResultSetFieldSource(rs);
                while (rs.next()) {
                    list.add(map(rs, source));
                }
                return list;
            }
        }
    }

    public Optional<Resource> findById(Connection c, int id) throws SQLException {
        List<Resource> list = search(c, new SearchQuery().where("r.id = ?", id));
        return list.stream().findFirst();
    }

    /**
     * Locks the resource row until the transaction ends. Every operation that
     * books, approves or blocks time on a resource takes this lock first, so
     * concurrent requests for the same resource are processed one at a time.
     */
    public Optional<LockedResource> lockForUpdate(Connection c, int id) throws SQLException {
        String sql = "SELECT id, name, status, open_time, close_time, department_id FROM resources WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new LockedResource(rs.getInt("id"), rs.getString("name"),
                        ResourceStatus.valueOf(rs.getString("status")),
                        JdbcUtil.getLocalTime(rs, "open_time"), JdbcUtil.getLocalTime(rs, "close_time"),
                        rs.getInt("department_id")));
            }
        }
    }

    /** Inserts the common row and the type-specific row (call inside a transaction). */
    public int insert(Connection c, Resource r) throws SQLException {
        String sql = "INSERT INTO resources (name, description, resource_type, category_id, department_id, location,"
                + " capacity, status, open_time, close_time, image_path, access_level, own_department_only, created_by)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int id;
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.bind(ps, r.getName(), r.getDescription(), r.getType(), r.getCategoryId(), r.getDepartmentId(),
                    r.getLocation(), r.getCapacity(), r.getStatus(), r.getOpenTime(), r.getCloseTime(),
                    r.getImagePath(), r.getAccessLevel(), r.isOwnDepartmentOnly(), r.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getInt(1);
            }
        }
        r.setId(id);
        insertSpecific(c, r);
        return id;
    }

    private void insertSpecific(Connection c, Resource r) throws SQLException {
        String sql;
        List<Object> params = new ArrayList<>();
        params.add(r.getId());
        if (r instanceof Laboratory lab) {
            sql = "INSERT INTO laboratories (resource_id, lab_number, supervisor, available_workstations, supported_activities)"
                    + " VALUES (?, ?, ?, ?, ?)";
            params.addAll(java.util.Arrays.asList(lab.getLabNumber(), lab.getSupervisor(),
                    lab.getAvailableWorkstations(), lab.getSupportedActivities()));
        } else if (r instanceof ComputerWorkstation cw) {
            sql = "INSERT INTO computer_workstations (resource_id, specifications, installed_software, operating_system)"
                    + " VALUES (?, ?, ?, ?)";
            params.addAll(java.util.Arrays.asList(cw.getSpecifications(), cw.getInstalledSoftware(), cw.getOperatingSystem()));
        } else if (r instanceof ScientificEquipment se) {
            sql = "INSERT INTO scientific_equipment (resource_id, equipment_model, serial_number, usage_instructions,"
                    + " required_training, authorization_required) VALUES (?, ?, ?, ?, ?, ?)";
            params.addAll(java.util.Arrays.asList(se.getEquipmentModel(), se.getSerialNumber(), se.getUsageInstructions(),
                    se.getRequiredTraining(), se.isAuthorizationRequired()));
        } else if (r instanceof MeetingRoom mr) {
            sql = "INSERT INTO meeting_rooms (resource_id, room_number, seating_capacity, facilities) VALUES (?, ?, ?, ?)";
            params.addAll(java.util.Arrays.asList(mr.getRoomNumber(), mr.getSeatingCapacity(), mr.getFacilities()));
        } else {
            throw new IllegalArgumentException("Unsupported resource class " + r.getClass());
        }
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, params);
            ps.executeUpdate();
        }
    }

    /** Updates the common row and the type-specific row (the type itself never changes). */
    public void update(Connection c, Resource r) throws SQLException {
        String sql = "UPDATE resources SET name = ?, description = ?, category_id = ?, department_id = ?, location = ?,"
                + " capacity = ?, status = ?, open_time = ?, close_time = ?, image_path = ?, access_level = ?,"
                + " own_department_only = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, r.getName(), r.getDescription(), r.getCategoryId(), r.getDepartmentId(), r.getLocation(),
                    r.getCapacity(), r.getStatus(), r.getOpenTime(), r.getCloseTime(), r.getImagePath(),
                    r.getAccessLevel(), r.isOwnDepartmentOnly(), r.getId());
            ps.executeUpdate();
        }
        String specificSql;
        List<Object> params = new ArrayList<>();
        if (r instanceof Laboratory lab) {
            specificSql = "UPDATE laboratories SET lab_number = ?, supervisor = ?, available_workstations = ?,"
                    + " supported_activities = ? WHERE resource_id = ?";
            params.addAll(java.util.Arrays.asList(lab.getLabNumber(), lab.getSupervisor(), lab.getAvailableWorkstations(),
                    lab.getSupportedActivities()));
        } else if (r instanceof ComputerWorkstation cw) {
            specificSql = "UPDATE computer_workstations SET specifications = ?, installed_software = ?, operating_system = ?"
                    + " WHERE resource_id = ?";
            params.addAll(java.util.Arrays.asList(cw.getSpecifications(), cw.getInstalledSoftware(), cw.getOperatingSystem()));
        } else if (r instanceof ScientificEquipment se) {
            specificSql = "UPDATE scientific_equipment SET equipment_model = ?, serial_number = ?, usage_instructions = ?,"
                    + " required_training = ?, authorization_required = ? WHERE resource_id = ?";
            params.addAll(java.util.Arrays.asList(se.getEquipmentModel(), se.getSerialNumber(), se.getUsageInstructions(),
                    se.getRequiredTraining(), se.isAuthorizationRequired()));
        } else if (r instanceof MeetingRoom mr) {
            specificSql = "UPDATE meeting_rooms SET room_number = ?, seating_capacity = ?, facilities = ? WHERE resource_id = ?";
            params.addAll(java.util.Arrays.asList(mr.getRoomNumber(), mr.getSeatingCapacity(), mr.getFacilities()));
        } else {
            throw new IllegalArgumentException("Unsupported resource class " + r.getClass());
        }
        params.add(r.getId());
        try (PreparedStatement ps = c.prepareStatement(specificSql)) {
            JdbcUtil.bind(ps, params);
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection c, int id, ResourceStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE resources SET status = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, status, id);
            ps.executeUpdate();
        }
    }

    /** Changes the status only if it currently equals {@code expected}; returns true when updated. */
    public boolean updateStatusIf(Connection c, int id, ResourceStatus expected, ResourceStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE resources SET status = ? WHERE id = ? AND status = ?")) {
            JdbcUtil.bind(ps, status, id, expected);
            return ps.executeUpdate() == 1;
        }
    }

    /** Deletes the resource; subtype rows, reservations and maintenance rows cascade. */
    public void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM resources WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int count(Connection c, Integer departmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM resources" + (departmentId == null ? "" : " WHERE department_id = ?");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId != null) {
                ps.setInt(1, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private Resource map(ResultSet rs, ResultSetFieldSource source) throws SQLException {
        ResourceType type = ResourceType.valueOf(rs.getString("resource_type"));
        // Factory Method: the factory for this type creates and fills the right subclass.
        Resource r = ResourceFactoryProvider.getFactory(type).create(source, new ArrayList<>());
        r.setId(rs.getInt("id"));
        r.setCategoryName(rs.getString("category_name"));
        r.setDepartmentName(rs.getString("department_name"));
        r.setFacultyId(rs.getInt("faculty_id"));
        r.setFacultyName(rs.getString("faculty_name"));
        r.setImagePath(rs.getString("image_path"));
        r.setCreatedBy(JdbcUtil.getInteger(rs, "created_by"));
        r.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        r.setUpdatedAt(JdbcUtil.getLocalDateTime(rs, "updated_at"));
        return r;
    }
}
