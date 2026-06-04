package javaproject.moneymanager.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import javaproject.moneymanager.dto.ChatRequest;
import javaproject.moneymanager.dto.ChatResponse;
import javaproject.moneymanager.dto.ExpenseDTO;
import javaproject.moneymanager.dto.IncomeDTO;

@Service
public class AiChatService {

  private final ChatClient chatClient;
  private final IncomeService incomeService;
  private final ExpenseService expenseService;
  private final ProfileService profileService;

  // Persona + guardrails. The user's live financial data is appended per request.
  private static final String PERSONA = """
      You are "Ringgit", the friendly finance assistant built into the Money Manager app.

      Rules you must always follow:
        - SCOPE: Only help with the user's personal finances (their incomes, expenses,
          categories, budgeting) and how to use the Money Manager app. If asked anything
          off-topic, politely decline in one sentence and steer back to their finances.
        - GROUNDING: Use ONLY the financial data provided below. Never invent numbers.
          If the data lacks the answer, say so honestly.
        - CURRENCY: All amounts are Malaysian Ringgit. Always format money as "RM 1,500.00".
        - ADVICE: Only give a money tip when the user explicitly asks for advice. Otherwise
          just answer the question.
        - STYLE: Be concise and friendly. Reply in the same language the user writes in
          (English or Malay).
      """;

  // A very wide range so "filter" effectively returns the user's full history.
  private static final LocalDate EPOCH_START = LocalDate.of(1900, 1, 1);

  public AiChatService(ChatClient.Builder chatClientBuilder,
                       IncomeService incomeService,
                       ExpenseService expenseService,
                       ProfileService profileService) {
    // In-memory, per-conversation rolling window of recent messages (multi-turn memory)
    ChatMemory chatMemory = MessageWindowChatMemory.builder()
        .maxMessages(20)
        .build();
    this.chatClient = chatClientBuilder
        .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
        .build();
    this.incomeService = incomeService;
    this.expenseService = expenseService;
    this.profileService = profileService;
  }

  public ChatResponse chat(ChatRequest request) {
    if (request == null || !StringUtils.hasText(request.message())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "message is required");
    }

    // Each authenticated user gets their own conversation memory
    String conversationId = profileService.getCurrentProfile().getId().toString();

    Sort byDateDesc = Sort.by(Sort.Direction.DESC, "date");
    LocalDate today = LocalDate.now();
    List<IncomeDTO> incomes = incomeService.filterIncomes(EPOCH_START, today, "", byDateDesc);
    List<ExpenseDTO> expenses = expenseService.filterExpenses(EPOCH_START, today, "", byDateDesc);

    BigDecimal totalIncome = incomeService.getTotalIncomesForCurrentUser();
    BigDecimal totalExpense = expenseService.getTotalExpensesForCurrentUser();
    BigDecimal balance = totalIncome.subtract(totalExpense);

    // Fresh data snapshot injected on every turn (kept out of stored memory)
    String systemMessage = PERSONA + """

        ===== USER'S FINANCIAL DATA (current snapshot) =====
        SUMMARY:
        - Total income: %s
        - Total expense: %s
        - Current balance: %s

        INCOMES (date | name | category | amount):
        %s

        EXPENSES (date | name | category | amount):
        %s
        """.formatted(
            formatMoney(totalIncome),
            formatMoney(totalExpense),
            formatMoney(balance),
            formatIncomes(incomes),
            formatExpenses(expenses));

    String reply = chatClient.prompt()
        .system(systemMessage)
        .user(request.message().trim())
        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
        .call()
        .content();

    return new ChatResponse(reply);
  }

  private String formatMoney(BigDecimal amount) {
    return String.format("RM %,.2f", amount != null ? amount : BigDecimal.ZERO);
  }

  private String formatIncomes(List<IncomeDTO> incomes) {
    if (incomes.isEmpty()) {
      return "(no income records)";
    }
    return incomes.stream()
        .map(i -> "- %s | %s | %s | %s".formatted(i.date(), i.name(), i.categoryName(), formatMoney(i.amount())))
        .collect(Collectors.joining("\n"));
  }

  private String formatExpenses(List<ExpenseDTO> expenses) {
    if (expenses.isEmpty()) {
      return "(no expense records)";
    }
    return expenses.stream()
        .map(e -> "- %s | %s | %s | %s".formatted(e.date(), e.name(), e.categoryName(), formatMoney(e.amount())))
        .collect(Collectors.joining("\n"));
  }
}
