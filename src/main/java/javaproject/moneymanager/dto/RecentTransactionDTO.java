package javaproject.moneymanager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Builder;

@Builder
public record RecentTransactionDTO(
    Long id,
    Long profileId,
    String name,
    String icon,
    BigDecimal amount,
    LocalDate date,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    String type
) {}
