package com.connect.myapp.config.cloudinary;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-key}") String apiKey,
            @Value("${cloudinary.api-secret}") String apiSecret) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }

    public String uploadImage(MultipartFile file) throws IOException {
        Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", "broadcasts"
        ));
        
        String url = uploadResult.get("secure_url").toString();
        
        // Inject transformations into the URL for optimization
        // f_auto: Auto format (WebP/AVIF)
        // q_auto: Auto quality compression
        // w_1200,c_limit: Resize to max 1200px width (don't upscale)
        if (url.contains("/upload/")) {
            url = url.replace("/upload/", "/upload/f_auto,q_auto,w_1200,c_limit/");
        }
        
        return url;
    }
}
