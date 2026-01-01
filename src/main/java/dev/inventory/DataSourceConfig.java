package dev.inventory;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        String explicitUrl = env.getProperty("SPRING_DATASOURCE_URL");
        String databaseUrl = env.getProperty("DATABASE_URL");
        if (explicitUrl != null && !explicitUrl.isBlank()) {
            config.setJdbcUrl(explicitUrl);
            config.setUsername(env.getProperty("SPRING_DATASOURCE_USERNAME"));
            config.setPassword(env.getProperty("SPRING_DATASOURCE_PASSWORD"));
        } else if (databaseUrl != null && !databaseUrl.isBlank()) {
            URI uri = URI.create(databaseUrl.replaceFirst("^postgresql://", "postgres://"));
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            config.setJdbcUrl("jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath()
                + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : ""));
            String userInfo = uri.getRawUserInfo();
            if (userInfo != null) {
                int colon = userInfo.indexOf(':');
                String user = colon >= 0 ? userInfo.substring(0, colon) : userInfo;
                String password = colon >= 0 ? userInfo.substring(colon + 1) : "";
                config.setUsername(URLDecoder.decode(user, StandardCharsets.UTF_8));
                config.setPassword(URLDecoder.decode(password, StandardCharsets.UTF_8));
            }
        } else {
            config.setJdbcUrl("jdbc:postgresql://localhost:5432/postgres");
        }
        config.setConnectionTimeout(2000);
        config.setValidationTimeout(2000);
        config.setInitializationFailTimeout(-1);
        config.setMaximumPoolSize(5);
        return new HikariDataSource(config);
    }
}
