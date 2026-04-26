package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UsersList {

    private String userId;
    private String email;
    private String fullName;
    private List<String> roles;
    private String status;
}
