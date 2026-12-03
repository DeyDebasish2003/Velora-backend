package com.ecommerce.project.service;

import com.ecommerce.project.payload.ContactRequestDTO;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderItemDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    @Value("${RESEND_API_KEY:}")
    private String resendApiKey;

    @Value("${RESEND_FROM_EMAIL:Velora <onboarding@resend.dev>}")
    private String fromEmail;

    @Value("${ADMIN_EMAIL:${spring.mail.username:}}")
    private String storeEmail;

    private final RestTemplate restTemplate = new RestTemplate();

    // 1. Contact Form -> Sends user's question to your inbox
    public void sendContactEmail(ContactRequestDTO request) {
        String textBody =
                "Name: " + request.getName() + "\n" +
                "Email: " + request.getEmail() + "\n\n" +
                "Message:\n" + request.getMessage();

        sendResendEmail(
                storeEmail,
                request.getEmail(),
                "New Contact Inquiry from " + request.getName(),
                textBody
        );
    }

    // 2. Order Confirmation -> Sends receipt & product details to the customer
    public void sendOrderConfirmationEmail(String toEmail, OrderDTO order) {
        StringBuilder body = new StringBuilder();
        body.append("Hi,\n\nThank you for your order! Your order has been placed successfully.\n\n");
        body.append("Order ID: #").append(order.getOrderId()).append("\n");
        body.append("Order Date: ").append(order.getOrderDate()).append("\n");
        body.append("Status: ").append(order.getOrderStatus()).append("\n\n");
        body.append("Items Ordered:\n");
        body.append("----------------------------------------\n");

        if (order.getOrderItems() != null) {
            for (OrderItemDTO item : order.getOrderItems()) {
                String name = item.getProduct() != null
                        ? item.getProduct().getProductName()
                        : "Product";
                body.append(String.format("- %s | Qty: %d | Price: $%.2f\n",
                        name, item.getQuantity(), item.getOrderedProductPrice()));
            }
        }

        body.append("----------------------------------------\n");
        body.append(String.format("Total Amount: $%.2f\n\n", order.getTotalAmount()));
        body.append("We will notify you when your items ship.\n");

        sendResendEmail(
                toEmail,
                null,
                "Order Confirmed! Order #" + order.getOrderId(),
                body.toString()
        );
    }

    private void sendResendEmail(String to, String replyTo, String subject, String textContent) {
        if (resendApiKey == null || resendApiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY is not configured");
        }
        if (to == null || to.isBlank()) {
            throw new IllegalStateException("Recipient email address is missing");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(resendApiKey.trim());

        Map<String, Object> payload = new HashMap<>();
        payload.put("from", fromEmail);
        payload.put("to", List.of(to.trim()));
        payload.put("subject", subject);
        payload.put("text", textContent);
        if (replyTo != null && !replyTo.isBlank()) {
            payload.put("reply_to", replyTo.trim());
        }

        try {
            HttpEntity> entity = new HttpEntity<>(payload, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    "https://api.resend.com/emails",
                    entity,
                    String.class
            );
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Resend API failed (" + response.getStatusCode() + "): " + response.getBody());
            }
        } catch (RestClientException ex) {
            throw new RuntimeException("Failed to send email via Resend API", ex);
        }
    }
}
