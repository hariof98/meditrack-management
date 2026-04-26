package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.*;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuditService auditService;

    @PostMapping("/register")
    public ResponseEntity<ApiSuccessResponse<RegisteredUserResponse>> register(@RequestBody RegisterRequest registerRequest) {
        RegisteredUserResponse registeredUser = userService.registerUser(registerRequest);
        auditService.recordUserAudit("REGISTER USER ACCOUNT [" + registeredUser.getUserId() + "]");
        ApiSuccessResponse<RegisteredUserResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.CREATED.value(),
                "User registered successfully. Login with temporary password for the first time",
                registeredUser
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/users")
    public ResponseEntity<ApiSuccessResponse<List<UsersList>>> getAllUsers() {
        List<UsersList> usersList = new ArrayList<>();
        usersList = userService.getAllUsers();
        ApiSuccessResponse<List<UsersList>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "User registered successfully",
                usersList
        );
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<ApiSuccessResponse<UsersList>> updateUserStatus(
            @PathVariable String userId,
            @RequestBody UpdateUserStatusRequest request
    ) {
        UsersList updatedUser = userService.updateUserStatus(userId, request);
        auditService.recordUserAudit(request.getStatus().trim().equalsIgnoreCase("ACTIVE")
                ? "ACTIVATE USER ACCOUNT [" + userId + "]"
                : "INACTIVATE USER ACCOUNT [" + userId + "]");
        ApiSuccessResponse<UsersList> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "User status updated successfully",
                updatedUser
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/audit-details")
    public ResponseEntity<ApiSuccessResponse<List<AuditInfo>>> getAllAuditDetails(@RequestParam(value = "auditType", required = true) String auditType, @RequestParam(value = "id", required = false, defaultValue = "") String id) {
        List<AuditInfo> auditDetails = auditService.getAuditInfo(auditType, id);
        ApiSuccessResponse<List<AuditInfo>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Audit information successfully",
                auditDetails
        );

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

}
