package com.grp_7.meditrack.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserDTO {

    private String email;
    private String password;
    private String userId;
    private String fullName;
    private List<String> roles;
    private String status;

    public UserDTO(String email, String password, String userId, String fullName, List<String> roles) {
        this(email, password, userId, fullName, roles, null);
    }

    public UserDTO(String email, String password, String userId, String fullName, List<String> roles, String status) {
        this.email = email;
        this.password = password;
        this.userId = userId;
        this.fullName = fullName;
        this.roles = roles;
        this.status = status;
    }
}
