package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ArchiveDao;
import tvmis_villegas.model.Archive;

public class ArchiveServiceImpl implements ArchiveService {

    private final ArchiveDao dao;

    public ArchiveServiceImpl(ArchiveDao dao) { this.dao = dao; }

    @Override
    public boolean archive(int violationId, int archivedBy, String reason) {
        if (dao.isArchived(violationId)) return false; // already archived
        return dao.archive(violationId, archivedBy, reason);
    }

    @Override public boolean restore(int violationId, int restoredBy) {
        return dao.restore(violationId, restoredBy);
    }

    @Override public boolean isArchived(int violationId) { return dao.isArchived(violationId); }

    @Override public List<Archive> findAll() { return dao.findAll(); }
}
