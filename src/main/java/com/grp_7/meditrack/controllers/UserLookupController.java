package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.DoctorLookupResponse;
import com.grp_7.meditrack.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserLookupController {

    private final UserService userService;

    public UserLookupController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/doctors")
    public ResponseEntity<ApiSuccessResponse<List<DoctorLookupResponse>>> getAvailableDoctors() {
        List<DoctorLookupResponse> doctors = userService.getAvailableDoctors();
        ApiSuccessResponse<List<DoctorLookupResponse>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Doctors fetched successfully",
                doctors
        );
        return ResponseEntity.ok(response);
    }
}
