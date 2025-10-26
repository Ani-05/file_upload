package com.example.fileupload.factory;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.example.fileupload.enums.FileType;
import com.example.fileupload.processor.FileProcessor;

@Component
public class FileProcessorFactory {
     private final Map<FileType, FileProcessor> processors;
    
    public FileProcessorFactory(List<FileProcessor> processorList) {
        this.processors = processorList.stream()
            .collect(Collectors.toMap(FileProcessor::getFileType, Function.identity()));
    }
    
    public FileProcessor getProcessor(FileType fileType) {
        FileProcessor processor = processors.get(fileType);
        if (processor == null) {
            throw new IllegalArgumentException("No processor found for file type: " + fileType);
        }
        return processor;
}
}
