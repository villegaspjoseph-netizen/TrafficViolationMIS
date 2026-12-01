package tvmis_villegas.model;

public class ViolationType {

    private int violationTypeId;
    private String violationCode;
    private String description;
    private double fineAmount;
    private boolean active;

    public ViolationType() {}

    public int getViolationTypeId() { return violationTypeId; }
    public void setViolationTypeId(int violationTypeId) { this.violationTypeId = violationTypeId; }

    public String getViolationCode() { return violationCode; }
    public void setViolationCode(String violationCode) {
        this.violationCode = violationCode == null ? "" : violationCode.trim().toUpperCase();
    }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public double getFineAmount() { return fineAmount; }
    public void setFineAmount(double fineAmount) { this.fineAmount = fineAmount; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
