package javaproject.moneymanager.dto;

import lombok.Builder;

@Builder
public record AuthDTO(
    String email,
    String password,
    String token
) {}
