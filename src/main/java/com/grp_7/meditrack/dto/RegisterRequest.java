package com.grp_7.meditrack.dto;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@Data
@NoArgsConstructor
public class RegisterRequest {


    @NonNull
    private String firstName;
    @NonNull
    private String lastName;
    @NonNull
    private String email;
    @JsonAlias("userName")
    @NonNull
    private List<String> roles;



}
