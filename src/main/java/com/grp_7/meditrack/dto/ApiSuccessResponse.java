package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ApiSuccessResponse<T> {

    private String timestamp;
    private int status;
    private String message;
    private T data;

}
