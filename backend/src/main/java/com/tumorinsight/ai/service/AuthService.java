package com.tumorinsight.ai.service;

import com.tumorinsight.ai.dto.AuthRequest;
import com.tumorinsight.ai.dto.AuthResponse;
import com.tumorinsight.ai.dto.RegisterRequest;
import com.tumorinsight.ai.entity.User;
import com.tumorinsight.ai.repository.UserRepository;
import com.tumorinsight.ai.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("邮箱已注册");
        }
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }

        User user = User.builder()
                .username(req.getUsername())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .fullName(req.getFullName())
                .hospital(req.getHospital())
                .build();
        userRepository.save(user);

        return login(new AuthRequest(req.getEmail(), req.getPassword()));
    }

    public AuthResponse login(AuthRequest req) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmailOrUsername(), req.getPassword()));

        User user = userRepository.findByEmail(req.getEmailOrUsername())
                .or(() -> userRepository.findByUsername(req.getEmailOrUsername()))
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        String token = jwtTokenProvider.generateToken(user.getEmail());

        return AuthResponse.builder()
                .accessToken(token)
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .fullName(user.getFullName())
                        .build())
                .build();
    }
}
