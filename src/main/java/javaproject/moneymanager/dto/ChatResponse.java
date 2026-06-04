package javaproject.moneymanager.dto;

/**
 * The AI chatbot's answer.
 *
 * @param reply the assistant's natural-language response, grounded in the user's data
 */
public record ChatResponse(
    String reply
) {}
