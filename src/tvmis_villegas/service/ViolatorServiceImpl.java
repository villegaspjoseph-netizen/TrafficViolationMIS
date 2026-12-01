package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.ViolatorDao;
import tvmis_villegas.model.Violator;

public class ViolatorServiceImpl implements ViolatorService {

    private final ViolatorDao dao;

    public ViolatorServiceImpl(ViolatorDao dao) {
        this.dao = dao;
    }

    @Override
    public List<Violator> findAll() { return dao.findAll(); }

    @Override
    public Violator findById(int id) { return dao.findById(id); }

    @Override
    public Violator findByLicense(String licenseNumber) { return dao.findByLicense(licenseNumber); }

    @Override
    public List<Violator> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean save(String fullName, String licenseNumber, String address,
                        String contactNumber) {
        if (fullName == null || fullName.trim().isEmpty()
            || licenseNumber == null || licenseNumber.trim().isEmpty()) {
            return false;
        }
        if (dao.licenseExists(licenseNumber.trim(), 0)) {
            return false; // duplicate
        }
        Violator v = new Violator();
        v.setFullName(fullName.trim());
        v.setLicenseNumber(licenseNumber.trim().toUpperCase());
        v.setAddress(address != null ? address.trim() : "");
        v.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        v.setActive(true);
        return dao.save(v);
    }

    @Override
    public boolean update(int id, String fullName, String licenseNumber, String address,
                          String contactNumber, boolean active) {
        if (dao.licenseExists(licenseNumber.trim(), id)) {
            return false; // duplicate
        }
        Violator v = new Violator();
        v.setViolatorId(id);
        v.setFullName(fullName.trim());
        v.setLicenseNumber(licenseNumber.trim().toUpperCase());
        v.setAddress(address != null ? address.trim() : "");
        v.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        v.setActive(active);
        return dao.update(v);
    }

    @Override
    public boolean deactivate(int id) { return dao.deactivate(id); }

    @Override
    public boolean licenseExists(String licenseNumber, int excludeId) {
        return dao.licenseExists(licenseNumber, excludeId);
    }
}
