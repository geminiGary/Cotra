package com.cotra.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ExpenseSettlementDto {

    private ExpenseSettlementDto() {}

    public record SettlementRequest(
            boolean confirmed,
            List<Integer> expectedExpenseIds
    ) {}

    public record SettlementPreview(
            int tripId,
            BigDecimal totalAmount,
            BigDecimal unsettledAmount,
            int unsettledExpenseCount,
            List<Integer> unsettledExpenseIds,
            List<ExpenseBalanceItem> balances
    ) {}

    public record SettlementSummary(
            int settlementId,
            int tripId,
            long operatorId,
            BigDecimal totalAmount,
            int expenseCount,
            LocalDateTime settledAt
    ) {}

    public record SettlementDetail(
            SettlementSummary settlement,
            List<ExpenseBalanceItem> balances,
            List<ExpenseResponse> expenses
    ) {}
}
