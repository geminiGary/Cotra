package com.cotra.expense;

import java.sql.SQLException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;//响应实体 包含HTTP状态码和响应头，响应正文

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;//spring 提供的注解--如何处理Http请求

import com.cotra.expense.dto.CreateExpenseRequest;
import com.cotra.expense.dto.ExpenseBalanceItem;
import com.cotra.expense.dto.ExpenseResponse;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementDetail;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementPreview;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementRequest;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementSummary;

import jakarta.servlet.http.HttpServletRequest;//servlet 本次请求
import jakarta.servlet.http.HttpSession;//用户会话   获取用户信息

@RestController//这是一个负责处理HTTP请求的控制器，Spring需要管理这个类的对象。方法的返回结果可以直接写入HTTP响应正文，常见情况下会被转换为JSON
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping("/api/expenses")
    public ResponseEntity<ExpenseResponse> create(
            @RequestBody CreateExpenseRequest body,//把http请求正文转化成java对象
            HttpServletRequest request) throws SQLException {

        ExpenseResponse response =
                expenseService.create(currentUserId(request), body);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }//创建一个新的支出表

    @GetMapping("/api/expenses/{expenseId}")
    public ResponseEntity<ExpenseResponse> getById(
            @PathVariable("expenseId") int expenseId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.getById(
                        currentUserId(request),
                        expenseId
                )
        );
    }//查询某次支出

    @GetMapping("/api/trips/{tripId}/expenses")
    public ResponseEntity<List<ExpenseResponse>> listByTrip(
            @PathVariable("tripId") long tripId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.listByTrip(
                        currentUserId(request),
                        tripId
                )
        );
    }//查询一个行程的所有支出

    @DeleteMapping("/api/expenses/{expenseId}")
    public ResponseEntity<Void> delete(
            @PathVariable("expenseId") int expenseId,
            HttpServletRequest request) throws SQLException {

        expenseService.delete(currentUserId(request), expenseId);

        return ResponseEntity.noContent().build();
    }//删除某次支出

    @GetMapping("/api/trips/{tripId}/expense-balances")
    public ResponseEntity<List<ExpenseBalanceItem>> balances(
            @PathVariable("tripId") long tripId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.balances(
                        currentUserId(request),
                        tripId
                )
        );
    }//查询一个行程的支出平衡

    @GetMapping("/api/trips/{tripId}/expense-settlements/preview")
    public ResponseEntity<SettlementPreview> previewSettlement(
            @PathVariable("tripId") long tripId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.previewSettlement(
                        currentUserId(request),
                        tripId
                )
        );
    }

    @PostMapping("/api/trips/{tripId}/expense-settlements")
    public ResponseEntity<SettlementDetail> settle(
            @PathVariable("tripId") long tripId,
            @RequestBody SettlementRequest body,
            HttpServletRequest request) throws SQLException {

        SettlementDetail settlement = expenseService.settle(
                currentUserId(request),
                tripId,
                body
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(settlement);
    }

    @GetMapping("/api/trips/{tripId}/expense-settlements")
    public ResponseEntity<List<SettlementSummary>> listSettlements(
            @PathVariable("tripId") long tripId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.listSettlements(
                        currentUserId(request),
                        tripId
                )
        );
    }

    @GetMapping("/api/trips/{tripId}/expense-settlements/{settlementId}")
    public ResponseEntity<SettlementDetail> getSettlementById(
            @PathVariable("tripId") long tripId,
            @PathVariable("settlementId") int settlementId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                expenseService.getSettlementById(
                        currentUserId(request),
                        tripId,
                        settlementId
                )
        );
    }

    private Long currentUserId(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object userId = session.getAttribute("userId");

        if (userId instanceof Long id) {
            return id;
        }

        return null;
    }
}
