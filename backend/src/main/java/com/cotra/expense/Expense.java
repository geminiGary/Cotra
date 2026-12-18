package com.cotra.expense;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Expense {

    private final int expenseId;
    private final int tripId;
    private final long recorderId;
    private final long payerId;
    private final BigDecimal amount;
    private final String reason;
    private final LocalDateTime expenseTime;
    private final String location;
    private final Integer settlementId;

    //查询dao用
    public Expense(int expenseId, int tripId, long recorderId,
                   long payerId, BigDecimal amount, String reason,
                   LocalDateTime expenseTime, String location,
                   Integer settlementId) {
        this.expenseId = expenseId;
        this.tripId = tripId;
        this.recorderId = recorderId;
        this.payerId = payerId;
        this.amount = amount;
        this.reason = reason;
        this.expenseTime = expenseTime;
        this.location = location;
        this.settlementId = settlementId;
    }

    //插入用
    public Expense(int tripId, long recorderId, long payerId,
                   BigDecimal amount, String reason,
                   LocalDateTime expenseTime, String location) {
        this(0, tripId, recorderId, payerId, amount,
                reason, expenseTime, location, null);
    }//在dao里0是没有传入的这里只是一个占位

    public int getExpenseId() { return expenseId; }

    public int getTripId() { return tripId; }

    public long getRecorderId() { return recorderId; }

    public long getPayerId() { return payerId; }

    public BigDecimal getAmount() { return amount; }

    public String getReason() { return reason; }

    public LocalDateTime getExpenseTime() { return expenseTime; }

    public String getLocation() { return location; }

    public Integer getSettlementId() { return settlementId; }

    public boolean isSettled() { return settlementId != null; }
}
