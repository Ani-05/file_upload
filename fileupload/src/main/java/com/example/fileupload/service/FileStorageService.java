package com.example.fileupload.service;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;  // ← CORRECT: java.nio.file.Path (NOT jakarta.persistence)
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;  // ← CORRECT: Spring's @Value
import org.springframework.stereotype.Service;  // ← ADD: @Service annotation
import org.springframework.web.multipart.MultipartFile;

import com.example.fileupload.exception.FileStorageException;

@Service  // ← ADD: Mark as Spring service
public class FileStorageService {
    private final Path fileStorageLocation;
    
    public FileStorageService(@Value("${file.upload-dir}") String uploadDir) {  // ← CORRECT: Use Spring's @Value
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();  // ← REMOVE cast
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not create upload directory", e);
        }
    }
    
    public String storeFile(MultipartFile file) {
        String fileName = generateUniqueFileName(file.getOriginalFilename());
        
        try {
            Path targetLocation = this.fileStorageLocation.resolve(fileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException e) {
            throw new FileStorageException("Failed to store file " + fileName, e);
        }
    }
    
    public InputStream loadFileAsInputStream(String fileName) {
        try {
            Path filePath = this.fileStorageLocation.resolve(fileName).normalize();
            return new BufferedInputStream(Files.newInputStream(filePath));
        } catch (IOException e) {
            throw new FileStorageException("Failed to load file " + fileName, e);
        }
    }
    
    public String storeGeneratedFile(String fileName, byte[] content) {
        String uniqueFileName = generateUniqueFileName(fileName);
        
        try {
            Path targetLocation = this.fileStorageLocation.resolve(uniqueFileName);
            Files.write(targetLocation, content);
            return uniqueFileName;
        } catch (IOException e) {
            throw new FileStorageException("Failed to store generated file", e);
        }
    }
    
    public void deleteFile(String fileName) {
        try {
            Path filePath = this.fileStorageLocation.resolve(fileName).normalize();
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new FileStorageException("Failed to delete file " + fileName, e);
        }
    }
    
    private String generateUniqueFileName(String originalFileName) {
        String extension = "";
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex > 0) {
            extension = originalFileName.substring(dotIndex);
        }
        return UUID.randomUUID().toString() + extension;
    }
    
    public Path getFileStorageLocation() {
        return fileStorageLocation;
    }
}