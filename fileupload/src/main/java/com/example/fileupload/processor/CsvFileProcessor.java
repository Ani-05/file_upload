package com.example.fileupload.processor;

import com.example.fileupload.enums.FileType;
import com.example.fileupload.exception.FileProcessingCause;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class CsvFileProcessor implements FileProcessor{
    
    @Override
    public FileType getFileType(){
        return FileType.CSV;
    }
    
    @Override
    public String readContent(InputStream inputStream){
        try(BufferedInputStream bis=new BufferedInputStream(inputStream);
        InputStreamReader isr= new InputStreamReader(bis, StandardCharsets.UTF_8);
        BufferedReader bufferReader = new BufferedReader(isr);
        CSVReader csvReader=new CSVReader(bufferReader)){
            List<String[]> rows = csvReader.readAll();
            StringBuilder content = new StringBuilder();
            
            for (String[] row : rows) {
                content.append(String.join(",", row)).append("\n");
            }
            
            return content.toString();
             } catch (IOException | CsvException e) {
            throw new FileProcessingCause("Failed to read CSV file: " + e.getMessage(), e);
        }
        }
        
    @Override
    public void writeContent(String content, OutputStream outputStream) {
        // BufferedOutputStream for better write performance
        try (BufferedOutputStream bos = new BufferedOutputStream(outputStream);
             OutputStreamWriter osw = new OutputStreamWriter(bos, StandardCharsets.UTF_8);
             CSVWriter writer = new CSVWriter(osw)) {
            
            String[] lines = content.split("\n");
            
            for (String line : lines) {
                String[] values = line.split(",");
                writer.writeNext(values);
            }
            
            writer.flush();
        } catch (IOException e) {
            throw new FileProcessingCause("Failed to write CSV file: " + e.getMessage(), e);
        }
    }
}

