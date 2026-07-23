package com.alex.authorization.service;

import com.alex.authorization.dto.UsuarioRequest;
import com.alex.authorization.dto.UsuarioResponse;

import java.util.Set;

public interface UsuarioService {

    Set<UsuarioResponse> listar();

    UsuarioResponse registrar(UsuarioRequest request);

    UsuarioResponse eliminar(String username);
}