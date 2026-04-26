package com.grp_7.meditrack.configuration;

import com.grp_7.meditrack.custom_filters.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@EnableWebSecurity
@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.csrf(csrf -> csrf.disable())
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/", "/index.html", "/app.html", "/*.js", "/*.css", "/*.map", "/favicon.ico").permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/login",
                                "/dashboard",
                                "/patients",
                                "/patients/**",
                                "/visits",
                                "/visits/**",
                                "/prescriptions",
                                "/prescriptions/**",
                                "/users",
                                "/audit"
                        ).permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        // PATIENT ENDPOINTS
                        .requestMatchers(HttpMethod.POST, "/api/patients").hasRole("NURSE")
                        .requestMatchers(HttpMethod.GET, "/api/patients", "/api/patients/**").hasAnyRole("NURSE", "DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/users/doctors").hasAnyRole("NURSE", "DOCTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/patients/**").hasAnyRole("DOCTOR", "NURSE")
                        //VISIT ENDPOINTS
                        .requestMatchers(HttpMethod.POST, "/api/patients/*/visits").hasAnyRole("NURSE", "DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/patients/*/visits").hasAnyRole("DOCTOR", "NURSE")
                        .requestMatchers(HttpMethod.GET, "/api/visits/my").hasRole("DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/visits/**").hasAnyRole("DOCTOR", "NURSE")
                        .requestMatchers(HttpMethod.PATCH, "/api/visits/*/complete").hasRole("DOCTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/visits/*/cancel").hasRole("NURSE")
                        .requestMatchers(HttpMethod.PATCH, "/api/visits/*/reschedule").hasRole("NURSE")
                        .requestMatchers(HttpMethod.PATCH, "/api/visits/*").hasAnyRole("DOCTOR", "NURSE")
                        // PRESCRIPTION ENDPOINTS
                        .requestMatchers(HttpMethod.POST, "/api/visits/*/prescriptions").hasRole("DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/patients/*/prescriptions").hasAnyRole("DOCTOR", "NURSE", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/prescriptions/*").hasAnyRole("DOCTOR", "NURSE", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/prescriptions/*/discontinue").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/prescriptions/*").hasRole("DOCTOR")
                        // ADMIN ENDPOINTS
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
