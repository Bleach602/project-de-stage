package IFFPO_Web_Platform.config;

import IFFPO_Web_Platform.service.implementation.LoginAttemptService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginThrottleFilter extends OncePerRequestFilter {

    private final LoginAttemptService loginAttemptService;
    private final AntPathRequestMatcher loginPost =
            new AntPathRequestMatcher("/login", "POST");

    public LoginThrottleFilter(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (loginPost.matches(request)
                && loginAttemptService.estEnAttente(
                        request.getParameter("username"),
                        request.getRemoteAddr())) {
            response.sendRedirect(request.getContextPath()
                    + "/login?error=identifiants_invalides&attente=1");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
