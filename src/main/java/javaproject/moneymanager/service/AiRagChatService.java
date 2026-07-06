package javaproject.moneymanager.service;

import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import javaproject.moneymanager.config.VectorStoreConfig;
import javaproject.moneymanager.dto.ChatRequest;
import javaproject.moneymanager.dto.ChatResponse;

/**
 * Retrieval-Augmented Generation (RAG) chat. Transaction embeddings are computed once at
 * write-time (see Income/ExpenseService) and stored in a persistent Redis vector store.
 * At chat-time we embed only the question, retrieve the most relevant transactions for the
 * current user, and ask Gemini grounded in just those.
 */
@Service
public class AiRagChatService {

  private static final Logger log = LoggerFactory.getLogger(AiRagChatService.class);

  private final ChatClient chatClient;
  private final VectorStore vectorStore;
  private final ProfileService profileService;
  private final TransactionIndexerService transactionIndexer;

  private static final String PERSONA = """
      You are "Ringgit", the friendly finance assistant in the Money Manager app.
      Answer using ONLY the relevant transactions provided below; never invent numbers.
      All amounts are Malaysian Ringgit, formatted as "RM 1,500.00".
      Only give advice when the user explicitly asks. Be concise and friendly.
      If the provided transactions don't answer the question, say so.
      When the user asks whether or which specific transactions exist, list up to 10
      matching ones with their date and amount, then say how many more there are.
      Never claim to show "all" transactions - you only see the most relevant ones.
      For "how much" or total questions, give the total, not a list.
      """;

  // Retrieve enough transactions that "how much did I spend on X" questions sum ALL the
  // relevant rows, not just a handful. Top-K retrieval is still RAG's weak spot for totals,
  // but a larger K makes aggregation accurate at this data size.
  private static final int TOP_K = 50;

  public AiRagChatService(ChatClient.Builder chatClientBuilder,
                          VectorStore vectorStore,
                          ProfileService profileService,
                          TransactionIndexerService transactionIndexer) {
    this.chatClient = chatClientBuilder.build();
    this.vectorStore = vectorStore;
    this.profileService = profileService;
    this.transactionIndexer = transactionIndexer;
  }

  public ChatResponse chat(ChatRequest request) {
    if (request == null || !StringUtils.hasText(request.message())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "message is required");
    }
    String question = request.message().trim();
    Long profileId = profileService.getCurrentProfile().getId();

    List<Document> retrieved = retrieve(question, profileId);

    // The store can be empty for this user — e.g. the in-memory store after a restart, or
    // the first chat before anything was indexed. Backfill this user's transactions once
    // and retry before giving up, so the user never has to trigger /ai/reindex manually.
    if (retrieved.isEmpty()) {
      int indexed = transactionIndexer.reindexProfile(profileId);
      if (indexed > 0) {
        retrieved = retrieve(question, profileId);
      }
    }

    if (retrieved.isEmpty()) {
      return new ChatResponse("I don't see any transactions yet, so there's nothing to analyse.");
    }
    log.info("RAG retrieved {} documents for profile {} and question: \"{}\"",
        retrieved.size(), profileId, question);

    String context = retrieved.stream()
        .map(Document::getText)
        .collect(Collectors.joining("\n"));

    // Ask Gemini grounded in just the retrieved transactions.
    String systemMessage = PERSONA + "\n\nRelevant transactions:\n" + context;
    String reply = chatClient.prompt()
        .system(systemMessage)
        .user(question)
        .call()
        .content();

    return new ChatResponse(reply);
  }

  // Retrieve only THIS user's most relevant transactions for the question.
  // The profileId filter is essential: the vector store is shared across all users.
  private List<Document> retrieve(String question, Long profileId) {
    return vectorStore.similaritySearch(
        SearchRequest.builder()
            .query(question)
            .topK(TOP_K)
            .filterExpression(VectorStoreConfig.PROFILE_ID_FIELD + " == '" + profileId + "'")
            .build());
  }
}
