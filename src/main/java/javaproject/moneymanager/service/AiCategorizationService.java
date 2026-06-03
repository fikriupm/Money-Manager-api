package javaproject.moneymanager.service;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import javaproject.moneymanager.dto.CategoryDTO;
import javaproject.moneymanager.dto.CategorizeRequest;
import javaproject.moneymanager.dto.CategorySuggestion;

@Service
public class AiCategorizationService {

  private final ChatClient chatClient;
  private final CategoryService categoryService;

  private static final String SYSTEM_PROMPT = """
      You are a personal-finance assistant that categorizes bank transactions.
      You are given a transaction description and the list of categories the user
      already has. Your job:
        1. Pick the single BEST matching category from the user's existing list.
        2. If none of the existing categories is a reasonable fit (or the list is
           empty), propose a concise new category name of 1-3 words.
      Always copy an existing category name EXACTLY as written when you pick one.
      Set confidence between 0.0 and 1.0 reflecting how sure you are.
      Keep the reasoning to one short sentence.
      """;

  // Spring injects the auto-configured ChatClient.Builder from the Google GenAI starter.
  public AiCategorizationService(ChatClient.Builder chatClientBuilder, CategoryService categoryService) {
    this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
    this.categoryService = categoryService;
  }

  // What the model returns; we resolve the real id ourselves rather than trusting the model.
  private record AiPick(String categoryName, double confidence, String reasoning) {}

  public CategorySuggestion suggestCategory(CategorizeRequest request) {
    if (request == null || !StringUtils.hasText(request.description())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "description is required");
    }

    String type = StringUtils.hasText(request.type()) ? request.type().trim() : null;
    List<CategoryDTO> candidates = type != null
        ? categoryService.getCategoriesByTypeForCurrentUser(type)
        : categoryService.getCategoriesForCurrentUser();

    String existingNames = candidates.isEmpty()
        ? "(none yet)"
        : candidates.stream().map(CategoryDTO::name).reduce((a, b) -> a + ", " + b).orElse("(none yet)");

    String userMessage = """
        Transaction description: "%s"
        Transaction type: %s
        User's existing categories: %s
        """.formatted(request.description().trim(), type != null ? type : "unspecified", existingNames);

    AiPick pick = chatClient.prompt()
        .user(userMessage)
        .call()
        .entity(AiPick.class);

    if (pick == null || !StringUtils.hasText(pick.categoryName())) {
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI did not return a category");
    }

    String suggestedName = pick.categoryName().trim();
    CategoryDTO match = candidates.stream()
        .filter(c -> c.name() != null && c.name().equalsIgnoreCase(suggestedName))
        .findFirst()
        .orElse(null);

    double confidence = Math.max(0.0, Math.min(1.0, pick.confidence()));

    return match != null
        ? new CategorySuggestion(match.id(), match.name(), true, confidence, pick.reasoning())
        : new CategorySuggestion(null, suggestedName, false, confidence, pick.reasoning());
  }
}
