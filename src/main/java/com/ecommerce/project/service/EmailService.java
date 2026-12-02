package com.ecommerce.project.service;

import com.ecommerce.project.payload.ContactRequestDTO;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderItemDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String storeEmail;

    // 1. Contact Form -> Sends user's question to your inbox
    public void sendContactEmail(ContactRequestDTO request) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(storeEmail);
        message.setTo(storeEmail);
        message.setReplyTo(request.getEmail());
        message.setSubject("New Contact Inquiry from " + request.getName());
        message.setText(
                "Name: " + request.getName() + "\n" +
                        "Email: " + request.getEmail() + "\n\n" +
                        "Message:\n" + request.getMessage()
        );
        mailSender.send(message);
    }

    // 2. Order Confirmation -> Sends receipt & product details to the customer
    public void sendOrderConfirmationEmail(String toEmail, OrderDTO order) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(storeEmail);
        message.setTo(toEmail);
        message.setSubject("Order Confirmed! Order #" + order.getOrderId());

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

        message.setText(body.toString());
        mailSender.send(message);
    }
}