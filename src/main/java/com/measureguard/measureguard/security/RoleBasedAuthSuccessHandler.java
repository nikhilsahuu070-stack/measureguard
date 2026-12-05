package com.measureguard.measureguard.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

@Component
public class RoleBasedAuthSuccessHandler implements AuthenticationSuccessHandler {

    private static final Set<String> VALID_ROLES = Set.of("SHOPKEEPER", "INSPECTOR", "GATC", "ADMIN");

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        String actualRoleAuthority = "";
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            actualRoleAuthority = authority.getAuthority();
            break;
        }

        String expectedRole = request.getParameter("expectedRole");
        if (expectedRole != null && !expectedRole.isBlank()) {
            String normalizedExpected = expectedRole.trim().toUpperCase();
            if (!("ROLE_" + normalizedExpected).equals(actualRoleAuthority)) {
                // Cancel the session immediately so wrong-role user is NOT logged in
                new SecurityContextLogoutHandler().logout(request, response, authentication);
                String safeRole = VALID_ROLES.contains(normalizedExpected) ? normalizedExpected : "";
                String redirect = safeRole.isEmpty()
                        ? "/login?roleMismatch=true"
                        : "/login?role=" + safeRole + "&roleMismatch=true";
                response.sendRedirect(request.getContextPath() + redirect);
                return;
            }
        }

        String redirectUrl = switch (actualRoleAuthority) {
            case "ROLE_SHOPKEEPER" -> "/shopkeeper/dashboard";
            case "ROLE_INSPECTOR" -> "/inspector/dashboard";
            case "ROLE_GATC" -> "/gatc/dashboard";
            case "ROLE_ADMIN" -> "/admin/dashboard";
            default -> "/";
        };

        response.sendRedirect(request.getContextPath() + redirectUrl);
    }
}