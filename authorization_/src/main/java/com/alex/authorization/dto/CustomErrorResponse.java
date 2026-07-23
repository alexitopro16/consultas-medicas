package com.alex.authorization.dto;

public record CustomErrorResponse(
    int codigo,
    String mensaje
)
{}
