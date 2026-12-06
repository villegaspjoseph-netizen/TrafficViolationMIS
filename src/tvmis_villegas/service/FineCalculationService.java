package tvmis_villegas.service;

/**
 * Abstraction for calculating LTO offense numbers and official fine amounts.
 */
public interface FineCalculationService {

    class FineCalculationResult {
        public final int offenseNumber;
        public final double fineAmount;
        public final String legalReference;

        public FineCalculationResult(int offenseNumber, double fineAmount, String legalReference) {
            this.offenseNumber = offenseNumber;
            this.fineAmount = fineAmount;
            this.legalReference = legalReference;
        }
    }

    int determineOffenseNumber(int violatorId, int violationTypeId);
    double getFineForOffense(int violationTypeId, int offenseNumber);
    FineCalculationResult calculate(int violatorId, int violationTypeId);
    FineCalculationResult calculateForOffense(int violationTypeId, int offenseNumber);
}
