package com.dissertation.cloudport.model;

import lombok.Data;

@Data
public class UploadCompleteRequest {
    private String key;
    private String fileName;
    private long size;
    private String type;
}
