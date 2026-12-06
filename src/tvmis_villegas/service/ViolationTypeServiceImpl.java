package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.ViolationTypeDao;
import tvmis_villegas.model.ViolationType;

public class ViolationTypeServiceImpl implements ViolationTypeService {

    private final ViolationTypeDao dao;

    public ViolationTypeServiceImpl(ViolationTypeDao dao) { this.dao = dao; }

    @Override public List<ViolationType> findAll() { return dao.findAll(); }
    @Override public List<ViolationType> findActive() { return dao.findActive(); }
    @Override public ViolationType findById(int id) { return dao.findById(id); }
    @Override public double getFineAmount(int violationTypeId) { return dao.getFineAmount(violationTypeId); }

    @Override
    public boolean save(String violationCode, String description, double fineAmount) {
        if (violationCode == null || violationCode.trim().isEmpty()
            || description == null || description.trim().isEmpty()
            || fineAmount < 0) return false;
        ViolationType vt = new ViolationType();
        vt.setViolationCode(violationCode.trim().toUpperCase());
        vt.setDescription(description.trim());
        vt.setFineAmount(fineAmount);
        vt.setActive(true);
        return dao.save(vt);
    }

    @Override
    public boolean update(int id, String violationCode, String description,
                          double fineAmount, boolean active) {
        if (violationCode == null || violationCode.trim().isEmpty()
            || description == null || description.trim().isEmpty()
            || fineAmount < 0) return false;
        ViolationType vt = new ViolationType();
        vt.setViolationTypeId(id);
        vt.setViolationCode(violationCode.trim().toUpperCase());
        vt.setDescription(description.trim());
        vt.setFineAmount(fineAmount);
        vt.setActive(active);
        return dao.update(vt);
    }

    @Override
    public boolean delete(int id) {
        return dao.delete(id);
    }
}
