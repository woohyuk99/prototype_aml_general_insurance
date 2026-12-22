package com.prototype.aml.config;

import com.prototype.aml.user.AppUserRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/**
 * STAFF는 조사, HEAD는 결재, ADMIN은 설정만 한다.
 * 의심거래 보고 사실은 누설이 금지되므로 ADMIN에게도 건을 보여주지 않는다.
 */
@Configuration
public class SecurityConfig {
    private static final String STAFF = "STAFF";
    private static final String HEAD = "HEAD";
    private static final String ADMIN = "ADMIN";

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        // 401에 WWW-Authenticate를 넣지 않아 브라우저가 비밀번호를 기억하지 않는다.
        // 쿠키도 쓰지 않으므로 CSRF 토큰이 필요 없다. 세션 로그인으로 바꾸면 CSRF 보호를 다시 켜야 한다.
        HttpStatusEntryPoint unauthorized = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(b -> b.authenticationEntryPoint(unauthorized))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized))
                .authorizeHttpRequests(a -> a
                        // 오류 응답을 만드는 내부 이동까지 막으면 403이 401로 바뀐다.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/me").authenticated()
                        .requestMatchers("/api/users/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/settings/**").authenticated()
                        .requestMatchers("/api/settings/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/cases/*/approve", "/api/cases/*/reject").hasRole(HEAD)
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(STAFF, HEAD)
                        .requestMatchers("/api/**").hasRole(STAFF)
                        .anyRequest().denyAll());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(AppUserRepository users) {
        return username -> users.findByUsername(username)
                .map(u -> User.withUsername(u.getUsername()).password(u.getPasswordHash())
                        .roles(u.getRole().name()).disabled(!u.isEnabled()).build())
                .orElseThrow(() -> new UsernameNotFoundException("사용자가 없습니다."));
    }
}
