
package com.farmshare.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.farmshare.security.JwtAuthenticationFilter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        return http

            .authorizeHttpRequests(auth -> auth

                // Error dispatches
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                // Public pages
                .requestMatchers(
                    "/",
                    "/login",
                    "/register",
                    "/error",
                    "/favicon.ico"
                ).permitAll()

                // Static resources
                .requestMatchers(
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/webjars/**"
                ).permitAll()

                // Swagger and OpenAPI
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**"
                ).permitAll()

                /// Admin-only operations
                .requestMatchers("/admin/**").hasRole("ADMIN")

	             // User-only operations
	             .requestMatchers("/user/**").hasRole("USER")
	             .requestMatchers("/bookings/**").hasRole("USER")
	
	             // Razorpay payment operations
	             .requestMatchers("/payments/**").hasRole("USER")

                // Public marketplace browsing
                .requestMatchers(
                    "/equipment",
                    "/equipment/**",
                    "/marketplace"
                ).permitAll()

                // All remaining endpoints require authentication
                .anyRequest().authenticated()
            )

            .exceptionHandling(exceptions -> exceptions
            	    .authenticationEntryPoint((request, response, authException) ->
            	        response.sendRedirect(request.getContextPath() + "/login")
            	    )
            	    .accessDeniedHandler((request, response, accessDeniedException) ->
            	        response.sendError(HttpServletResponse.SC_FORBIDDEN)
            	    )
            	)

            // JWT authentication
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            )

            // Custom controller handles logout
            .logout(logout -> logout.disable())

            // Keep CSRF protection enabled
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration)
            throws Exception {

        return authenticationConfiguration.getAuthenticationManager();
    }
}
