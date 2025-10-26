package com.example.fileupload.dto;

import java.time.LocalDateTime;

import com.example.fileupload.enums.FileType;
import com.example.fileupload.enums.ProcessingStatus;
import com.example.fileupload.enums.StorageType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadResponseDTO {
    private Long fileId;
    private String fileName;
    private FileType fileType;
    private Long fileSize;
    private LocalDateTime uploadedAt;
    private ProcessingStatus status;
    private StorageType storageType;
    private String message;
}
