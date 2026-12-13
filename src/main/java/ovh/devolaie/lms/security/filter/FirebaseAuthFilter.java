package ovh.devolaie.lms.security.filter;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class FirebaseAuthFilter extends OncePerRequestFilter {
    private final FirebaseAuth firebaseAuth;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    )
            throws ServletException, IOException {
        String token = null;
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        // browsers can't set headers on WebSocket connections
        if (token == null) {
            token = request.getParameter("token");
        }

        if (token != null) {
            try {
                FirebaseToken decoded =
                        firebaseAuth.verifyIdToken(token);
                List<GrantedAuthority> authorities =
                        ((List<String>) decoded
                                .getClaims()
                                .getOrDefault(
                                        "roles",
                                        new ArrayList<>())
                        ).stream()
                                .map(SimpleGrantedAuthority::new)
                                .collect(Collectors.toList()
                                );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                decoded.getUid(),
                                null,
                                authorities
                        );

                SecurityContextHolder
                        .getContext().setAuthentication(authentication);
            } catch (FirebaseAuthException e) {
                log.info("Invalid token");
            }
        }
        filterChain.doFilter(request, response);
    }
}
