package javaproject.moneymanager.dto;

import java.time.LocalDateTime;

import lombok.Builder;

@Builder
public record CategoryDTO(
    Long id,
    Long profileId,
    String name,
    String icon,
    String type,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
