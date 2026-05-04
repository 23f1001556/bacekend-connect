package com.connect.myapp.domain.Library.service;

import com.connect.myapp.domain.Library.dto.LibraryDocumentDTO;
import com.connect.myapp.domain.Library.entity.LibraryDocument;
import com.connect.myapp.domain.Library.repository.LibraryRepository;
import com.connect.myapp.domain.Users.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LibraryService {

    private final LibraryRepository libraryRepository;
    private final Path root = Paths.get("uploads/library");

    // Simple cache to minimize DB hits for free tier
    private List<LibraryDocumentDTO> cachedLatestDocs = null;
    private long lastCacheUpdate = 0;
    private static final long CACHE_TTL = 10 * 60 * 1000; // 10 minutes

    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize folder for upload!");
        }
    }

    public LibraryDocumentDTO addLink(String title, String url, String category, User uploader) {
        String finalCategory = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
        LibraryDocument doc = LibraryDocument.builder()
                .title(title.trim())
                .fileUrl(url.trim())
                .category(finalCategory)
                .fileType("URL")
                .uploader(uploader)
                .build();
        LibraryDocumentDTO saved = mapToDTO(libraryRepository.save(doc));
        // Invalidate cache
        cachedLatestDocs = null;
        return saved;
    }

    public List<LibraryDocumentDTO> getAllDocuments() {
        return libraryRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public List<LibraryDocumentDTO> getLatestDocuments() {
        long now = System.currentTimeMillis();
        if (cachedLatestDocs != null && (now - lastCacheUpdate) < CACHE_TTL) {
            return cachedLatestDocs;
        }

        List<LibraryDocumentDTO> freshDocs = libraryRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
        
        cachedLatestDocs = freshDocs;
        lastCacheUpdate = now;
        return freshDocs;
    }

    public LibraryDocumentDTO editLink(Long id, String title, String url, String category) {
        LibraryDocument doc = libraryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        
        if (title != null && !title.trim().isEmpty()) {
            doc.setTitle(title.trim());
        }
        if (url != null && !url.trim().isEmpty()) {
            doc.setFileUrl(url.trim());
        }
        if (category != null && !category.trim().isEmpty()) {
            doc.setCategory(category.trim());
        }
        
        return mapToDTO(libraryRepository.save(doc));
    }

    public void deleteDocument(Long id) {
        LibraryDocument doc = libraryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        
        // Delete file from filesystem
        try {
            String filename = doc.getFileUrl().substring(doc.getFileUrl().lastIndexOf("/") + 1);
            Files.deleteIfExists(this.root.resolve(filename));
        } catch (IOException e) {
            // Log error but continue deleting from DB
        }
        
        libraryRepository.delete(doc);
    }

    public Path getFile(String filename) {
        return root.resolve(filename);
    }

    private LibraryDocumentDTO mapToDTO(LibraryDocument doc) {
        return LibraryDocumentDTO.builder()
                .id(doc.getId())
                .title(doc.getTitle())
                .category(doc.getCategory())
                .description(doc.getDescription())
                .fileUrl(doc.getFileUrl())
                .fileName(doc.getFileName())
                .fileType(doc.getFileType())
                .fileSize(doc.getFileSize())
                .uploaderName(doc.getUploader().getFirstName() + " " + doc.getUploader().getLastName())
                .createdAt(doc.getCreatedAt())
                .build();
    }
}
