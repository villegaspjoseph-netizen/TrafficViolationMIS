package tvmis_villegas.model;

/**
 * Abstract base class representing a person in the TVMIS domain.
 * Demonstrates inheritance, encapsulation, and polymorphism via {@link #getPersonType()}.
 */
public abstract class Person {

    private String fullName;
    private String address;

    protected Person() {
        this.fullName = "";
        this.address = "";
    }

    protected Person(String fullName, String address) {
        setFullName(fullName);
        setAddress(address);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? "" : fullName.trim();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    /** Polymorphic person classification label. */
    public abstract String getPersonType();
}
