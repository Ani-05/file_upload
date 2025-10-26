package com.example.fileupload.processor;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import org.apache.pdfbox.pdmodel.PDDocument;  
import org.apache.pdfbox.pdmodel.PDPage; 
import org.apache.pdfbox.pdmodel.PDPageContentStream;  
import org.apache.pdfbox.pdmodel.font.PDType1Font; 
import org.apache.pdfbox.text.PDFTextStripper; 
import org.springframework.stereotype.Component;  

import com.example.fileupload.enums.FileType;
import com.example.fileupload.exception.FileProcessingCause;

@Component  
public class PdfFileProcessor implements FileProcessor {

    @Override
    public FileType getFileType() {
        return FileType.PDF;
    }
    
    @Override
    public String readContent(InputStream inputStream) {
        try (BufferedInputStream bis = new BufferedInputStream(inputStream);
             PDDocument document = PDDocument.load(bis)) {
            
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
            
        } catch (IOException e) {
            throw new FileProcessingCause("Failed to read PDF file: " + e.getMessage(), e);
        }
    }
    
    @Override
public void writeContent(String content, OutputStream outputStream) {
    try (PDDocument document = new PDDocument();
         BufferedOutputStream bos = new BufferedOutputStream(outputStream)) {
        
        PDPage page = new PDPage();
        document.addPage(page);
        
        PDPageContentStream contentStream = new PDPageContentStream(document, page);
        contentStream.beginText();
        contentStream.setFont(PDType1Font.HELVETICA, 12);
        contentStream.setLeading(14.5f);
        contentStream.newLineAtOffset(50, 750);
        
        String[] lines = content.split("\n");
        int lineCount = 0;
        
        for (String line : lines) {
            if (lineCount > 0 && lineCount % 45 == 0) {
                contentStream.endText();
                contentStream.close();
                
                // Create new page and stream
                PDPage newPage = new PDPage();
                document.addPage(newPage);
                contentStream = new PDPageContentStream(document, newPage);  // ← Reuse variable
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.setLeading(14.5f);
                contentStream.newLineAtOffset(50, 750);
            }
            
            contentStream.showText(line);
            contentStream.newLine();
            lineCount++;
        }
        
        contentStream.endText();
        contentStream.close();  
        
        document.save(bos);
        
    } catch (IOException e) {
        throw new FileProcessingCause("Failed to write PDF file: " + e.getMessage(), e);
    }
}
}