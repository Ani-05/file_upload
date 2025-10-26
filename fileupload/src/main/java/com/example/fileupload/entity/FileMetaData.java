package com.example.fileupload.entity;

import java.time.LocalDateTime;

import com.example.fileupload.enums.FileType;
import com.example.fileupload.enums.ProcessingStatus;
import com.example.fileupload.enums.StorageType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name="file_metadata")
public class FileMetaData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String originalFileName;

     @Column
    private String storedFileName;

     @Column
    private String filePath;

     @Column(nullable = false)
     @Enumerated(EnumType.STRING)
    private FileType fileType;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    @Column
    private LocalDateTime updatedAt;

    @Column(length=1000)
    private String contentPreview;

    @Enumerated(EnumType.STRING)
    private ProcessingStatus status;
    
    @Enumerated(EnumType.STRING)
    private StorageType storageType;

    @Lob
    @Column(name = "file_content", columnDefinition = "BLOB")
    private byte[] fileContent;
    
    @Column
    private String errorMessage;

    @Column
    private String dynamicTableName;
    
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    
}
