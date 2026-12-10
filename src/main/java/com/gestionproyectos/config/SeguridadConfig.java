package com.gestionproyectos.config;

import com.gestionproyectos.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {
    //Autenticacion de correo
    @Bean
    UserDetailsService usuariosAutenticados(UsuarioRepository repositorio) {
        return correo -> new UsuarioPrincipal(repositorio.findByEmailIgnoreCase(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales incorrectas")));
    }

    
    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, JwtServicio jwt, UsuarioRepository usuarios) throws Exception {
        RequestMatcher conToken = solicitud -> {
            String cabecera = solicitud.getHeader("Authorization");
            return cabecera != null && cabecera.startsWith("Bearer ");
        };
        http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/auth/token").ignoringRequestMatchers(conToken))
            .addFilterBefore(new JwtFiltro(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(reglas -> reglas
                .requestMatchers("/", "/login", "/registro", "/recuperar-password",
                        "/css/**", "/js/**", "/images/**", "/img/**", "/favicon.ico").permitAll()
                .requestMatchers("/api/auth/registro", "/api/auth/token").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login")
                        .usernameParameter("correo")
                        .passwordParameter("contrasena")
                        .successHandler((request, response, authentication) -> {

                            boolean esAdministrador = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(autoridad ->
                                            autoridad.getAuthority().equals("ROLE_ADMIN"));

                            if (esAdministrador) {
                                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
                            } else {
                                response.sendRedirect(request.getContextPath() + "/dashboard");
                            }

                        })
                        .failureUrl("/login?error")
                        .permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?salida").permitAll())
            .exceptionHandling(errores -> errores
                    .authenticationEntryPoint((request, response, exception) -> {
                        if (request.getRequestURI().startsWith("/api/")) {
                            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                        } else {
                            new LoginUrlAuthenticationEntryPoint("/login")
                                    .commence(request, response, exception);
                        }
                    })
                    .accessDeniedHandler((request, response, exception) -> {
                        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
                        if (request.getRequestURI().startsWith("/api/miembro3/")
                                && (autenticacion == null
                                    || autenticacion instanceof AnonymousAuthenticationToken)) {
                            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                        } else {
                            response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        }
                    }));
        return http.build();
    }
}