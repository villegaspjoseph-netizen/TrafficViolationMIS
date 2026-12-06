package tvmis_villegas.service;

import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationTypeDao;

public class FineCalculationServiceImpl implements FineCalculationService {

    private final ViolationDao violationDao;
    private final ViolationTypeDao violationTypeDao;

    public FineCalculationServiceImpl(ViolationDao violationDao, ViolationTypeDao violationTypeDao) {
        this.violationDao = violationDao;
        this.violationTypeDao = violationTypeDao;
    }

    @Override
    public int determineOffenseNumber(int violatorId, int violationTypeId) {
        if (violatorId <= 0 || violationTypeId <= 0) {
            return 1;
        }
        int prior = violationDao.countPriorViolations(violatorId, violationTypeId);
        // LTO tiered penalties classify 1st, 2nd, and 3rd (or subsequent) offenses
        return Math.min(Math.max(prior + 1, 1), 3);
    }

    @Override
    public double getFineForOffense(int violationTypeId, int offenseNumber) {
        Double scheduled = violationDao.getApplicableFine(violationTypeId, offenseNumber);
        if (scheduled != null && scheduled > 0) {
            return scheduled;
        }
        return violationTypeDao.getFineAmount(violationTypeId);
    }

    @Override
    public FineCalculationResult calculate(int violatorId, int violationTypeId) {
        int offense = determineOffenseNumber(violatorId, violationTypeId);
        return calculateForOffense(violationTypeId, offense);
    }

    @Override
    public FineCalculationResult calculateForOffense(int violationTypeId, int offenseNumber) {
        int normalizedOffense = Math.min(Math.max(offenseNumber, 1), 3);
        double fine = getFineForOffense(violationTypeId, normalizedOffense);
        String ref = violationDao.getFineLegalReference(violationTypeId);
        return new FineCalculationResult(normalizedOffense, fine, ref);
    }
}
