package javaproject.moneymanager.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import javaproject.moneymanager.dto.ExpenseDTO;
import javaproject.moneymanager.dto.IncomeDTO;
import javaproject.moneymanager.dto.RecentTransactionDTO;
import javaproject.moneymanager.entity.ProfileEntity;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

  private final IncomeService incomeService;
  private final ExpenseService expenseService;
  private final ProfileService profileService;

  public Map<String, Object> getDashboardData() {
    ProfileEntity profile = profileService.getCurrentProfile(); // just to ensure the user is authenticated
    Map<String, Object> returnValue = new LinkedHashMap<>();
    List<IncomeDTO> latestIncomes = incomeService.getLatest5IncomesForCurrentUser();
    List<ExpenseDTO> latestExpenses = expenseService.getLatest5ExpensesForCurrentUser();
    List<RecentTransactionDTO> recentTransactions = Stream.concat(
        latestIncomes.stream().map(income -> RecentTransactionDTO.builder()
            .id(income.id())
            .profileId(profile.getId())
            .icon(income.icon())
            .name(income.name())
            .amount(income.amount())
            .date(income.date())
            .createdAt(income.createdAt())
            .updatedAt(income.updatedAt())
            .type("income")
            .build()),
        latestExpenses.stream().map(expense -> RecentTransactionDTO.builder()
            .id(expense.id())
            .profileId(profile.getId())
            .icon(expense.icon())
            .name(expense.name())
            .amount(expense.amount())
            .date(expense.date())
            .createdAt(expense.createdAt())
            .updatedAt(expense.updatedAt())
            .type("expense")
            .build()))
        .sorted((a,b) -> {
          int cmp = b.date().compareTo(a.date());
          if(cmp == 0 && a.createdAt() != null && b.createdAt() != null) {
            return b.createdAt().compareTo(a.createdAt());
          }
          return cmp;
        }).collect(Collectors.toList());
    returnValue.put("totalBalance", incomeService.getTotalIncomesForCurrentUser().subtract(expenseService.getTotalExpensesForCurrentUser()) );
    returnValue.put("totalIncomes", incomeService.getTotalIncomesForCurrentUser());
    returnValue.put("totalExpenses", expenseService.getTotalExpensesForCurrentUser());
    returnValue.put("recent5expenses", latestExpenses);
    returnValue.put("recent5incomes", latestIncomes);
    returnValue.put("recentTransactions", recentTransactions);
    return returnValue;
  }

}
