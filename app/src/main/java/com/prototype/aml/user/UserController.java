package com.prototype.aml.user;

import com.prototype.aml.core.support.AmlException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public UserController(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    // bcrypt는 72바이트까지만 쓰므로 영문·숫자·기호 72자로 제한한다.
    public record CreateUser(@NotBlank @Pattern(regexp = "[a-z0-9._-]{3,50}") String username,
                             @NotBlank @Size(min = 12, max = 72) @Pattern(regexp = "[\\x21-\\x7e]+") String password,
                             @NotBlank @Size(max = 50) String displayName, @NotNull Role role) { }

    public record UserView(Long id, String username, String displayName, Role role, boolean enabled) {
        static UserView of(AppUser u) {
            return new UserView(u.getId(), u.getUsername(), u.getDisplayName(), u.getRole(), u.isEnabled());
        }
    }

    @GetMapping
    public List<UserView> list() { return users.findAll().stream().map(UserView::of).toList(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserView create(@Valid @RequestBody CreateUser r) {
        if (users.findByUsername(r.username()).isPresent()) throw AmlException.conflict("이미 있는 아이디입니다.");
        return UserView.of(users.save(new AppUser(r.username(), encoder.encode(r.password()), r.displayName(), r.role())));
    }

    @PostMapping("/{id}/disable")
    @Transactional
    public UserView disable(@PathVariable Long id) {
        AppUser user = users.findById(id).orElseThrow(() -> AmlException.notFound("사용자"));
        user.disable();
        return UserView.of(user);
    }
}
