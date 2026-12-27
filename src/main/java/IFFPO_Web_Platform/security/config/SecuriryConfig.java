package IFFPO_Web_Platform.security.config;

import IFFPO_Web_Platform.security.filter.LoginThrottleFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecuriryConfig {

    private final CustomUserDetailService customUserDetailService;
    private final CustomFailureHandler customFailureHandler;
    private final CustomSuccessHandler successHandler;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final LoginThrottleFilter loginThrottleFilter;

    public SecuriryConfig(
            CustomUserDetailService customUserDetailService,
            CustomFailureHandler customFailureHandler,
            CustomSuccessHandler successHandler,
            CustomAccessDeniedHandler accessDeniedHandler,
            LoginThrottleFilter loginThrottleFilter) {
        this.customUserDetailService = customUserDetailService;
        this.customFailureHandler = customFailureHandler;
        this.successHandler = successHandler;
        this.accessDeniedHandler = accessDeniedHandler;
        this.loginThrottleFilter = loginThrottleFilter;
    }

    @Bean
    public FilterRegistrationBean<LoginThrottleFilter> loginThrottleFilterRegistration(
            LoginThrottleFilter filter) {
        FilterRegistrationBean<LoginThrottleFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

        httpSecurity
                .headers(headers -> headers.addHeaderWriter((request, response) -> {
                    String path = request.getRequestURI();
                    if ((path.equals("/candidat") || path.startsWith("/candidat/"))
                            || (path.equals("/dashboard") || path.startsWith("/dashboard/"))
                            || (path.equals("/admin") || path.startsWith("/admin/"))
                            || (path.equals("/api") || path.startsWith("/api/"))
                            || (path.equals("/fichiers/prive") || path.startsWith("/fichiers/prive/"))
                            || path.equals("/login")
                            || path.equals("/inscription")
                            || path.equals("/logout")
                            || path.equals("/error")) {
                        response.setHeader("X-Robots-Tag", "noindex, nofollow");
                    }
                }))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/contact/whatsapp"))

                .exceptionHandling(exception -> exception
                        .accessDeniedHandler(accessDeniedHandler))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/offres", "/inscription", "/inscription/etape1",
                                "/img/**", "/css/**", "/js/**", "/archive", "/robots.txt",
                                "/orientation", "/login", "/api/contact/**",
                                "/admin/access-refuse", "/fichiers/public/**"
                        ).permitAll()

                        .requestMatchers("/candidat/**").hasRole("CANDIDAT")

                        .requestMatchers("/dashboard/**", "/admin/**").hasAnyAuthority(
                                "PERM_GESTION_UTILISATEURS",
                                "PERM_GESTION_CONTENU",
                                "PERM_GESTION_CANDIDATURE",
                                "PERM_GESTION_SESSIONS",
                                "PERM_GESTION_FILIERE",
                                "PERM_VOIR_STATISTIQUES",
                                "PERM_GESTION_ROLES",
                                "PERM_GESTION_SPECIALITE",
                                "PERM_GESTION_ACTUALITE",
                                "PERM_MODIFIER_PROFIL",
                                "PERM_CONSULTER_AUDIT",
                                "PERM_GERER_CONFIGURATION"
                        )

                        .anyRequest().authenticated())

                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .failureHandler(customFailureHandler)
                        .permitAll())

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?deconnexion=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())

                .userDetailsService(customUserDetailService);

        httpSecurity.addFilterBefore(loginThrottleFilter, UsernamePasswordAuthenticationFilter.class);

        return httpSecurity.build();
    }
}
