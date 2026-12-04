package com.quanly.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.quanly.api.security.DatabaseJwtAuthenticationConverter;
import com.quanly.api.security.RestAccessDeniedHandler;
import com.quanly.api.security.RestAuthenticationEntryPoint;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DatabaseJwtAuthenticationConverter jwtConverter,
                                                   RestAuthenticationEntryPoint entryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Cong khai: kiem tra suc khoe, dang nhap, lam moi token, dang xuat
                        .requestMatchers("/api/health", "/api/auth/login",
                                "/api/auth/refresh", "/api/auth/logout", "/error").permitAll()
                        // Da dang nhap la duoc (ke ca nguoi bi buoc doi mat khau)
                        .requestMatchers("/api/auth/me", "/api/auth/change-password").authenticated()
                        // Quan ly tai khoan: chi chu cua hang
                        .requestMatchers("/api/users/**").hasRole("OWNER")
                        // Moi API con lai: phai co vai tro OWNER hoac STAFF
                        .anyRequest().hasAnyRole("OWNER", "STAFF"))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }
}