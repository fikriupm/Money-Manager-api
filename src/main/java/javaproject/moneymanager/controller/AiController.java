package javaproject.moneymanager.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javaproject.moneymanager.dto.CategorizeRequest;
import javaproject.moneymanager.dto.CategorySuggestion;
import javaproject.moneymanager.dto.ChatRequest;
import javaproject.moneymanager.dto.ChatResponse;
import java.util.Map;

import javaproject.moneymanager.service.AiCategorizationService;
import javaproject.moneymanager.service.AiChatService;
import javaproject.moneymanager.service.AiRagChatService;
import javaproject.moneymanager.service.ProfileService;
import javaproject.moneymanager.service.TransactionIndexerService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiController {

  private final AiCategorizationService aiCategorizationService;
  private final AiChatService aiChatService;
  private final AiRagChatService aiRagChatService;
  private final TransactionIndexerService transactionIndexerService;
  private final ProfileService profileService;

  @PostMapping("/categorize")
  public ResponseEntity<CategorySuggestion> categorize(@RequestBody CategorizeRequest request) {
    return ResponseEntity.ok(aiCategorizationService.suggestCategory(request));
  }

  // "Smart" chat: full transaction context + conversation memory
  @PostMapping("/chat")
  public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
    return ResponseEntity.ok(aiChatService.chat(request));
  }

  // "RAG" chat: embeds transactions and retrieves only the most relevant ones
  @PostMapping("/chat-rag")
  public ResponseEntity<ChatResponse> chatRag(@RequestBody ChatRequest request) {
    return ResponseEntity.ok(aiRagChatService.chat(request));
  }

  // One-time backfill: (re)embed all of the current user's transactions into the
  // Redis vector store. Needed once after enabling persistent RAG, or after a Redis wipe.
  @PostMapping("/reindex")
  public ResponseEntity<Map<String, Object>> reindex() {
    Long profileId = profileService.getCurrentProfile().getId();
    int indexed = transactionIndexerService.reindexProfile(profileId);
    return ResponseEntity.ok(Map.of("profileId", profileId, "indexed", indexed));
  }
}
