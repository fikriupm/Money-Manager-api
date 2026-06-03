package javaproject.moneymanager.dto;

import java.time.LocalDate;

public record FilterDTO(
    String type,
    LocalDate startDate,
    LocalDate endDate,
    String keyword,
    String sortField, // date, amount, name
    String sortOrder  // asc, desc
) {}
