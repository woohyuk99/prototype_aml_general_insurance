package com.prototype.aml.user;

import com.prototype.aml.core.support.AmlException;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 사람의 이름과 역할. 화면이 메뉴를 고를 때 쓴다. */
@RestController
@RequestMapping("/api/me")
public class MeController {
    private final AppUserRepository users;

    public MeController(AppUserRepository users) { this.users = users; }

    public record Me(String username, String displayName, Role role) { }

    @GetMapping
    public Me me(Principal principal) {
        return users.findByUsername(principal.getName())
                .map(u -> new Me(u.getUsername(), u.getDisplayName(), u.getRole()))
                .orElseThrow(() -> AmlException.notFound("사용자"));
    }
}
