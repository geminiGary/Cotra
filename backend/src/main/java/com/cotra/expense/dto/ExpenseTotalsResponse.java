package com.cotra.expense.dto;

import java.util.List;

/** 全程累计含已结和未结支出。金额使用固定两位小数字符串，避免在浏览器中丢失精度。 */
public record ExpenseTotalsResponse(int tripId, String totalAmount, List<MemberTotal> members) {
    public record MemberTotal(long userId, String nickname, boolean activeMember,
                              String paidAmount, String shareAmount) {
    }
}
