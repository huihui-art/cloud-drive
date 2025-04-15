package com.cloudrive.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ShareCreateDTO {
    private Long fileId;
    private LocalDateTime expireTime;
    private String password;
} 