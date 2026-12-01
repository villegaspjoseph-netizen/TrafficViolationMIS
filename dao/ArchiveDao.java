package tvmis_villegas.dao;

import java.sql.Timestamp;
import tvmis_villegas.model.Archive;

public interface ArchiveDao {
    boolean archive(int violationId, int archivedBy, String reason);
    boolean restore(int violationId, int restoredBy);
    boolean isArchived(int violationId);
    java.util.List<Archive> findAll();
}
