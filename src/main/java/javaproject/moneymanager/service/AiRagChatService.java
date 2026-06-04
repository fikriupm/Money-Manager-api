package javaproject.moneymanager.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import javaproject.moneymanager.dto.ChatRequest;
import javaproject.moneymanager.dto.ChatResponse;
import javaproject.moneymanager.dto.ExpenseDTO;
import javaproject.moneymanager.dto.IncomeDTO;

/**
 * Retrieval-Augmented Generation (RAG) chat. Instead of stuffing ALL transactions
 * into the prompt, this embeds each transaction into an in-memory vector store,
 * retrieves only the most semantically relevant ones for the question, and asks
 * Gemini using just those. At small data sizes this is purely educational; the
 * value appears once a user has thousands of transactions.
 */
@Service
public class AiRagChatService {

  private static final Logger log = LoggerFactory.getLogger(AiRagChatService.class);

  private final ChatClient chatClient;
  private final EmbeddingModel embeddingModel;
  private final IncomeService incomeService;
  private final ExpenseService expenseService;

  private static final String PERSONA = """
      You are "Ringgit", the friendly finance assistant in the Money Manager app.
      Answer using ONLY the relevant transactions provided below; never invent numbers.
      All amounts are Malaysian Ringgit, formatted as "RM 1,500.00".
      Only give advice when the user explicitly asks. Be concise and friendly.
      If the provided transactions don't answer the question, say so.
      """;

  private static final LocalDate EPOCH_START = LocalDate.of(1900, 1, 1);
  private static final int TOP_K = 5;

  public AiRagChatService(ChatClient.Builder chatClientBuilder,
                          EmbeddingModel embeddingModel,
                          IncomeService incomeService,
                          ExpenseService expenseService) {
    this.chatClient = chatClientBuilder.build();
    this.embeddingModel = embeddingModel;
    this.incomeService = incomeService;
    this.expenseService = expenseService;
  }

  public ChatResponse chat(ChatRequest request) {
    if (request == null || !StringUtils.hasText(request.message())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "message is required");
    }
    String question = request.message().trim();

    // 1. Turn the user's transactions into documents
    List<Document> documents = buildDocuments();
    if (documents.isEmpty()) {
      return new ChatResponse("I don't see any transactions yet, so there's nothing to analyse.");
    }

    // 2. Build an in-memory vector store and index (embed) the documents
    SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
    vectorStore.add(documents);

    // 3. Retrieve only the most relevant transactions for this question
    List<Document> retrieved = vectorStore.similaritySearch(
        SearchRequest.builder().query(question).topK(TOP_K).build());
    log.info("RAG retrieved {}/{} documents for question: \"{}\"", retrieved.size(), documents.size(), question);

    String context = retrieved.stream()
        .map(Document::getText)
        .collect(Collectors.joining("\n"));

    // 4. Ask Gemini grounded in just the retrieved transactions
    String systemMessage = PERSONA + "\n\nRelevant transactions:\n" + context;
    String reply = chatClient.prompt()
        .system(systemMessage)
        .user(question)
        .call()
        .content();

    return new ChatResponse(reply);
  }

  private List<Document> buildDocuments() {
    Sort byDateDesc = Sort.by(Sort.Direction.DESC, "date");
    LocalDate today = LocalDate.now();
    List<IncomeDTO> incomes = incomeService.filterIncomes(EPOCH_START, today, "", byDateDesc);
    List<ExpenseDTO> expenses = expenseService.filterExpenses(EPOCH_START, today, "", byDateDesc);

    List<Document> documents = new ArrayList<>();
    for (IncomeDTO i : incomes) {
      String text = "Income on %s: %s, category %s, amount %s"
          .formatted(i.date(), i.name(), i.categoryName(), formatMoney(i.amount()));
      documents.add(new Document(text, Map.of("type", "income", "id", String.valueOf(i.id()))));
    }
    for (ExpenseDTO e : expenses) {
      String text = "Expense on %s: %s, category %s, amount %s"
          .formatted(e.date(), e.name(), e.categoryName(), formatMoney(e.amount()));
      documents.add(new Document(text, Map.of("type", "expense", "id", String.valueOf(e.id()))));
    }
    return documents;
  }

  private String formatMoney(BigDecimal amount) {
    return String.format("RM %,.2f", amount != null ? amount : BigDecimal.ZERO);
  }
}
