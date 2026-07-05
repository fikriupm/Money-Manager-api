package javaproject.moneymanager.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javaproject.moneymanager.config.VectorStoreConfig;
import javaproject.moneymanager.entity.ExpenseEntity;
import javaproject.moneymanager.entity.IncomeEntity;
import javaproject.moneymanager.repository.ExpenseRepository;
import javaproject.moneymanager.repository.IncomeRepository;
import lombok.RequiredArgsConstructor;

/**
 * Keeps the Redis vector store in sync with transactions: each income/expense is embedded
 * ONCE when it is written, then reused by every RAG chat (see AiRagChatService).
 *
 * <p>Indexing runs {@link Async} and swallows failures by design — saving a transaction to
 * MySQL must never fail or slow down because the AI index (Gemini embedding call or Redis)
 * hiccupped. Worst case a transaction is missing from chat answers until /ai/reindex.
 */
@Service
@RequiredArgsConstructor
public class TransactionIndexerService {

  private static final Logger log = LoggerFactory.getLogger(TransactionIndexerService.class);

  private final VectorStore vectorStore;
  private final IncomeRepository incomeRepository;
  private final ExpenseRepository expenseRepository;

  // Gemini's embeddings API allows at most 100 items per batch. Spring AI's default
  // batching is token-based, so it would put all (tiny) transactions in one over-limit
  // batch. Add in chunks below the limit instead.
  private static final int EMBED_BATCH_SIZE = 50;

  @Async
  public void indexIncome(IncomeEntity income) {
    safeAdd(List.of(toDocument(income)), "income " + income.getId());
  }

  @Async
  public void indexExpense(ExpenseEntity expense) {
    safeAdd(List.of(toDocument(expense)), "expense " + expense.getId());
  }

  @Async
  public void removeIncome(Long incomeId) {
    safeDelete("income-" + incomeId);
  }

  @Async
  public void removeExpense(Long expenseId) {
    safeDelete("expense-" + expenseId);
  }

  /**
   * One-time backfill: (re)embeds every existing transaction of the given profile.
   * Synchronous on purpose so the caller knows when it finished and how many were indexed.
   */
  public int reindexProfile(Long profileId) {
    List<Document> documents = new ArrayList<>();
    for (IncomeEntity i : incomeRepository.findByProfileIdOrderByDateDesc(profileId)) {
      documents.add(toDocument(i));
    }
    for (ExpenseEntity e : expenseRepository.findByProfileIdOrderByDateDesc(profileId)) {
      documents.add(toDocument(e));
    }
    for (int from = 0; from < documents.size(); from += EMBED_BATCH_SIZE) {
      int to = Math.min(from + EMBED_BATCH_SIZE, documents.size());
      vectorStore.add(documents.subList(from, to));
    }
    log.info("Reindexed {} transactions for profile {}", documents.size(), profileId);
    return documents.size();
  }

  private Document toDocument(IncomeEntity income) {
    String text = "Income on %s: %s, category %s, amount %s".formatted(
        income.getDate(), income.getName(),
        income.getCategory() != null ? income.getCategory().getName() : "N/A",
        formatMoney(income.getAmount()));
    return new Document("income-" + income.getId(), text, metadata("income", income.getProfile().getId()));
  }

  private Document toDocument(ExpenseEntity expense) {
    String text = "Expense on %s: %s, category %s, amount %s".formatted(
        expense.getDate(), expense.getName(),
        expense.getCategory() != null ? expense.getCategory().getName() : "N/A",
        formatMoney(expense.getAmount()));
    return new Document("expense-" + expense.getId(), text, metadata("expense", expense.getProfile().getId()));
  }

  private Map<String, Object> metadata(String type, Long profileId) {
    return Map.of(
        "type", type,
        VectorStoreConfig.PROFILE_ID_FIELD, String.valueOf(profileId));
  }

  private void safeAdd(List<Document> documents, String what) {
    try {
      vectorStore.add(documents);
      log.debug("Indexed {} into vector store", what);
    } catch (Exception ex) {
      log.error("Failed to index {} into vector store (transaction is still saved in DB)", what, ex);
    }
  }

  private void safeDelete(String documentId) {
    try {
      vectorStore.delete(List.of(documentId));
    } catch (Exception ex) {
      log.error("Failed to remove document {} from vector store", documentId, ex);
    }
  }

  private String formatMoney(BigDecimal amount) {
    return String.format("RM %,.2f", amount != null ? amount : BigDecimal.ZERO);
  }
}
