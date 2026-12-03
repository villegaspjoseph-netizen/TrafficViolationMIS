package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.RegistrationDocumentDAO;
import tvmis_villegas.model.RegistrationDocument;

public class RegistrationDocumentServiceImpl implements RegistrationDocumentService {

    private final RegistrationDocumentDAO dao;

    public RegistrationDocumentServiceImpl() {
        this.dao = new RegistrationDocumentDAO();
    }

    @Override
    public List<RegistrationDocument> findAll() {
        return dao.listAll();
    }

    @Override
    public List<RegistrationDocument> findByPersonnelId(int personnelId) {
        return dao.findByPersonnelId(personnelId);
    }

    @Override
    public boolean create(RegistrationDocument doc) {
        return dao.create(doc);
    }

    @Override
    public boolean updateStatus(int documentId, String status, Integer verifiedBy) {
        return dao.updateStatus(documentId, status, verifiedBy);
    }
}
