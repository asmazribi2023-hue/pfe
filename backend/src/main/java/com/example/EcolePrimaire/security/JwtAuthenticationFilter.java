package com.example.EcolePrimaire.security;

import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JWTGenerator tokenGenerator;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JWTGenerator tokenGenerator, UserRepository userRepository) {
        this.tokenGenerator = tokenGenerator;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getServletPath();

        // ✅ Routes publiques ignorées (sauf /auth/me et /auth/change-password qui nécessitent auth)
        if (path.startsWith("/auth/") && 
            !path.equals("/auth/me") && 
            !path.equals("/auth/change-password") &&
            !path.equals("/auth/me/photo")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = getJWTFromRequest(request);

        if (StringUtils.hasText(token)) {
            try {
                if (tokenGenerator.validateToken(token)) {
                    String email = tokenGenerator.getUsernameFromJwt(token);
                    // ✅ Un seul findByEmail
                    userRepository.findByEmail(email).ifPresent(user ->
                            authenticateRequest(user, request)
                    );
                } else {
                    System.out.println("❌ Token invalide pour path: " + path);
                }
            } catch (Exception e) {
                System.out.println("❌ Erreur filtre JWT: " + e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateRequest(UserEntity user, HttpServletRequest request) {
        String rawRole = user.getRole();

        // ✅ Toujours produire "ROLE_PARENT", "ROLE_ENSEIGNANT", "ROLE_ADMIN"
        String authority;
        if (rawRole == null || rawRole.isBlank()) {
            authority = "ROLE_USER";
        } else {
            String upper = rawRole.trim().toUpperCase();
            authority = upper.startsWith("ROLE_") ? upper : "ROLE_" + upper;
        }

        System.out.println("🔐 Auth: " + user.getEmail() + " → " + authority);

        UserDetails userDetails = new User(
                user.getEmail(),
                user.getMotDePasse(),
                List.of(new SimpleGrantedAuthority(authority))
        );

        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }

    private String getJWTFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}