package com.ecommerce.project.controller;

import com.ecommerce.project.payload.ChatRequestDTO;
import com.ecommerce.project.payload.ChatResponseDTO;
import com.ecommerce.project.service.ChatBotService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
public class ChatBotController {

    @Autowired
    private ChatBotService chatBotService;


    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OK");
    }
    @PostMapping("/chat")
    public ResponseEntity<ChatResponseDTO> chat(@Valid @RequestBody ChatRequestDTO request) {
        try {
            String reply = chatBotService.getReply(request.getMessage());
            return ResponseEntity.ok(new ChatResponseDTO(reply));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new ChatResponseDTO(
                            "AI service is temporarily unavailable. Please verify your Gemini API key or call +4 8961 944 149."
                    ));
        }
    }
}