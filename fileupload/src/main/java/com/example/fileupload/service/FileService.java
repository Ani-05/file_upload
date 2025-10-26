package com.example.fileupload.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.fileupload.dto.FileContentResponseDTO;
import com.example.fileupload.dto.FileUpdateRequestDTO;
import com.example.fileupload.dto.FileUploadResponseDTO;
import com.example.fileupload.dto.FileWriteRequestDTO;
import com.example.fileupload.entity.FileMetaData;
import com.example.fileupload.enums.FileType;
import com.example.fileupload.enums.ProcessingStatus;
import com.example.fileupload.enums.StorageType;
import com.example.fileupload.exception.FileNotFFoundException;
import com.example.fileupload.exception.FileProcessingCause;
import com.example.fileupload.factory.FileProcessorFactory;
import com.example.fileupload.processor.FileProcessor;
import com.example.fileupload.repository.FileMetaDataRepo;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {
 

    private final FileStorageService fileStorageService;
    private final FileMetaDataRepo fileMetaDataRepo;
    private final FileProcessorFactory processorFactory;
    private final DynamicTableService dynamicTableService;
    
    // ========== CREATE/UPLOAD OPERATIONS ==========
    
    @Transactional
    public FileUploadResponseDTO uploadFileToFileSystem(MultipartFile file) {
        log.info("Uploading file to filesystem: {}", file.getOriginalFilename());
        validateFile(file);
        
        FileType fileType = determineFileType(file);
        String storedFileName = fileStorageService.storeFile(file);
        
        FileMetaData metadata = FileMetaData.builder()
            .originalFileName(file.getOriginalFilename())
            .storedFileName(storedFileName)
            .filePath(fileStorageService.getFileStorageLocation().resolve(storedFileName).toString())
            .fileType(fileType)
            .fileSize(file.getSize())
            .uploadedAt(LocalDateTime.now())
            .status(ProcessingStatus.UPLOADED)
            .storageType(StorageType.FILESYSTEM)
            .build();
        
        metadata = fileMetaDataRepo.save(metadata);

        if (fileType == FileType.CSV) {
            try {
                String tableName = dynamicTableService.createTableFromCsv(metadata.getId(), file);
                metadata.setDynamicTableName(tableName);
                metadata.setStatus(ProcessingStatus.COMPLETED);
                fileMetaDataRepo.save(metadata);
                log.info("Dynamic table created: {}", tableName);
            } catch (Exception e) {
                log.error("Failed to create dynamic table", e);
                metadata.setStatus(ProcessingStatus.FAILED);
                metadata.setErrorMessage("Failed to create table: " + e.getMessage());
                fileMetaDataRepo.save(metadata);
            }
        }

        log.info("File uploaded successfully with ID: {}", metadata.getId());
        
        return buildUploadResponse(metadata, "File uploaded to filesystem successfully");
    }
    
    @Transactional
    public FileUploadResponseDTO uploadFileToDatabase(MultipartFile file) {
        log.info("Uploading file to database: {}", file.getOriginalFilename());
        validateFile(file);
        
        FileType fileType = determineFileType(file);
        
        try {
            byte[] fileContent = file.getBytes();
            
            FileMetaData metadata = FileMetaData.builder()
                .originalFileName(file.getOriginalFilename())
                .fileType(fileType)
                .fileSize(file.getSize())
                .uploadedAt(LocalDateTime.now())
                .status(ProcessingStatus.UPLOADED)
                .storageType(StorageType.DATABASE)
                .fileContent(fileContent)
                .build();
            
            metadata = fileMetaDataRepo.save(metadata);
            if (fileType == FileType.CSV) {
                try {
                    String tableName = dynamicTableService.createTableFromCsv(metadata.getId(), file);
                    metadata.setDynamicTableName(tableName);
                    metadata.setStatus(ProcessingStatus.COMPLETED);
                    fileMetaDataRepo.save(metadata);
                    log.info("Dynamic table created: {}", tableName);
                } catch (Exception e) {
                    log.error("Failed to create dynamic table", e);
                    metadata.setStatus(ProcessingStatus.FAILED);
                    metadata.setErrorMessage("Failed to create table: " + e.getMessage());
                    fileMetaDataRepo.save(metadata);
                }
            }

            log.info("File uploaded to database successfully with ID: {}", metadata.getId());
            
            return buildUploadResponse(metadata, "File uploaded to database successfully");
            
        } catch (IOException e) {
            throw new FileProcessingCause("Failed to read file content: " + e.getMessage(), e);
        }
    }

     @Transactional(readOnly = true)
    public List<Map<String, Object>> getTableData(Long fileId) {
        FileMetaData metadata = fileMetaDataRepo.findById(fileId)
            .orElseThrow(() -> new FileNotFFoundException("File not found with id: " + fileId));
        
        if (metadata.getDynamicTableName() == null) {
            throw new IllegalStateException("No dynamic table exists for this file");
        }
        
        return dynamicTableService.getTableData(metadata.getDynamicTableName());
    }
    
    @Transactional(readOnly = true)
    public List<String> getTableColumns(Long fileId) {
        FileMetaData metadata = fileMetaDataRepo.findById(fileId)
            .orElseThrow(() -> new FileNotFFoundException("File not found with id: " + fileId));
        
        if (metadata.getDynamicTableName() == null) {
            throw new IllegalStateException("No dynamic table exists for this file");
        }
        
        return dynamicTableService.getTableColumns(metadata.getDynamicTableName());
    }

    @Transactional
    public FileUploadResponseDTO writeFile(FileWriteRequestDTO request) {
        log.info("Writing new file: {}", request.getFileName());
        
        FileProcessor processor = processorFactory.getProcessor(request.getFileType());
        StorageType storageType = request.getStorageType() != null ? 
            request.getStorageType() : StorageType.FILESYSTEM;
        
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            processor.writeContent(request.getContent(), outputStream);
            byte[] fileBytes = outputStream.toByteArray();
            
            String fileName = request.getFileName() != null ? 
                request.getFileName() : "generated-file" + request.getFileType().getExtension();
            
            FileMetaData metadata = FileMetaData.builder()
                .originalFileName(fileName)
                .fileType(request.getFileType())
                .fileSize((long) fileBytes.length)
                .uploadedAt(LocalDateTime.now())
                .status(ProcessingStatus.COMPLETED)
                .storageType(storageType)
                .build();
            
            if (storageType == StorageType.DATABASE) {
                metadata.setFileContent(fileBytes);
            } else {
                String storedFileName = fileStorageService.storeGeneratedFile(fileName, fileBytes);
                metadata.setStoredFileName(storedFileName);
                metadata.setFilePath(fileStorageService.getFileStorageLocation()
                    .resolve(storedFileName).toString());
            }
            
            metadata = fileMetaDataRepo.save(metadata);
            log.info("File written successfully with ID: {}", metadata.getId());
            
            return buildUploadResponse(metadata, "File created successfully");
            
        } catch (Exception e) {
            throw new FileProcessingCause("Failed to write file: " + e.getMessage(), e);
        }
    }
    
    // ========== READ OPERATIONS ==========
    
    @Transactional(readOnly = true)
    public FileContentResponseDTO readFile(Long fileId) {
        log.info("Reading file with ID: {}", fileId);
        
        FileMetaData metadata = fileMetaDataRepo.findById(fileId)
            .orElseThrow(() -> new FileNotFFoundException("File not found with id: " + fileId));
        
        FileProcessor processor = processorFactory.getProcessor(metadata.getFileType());
        
        try {
            String content;
            
            if (metadata.getStorageType() == StorageType.DATABASE) {
                try (InputStream inputStream = new ByteArrayInputStream(metadata.getFileContent())) {
                    content = processor.readContent(inputStream);
                }
            } else {
                try (InputStream inputStream = fileStorageService.loadFileAsInputStream(
                        metadata.getStoredFileName())) {
                    content = processor.readContent(inputStream);
                }
            }
            
            int totalLines = content.split("\n").length;
            String preview = content.length() > 500 ? content.substring(0, 500) + "..." : content;
            
            log.info("File read successfully: {} lines", totalLines);
            
            return FileContentResponseDTO.builder()
                .fileId(metadata.getId())
                .fileName(metadata.getOriginalFileName())
                .fileType(metadata.getFileType())
                .content(content)
                .totalLines(totalLines)
                .preview(preview)
                .build();
                
        } catch (Exception e) {
            throw new FileProcessingCause("Failed to read file: " + e.getMessage(), e);
        }
    }
    
    @Transactional(readOnly = true)
    public List<FileUploadResponseDTO> getAllFiles() {
        log.info("Fetching all files");
        return fileMetaDataRepo.findAll().stream()
            .map(metadata -> buildUploadResponse(metadata, null))
            .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<FileUploadResponseDTO> getFilesByType(FileType fileType) {
        log.info("Fetching files of type: {}", fileType);
        return fileMetaDataRepo.findByFileType(fileType).stream()
            .map(metadata -> buildUploadResponse(metadata, null))
            .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<FileUploadResponseDTO> searchFiles(String keyword) {
    log.info("Searching files with keyword: {}", keyword);
    return fileMetaDataRepo.findByOriginalFileNameContainingIgnoreCase(keyword).stream()
        .map(metadata -> buildUploadResponse(metadata, null))
        .collect(Collectors.toList());
}
    
    // ========== UPDATE OPERATIONS ==========
    
    @Transactional
    public FileUploadResponseDTO updateFile(Long fileId, FileUpdateRequestDTO request) {
        log.info("Updating file with ID: {}", fileId);
        
        FileMetaData metadata = fileMetaDataRepo.findById(fileId)
            .orElseThrow(() -> new FileNotFFoundException("File not found with id: " + fileId));
        
        FileProcessor processor = processorFactory.getProcessor(metadata.getFileType());
        
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            processor.writeContent(request.getContent(), outputStream);
            byte[] newContent = outputStream.toByteArray();
            
            if (metadata.getStorageType() == StorageType.DATABASE) {
                metadata.setFileContent(newContent);
            } else {
                fileStorageService.deleteFile(metadata.getStoredFileName());
                String newFileName = fileStorageService.storeGeneratedFile(
                    metadata.getOriginalFileName(), newContent);
                metadata.setStoredFileName(newFileName);
                metadata.setFilePath(fileStorageService.getFileStorageLocation()
                    .resolve(newFileName).toString());
            }
            
            if (request.getFileName() != null && !request.getFileName().isEmpty()) {
                metadata.setOriginalFileName(request.getFileName());
            }
            
            metadata.setFileSize((long) newContent.length);
            metadata.setUpdatedAt(LocalDateTime.now());
            metadata.setStatus(ProcessingStatus.COMPLETED);
            
            metadata = fileMetaDataRepo.save(metadata);
            log.info("File updated successfully: {}", fileId);
            
            return buildUploadResponse(metadata, "File updated successfully");
            
        } catch (Exception e) {
            throw new FileProcessingCause("Failed to update file: " + e.getMessage(), e);
        }
    }
    
    // ========== DELETE OPERATIONS ==========
    
    @Transactional
    public void deleteFile(Long fileId) {
        log.info("Deleting file with ID: {}", fileId);
        
        FileMetaData metadata = fileMetaDataRepo.findById(fileId)
            .orElseThrow(() -> new FileNotFFoundException("File not found with id: " + fileId));
        
        if (metadata.getDynamicTableName() != null) {
            try {
                dynamicTableService.deleteTable(metadata.getDynamicTableName());
            } catch (Exception e) {
                log.error("Failed to delete dynamic table", e);
            }
        }

        if (metadata.getStorageType() == StorageType.FILESYSTEM) {
            fileStorageService.deleteFile(metadata.getStoredFileName());
        }
        
        fileMetaDataRepo.delete(metadata);
        log.info("File deleted successfully: {}", fileId);
    }


    
    // ========== HELPER METHODS ==========
    
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Cannot upload empty file");
        }
        
        if (file.getOriginalFilename() == null || file.getOriginalFilename().isEmpty()) {
            throw new IllegalArgumentException("File name cannot be empty");
        }
    }
    
    private FileType determineFileType(MultipartFile file) {
        String contentType = file.getContentType();
        
        try {
            if (contentType != null) {
                return FileType.fromMimeType(contentType);
            } else {
                return FileType.fromExtension(file.getOriginalFilename());
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Unsupported file type. Supported types: CSV, PDF, XLSX");
        }
    }
    
    private FileUploadResponseDTO buildUploadResponse(FileMetaData metadata, String message) {
        return FileUploadResponseDTO.builder()
            .fileId(metadata.getId())
            .fileName(metadata.getOriginalFileName())
            .fileType(metadata.getFileType())
            .fileSize(metadata.getFileSize())
            .uploadedAt(metadata.getUploadedAt())
            .status(metadata.getStatus())
            .storageType(metadata.getStorageType())
            .message(message)
            .build();
    }
}


