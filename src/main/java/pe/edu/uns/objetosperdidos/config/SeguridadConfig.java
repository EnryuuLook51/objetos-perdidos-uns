package pe.edu.uns.objetosperdidos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * PB-01: acceso con perfiles.
 * - Publico (sin cuenta): catalogo de objetos disponibles.
 * - ROLE_USUARIO (comunidad universitaria): catalogo; no puede registrar ni devolver.
 * - ROLE_OPERADOR (personal de atencion): registrar objetos, devoluciones e historial.
 * Las cuentas son ficticias y solo sirven para el piloto.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/catalogo", "/css/**", "/login", "/error").permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")).permitAll()
                .requestMatchers("/atencion/**").hasRole("OPERADOR")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/catalogo", false).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/catalogo?salir"))
            .exceptionHandling(e -> e.accessDeniedPage("/acceso-denegado"))
            .csrf(csrf -> csrf.ignoringRequestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("operador1").password(encoder.encode("uns2026")).roles("OPERADOR").build(),
            User.withUsername("operador2").password(encoder.encode("uns2026")).roles("OPERADOR").build(),
            User.withUsername("estudiante").password(encoder.encode("uns2026")).roles("USUARIO").build()
        );
    }
}
