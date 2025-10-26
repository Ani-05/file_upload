package com.example.fileupload.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DynamicTableService {
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public String createTableFromCsv(Long fileId, MultipartFile file) {
        try (InputStreamReader isr = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             BufferedReader br = new BufferedReader(isr);
            CSVReader csvReader = new CSVReaderBuilder(br)
        .withSkipLines(0)
        .withCSVParser(new CSVParserBuilder().withSeparator(',').build())
        .build();) {
            
   
            List<String[]> allRows = csvReader.readAll();
            
            if (allRows.isEmpty()) {
                throw new IllegalArgumentException("CSV file is empty");
            }
            
            // Get headers
            String[] headers = allRows.get(0);
            
            // Generate table name
            String tableName = "file_data_" + fileId;
            
            // Create table
            createTable(tableName, headers);
            
            // Insert data 
            insertData(tableName, headers, allRows.subList(1, allRows.size()));
            
            log.info("Created table {} with {} rows", tableName, allRows.size() - 1);
            
            return tableName;
            
        } catch (Exception e) {
            log.error("Failed to create table from CSV", e);
            throw new RuntimeException("Failed to create table from CSV: " + e.getMessage(), e);
        }
    }
    
    /**
     Creates table with columns based on CSV headers
     */
    private void createTable(String tableName, String[] headers) {
        // Drop table if exists 
        String dropTableSql = "DROP TABLE IF EXISTS " + sanitizeTableName(tableName);
        jdbcTemplate.execute(dropTableSql);
        
      
        StringBuilder createTableSql = new StringBuilder("CREATE TABLE ");
        createTableSql.append(sanitizeTableName(tableName));
        createTableSql.append(" (");
        createTableSql.append("id BIGINT AUTO_INCREMENT PRIMARY KEY, ");
        
        for (int i = 0; i < headers.length; i++) {
            String columnName = sanitizeColumnName(headers[i]);
            createTableSql.append(columnName).append(" VARCHAR(500)");
            
            if (i < headers.length - 1) {
                createTableSql.append(", ");
            }
        }
        
        createTableSql.append(")");
        
        log.info("Creating table with SQL: {}", createTableSql);
        jdbcTemplate.execute(createTableSql.toString());
    }
    
    
    private void insertData(String tableName, String[] headers, List<String[]> dataRows) {
        if (dataRows.isEmpty()) {
            return;
        }
        
        // Build INSERT statement
        StringBuilder insertSql = new StringBuilder("INSERT INTO ");
        insertSql.append(sanitizeTableName(tableName));
        insertSql.append(" (");
        
        // Add column names
        List<String> sanitizedHeaders = new ArrayList<>();
        for (int i = 0; i < headers.length; i++) {
            String columnName = sanitizeColumnName(headers[i]);
            sanitizedHeaders.add(columnName);
            insertSql.append(columnName);
            
            if (i < headers.length - 1) {
                insertSql.append(", ");
            }
        }
        
        insertSql.append(") VALUES (");
        

        for (int i = 0; i < headers.length; i++) {
            insertSql.append("?");
            if (i < headers.length - 1) {
                insertSql.append(", ");
            }
        }
        insertSql.append(")");
        
        String finalInsertSql = insertSql.toString();
        log.info("Insert SQL: {}", finalInsertSql);
        
        
        jdbcTemplate.batchUpdate(finalInsertSql, dataRows.stream()
            .map(row -> {
                Object[] params = new Object[headers.length];
                for (int i = 0; i < headers.length; i++) {
                    params[i] = i < row.length ? row[i] : null;
                }
                return params;
            })
            .toList());
        
        log.info("Inserted {} rows into table {}", dataRows.size(), tableName);
    }
    
    /*
     Retrieves data from dynamic table
     */
    public List<java.util.Map<String, Object>> getTableData(String tableName) {
        String sql = "SELECT * FROM " + sanitizeTableName(tableName);
        return jdbcTemplate.queryForList(sql);
    }
    
    /*
    Gets table columns
     */
    public List<String> getTableColumns(String tableName) {
    String sql = "SHOW COLUMNS FROM " + sanitizeTableName(tableName);
    List<Map<String, Object>> columns = jdbcTemplate.queryForList(sql);
    return columns.stream()
                  .map(row -> (String) row.get("Field")) // only column names
                  .toList();
}
    
    /*
    Deletes dynamic table
     */
    @Transactional
    public void deleteTable(String tableName) {
        String sql = "DROP TABLE IF EXISTS " + sanitizeTableName(tableName);
        jdbcTemplate.execute(sql);
        log.info("Deleted table: {}", tableName);
    }
    
    /*
    Sanitizes table name to prevent SQL injection
     */
    private String sanitizeTableName(String tableName) {
        // Only allow alphanumeric and underscore
        return tableName.replaceAll("[^a-zA-Z0-9_]", "_");
    }
    
    /*
    Sanitizes column name to prevent SQL injection
     */
    private String sanitizeColumnName(String columnName) {

        String sanitized = columnName.trim()
            .replaceAll("[^a-zA-Z0-9_]", "_")
            .replaceAll("_{2,}", "_");
        
  
        if (sanitized.matches("^[0-9].*")) {
            sanitized = "col_" + sanitized;
        }
        
        return sanitized;
    }
}
