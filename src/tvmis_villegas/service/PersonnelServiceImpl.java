package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.PersonnelDao;
import tvmis_villegas.model.Personnel;

public class PersonnelServiceImpl implements PersonnelService {

    private final PersonnelDao dao;

    public PersonnelServiceImpl(PersonnelDao dao) { this.dao = dao; }

    @Override public List<Personnel> findAll() { return dao.findAll(); }
    @Override public Personnel findById(int id) { return dao.findById(id); }
    @Override public List<Personnel> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean save(String fullName, String contactNumber, String address, String position) {
        if (fullName == null || fullName.trim().isEmpty()) return false;
        Personnel p = new Personnel();
        p.setFullName(fullName.trim());
        p.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setPosition(position != null ? position.trim() : "");
        return dao.save(p);
    }

    @Override
    public boolean update(int id, String fullName, String contactNumber, String address,
                          String position) {
        if (fullName == null || fullName.trim().isEmpty()) return false;
        Personnel p = new Personnel();
        p.setPersonnelId(id);
        p.setFullName(fullName.trim());
        p.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setPosition(position != null ? position.trim() : "");
        return dao.update(p);
    }
}
