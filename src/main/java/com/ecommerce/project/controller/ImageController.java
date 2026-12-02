package com.ecommerce.project.controller;

import com.ecommerce.project.repositories.ProductImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/images")
public class ImageController {

    @Autowired
    private ProductImageRepository productImageRepository;

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getImage(@PathVariable String id) {
        return productImageRepository.findById(id)
                .map(img -> {
                    String type = (img.getContentType() != null && !img.getContentType().isBlank())
                            ? img.getContentType()
                            : MediaType.APPLICATION_OCTET_STREAM_VALUE;

                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(type))
                            .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic())
                            .body(img.getData());
                })
                .orElse(ResponseEntity.notFound().build());
    }
}