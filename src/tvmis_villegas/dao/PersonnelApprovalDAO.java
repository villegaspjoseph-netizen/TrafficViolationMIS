package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import tvmis_villegas.model.PersonnelRegistration;

/**
 * Data access object for personnel registration requests.
 * All SQL operations use {@link PreparedStatement} and run against the
 * existing {@code employees}, {@code user_accounts}, {@code lto_offices},
 * {@code personnel}, and {@code users} tables.
 */
public interface PersonnelApprovalDAO {

    /** Load all registration requests (all statuses), ordered by registration date descending. */
    List<PersonnelRegistration> findAll() throws SQLException;

    /** Load registration requests filtered by account status. */
    List<PersonnelRegistration> findByStatus(String status) throws SQLException;

    /** Search requests by keyword (full name, employee ID, or username). */
    List<PersonnelRegistration> search(String keyword) throws SQLException;

    /** Load requests matching both a status filter and a search keyword. */
    List<PersonnelRegistration> findByStatusAndSearch(String status, String keyword) throws SQLException;

    /** Load distinct positions for the position filter dropdown. */
    List<String> findAllPositions() throws SQLException;

    /** Load distinct LTO offices for the office filter dropdown. */
    List<String> findAllOffices() throws SQLException;

    /** Count pending requests. */
    int countPending() throws SQLException;

    /** Count approved (active) accounts. */
    int countApproved() throws SQLException;

    /** Count rejected requests. */
    int countRejected() throws SQLException;

    /** Count all registered personnel. */
    int countTotal() throws SQLException;

    /** Load full details for one request by request_id. */
    PersonnelRegistration findByRequestId(int requestId) throws SQLException;

    Connection getConnection() throws SQLException;
}
