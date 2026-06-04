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
import javaproject.moneymanager.service.AiCategorizationService;
import javaproject.moneymanager.service.AiChatService;
import javaproject.moneymanager.service.AiRagChatService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiController {

  private final AiCategorizationService aiCategorizationService;
  private final AiChatService aiChatService;
  private final AiRagChatService aiRagChatService;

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
}
