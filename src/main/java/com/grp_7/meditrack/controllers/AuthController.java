package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.AuthDetails;
import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.CurrentUserResponse;
import com.grp_7.meditrack.dto.LoginRequest;
import com.grp_7.meditrack.dto.UserDTO;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.JwtService;
import com.grp_7.meditrack.services.TokenRevocationService;
import com.grp_7.meditrack.services.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TokenRevocationService tokenRevocationService;

    @Autowired
    private UserService userService;

    @Autowired
    private AuditService auditService;

    @GetMapping("/me")
    public ResponseEntity<ApiSuccessResponse<CurrentUserResponse>> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserDTO user = userService.getUserInfo(authentication.getName());
        CurrentUserResponse body = new CurrentUserResponse(
                user.getEmail(),
                user.getUserId(),
                user.getFullName(),
                user.getRoles()
        );

        ApiSuccessResponse<CurrentUserResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Current user",
                body
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiSuccessResponse<AuthDetails>> login(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        String authToken = jwtService.generateToken(authentication.getName());
        UserDTO user = userService.getUserInfo(authentication.getName());
        String userType = user.getRoles() != null && !user.getRoles().isEmpty()
                ? user.getRoles().get(0)
                : "UNKNOWN";
        auditService.recordExplicitUserAudit(user.getUserId(), userType, "LOGIN");
        AuthDetails authDetails = new AuthDetails();
        authDetails.setAuthToken(authToken);
        ApiSuccessResponse<AuthDetails> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Logged in successfully",
                authDetails
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiSuccessResponse<Void>> logout(
            Authentication authentication,
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        String token = jwtService.extractBearerToken(authorizationHeader);
        UserDTO user = null;
        if (authentication != null && authentication.isAuthenticated()) {
            user = userService.getUserInfo(authentication.getName());
        } else {
            String email = jwtService.extractUsername(token);
            user = userService.getUserInfo(email);
        }
        if (user != null) {
            String userType = user.getRoles() != null && !user.getRoles().isEmpty()
                    ? user.getRoles().get(0)
                    : "UNKNOWN";
            auditService.recordExplicitUserAudit(user.getUserId(), userType, "LOGOUT");
        }
        tokenRevocationService.revokeToken(token);

        ApiSuccessResponse<Void> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Logged out successfully",
                null
        );
        return ResponseEntity.ok(response);
    }

}
