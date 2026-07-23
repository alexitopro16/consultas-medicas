package com.alex.authorization.service;

import com.alex.authorization.dto.LoginRequest;
import com.alex.authorization.dto.TokenResponse;


public interface AuthService {

    TokenResponse autenticar(LoginRequest request) throws Exception;
}