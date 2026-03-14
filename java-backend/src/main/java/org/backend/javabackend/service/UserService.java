package org.backend.javabackend.service;

import org.backend.javabackend.dto.LoginRequest;
import org.backend.javabackend.dto.LoginResponse;
import org.backend.javabackend.dto.RegisterRequest;
import org.backend.javabackend.dto.UpdateProfileRequest;
import org.backend.javabackend.dto.UserProfileResponse;
import org.backend.javabackend.entity.User;
import org.backend.javabackend.exception.ResourceNotFoundException;
import org.backend.javabackend.repository.UserRepository;
import org.backend.javabackend.util.IdGenerator;
import org.backend.javabackend.util.TokenUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenUtil tokenUtil;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       TokenUtil tokenUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenUtil = tokenUtil;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            throw new IllegalArgumentException("手机号不能为空");
        }
        if (userRepository.existsByPhone(request.getPhone().trim())) {
            throw new IllegalArgumentException("该手机号已被注册");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        String nickname = request.getNickname();
        if (nickname == null || nickname.isBlank()) {
            nickname = "用户" + request.getPhone().substring(Math.max(0, request.getPhone().length() - 4));
        }
        User user = User.builder()
                .userId(IdGenerator.generateUserId())
                .phone(request.getPhone().trim())
                .password(passwordEncoder.encode(request.getPassword().trim()))
                .nickname(nickname.trim())
                .build();
        user = userRepository.save(user);
        String token = tokenUtil.generateToken(user.getUserId());
        return LoginResponse.builder()
                .token(token)
                .userId(user.getUserId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .build();
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            throw new IllegalArgumentException("手机号不能为空");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        User user = userRepository.findByPhone(request.getPhone().trim())
                .orElseThrow(() -> new IllegalArgumentException("手机号或密码错误"));
        if (!passwordEncoder.matches(request.getPassword().trim(), user.getPassword())) {
            throw new IllegalArgumentException("手机号或密码错误");
        }
        String token = tokenUtil.generateToken(user.getUserId());
        return LoginResponse.builder()
                .token(token)
                .userId(user.getUserId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .build();
    }

    @Transactional(readOnly = true)
    public User getByUserId(String userId) {
        return userRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户不存在: " + userId));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String userId) {
        User user = getByUserId(userId);
        return UserProfileResponse.builder()
                .userId(user.getUserId())
                .phone(user.getPhone())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .memberTag("")
                .build();
    }

    @Transactional
    public UserProfileResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = getByUserId(userId);
        if (request.getNickname() != null && !request.getNickname().isBlank()) {
            user.setNickname(request.getNickname().trim());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar().trim().isEmpty() ? null : request.getAvatar().trim());
        }
        user = userRepository.save(user);
        return getProfile(user.getUserId());
    }
}
