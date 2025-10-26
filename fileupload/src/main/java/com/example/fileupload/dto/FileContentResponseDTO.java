package com.example.fileupload.dto;

import com.example.fileupload.enums.FileType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileContentResponseDTO {
    private Long fileId;
    private String fileName;
    private FileType fileType;
    private String content;
    private Integer totalLines;
    private String preview; 
}
