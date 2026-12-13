package com.example.collab.service;

import com.example.collab.dto.LoginRequest;
import com.example.collab.dto.PasswordRequest;
import com.example.collab.dto.RegisterRequest;
import com.example.collab.vo.AuthInfoVO;
import com.example.collab.vo.LoginVO;

public interface AuthService {
    void register(RegisterRequest request);
    LoginVO login(LoginRequest request);
    AuthInfoVO info(Long userId);
    void updatePassword(Long userId, PasswordRequest request);
}
