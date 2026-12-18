package com.cotra.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/*返回给前端的支出详情，含分摊列表*/
public class ExpenseResponse {

    private final int expenseId;
    private final int tripId;
    private final long recorderId;
    private final long payerId;
    private final BigDecimal amount;
    private final String reason;
    private final LocalDateTime expenseTime;
    private final String location;
    private final Integer settlementId;
    private final List<ShareDetail> shares;

    public ExpenseResponse(int expenseId, int tripId, long recorderId,
                           long payerId, BigDecimal amount, String reason,
                           LocalDateTime expenseTime, String location,
                           Integer settlementId, List<ShareDetail> shares) {
        this.expenseId = expenseId;
        this.tripId = tripId;
        this.recorderId = recorderId;
        this.payerId = payerId;
        this.amount = amount;
        this.reason = reason;
        this.expenseTime = expenseTime;
        this.location = location;
        this.settlementId = settlementId;
        this.shares = shares;
    }

    /*前端展示：查询某一次消费可以展示具体哪些人分摊
    比如一次坐车 60 块 ABC各平摊20，不可能先发一次请求拿60 再发3次请求拿ABC*/

    /*嵌套类：单条分摊明细 */
    public static class ShareDetail {

        private final long userId;
        private final BigDecimal shareAmount;

        public ShareDetail(long userId, BigDecimal shareAmount) {
            this.userId = userId;
            this.shareAmount = shareAmount;
        }

        public long getUserId() { return userId; }

        public BigDecimal getShareAmount() { return shareAmount; }
    }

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

    public List<ShareDetail> getShares() { return shares; }
}
