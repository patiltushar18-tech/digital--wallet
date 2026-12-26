package com.wallet.wallet.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.User;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.UserRepository;
import com.wallet.wallet.security.JwtService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, AccountRepository accounts,
                          PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.accounts = accounts;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public record Creds(String email, String password) {}
    
    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Creds c) {
        ResponseStatusException wrong =
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
        User u = users.findByEmail(c.email()).orElseThrow(() -> wrong);

        Instant lockEnd = Instant.now().plus(Duration.ofMinutes(15));
        users.clearExpiredLock(u.getId(), Instant.now());

        if (users.claimAttempt(u.getId()) == 0) {
            users.lockIfExhausted(u.getId(), lockEnd);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Account locked. Try again in 15 minutes");
        }
        if (!encoder.matches(c.password(), u.getPasswordHash())) {
            users.lockIfExhausted(u.getId(), lockEnd);
            throw wrong;
        }
        users.resetAttempts(u.getId());
        return Map.of("token", jwt.generate(u.getId(), u.getEmail()));
    }

    @PostMapping("/register")
    @Transactional
    public Map<String, String> register(@RequestBody Creds c) {
        if (c.email() == null || !c.email().contains("@"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email");
        if (c.password() == null || c.password().length() < 8)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be 8+ characters");
        if (users.findByEmail(c.email()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");

        User u = users.save(new User(c.email(), encoder.encode(c.password())));

        Account a = new Account();
        a.setUserId(u.getId());
        a.setType(AccountType.USER);
        accounts.save(a);

        return Map.of("token", jwt.generate(u.getId(), u.getEmail()));
    }

   
}