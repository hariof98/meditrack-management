package com.grp_7.meditrack.configuration;

import com.grp_7.meditrack.entities.User;
import com.grp_7.meditrack.repositories.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Configuration
public class UserDataSeeder {

    @Bean
    @Order(1)
    ApplicationRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            List<User> users = List.of(
                    new User("Admin", "One", "ACTIVE", passwordEncoder.encode("admin123"), "admin1@meditrack.com", "A000001", List.of("ADMIN")),

                    new User("Deepak", "Rajamanickkam", "ACTIVE", passwordEncoder.encode("doctor123"), "deepak@meditrack.com", "D000001", List.of("DOCTOR")),
                    new User("Hari", "Sridharan", "ACTIVE", passwordEncoder.encode("doctor123"), "hari@meditrack.com", "D000002", List.of("DOCTOR")),
                    new User("Anis Mohammed", "Metkari", "ACTIVE", passwordEncoder.encode("doctor123"), "anis@meditrack.com", "D000003", List.of("DOCTOR")),
                    new User("Doctor", "Four", "ACTIVE", passwordEncoder.encode("doctor123"), "doctor4@meditrack.com", "D000004", List.of("DOCTOR")),
                    new User("Doctor", "Five", "ACTIVE", passwordEncoder.encode("doctor123"), "doctor5@meditrack.com", "D000005", List.of("DOCTOR")),
                    new User("Nurse", "One", "ACTIVE", passwordEncoder.encode("nurse123"), "nurse1@meditrack.com", "N000001", List.of("NURSE")),
                    new User("Nurse", "Two", "ACTIVE", passwordEncoder.encode("nurse123"), "nurse2@meditrack.com", "N000002", List.of("NURSE")),
                    new User("Nurse", "Three", "ACTIVE", passwordEncoder.encode("nurse123"), "nurse3@meditrack.com", "N000003", List.of("NURSE")),
                    new User("Nurse", "Four", "ACTIVE", passwordEncoder.encode("nurse123"), "nurse4@meditrack.com", "N000004", List.of("NURSE")),
                    new User("Nurse", "Five", "ACTIVE", passwordEncoder.encode("nurse123"), "nurse5@meditrack.com", "N000005", List.of("NURSE"))
            );

            List<User> existingUsers = userRepository.findAll();
            if (existingUsers.isEmpty()) {
                userRepository.saveAll(users);
                return;
            }

            List<User> usersToNormalize = new ArrayList<>();
            for (User existingUser : existingUsers) {
                List<String> normalizedRoles = normalizeRoles(existingUser.getRoles());
                if (!normalizedRoles.equals(existingUser.getRoles())) {
                    existingUser.setRoles(normalizedRoles);
                    usersToNormalize.add(existingUser);
                }
            }

            if (!usersToNormalize.isEmpty()) {
                userRepository.saveAll(usersToNormalize);
            }

            Map<String, User> existingUsersByEmail = new LinkedHashMap<>();
            Map<String, User> existingUsersByUserId = new LinkedHashMap<>();
            for (User existingUser : userRepository.findAll()) {
                existingUsersByEmail.put(existingUser.getEmail(), existingUser);
                existingUsersByUserId.put(existingUser.getUserId(), existingUser);
            }

            List<User> usersToUpsert = new ArrayList<>();
            for (User seededUser : users) {
                User existingUser = existingUsersByEmail.get(seededUser.getEmail());
                if (existingUser == null) {
                    existingUser = existingUsersByUserId.get(seededUser.getUserId());
                }
                if (existingUser == null) {
                    usersToUpsert.add(seededUser);
                    continue;
                }

                existingUser.setFirstName(seededUser.getFirstName());
                existingUser.setLastName(seededUser.getLastName());
                existingUser.setStatus(seededUser.getStatus());
                existingUser.setPassword(seededUser.getPassword());
                existingUser.setUserId(seededUser.getUserId());
                existingUser.setRoles(seededUser.getRoles());
                usersToUpsert.add(existingUser);
            }

            userRepository.saveAll(usersToUpsert);
        };
    }

    private List<String> normalizeRoles(List<String> roles) {
        if (roles == null) {
            return List.of();
        }

        return roles.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .map(String::toUpperCase)
                .distinct()
                .toList();
    }

}
