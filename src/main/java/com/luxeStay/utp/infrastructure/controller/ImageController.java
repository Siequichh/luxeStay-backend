package com.luxeStay.utp.infrastructure.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * Subida de imágenes a Cloudinary.
 * Accesible para HOTEL_MANAGER y ADMIN (ruta /manager/** cubre ambos según SecurityConfig).
 * Retorna la URL segura de Cloudinary lista para guardar en RoomImage / Hotel.
 */
@RestController
@RequestMapping("/api/v1/manager/images")
@RequiredArgsConstructor
public class ImageController {

    private final Cloudinary cloudinary;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> upload(
            @RequestParam("file") MultipartFile file) throws IOException {

        Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap("folder", "luxestay", "resource_type", "image"));

        return ResponseEntity.ok(Map.of("url", (String) result.get("secure_url")));
    }
}
