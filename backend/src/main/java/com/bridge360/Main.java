package com.bridge360;

import com.bridge360.module.ApplicationModule;
import com.bridge360.candidate.module.CandidateModule;
import com.bridge360.database.Database;
import com.bridge360.module.Module;
import com.bridge360.server.ApiServlet;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.module.VacancyModule;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import com.bridge360.module.MatchingModule;
import com.bridge360.module.RelocationModule;
import com.bridge360.module.AnalyticsModule;

import java.util.List;

public class Main {
    private static final String BIND_ADDRESS = System.getenv().getOrDefault("BIND_ADDRESS", "127.0.0.1");
    private static final List<Module> MODULES = List.of(
            new VacancyModule(),
            new CandidateModule(),
            new MatchingModule(),
            new ApplicationModule(),
            new RelocationModule(),
            new AnalyticsModule()
    );

    public static void main(String[] args) throws LifecycleException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Database database = Database.fromEnvironment();
        Tomcat tomcat;
        try {
            tomcat = startServer(port, database);
        } catch (LifecycleException | RuntimeException e) {
            database.close();
            throw e;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try (database) {
                tomcat.stop();
                tomcat.destroy();
            } catch (LifecycleException e) {
                System.err.println("Ошибка остановки Tomcat: " + e.getMessage());
            }
        }, "bridge360-shutdown"));
        System.out.println("Bridge360: http://" + BIND_ADDRESS + ":" + tomcat.getConnector().getLocalPort());
        tomcat.getServer().await();
    }

    public static Tomcat startServer(int port, Database database) throws LifecycleException {
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(".tomcat");
        tomcat.setPort(port);
        tomcat.getConnector().setProperty("address", BIND_ADDRESS);

        Context context = tomcat.addContext("", null);

        // Health endpoint
        com.bridge360.server.HealthServlet healthServlet = new com.bridge360.server.HealthServlet();
        Tomcat.addServlet(context, "health", healthServlet);
        context.addServletMappingDecoded("/health", "health");

        // API router with modules
        Router router = new Router();
        AppContext appContext = new AppContext(database.entityManagerFactory());
        for (Module module : MODULES) {
            module.register(router, appContext);
        }
        ApiServlet apiServlet = new ApiServlet(router);
        Tomcat.addServlet(context, "api", apiServlet);
        context.addServletMappingDecoded("/api/v1/*", "api");

        tomcat.start();
        return tomcat;
    }
}
