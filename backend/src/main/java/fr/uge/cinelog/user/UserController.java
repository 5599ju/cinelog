package fr.uge.cinelog.user;

import fr.uge.cinelog.user.UserDto.PseudoRequest;
import fr.uge.cinelog.user.UserDto.UserResponse;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final String SESSION_USER_ID = "userId";

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = Objects.requireNonNull(userService);
    }

    @PostMapping("/register")
    ResponseEntity<UserResponse> register(@RequestBody PseudoRequest request, HttpSession session) {
        UserResponse user = userService.register(request.pseudo());
        session.setAttribute(SESSION_USER_ID, user.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/login")
    ResponseEntity<UserResponse> login(@RequestBody PseudoRequest request, HttpSession session) {
        UserResponse user = userService.login(request.pseudo());
        session.setAttribute(SESSION_USER_ID, user.id());
        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();                                          // détruire la session
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/list")
    ResponseEntity<List<UserResponse>> findAll() {
        List<UserResponse> users = userService.findAll();
        return ResponseEntity.ok(users);
    }
}