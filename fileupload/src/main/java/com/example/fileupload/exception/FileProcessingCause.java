package com.example.fileupload.exception;

public class FileProcessingCause extends RuntimeException{
    public FileProcessingCause(String message) {
        super(message);
    }
    
    public FileProcessingCause(String message, Throwable cause) {
        super(message, cause);
    }
}
