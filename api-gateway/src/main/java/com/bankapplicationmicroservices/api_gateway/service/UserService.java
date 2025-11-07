package com.bankapplicationmicroservices.api_gateway.service;

import com.bankapplicationmicroservices.api_gateway.dto.AuthResponse;
import com.bankapplicationmicroservices.api_gateway.dto.RegisterRequest;
import com.bankapplicationmicroservices.api_gateway.entity.Role;
import com.bankapplicationmicroservices.api_gateway.entity.User;
import com.bankapplicationmicroservices.api_gateway.exception.BadCredentialsException;
import com.bankapplicationmicroservices.api_gateway.exception.UserAlreadyExistsException;
import com.bankapplicationmicroservices.api_gateway.exception.UserDisabledException;
import com.bankapplicationmicroservices.api_gateway.repository.RoleRepository;
import com.bankapplicationmicroservices.api_gateway.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.roles = roles; this.encoder = encoder; this.jwt = jwt;
    }

    public void register(RegisterRequest req) {
        if (users.existsByUsername(req.getUsername())) {
            throw new UserAlreadyExistsException("username already exists");
        }

        List<String> requested = (req.getRoles() == null || req.getRoles().isEmpty())
                ? List.of("USER")   // default role
                : req.getRoles().stream().map(r -> r == null ? "" : r.trim()).filter(s -> !s.isEmpty()).toList();

        Set<Role> roleEntities = requested.stream()
                .map(r -> {
                    // normalize: remove ROLE_ prefix if present, uppercase
                    String normalized = "";
                    if (normalized.startsWith("ROLE_")) normalized = normalized.substring(5);
                    else {
                        normalized = r.toUpperCase();
                    }
                    String finalNormalized = normalized;
                    return roles.findByName(normalized)
                            .orElseGet(() -> roles.save(new Role(null, finalNormalized)));
                })
                .collect(Collectors.toSet());

        User u = new User();
        u.setUsername(req.getUsername());
        u.setPassword(encoder.encode(req.getPassword()));
        u.setEnabled(true);
        u.setRoles(roleEntities);
        users.save(u);
    }

/*    public AuthResponse login(String username, String rawPassword) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("bad credentials"));
        if (!user.isEnabled() || !encoder.matches(rawPassword, user.getPassword())) {
            throw new RuntimeException("bad credentials");
        }
        var roles = user.getRoles().stream().map(Role::getName).toList();
        String token = jwt.generateToken(user.getId(), user.getUsername(), roles); // <-- include userId
        return new AuthResponse(token, jwt.getExpiresIn(), user.getId());
    }*/

    public AuthResponse login(String username, String rawPassword) {
        User user = users.findByUsername(username)
                .orElseThrow(BadCredentialsException::new);

        if (!user.isEnabled()) {
            throw new UserDisabledException(username);
        }

        if (!encoder.matches(rawPassword, user.getPassword())) {
            throw new BadCredentialsException();
        }

        var roles = user.getRoles().stream().map(Role::getName).toList();
        String token = jwt.generateToken(user.getId(), user.getUsername(), roles);

        return new AuthResponse(token, jwt.getExpiresIn(), user.getId());
    }

}
