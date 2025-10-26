package com.example.fileupload.processor;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import org.apache.poi.ss.usermodel.Cell;  
import org.apache.poi.ss.usermodel.DateUtil;  
import org.apache.poi.ss.usermodel.Row;  
import org.apache.poi.ss.usermodel.Sheet; 
import org.apache.poi.ss.usermodel.Workbook;  
import org.apache.poi.ss.usermodel.WorkbookFactory;  
import org.apache.poi.xssf.usermodel.XSSFWorkbook;  
import org.springframework.stereotype.Component; 

import com.example.fileupload.enums.FileType;
import com.example.fileupload.exception.FileProcessingCause;

@Component  
public class XlsxFileProcessor implements FileProcessor {  
    
    @Override
    public FileType getFileType() {
        return FileType.XLSX;
    }
    
    @Override
    public String readContent(InputStream inputStream) {
        // BufferedInputStream for performance with Excel files
        try (BufferedInputStream bis = new BufferedInputStream(inputStream);
             Workbook workbook = WorkbookFactory.create(bis)) {
            
            StringBuilder content = new StringBuilder();
            
            // Read all sheets
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                content.append("Sheet: ").append(sheet.getSheetName()).append("\n");
                
                for (Row row : sheet) {
                    for (Cell cell : row) {
                        content.append(getCellValueAsString(cell)).append("\t");
                    }
                    content.append("\n");
                }
                content.append("\n");
            }
            
            return content.toString();
            
        } catch (IOException e) {
            throw new FileProcessingCause("Failed to read XLSX file: " + e.getMessage(), e);
        }
    }
    
    @Override
    public void writeContent(String content, OutputStream outputStream) {
        try (Workbook workbook = new XSSFWorkbook();
             BufferedOutputStream bos = new BufferedOutputStream(outputStream)) {
            
            Sheet sheet = workbook.createSheet("Data");
            
            String[] lines = content.split("\n");
            int rowNum = 0;
            
            for (String line : lines) {
                Row row = sheet.createRow(rowNum++);
                String[] cells = line.split("\t");
                
                for (int i = 0; i < cells.length; i++) {
                    Cell cell = row.createCell(i);
                    cell.setCellValue(cells[i]);
                }
            }
            
           
            if (sheet.getRow(0) != null) {  // ← ADD: Null check
                for (int i = 0; i < sheet.getRow(0).getLastCellNum(); i++) {
                    sheet.autoSizeColumn(i);
                }
            }
            
            workbook.write(bos);
            bos.flush();
            
        } catch (IOException e) {
            throw new FileProcessingCause("Failed to write XLSX file: " + e.getMessage(), e);
        }
    }
    
    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                }
                return String.valueOf(cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }
}