package javaproject.moneymanager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Builder;

@Builder
public record ExpenseDTO(
    Long id,
    String name,
    String icon,
    String categoryName,
    Long categoryId,
    BigDecimal amount,
    LocalDate date,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
