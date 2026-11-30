package tvmis_villegas.model;

public class ViolationType {
    private int violationTypeId;
    private String violationCode;
    private String description;
    private double fineAmount;
    private boolean isActive;

    public ViolationType() {}

    public ViolationType(int violationTypeId, String violationCode, String description,
            double fineAmount, boolean isActive) {
        this.violationTypeId = violationTypeId;
        this.violationCode = violationCode;
        this.description = description;
        this.fineAmount = fineAmount;
        this.isActive = isActive;
    }

    public int getViolationTypeId() { return violationTypeId; }
    public void setViolationTypeId(int violationTypeId) { this.violationTypeId = violationTypeId; }
    public String getViolationCode() { return violationCode; }
    public void setViolationCode(String violationCode) { this.violationCode = violationCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getFineAmount() { return fineAmount; }
    public void setFineAmount(double fineAmount) { this.fineAmount = fineAmount; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
