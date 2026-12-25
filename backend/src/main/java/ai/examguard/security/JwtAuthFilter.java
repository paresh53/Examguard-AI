package ai.examguard.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    public JwtAuthFilter(JwtService jwt){this.jwt=jwt;}
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        String path=request.getRequestURI();
        return path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/bootstrap") || path.equals("/actuator/health");
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
        throws ServletException,IOException {
        String header=request.getHeader(HttpHeaders.AUTHORIZATION);
        if(header==null || !header.startsWith("Bearer ")) { chain.doFilter(request,response); return; }
        try {
            Claims claims=jwt.parse(header.substring(7));
            String role=claims.get("role",String.class);
            String tenant=claims.get("tenant_id",String.class);
            String requestedTenant=request.getHeader("X-Tenant-Id");
            if(requestedTenant==null || !UUID.fromString(tenant).equals(UUID.fromString(requestedTenant))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,"Token does not belong to the requested workspace"); return;
            }
            if(!"ADMIN".equals(role) && !request.getRequestURI().startsWith("/api/v1/student/")) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,"This role cannot access the requested resource"); return;
            }
            var auth=new UsernamePasswordAuthenticationToken(claims.getSubject(),null,
                List.of(new SimpleGrantedAuthority("ROLE_"+role)));
            SecurityContextHolder.getContext().setAuthentication(auth);
            chain.doFilter(request,response);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED,"Invalid or expired access token");
        }
    }
}