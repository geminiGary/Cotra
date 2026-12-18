package com.cotra.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/*创建支出的请求体*/
public class CreateExpenseRequest {

    private int tripId;
    private long payerId;
    private BigDecimal amount;
    private String reason;
    private LocalDateTime expenseTime;
    private String location;                  // 可为 null
    private List<ExpenseShareItem> shares;    // 参与分摊的用户列表
    
    public CreateExpenseRequest() {}

    public int getTripId() { return tripId; }
    public void setTripId(int tripId) { this.tripId = tripId; }

    public long getPayerId() { return payerId; }
    public void setPayerId(long payerId) { this.payerId = payerId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getExpenseTime() { return expenseTime; }
    public void setExpenseTime(LocalDateTime expenseTime) { this.expenseTime = expenseTime; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public List<ExpenseShareItem> getShares() { return shares; }
    public void setShares(List<ExpenseShareItem> shares) { this.shares = shares; }
}
