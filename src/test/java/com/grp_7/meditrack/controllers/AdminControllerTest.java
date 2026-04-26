package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.RegisterRequest;
import com.grp_7.meditrack.dto.RegisteredUserResponse;
import com.grp_7.meditrack.dto.UpdateUserStatusRequest;
import com.grp_7.meditrack.dto.UsersList;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.UserService;
import jakarta.persistence.EntityExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        AdminController controller = new AdminController();
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "auditService", auditService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("register returns a structured success response when a user is created")
    void registerReturnsStructuredSuccessResponse() throws Exception {
        RegisterRequest request = buildRegisterRequest("Admin", "One", "admin@example.com", List.of("ADMIN"));
        RegisteredUserResponse registeredUser =
                new RegisteredUserResponse(
                        "A000001",
                        "admin@example.com",
                        "Admin One",
                        "tempPassword123",
                        List.of("ADMIN"),
                        "ACTIVE"
                );

        when(userService.registerUser(any(RegisterRequest.class))).thenReturn(registeredUser);

        mockMvc.perform(postJson("/admin/register", request))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("User registered successfully. Login with temporary password for the first time"))
                .andExpect(jsonPath("$.data.userId").value("A000001"))
                .andExpect(jsonPath("$.data.email").value("admin@example.com"))
                .andExpect(jsonPath("$.data.fullName").value("Admin One"))
                .andExpect(jsonPath("$.data.tempPassword").value("tempPassword123"))
                .andExpect(jsonPath("$.data.roles[0]").value("ADMIN"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(auditService).recordUserAudit("REGISTER USER ACCOUNT [A000001]");
    }

    @Test
    @DisplayName("register returns a structured conflict response when the username already exists")
    void registerReturnsConflictResponseWhenUserAlreadyExists() throws Exception {
        RegisterRequest request = buildRegisterRequest("Admin", "One", "admin@example.com", List.of("ADMIN"));

        when(userService.registerUser(any(RegisterRequest.class)))
                .thenThrow(new EntityExistsException("User already exists with email: admin@example.com"));

        mockMvc.perform(postJson("/admin/register", request))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("User already exists"))
                .andExpect(jsonPath("$.path").value("/admin/register"));
    }

    @Test
    @DisplayName("update user status returns a structured success response")
    void updateUserStatusReturnsStructuredSuccessResponse() throws Exception {
        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus("INACTIVE");
        UsersList updatedUser = new UsersList(
                "N000001",
                "nurse1@meditrack.com",
                "Nurse One",
                List.of("NURSE"),
                "INACTIVE"
        );

        when(userService.updateUserStatus(eq("N000001"), any(UpdateUserStatusRequest.class))).thenReturn(updatedUser);

        mockMvc.perform(patchJson("/admin/users/N000001/status", request))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("User status updated successfully"))
                .andExpect(jsonPath("$.data.userId").value("N000001"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        verify(auditService).recordUserAudit("INACTIVATE USER ACCOUNT [N000001]");
    }

    private RegisterRequest buildRegisterRequest(
            String firstName,
            String lastName,
            String email,
            List<String> roles
    ) {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setEmail(email);
        request.setRoles(roles);
        return request;
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(
            String url,
            Object body
    ) throws Exception {
        return post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder patchJson(
            String url,
            Object body
    ) throws Exception {
        return patch(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }
}
