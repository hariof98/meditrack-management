package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.LoginRequest;
import com.grp_7.meditrack.dto.UserDTO;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.JwtService;
import com.grp_7.meditrack.services.TokenRevocationService;
import com.grp_7.meditrack.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenRevocationService tokenRevocationService;

    @Mock
    private UserService userService;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        AuthController controller = new AuthController();
        ReflectionTestUtils.setField(controller, "authenticationManager", authenticationManager);
        ReflectionTestUtils.setField(controller, "jwtService", jwtService);
        ReflectionTestUtils.setField(controller, "tokenRevocationService", tokenRevocationService);
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "auditService", auditService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("login returns a token when credentials are valid")
    void loginReturnsTokenWhenCredentialsAreValid() throws Exception {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken("alice@example.com", null, Collections.emptyList());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtService.generateToken("alice@example.com")).thenReturn("jwt-token");
        when(userService.getUserInfo("alice@example.com")).thenReturn(buildUser("alice@example.com", "D000001", "DOCTOR"));

        LoginRequest request = buildLoginRequest("alice@example.com", "user@123");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Logged in successfully"))
                .andExpect(jsonPath("$.data.authToken").value("jwt-token"));

        verify(jwtService).generateToken(eq("alice@example.com"));
        verify(auditService).recordExplicitUserAudit("D000001", "DOCTOR", "LOGIN");
    }

    @Test
    @DisplayName("login returns a structured 401 response when credentials are invalid")
    void loginReturnsUnauthorizedErrorWhenCredentialsAreInvalid() throws Exception {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest request = buildLoginRequest("alice@example.com", "wrongpass");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Bad credentials"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("login returns a structured 401 response when the user is inactive")
    void loginReturnsUnauthorizedErrorWhenUserIsInactive() throws Exception {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new DisabledException("User account is inactive"));

        LoginRequest request = buildLoginRequest("inactive@example.com", "user@123");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("User account is inactive"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("login returns a structured 400 response when email format is invalid")
    void loginReturnsBadRequestForInvalidEmailFormat() throws Exception {
        LoginRequest request = buildLoginRequest("userexample.com", "user@123");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Enter a valid email address"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("login returns a structured 400 response when password is shorter than 8 characters")
    void loginReturnsBadRequestForShortPassword() throws Exception {
        LoginRequest request = buildLoginRequest("user@example.com", "user");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Password must be 8 to 20 characters long"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("login returns a structured 400 response when password is longer than 20 characters")
    void loginReturnsBadRequestForLongPassword() throws Exception {
        LoginRequest request = buildLoginRequest("user@example.com", "user@123@asdfgh.longer");

        mockMvc.perform(postJson("/api/auth/login", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Password must be 8 to 20 characters long"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("logout revokes the bearer token and returns a success payload")
    void logoutRevokesTokenAndReturnsSuccessResponse() throws Exception {
        when(jwtService.extractBearerToken("Bearer jwt-token")).thenReturn("jwt-token");
        when(jwtService.extractUsername("jwt-token")).thenReturn("alice@example.com");
        when(userService.getUserInfo("alice@example.com")).thenReturn(buildUser("alice@example.com", "D000001", "DOCTOR"));

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer jwt-token"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Logged out successfully"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(tokenRevocationService).revokeToken("jwt-token");
        verify(auditService).recordExplicitUserAudit("D000001", "DOCTOR", "LOGOUT");
    }

    private LoginRequest buildLoginRequest(
            String email,
            String password
    ) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private UserDTO buildUser(String email, String userId, String role) {
        return new UserDTO(email, null, userId, "Alice Example", Collections.singletonList(role));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(
            String url,
            Object body
    ) throws Exception {
        return post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private LocalValidatorFactoryBean validator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }
}

