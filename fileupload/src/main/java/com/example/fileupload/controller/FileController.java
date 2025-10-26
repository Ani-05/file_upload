package com.example.fileupload.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.fileupload.dto.FileContentResponseDTO;
import com.example.fileupload.dto.FileUpdateRequestDTO;
import com.example.fileupload.dto.FileUploadResponseDTO;
import com.example.fileupload.dto.FileWriteRequestDTO;
import com.example.fileupload.enums.FileType;
import com.example.fileupload.service.FileService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController 
@RequestMapping("/api/files")  
@RequiredArgsConstructor
@Slf4j
public class FileController {
   
    private final FileService fileService;
    
    // - CREATE/UPLOAD ENDPOINTS -
    
    /**
     POST /api/files/upload/filesystem
     */
    @PostMapping("/upload/filesystem")
    public ResponseEntity<FileUploadResponseDTO> uploadToFileSystem(
            @RequestParam("file") MultipartFile file) {
        log.info("Upload request (filesystem): {}", file.getOriginalFilename());
        FileUploadResponseDTO response = fileService.uploadFileToFileSystem(file);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    /**
      POST /api/files/upload/database
     */
    @PostMapping("/upload/database")
    public ResponseEntity<FileUploadResponseDTO> uploadToDatabase(
            @RequestParam("file") MultipartFile file) {
        log.info("Upload request (database): {}", file.getOriginalFilename());
        FileUploadResponseDTO response = fileService.uploadFileToDatabase(file);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    /**
    Create new file from content
    POST /api/files/write
     */
    @PostMapping("/write")
    public ResponseEntity<FileUploadResponseDTO> writeFile(@RequestBody FileWriteRequestDTO request) {
        log.info("Write file request: {}", request.getFileName());
        FileUploadResponseDTO response = fileService.writeFile(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
  
    /**
    GET /api/files/{fileId}
     */
    @GetMapping("/{fileId}")
    public ResponseEntity<FileContentResponseDTO> readFile(@PathVariable Long fileId) {
        log.info("Read file request: {}", fileId);
        FileContentResponseDTO response = fileService.readFile(fileId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{fileId}/table-data")
    public ResponseEntity<List<Map<String, Object>>> getTableData(@PathVariable Long fileId) {
        log.info("Get table data request: {}", fileId);
        List<Map<String, Object>> data = fileService.getTableData(fileId);
        return ResponseEntity.ok(data);
    }
    
    @GetMapping("/{fileId}/columns")
    public ResponseEntity<List<String>> getTableColumns(@PathVariable Long fileId) {
        log.info("Get table columns request: {}", fileId);
        List<String> columns = fileService.getTableColumns(fileId);
        return ResponseEntity.ok(columns);
    }
    
    @GetMapping
    public ResponseEntity<List<FileUploadResponseDTO>> getAllFiles() {
        log.info("Get all files request");
        List<FileUploadResponseDTO> files = fileService.getAllFiles();
        return ResponseEntity.ok(files);
    }


    @GetMapping("/type/{fileType}")
    public ResponseEntity<List<FileUploadResponseDTO>> getFilesByType(
            @PathVariable FileType fileType) {
        log.info("Get files by type: {}", fileType);
        List<FileUploadResponseDTO> files = fileService.getFilesByType(fileType);
        return ResponseEntity.ok(files);
    }
    
    /**
    GET /api/files/search?keyword=test
     */
    @GetMapping("/search")
    public ResponseEntity<List<FileUploadResponseDTO>> searchFiles(
            @RequestParam String keyword) {
        log.info("Search files with keyword: {}", keyword);
        List<FileUploadResponseDTO> files = fileService.searchFiles(keyword);
        return ResponseEntity.ok(files);
    }

    /**
     Update file 
     PUT /api/files/{fileId}
     */
    @PutMapping("/{fileId}")
    public ResponseEntity<FileUploadResponseDTO> updateFile(
            @PathVariable Long fileId,
            @RequestBody FileUpdateRequestDTO request) {
        log.info("Update file request: {}", fileId);
        FileUploadResponseDTO response = fileService.updateFile(fileId, request);
        return ResponseEntity.ok(response);
    }
    
    
    /**
     Delete file
     DELETE /api/files/{fileId}
     */
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Map<String, String>> deleteFile(@PathVariable Long fileId) {
        log.info("Delete file request: {}", fileId);
        fileService.deleteFile(fileId);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "File deleted successfully");
        response.put("fileId", fileId.toString());
        
        return ResponseEntity.ok(response);
    }
}
    

