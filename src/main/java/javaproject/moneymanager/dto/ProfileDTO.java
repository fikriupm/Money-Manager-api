package javaproject.moneymanager.dto;

import java.time.LocalDateTime;

import lombok.Builder;

@Builder
public record ProfileDTO(
    Long id,
    String fullName,
    String email,
    String password,
    String profileImageUrl,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
