package com.tudor.demo.config;

import com.tudor.demo.utils.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
                .cors(Customizer.withDefaults())
                // Safe to disable: requests authenticate with an Authorization header, not cookies
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        // Public
                        .requestMatchers(HttpMethod.POST,
                                "/login",
                                "/token",
                                "/create-account",
                                "/api/password-reset/request",
                                "/api/password-reset/confirm"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/genres", "/genres/names").permitAll()
                        .requestMatchers("/error").permitAll()

                        // Listener-only access
                        .requestMatchers(
                                "/likes/**",
                                "/follows/**",
                                "/playlists/**",
                                "/playlist-songs/**"
                        ).hasRole("listener")

                        // Both roles can browse, only artists can publish
                        .requestMatchers(HttpMethod.GET, "/songs/**", "/albums/**").hasAnyRole("listener", "artist")
                        .requestMatchers("/songs/**", "/albums/**", "/update-genre").hasRole("artist")
                        .requestMatchers(HttpMethod.GET, "/artist-influences/**").authenticated()
                        .requestMatchers("/artist-influences/**").hasRole("artist")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
