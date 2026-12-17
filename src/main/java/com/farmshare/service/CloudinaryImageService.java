
package com.farmshare.service;

import java.io.IOException;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CloudinaryImageService {

    private final Cloudinary cloudinary;

    public String uploadImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return null;
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "farmshare/equipment",
                            "resource_type", "image"
                    )
            );

            return (String) result.get("secure_url");

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to read equipment image.", e
            );
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to upload equipment image to Cloudinary.", e
            );
        }
    }
}
