package com.ecommerce.project.controller;

import com.ecommerce.project.payload.APIResponse;
import com.ecommerce.project.payload.ContactRequestDTO;
import com.ecommerce.project.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
public class ContactController {

    @Autowired
    private EmailService emailService;

    @PostMapping("/contact")
    public ResponseEntity<APIResponse> sendContactMessage(@Valid @RequestBody ContactRequestDTO request) {
        emailService.sendContactEmail(request);
        return ResponseEntity.ok(new APIResponse("Message sent successfully!", true));
    }
}