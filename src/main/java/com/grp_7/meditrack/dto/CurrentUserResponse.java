package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserResponse {

    private String email;
    private String userId;
    private String displayName;
    private List<String> roles;

}
