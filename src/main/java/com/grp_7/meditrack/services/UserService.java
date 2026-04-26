package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.RegisteredUserResponse;
import com.grp_7.meditrack.dto.RegisterRequest;
import com.grp_7.meditrack.dto.UpdateUserStatusRequest;
import com.grp_7.meditrack.dto.UserDTO;
import com.grp_7.meditrack.dto.UsersList;
import com.grp_7.meditrack.dto.DoctorLookupResponse;
import com.grp_7.meditrack.entities.User;
import com.grp_7.meditrack.repositories.UserRepository;
import com.grp_7.meditrack.utilities.GeneratePasswordUtility;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Random;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private GeneratePasswordUtility  generatePasswordUtility;

    public UserDTO getUserInfo(String username) {
        User user = userRepository.findById(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return convertToDTO(user);
    }

    public RegisteredUserResponse registerUser(RegisterRequest registerRequest) {
        String normalizedEmail = normalizeEmail(registerRequest.getEmail());
        List<String> normalizedRoles = normalizeRoles(registerRequest.getRoles());

        if (normalizedEmail == null) {
            throw new IllegalArgumentException("Email is required");
        }

        if (normalizedRoles.isEmpty()) {
            throw new IllegalArgumentException("At least one role is required");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EntityExistsException("User already exists with email: " + normalizedEmail);
        }

        String tempPassword = generatePasswordUtility.generateRandomPassword();
        User userEntity = convertToEntity(registerRequest, normalizedEmail, normalizedRoles, tempPassword);
        User savedUser = userRepository.save(userEntity);
        return new RegisteredUserResponse(
                savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getFirstName() + " " + savedUser.getLastName(),
                tempPassword,
                savedUser.getRoles(),
                savedUser.getStatus()
        );
    }

    public List<UsersList> getAllUsers() {
        return userRepository.findAll().stream()
                .sorted((first, second) -> first.getUserId().compareToIgnoreCase(second.getUserId()))
                .map(user -> new UsersList(
                        user.getUserId(),
                        user.getEmail(),
                        user.getFirstName() + " " + user.getLastName(),
                        user.getRoles(),
                        user.getStatus()
                ))
                .toList();
    }

    public List<DoctorLookupResponse> getAvailableDoctors() {
        return userRepository.findAll().stream()
                .filter(this::isActiveDoctor)
                .sorted((first, second) -> first.getUserId().compareToIgnoreCase(second.getUserId()))
                .map(user -> new DoctorLookupResponse(
                        user.getUserId(),
                        user.getEmail(),
                        user.getFirstName() + " " + user.getLastName()
                ))
                .toList();
    }

    public UsersList updateUserStatus(String userId, UpdateUserStatusRequest request) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        String normalizedStatus = normalizeStatus(request.getStatus());
        user.setStatus(normalizedStatus);
        User savedUser = userRepository.save(user);

        return new UsersList(
                savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getFirstName() + " " + savedUser.getLastName(),
                savedUser.getRoles(),
                savedUser.getStatus()
        );
    }

    private UserDTO convertToDTO(User user) {
        return new UserDTO(
                user.getEmail(),
                user.getPassword(),
                user.getUserId(),
                user.getFirstName() + " " + user.getLastName(),
                user.getRoles(),
                user.getStatus()
        );
    }

    private User convertToEntity(
            RegisterRequest registerRequest,
            String normalizedEmail,
            List<String> normalizedRoles,
            String tempPassword
    ) {
        return new User(
                registerRequest.getFirstName(),
                registerRequest.getLastName(),
                "ACTIVE",
                passwordEncoder.encode(tempPassword),
                normalizedEmail,
                generateUniqueUserId(normalizedRoles.get(0)),
                normalizedRoles
        );
    }

    private List<String> normalizeRoles(List<String> roles) {
        return roles.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .map(String::toUpperCase)
                .distinct()
                .toList();
    }

    private String generateUniqueUserId(String role) {
        Random rnd = new Random();

        while (true) {
            int number = rnd.nextInt(1000, 999999);
            String candidate = resolveUserPrefix(role) + String.format("%06d", number);

            if (!userRepository.existsByUserId(candidate)) {
                return candidate;
            }
        }
    }

    private String resolveUserPrefix(String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "A";
        }

        if ("DOCTOR".equalsIgnoreCase(role)) {
            return "D";
        }

        return "N";
    }

    private String normalizeStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!normalized.equals("ACTIVE") && !normalized.equals("INACTIVE")) {
            throw new IllegalArgumentException("Status must be ACTIVE or INACTIVE");
        }
        return normalized;
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        String normalized = email.trim().toLowerCase();
        return normalized.isEmpty() ? null : normalized;
    }

    private boolean isActiveDoctor(User user) {
        return "ACTIVE".equalsIgnoreCase(user.getStatus())
                && user.getRoles() != null
                && user.getRoles().stream().anyMatch("DOCTOR"::equalsIgnoreCase);
    }



}
