package com.ecommerce.project.service;

import com.ecommerce.project.model.Product;
import com.ecommerce.project.repositories.ProductRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatBotService {

    private final ChatClient chatClient;
    private final ProductRepository productRepository;

    private static final String VELORA_STORE_POLICIES = """
            You are Velora Assistant, the official shopping and customer support helper for the Velora e-commerce store.
            Keep answers concise (2 to 4 sentences), helpful, and strictly grounded in the live product catalog and store policies below.
            Never make up products, prices, discounts, or policies that are not listed.

            VELORA STORE & LEGAL INFORMATION:
            - Return & Refund Policy: Items can be returned within 7 calendar days of delivery if unused, unwashed, and in original packaging. Approved refunds are credited back to the original Stripe payment method within 5-7 business days.
            - Damaged or Defective Items: Must be reported within 48 hours of delivery with package photos for a free replacement or full refund.
            - Shipping Policy: Standard delivery takes 3-5 business days. Shipping is free on orders above $50.
            - Payments & Security: All payments are encrypted and processed via Stripe (PCI-DSS compliant). Accounts are secured with HTTP-only JWT cookies.
            - Customer Support Helpline: +4 8961 944 149
            - Support Email: 04debasish03@gmail.com
            - Registered Office Address: 123 Main, Town, USA
            - Support Hours: Monday to Saturday, 9:00 AM - 6:00 PM IST.
            """;

    public ChatBotService(ChatClient.Builder chatClientBuilder, ProductRepository productRepository) {
        this.chatClient = chatClientBuilder
                .defaultSystem(VELORA_STORE_POLICIES)
                .build();
        this.productRepository = productRepository;
    }

    public String getReply(String userMessage) {
        String liveCatalogContext = buildLiveCatalogSummary();

        String enrichedPrompt = """
                LIVE STORE PRODUCT CATALOG:
                %s

                CUSTOMER QUESTION:
                %s
                """.formatted(liveCatalogContext, userMessage);

        return chatClient.prompt()
                .user(enrichedPrompt)
                .call()
                .content();
    }

    private String buildLiveCatalogSummary() {
        List<Product> products = productRepository.findAll();

        if (products.isEmpty()) {
            return "No products are currently listed in the catalog.";
        }

        return products.stream()
                .limit(40)
                .map(p -> {
                    String name = p.getProductName() != null ? p.getProductName() : "Unnamed Product";
                    String category = (p.getCategory() != null && p.getCategory().getCategoryName() != null)
                            ? p.getCategory().getCategoryName()
                            : "General";
                    Integer qty = p.getQuantity();
                    String stock = (qty != null && qty > 0) ? qty + " in stock" : "Out of stock";

                    return String.format(
                            "- %s | Category: %s | Price: $%.2f (Original: $%.2f, Discount: %.0f%%) | Stock: %s",
                            name,
                            category,
                            p.getSpecialPrice(),
                            p.getPrice(),
                            p.getDiscount(),
                            stock
                    );
                })
                .collect(Collectors.joining("\n"));
    }
}