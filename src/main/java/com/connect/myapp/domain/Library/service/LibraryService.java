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
@org.springframework.transaction.annotation.Transactional
public class LibraryService {

    private final LibraryRepository libraryRepository;
    private final Path root = Paths.get("uploads/library");

    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize folder for upload!");
        }
    }

    @org.springframework.cache.annotation.CacheEvict(value = "latest_library", allEntries = true)
    public LibraryDocumentDTO addLink(String title, String url, String category, User uploader) {
        String finalCategory = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
        LibraryDocument doc = LibraryDocument.builder()
                .title(title.trim())
                .fileUrl(url.trim())
                .category(finalCategory)
                .fileType("URL")
                .uploader(uploader)
                .build();
        return mapToDTO(libraryRepository.save(doc));
    }

    public List<LibraryDocumentDTO> getAllDocuments() {
        return libraryRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @org.springframework.cache.annotation.Cacheable(value = "latest_library")
    public List<LibraryDocumentDTO> getLatestDocuments() {
        return libraryRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @org.springframework.cache.annotation.CacheEvict(value = "latest_library", allEntries = true)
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

    @org.springframework.cache.annotation.CacheEvict(value = "latest_library", allEntries = true)
    public void deleteDocument(Long id) {
        LibraryDocument doc = libraryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        
        // Delete file from filesystem if it exists and is a local file
        try {
            if (doc.getFileUrl() != null && doc.getFileUrl().contains("/")) {
                String filename = doc.getFileUrl().substring(doc.getFileUrl().lastIndexOf("/") + 1);
                if (filename != null && !filename.isEmpty()) {
                    Files.deleteIfExists(this.root.resolve(filename));
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to delete file for document " + id + ": " + e.getMessage());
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
