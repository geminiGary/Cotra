package com.cotra.expense;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.cotra.auth.LoginUser;
import com.cotra.expense.dto.CreateExpenseRequest;
import com.cotra.expense.dto.ExpenseBalanceItem;
import com.cotra.expense.dto.ExpenseResponse;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementDetail;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementPreview;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementRequest;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementSummary;
import com.cotra.expense.dto.ExpenseTotalsResponse;

@RestController
public class ExpenseController {
    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping("/api/expenses")
    public ResponseEntity<ExpenseResponse> create(
            @LoginUser long currentUserId,
            @RequestBody CreateExpenseRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.create(currentUserId, body));
    }

    @GetMapping("/api/expenses/{expenseId}")
    public ResponseEntity<ExpenseResponse> getById(
            @LoginUser long currentUserId,
            @PathVariable("expenseId") int expenseId) throws SQLException {
        return ResponseEntity.ok(expenseService.getById(currentUserId, expenseId));
    }

    @GetMapping("/api/trips/{tripId}/expenses")
    public ResponseEntity<List<ExpenseResponse>> listByTrip(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(expenseService.listByTrip(currentUserId, tripId));
    }

    @DeleteMapping("/api/expenses/{expenseId}")
    public ResponseEntity<Void> delete(
            @LoginUser long currentUserId,
            @PathVariable("expenseId") int expenseId) throws SQLException {
        expenseService.delete(currentUserId, expenseId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/trips/{tripId}/expense-totals")
    public ResponseEntity<ExpenseTotalsResponse> totals(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(expenseService.totals(currentUserId, tripId));
    }

    @GetMapping("/api/trips/{tripId}/expense-balances")
    public ResponseEntity<List<ExpenseBalanceItem>> balances(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(expenseService.balances(currentUserId, tripId));
    }

    @GetMapping("/api/trips/{tripId}/expense-settlements/preview")
    public ResponseEntity<SettlementPreview> previewSettlement(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(expenseService.previewSettlement(currentUserId, tripId));
    }

    @PostMapping("/api/trips/{tripId}/expense-settlements")
    public ResponseEntity<SettlementDetail> settle(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody SettlementRequest body) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(expenseService.settle(currentUserId, tripId, body));
    }

    @GetMapping("/api/trips/{tripId}/expense-settlements")
    public ResponseEntity<List<SettlementSummary>> listSettlements(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId) throws SQLException {
        return ResponseEntity.ok(expenseService.listSettlements(currentUserId, tripId));
    }

    @GetMapping("/api/trips/{tripId}/expense-settlements/{settlementId}")
    public ResponseEntity<SettlementDetail> getSettlementById(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("settlementId") int settlementId) throws SQLException {
        return ResponseEntity.ok(expenseService.getSettlementById(currentUserId, tripId, settlementId));
    }
}
