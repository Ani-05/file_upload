package com.example.fileupload.dto;

import com.example.fileupload.enums.FileType;
import com.example.fileupload.enums.StorageType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileWriteRequestDTO {
    private String content;
    private String fileName;
    private FileType fileType;
    private StorageType storageType;
}
