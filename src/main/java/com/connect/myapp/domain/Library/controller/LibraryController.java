package com.connect.myapp.domain.Library.controller;

import com.connect.myapp.domain.Library.dto.LibraryDocumentDTO;
import com.connect.myapp.domain.Library.service.LibraryService;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<LibraryDocumentDTO>> getAllDocuments() {
        return ResponseEntity.ok(libraryService.getAllDocuments());
    }

    @GetMapping("/latest")
    public ResponseEntity<List<LibraryDocumentDTO>> getLatestDocuments() {
        return ResponseEntity.ok(libraryService.getLatestDocuments());
    }

    @PostMapping("/add")
    public ResponseEntity<?> addLibraryLink(
            @RequestParam("title") String title,
            @RequestParam("url") String url,
            @RequestParam(value = "category", defaultValue = "General") String category,
            @RequestHeader("X-User-Id") UUID uploaderId) {

        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (uploader.getRole() != UserRole.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Only admins can manage the library.");
        }

        LibraryDocumentDTO doc = libraryService.addLink(title, url, category, uploader);
        return ResponseEntity.ok(doc);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDocument(@PathVariable Long id, @RequestHeader("X-User-Id") UUID actorId) {
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (actor.getRole() != UserRole.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Only admins can delete documents.");
        }

        libraryService.deleteDocument(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> editLibraryLink(
            @PathVariable Long id,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "url", required = false) String url,
            @RequestParam(value = "category", required = false) String category,
            @RequestHeader("X-User-Id") UUID actorId) {

        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (actor.getRole() != UserRole.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Only admins can edit documents.");
        }

        LibraryDocumentDTO doc = libraryService.editLink(id, title, url, category);
        return ResponseEntity.ok(doc);
    }

    @GetMapping("/download/{filename:.+}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String filename) {
        try {
            Path file = libraryService.getFile(filename);
            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() || resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"" + resource.getFilename() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
