package javaproject.moneymanager.dto;

/**
 * Request to have the AI suggest a category for a transaction.
 *
 * @param description free-text transaction description, e.g. "Starbucks coffee"
 * @param type        "expense" or "income"; when blank, all categories are considered
 */
public record CategorizeRequest(
    String description,
    String type
) {}
