package com.hyperion.service;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {
    String saveProductImage(MultipartFile image);
}
