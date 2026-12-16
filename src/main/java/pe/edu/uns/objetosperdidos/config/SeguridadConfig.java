package pe.edu.uns.objetosperdidos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * PB-01: acceso con perfiles. Todo el sistema exige iniciar sesion.
 * - Sin sesion: solo la pantalla de ingreso y el registro de cuenta.
 * - ROLE_USUARIO (comunidad universitaria): catalogo; no puede registrar ni devolver.
 * - ROLE_OPERADOR (personal de atencion): registrar objetos, devoluciones e historial.
 * Las cuentas se guardan en la tabla usuario con la contraseña cifrada (BCrypt).
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/img/**", "/icons/**", "/manifest.json", "/sw.js", "/offline.html",
                        "/login", "/registro", "/error").permitAll()
                .requestMatchers("/atencion/**").hasRole("OPERADOR")
                .requestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")).hasRole("OPERADOR")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/panel", false).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?salir").permitAll())
            .exceptionHandling(e -> e.accessDeniedPage("/acceso-denegado"))
            .csrf(csrf -> csrf.ignoringRequestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
