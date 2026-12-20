package com.dissertation.cloudport.model;

import java.util.List;

import lombok.Data;


@Data
public class CompleteMultipartRequest {
    private String key;
    private String uploadId;
    private List<PartInfo> parts;
}
