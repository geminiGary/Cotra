package com.cotra.expense.dto;

import java.math.BigDecimal;

/** 某次行程里，一个用户的垫付、应摊和净额。净额 = 垫付 - 应摊，正数表示别人还欠他。 */
public class ExpenseBalanceItem {
    private final long userId;
    private final BigDecimal paidAmount;
    private final BigDecimal shareAmount;
    private final BigDecimal netAmount;

    public ExpenseBalanceItem(long userId, BigDecimal paidAmount, BigDecimal shareAmount, BigDecimal netAmount) {
        this.userId = userId;
        this.paidAmount = paidAmount;
        this.shareAmount = shareAmount;
        this.netAmount = netAmount;
    }

    public long getUserId() { return userId; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public BigDecimal getShareAmount() { return shareAmount; }
    public BigDecimal getNetAmount() { return netAmount; }
}
