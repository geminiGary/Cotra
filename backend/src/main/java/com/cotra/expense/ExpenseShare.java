package com.cotra.expense;

import java.math.BigDecimal;

public class ExpenseShare {

    private final int expenseId;
    private final long userId;
    private final BigDecimal shareAmount;

    //查询用
    public ExpenseShare(int expenseId, long userId, BigDecimal shareAmount) {
        this.expenseId = expenseId;
        this.userId = userId;
        this.shareAmount = shareAmount;
    }

    //插入用
    public ExpenseShare(long userId, BigDecimal shareAmount) {
        this(0, userId, shareAmount);
    }

    public int getExpenseId() { return expenseId; }

    public long getUserId() { return userId; }

    public BigDecimal getShareAmount() { return shareAmount; }
}
