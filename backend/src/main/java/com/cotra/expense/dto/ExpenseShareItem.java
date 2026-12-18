package com.cotra.expense.dto;

import java.math.BigDecimal;

/* 创建支出时，单条分摊明细 */
public class ExpenseShareItem {

    private long userId;
    private BigDecimal shareAmount;

    public ExpenseShareItem() {}

    public ExpenseShareItem(long userId, BigDecimal shareAmount) {
        this.userId = userId;
        this.shareAmount = shareAmount;
    }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public BigDecimal getShareAmount() { return shareAmount; }
    public void setShareAmount(BigDecimal shareAmount) { this.shareAmount = shareAmount; }
}
