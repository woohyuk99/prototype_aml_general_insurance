package com.prototype.aml.user;

import com.prototype.aml.config.AmlProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 사용자가 한 명도 없을 때만 첫 관리자를 만든다. */
@Component
class AdminBootstrap implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final AmlProperties properties;

    AdminBootstrap(AppUserRepository users, PasswordEncoder encoder, AmlProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String password = properties.bootstrapAdminPassword();
        if (users.count() > 0) return;
        if (password == null || password.length() < 12) {
            throw new IllegalStateException("첫 실행에는 12자 이상의 AML_ADMIN_PASSWORD 환경변수가 필요합니다.");
        }
        users.save(new AppUser("admin", encoder.encode(password), "관리자", Role.ADMIN));
    }
}
