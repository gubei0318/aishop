package com.aishop.config;

import com.aishop.common.ErrorCode;
import com.aishop.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtTokenProvider jwtTokenProvider, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    @Order(1)
    public SecurityFilterChain adminFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/v1/admin/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint((req, res, ex) -> writeJsonError(res, 401, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) -> writeJsonError(res, 403, ErrorCode.FORBIDDEN))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/admin/auth/login").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(new RealmJwtFilter(jwtTokenProvider, JwtTokenProvider.REALM_ADMIN),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain storefrontFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint((req, res, ex) -> writeJsonError(res, 401, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) -> writeJsonError(res, 403, ErrorCode.FORBIDDEN))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/public/**").permitAll()
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders", "/api/v1/orders/lookup", "/api/v1/orders/*/reveal").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/orders/*/status").permitAll()
                        .requestMatchers("/api/v1/pay/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/tasks").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/doc.html", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/webjars/**").permitAll()
                        .requestMatchers("/api/v1/auth/info", "/api/v1/auth/logout",
                                "/api/v1/orders/my",
                                "/api/v1/tasks/upload", "/api/v1/tasks/*/submissions", "/api/v1/tasks/my-submissions").authenticated()
                        .anyRequest().permitAll()
                )
                .addFilterBefore(new RealmJwtFilter(jwtTokenProvider, JwtTokenProvider.REALM_MEMBER),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeJsonError(HttpServletResponse res, int status, ErrorCode code) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write(objectMapper.writeValueAsString(Result.fail(code)));
    }

    private static class RealmJwtFilter extends OncePerRequestFilter {
        private final JwtTokenProvider jwtTokenProvider;
        private final String expectedRealm;

        RealmJwtFilter(JwtTokenProvider jwtTokenProvider, String expectedRealm) {
            this.jwtTokenProvider = jwtTokenProvider;
            this.expectedRealm = expectedRealm;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            String header = req.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7).trim();
                try {
                    AuthenticatedUser user = JwtTokenProvider.REALM_ADMIN.equals(expectedRealm)
                            ? jwtTokenProvider.parseAdminToken(token)
                            : jwtTokenProvider.parseMemberToken(token);
                    String roleAuth = "ROLE_" + user.realm().toUpperCase();
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            user, null, List.of(new SimpleGrantedAuthority(roleAuth)));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                } catch (Exception ignored) {
                    SecurityContextHolder.clearContext();
                }
            }
            chain.doFilter(req, res);
        }
    }
}
