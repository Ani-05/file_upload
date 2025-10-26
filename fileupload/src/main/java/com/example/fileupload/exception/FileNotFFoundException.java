package com.example.fileupload.exception;

public class FileNotFFoundException extends RuntimeException {
     public FileNotFFoundException(String message) {
        super(message);
    }
}
