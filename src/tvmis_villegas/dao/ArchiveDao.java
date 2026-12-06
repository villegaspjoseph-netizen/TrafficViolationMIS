package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Archive;

public interface ArchiveDao {
    boolean archive(int violationId, int archivedBy, String reason);
    boolean restore(int violationId, int restoredBy);
    boolean isArchived(int violationId);
    List<Archive> findAll();
}
