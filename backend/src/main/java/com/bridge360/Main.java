package com.bridge360;

import com.bridge360.database.Database;
import com.bridge360.vacancy.controller.VacancyServlet;
import com.bridge360.vacancy.repository.VacancyRepository;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

public class Main {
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
        System.out.println("Bridge360: http://127.0.0.1:" + tomcat.getConnector().getLocalPort() + "/api/v1/vacancies");
        tomcat.getServer().await();
    }

    static Tomcat startServer(int port, Database database) throws LifecycleException {
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(".tomcat");
        tomcat.setPort(port);
        tomcat.getConnector().setProperty("address", "127.0.0.1");

        Context context = tomcat.addContext("", null);
        var vacancies = new VacancyRepository(database.entityManagerFactory());
        Tomcat.addServlet(context, "vacancies", new VacancyServlet(vacancies));
        context.addServletMappingDecoded("/api/v1/vacancies", "vacancies");

        tomcat.start();
        return tomcat;
    }
}
