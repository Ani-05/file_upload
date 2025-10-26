package com.example.fileupload.processor;

import java.io.InputStream;
import java.io.OutputStream;

import org.springframework.stereotype.Component;

import com.example.fileupload.enums.FileType;

@Component
public interface FileProcessor {
    FileType getFileType();
    String readContent(InputStream inputStream);
    void writeContent(String content,OutputStream outputStream);
}
