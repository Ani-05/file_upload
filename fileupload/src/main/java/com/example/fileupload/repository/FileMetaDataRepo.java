package com.example.fileupload.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.fileupload.entity.FileMetaData;
import com.example.fileupload.enums.FileType;
import com.example.fileupload.enums.StorageType;

public interface FileMetaDataRepo extends JpaRepository<FileMetaData, Long> {
    List<FileMetaData> findByFileType(FileType fileType);
    List<FileMetaData> findByStorageType(StorageType storageType);
    List<FileMetaData> findByOriginalFileNameContainingIgnoreCase(String keyword);
}
