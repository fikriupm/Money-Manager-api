package javaproject.moneymanager.dto;

/**
 * A user's question for the AI finance chatbot.
 *
 * @param message the natural-language question, e.g. "How much did I spend last month?"
 */
public record ChatRequest(
    String message
) {}
