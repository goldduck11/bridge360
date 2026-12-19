package com.bridge360.support;

import com.bridge360.Main;
import com.bridge360.company.model.Company;
import com.bridge360.company.repository.CompanyRepository;
import com.bridge360.database.Database;
import org.apache.catalina.startup.Tomcat;

import java.util.Map;
import java.util.UUID;

public final class ApiTestServer implements AutoCloseable {
    private final Database database;
    private final Tomcat tomcat;
    private final String baseUrl;

    private ApiTestServer(Database database, Tomcat tomcat, String baseUrl) {
        this.database = database;
        this.tomcat = tomcat;
        this.baseUrl = baseUrl;
    }

    public static ApiTestServer start() {
        return start("jdbc:h2:mem:test-" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "create-drop", true);
    }

    public static ApiTestServer start(String dbUrl, String hbm2ddl, boolean seedCompanies) {
        Database database = new Database(dbUrl, "sa", "", Map.of("hibernate.hbm2ddl.auto", hbm2ddl));
        try {
            if (seedCompanies) {
                CompanyRepository companies = new CompanyRepository(database.entityManagerFactory());
                if (companies.findAll().isEmpty()) {
                    companies.save(new Company("Компания Альфа"));
                    companies.save(new Company("Компания Бета"));
                }
            }
            Tomcat tomcat = Main.startServer(0, database);
            return new ApiTestServer(database, tomcat, "http://127.0.0.1:" + tomcat.getConnector().getLocalPort());
        } catch (Exception exception) {
            database.close();
            throw new IllegalStateException("Cannot start test server", exception);
        }
    }

    public String baseUrl() {
        return baseUrl;
    }

    @Override
    public void close() {
        try {
            tomcat.stop();
            tomcat.destroy();
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot stop test server", exception);
        } finally {
            database.close();
        }
    }
}