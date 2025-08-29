package com.example.demo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.Map;

@SpringBootApplication
public class DemoApplication implements CommandLineRunner {

    private static final String GENERATE_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    private static final String NAME = "John Doe";
    private static final String REG_NO = "REG12347"; // change your RegNo
    private static final String EMAIL = "john@example.com";

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        RestTemplate restTemplate = new RestTemplate();

        // Step 1: Call generateWebhook API
        Map<String, String> body = Map.of(
                "name", NAME,
                "regNo", REG_NO,
                "email", EMAIL
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(GENERATE_URL, request, Map.class);

        String webhookUrl = (String) response.getBody().get("webhook");
        String accessToken = (String) response.getBody().get("accessToken");

        System.out.println("Webhook URL: " + webhookUrl);
        System.out.println("Access Token: " + accessToken);

        // Step 2: Choose SQL query
        String sqlQuery;
        int lastTwoDigits = Integer.parseInt(REG_NO.replaceAll("\\D", "").substring(REG_NO.length() - 2));

        if (lastTwoDigits % 2 == 1) {
            // SQL Question 1
            sqlQuery = """
                    SELECT 
                        p.AMOUNT AS SALARY,
                        CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,
                        TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
                        d.DEPARTMENT_NAME
                    FROM PAYMENTS p
                    JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID
                    JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
                    WHERE DAY(p.PAYMENT_TIME) <> 1
                    ORDER BY p.AMOUNT DESC
                    LIMIT 1;
                    """;
        } else {
            // SQL Question 2
            sqlQuery = """
                    SELECT 
                        e1.EMP_ID,
                        e1.FIRST_NAME,
                        e1.LAST_NAME,
                        d.DEPARTMENT_NAME,
                        COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT
                    FROM EMPLOYEE e1
                    JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID
                    LEFT JOIN EMPLOYEE e2 
                        ON e1.DEPARTMENT = e2.DEPARTMENT 
                       AND e2.DOB > e1.DOB
                    GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME
                    ORDER BY e1.EMP_ID DESC;
                    """;
        }

        // Step 3: Submit SQL query to webhook with JWT
        HttpHeaders postHeaders = new HttpHeaders();
        postHeaders.setContentType(MediaType.APPLICATION_JSON);
        postHeaders.setBearerAuth(accessToken);

        Map<String, String> sqlBody = Map.of("finalQuery", sqlQuery);
        HttpEntity<Map<String, String>> sqlRequest = new HttpEntity<>(sqlBody, postHeaders);

        ResponseEntity<String> finalResponse =
                restTemplate.postForEntity(webhookUrl, sqlRequest, String.class);

        System.out.println("Final Response: " + finalResponse.getBody());
    }
}
