package com.bridge360.vacancy.controller;

import com.bridge360.server.JsonResponse;
import com.bridge360.vacancy.repository.VacancyRepository;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

public class VacancyServlet extends HttpServlet {
    private final VacancyRepository vacancies;

    public VacancyServlet(VacancyRepository vacancies) {
        this.vacancies = vacancies;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String role = request.getHeader("X-Role");
        if ("RECRUITER".equals(role)) {
            JsonResponse.send(response, HttpServletResponse.SC_OK, vacancies.findAll());
        } else if ("COMPANY".equals(role)) {
            long companyId;
            try {
                companyId = Long.parseLong(request.getHeader("X-Company-Id"));
                if (companyId <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                JsonResponse.send(response, HttpServletResponse.SC_BAD_REQUEST,
                        Map.of("error", "Укажите положительный X-Company-Id"));
                return;
            }
            JsonResponse.send(response, HttpServletResponse.SC_OK, vacancies.findByCompanyId(companyId));
        } else {
            JsonResponse.send(response, HttpServletResponse.SC_FORBIDDEN,
                    Map.of("error", "Укажите X-Role со значением RECRUITER или COMPANY"));
        }
    }
}
