package com.example.healthrx_assignment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AssignmentRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AssignmentRunner.class);

    private final RestTemplate restTemplate;

    @Value("${app.candidate.name}")
    private String name;

    @Value("${app.candidate.regNo}")
    private String regNo;

    @Value("${app.candidate.email}")
    private String email;

    @Value("${app.urls.generateWebhook}")
    private String url;

    public AssignmentRunner(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            log.info("Running startup job...");

            GenerateWebhookResponse response = callGenerateWebhook();

            String finalQuery = getFinalSQL();

            sendFinalQuery(response.getWebhook(), response.getAccessToken(), finalQuery);

        } catch (Exception e) {
            log.error("Error occurred", e);
        }
    }

    private GenerateWebhookResponse callGenerateWebhook() {
        GenerateWebhookRequest request =
                new GenerateWebhookRequest(name, regNo, email);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<GenerateWebhookRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<GenerateWebhookResponse> response =
                restTemplate.postForEntity(url, entity, GenerateWebhookResponse.class);

        return response.getBody();
    }

    private void sendFinalQuery(String webhook, String token, String sql) {
        FinalQueryRequest body = new FinalQueryRequest(sql);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", token);

        HttpEntity<FinalQueryRequest> entity = new HttpEntity<>(body, headers);

        restTemplate.postForEntity(webhook, entity, String.class);

        log.info("SQL submitted successfully!");
    }

    // ✅ SQL FROM QUESTION 1 (already filled)
    private String getFinalSQL() {
        return "WITH filtered_payments AS (" +
                "SELECT EMP_ID, AMOUNT FROM PAYMENTS WHERE DAY(PAYMENT_TIME) <> 1" +
                "), employee_totals AS (" +
                "SELECT e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB, e.DEPARTMENT, SUM(f.AMOUNT) AS SALARY " +
                "FROM EMPLOYEE e JOIN filtered_payments f ON e.EMP_ID = f.EMP_ID " +
                "GROUP BY e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB, e.DEPARTMENT" +
                "), department_max AS (" +
                "SELECT DEPARTMENT, MAX(SALARY) AS MAX_SALARY FROM employee_totals GROUP BY DEPARTMENT" +
                ")" +
                "SELECT d.DEPARTMENT_NAME, et.SALARY, " +
                "CONCAT(et.FIRST_NAME, ' ', et.LAST_NAME) AS EMPLOYEE_NAME, " +
                "TIMESTAMPDIFF(YEAR, et.DOB, CURDATE()) AS AGE " +
                "FROM employee_totals et " +
                "JOIN department_max dm ON et.DEPARTMENT = dm.DEPARTMENT AND et.SALARY = dm.MAX_SALARY " +
                "JOIN DEPARTMENT d ON d.DEPARTMENT_ID = et.DEPARTMENT;";
    }
}
