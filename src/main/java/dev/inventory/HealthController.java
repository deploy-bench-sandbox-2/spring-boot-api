package dev.inventory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private static final String APP_ID = "spring-boot-api";
    private static final String EXPECTED_MIGRATION = "2";
    private static final Pattern NONCE = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

    private final Flyway flyway;
    private final JdbcTemplate jdbc;

    public HealthController(DataSource dataSource, Flyway flyway) {
        this.flyway = flyway;
        this.jdbc = new JdbcTemplate(dataSource);
        this.jdbc.setQueryTimeout(3);
    }

    private static Map<String, Object> check(boolean ok, String detail) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", ok);
        result.put("detail", detail);
        return result;
    }

    private Map<String, Object> checkDatabase() {
        try {
            Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
            return check(one != null && one == 1, "select 1");
        } catch (Exception e) {
            return check(false, "database unreachable");
        }
    }

    private Map<String, Object> checkMigrations() {
        try {
            MigrationInfo current = flyway.info().current();
            String version = current == null ? "none" : current.getVersion().getVersion();
            boolean ok = EXPECTED_MIGRATION.equals(version);
            return check(ok, "current " + version + ", expected " + EXPECTED_MIGRATION);
        } catch (Exception e) {
            return check(false, "migration state unavailable");
        }
    }

    private String probe(String nonce) {
        jdbc.update(
            "INSERT INTO health_probe (id, nonce, updated_at) VALUES (1, ?, now()) "
                + "ON CONFLICT (id) DO UPDATE SET nonce = EXCLUDED.nonce, updated_at = now()",
            nonce);
        return jdbc.queryForObject("SELECT nonce FROM health_probe WHERE id = 1", String.class);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health(@RequestParam(required = false) String nonce) {
        if (nonce != null && !NONCE.matcher(nonce).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid nonce"));
        }
        Map<String, Object> checks = new LinkedHashMap<>();
        Map<String, Object> database = checkDatabase();
        Map<String, Object> migrations = checkMigrations();
        checks.put("database", database);
        checks.put("migrations", migrations);
        boolean ok = (boolean) database.get("ok") && (boolean) migrations.get("ok");
        String echoed = nonce;
        if (nonce != null && ok) {
            try {
                echoed = probe(nonce);
            } catch (Exception e) {
                checks.put("database", check(false, "nonce round trip failed"));
                ok = false;
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app", APP_ID);
        body.put("status", ok ? "ok" : "fail");
        body.put("checks", checks);
        body.put("nonce", echoed);
        return ResponseEntity.status(ok ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }
}
