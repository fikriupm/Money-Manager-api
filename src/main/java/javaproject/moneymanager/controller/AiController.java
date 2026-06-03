package javaproject.moneymanager.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javaproject.moneymanager.dto.CategorizeRequest;
import javaproject.moneymanager.dto.CategorySuggestion;
import javaproject.moneymanager.service.AiCategorizationService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiController {

  private final AiCategorizationService aiCategorizationService;

  @PostMapping("/categorize")
  public ResponseEntity<CategorySuggestion> categorize(@RequestBody CategorizeRequest request) {
    return ResponseEntity.ok(aiCategorizationService.suggestCategory(request));
  }
}
