package javaproject.moneymanager.dto;

/**
 * AI suggestion for which category a transaction belongs to.
 *
 * @param categoryId   id of the matched existing category, or null when {@code existing} is false
 * @param categoryName the matched existing category name, or a proposed new category name
 * @param existing     true when the suggestion matches one of the user's existing categories
 * @param confidence   model confidence between 0.0 and 1.0
 * @param reasoning    short human-readable explanation of the choice
 */
public record CategorySuggestion(
    Long categoryId,
    String categoryName,
    boolean existing,
    double confidence,
    String reasoning
) {}
