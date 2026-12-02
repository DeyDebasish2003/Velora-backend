package com.ecommerce.project.service;

import com.ecommerce.project.model.ProductImage;
import com.ecommerce.project.repositories.ProductImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

    @Autowired
    private ProductImageRepository productImageRepository;

    @Override
    public String uploadImage(String path, MultipartFile file) throws IOException {
        String originalFileName = file.getOriginalFilename();
        String extension = (originalFileName != null && originalFileName.contains("."))
                ? originalFileName.substring(originalFileName.lastIndexOf("."))
                : ".png";

        String imageId = UUID.randomUUID() + extension;

        ProductImage productImage = new ProductImage();
        productImage.setId(imageId);
        productImage.setContentType(file.getContentType());
        productImage.setData(file.getBytes());

        productImageRepository.save(productImage);
        return imageId;
    }
}