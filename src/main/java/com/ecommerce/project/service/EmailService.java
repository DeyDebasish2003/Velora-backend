package com.ecommerce.project.service;

import com.ecommerce.project.payload.ContactRequestDTO;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderItemDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    @Value("${BREVO_SENDER_EMAIL:04debasish03@gmail.com}")
    private String brevoSenderEmail;

    @Value("${BREVO_SENDER_NAME:Velora}")
    private String brevoSenderName;

    @Value("${ADMIN_EMAIL:${spring.mail.username:04debasish03@gmail.com}}")
    private String storeEmail;

    private final RestClient restClient = RestClient.create();

    // 1. Contact Form -> Sends user's question to store inbox
    public void sendContactEmail(ContactRequestDTO request) {
        String textBody =
                "Name: " + request.getName() + "\n" +
                "Email: " + request.getEmail() + "\n\n" +
                "Message:\n" + request.getMessage();

        sendBrevoEmail(
                storeEmail,
                request.getEmail(),
                request.getName(),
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

        sendBrevoEmail(
                toEmail,
                null,
                null,
                "Order Confirmed! Order #" + order.getOrderId(),
                body.toString()
        );
    }

    // 3. Password Reset OTP -> Sends 6-digit OTP to user
    public void sendOtpEmail(String toEmail, String otp) {
        String textBody =
                "Hi,\n\n" +
                "Your Velora password reset OTP is: " + otp + "\n\n" +
                "This OTP is valid for 10 minutes. If you did not request this, please ignore this email.";

        sendBrevoEmail(
                toEmail,
                null,
                null,
                "Velora Password Reset OTP",
                textBody
        );
    }

    private void sendBrevoEmail(
            String to,
            String replyToEmail,
            String replyToName,
            String subject,
            String textContent) {

        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            throw new IllegalStateException("BREVO_API_KEY is not configured");
        }
        if (to == null || to.isBlank()) {
            throw new IllegalStateException("Recipient email address is missing");
        }
        if (brevoSenderEmail == null || brevoSenderEmail.isBlank()) {
            throw new IllegalStateException("BREVO_SENDER_EMAIL is not configured");
        }

        Map<String, Object> sender = new HashMap<>();
        sender.put("name", brevoSenderName != null && !brevoSenderName.isBlank() ? brevoSenderName.trim() : "Velora");
        sender.put("email", brevoSenderEmail.trim());

        Map<String, Object> recipient = new HashMap<>();
        recipient.put("email", to.trim());

        Map<String, Object> payload = new HashMap<>();
        payload.put("sender", sender);
        payload.put("to", List.of(recipient));
        payload.put("subject", subject);
        payload.put("textContent", textContent);

        if (replyToEmail != null && !replyToEmail.isBlank()) {
            Map<String, Object> replyTo = new HashMap<>();
            replyTo.put("email", replyToEmail.trim());
            if (replyToName != null && !replyToName.isBlank()) {
                replyTo.put("name", replyToName.trim());
            }
            payload.put("replyTo", replyTo);
        }

        try {
            ResponseEntity<String> response = restClient.post()
                    .uri("https://api.brevo.com/v3/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("api-key", brevoApiKey.trim())
                    .body(payload)
                    .retrieve()
                    .toEntity(String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Brevo API failed (" + response.getStatusCode() + "): " + response.getBody());
            }
        } catch (RestClientException ex) {
            throw new RuntimeException("Brevo API error: " + ex.getMessage(), ex);
        }
    }
}
