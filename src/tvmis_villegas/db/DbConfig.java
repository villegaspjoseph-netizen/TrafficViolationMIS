package tvmis_villegas.db;

/**
 * Encapsulated database configuration.
 * No hardcoded credentials exposed as public static fields.
 * Change credentials here in one place.
 */
public class DbConfig {

    private final String url;
    private final String user;
    private final String password;

    private DbConfig(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public String getUrl() { return url; }
    public String getUser() { return user; }
    public String getPassword() { return password; }

    /**
     * Default local development configuration.
     * To change credentials, edit this method — not every DAO.
     */
    public static DbConfig localDefaults() {
        return new DbConfig(
            "jdbc:mysql://localhost:3306/lto_system?useSSL=false",
            "root",
            "060324"
        );
    }
}
