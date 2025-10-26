package com.example.fileupload.enums;

public enum FileType {
    CSV("text/csv",".csv"),
    PDF("application/pdf",".pdf"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",".xlsx");

    private final String mimeType;
    private final String extension;

    FileType(String mimeType,String extension){
        this.mimeType=mimeType;
        this.extension=extension;
    }
        public String getMimeType() {
        return mimeType;
        }
    
        public String getExtension() {
        return extension;
        }

        public static FileType fromMimeType(String mimeType){
            for(FileType i: values()){
                if(i.mimeType.equals(mimeType)){
                    return i;
                }
            }
            throw new IllegalArgumentException("Unsupported file type: "+ mimeType);
        }

        public static FileType fromExtension(String filename){
            String lower= filename.toLowerCase();
            for(FileType i: values()){
                if(lower.endsWith(i.extension)){
                    return i;
                }
            }
            throw new IllegalArgumentException("Unsupported file extension: "+ filename);
        }
}

