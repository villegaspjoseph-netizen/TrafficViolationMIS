package tvmis_villegas.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Encapsulated database configuration.
 * Credentials are loaded from db.properties (classpath, then an external file
 * next to the running app) with localDefaults() as the fallback, so no
 * credentials are hardcoded in DAOs and ops can edit without recompiling.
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
     * Hardcoded local development defaults (fallback only).
     */
    public static DbConfig localDefaults() {
        return new DbConfig(
            "jdbc:mysql://localhost:3306/lto_system?useSSL=false&allowPublicKeyRetrieval=true",
            "root",
            "060324"
        );
    }

    /**
     * Load configuration: packaged db.properties on classpath provides defaults,
     * an external db.properties in the working directory overrides them.
     */
    public static DbConfig load() {
        DbConfig base = localDefaults();
        Properties props = new Properties();

        // Packaged defaults on the classpath (e.g. build/db.properties).
        try (InputStream in = DbConfig.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }

        // External override — editable without recompiling; wins over defaults.
        try (InputStream in = new FileInputStream("db.properties")) {
            props.load(in);
        } catch (IOException ignored) {
        }

        String url = props.getProperty("db.url", base.getUrl());
        String user = props.getProperty("db.user", base.getUser());
        String password = props.getProperty("db.password", base.getPassword());
        return new DbConfig(url, user, password);
    }
}
