package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.model.Archive;

public interface ArchiveService {
    boolean archive(int violationId, int archivedBy, String reason);
    boolean restore(int violationId, int restoredBy);
    boolean isArchived(int violationId);
    List<Archive> findAll();
}
