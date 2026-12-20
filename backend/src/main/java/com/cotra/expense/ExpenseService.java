package com.cotra.expense;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.expense.dto.CreateExpenseRequest;
import com.cotra.expense.dto.ExpenseBalanceItem;
import com.cotra.expense.dto.ExpenseResponse;
import com.cotra.expense.dto.ExpenseResponse.ShareDetail;
import com.cotra.expense.dto.ExpenseShareItem;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementDetail;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementPreview;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementRequest;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementSummary;
import com.cotra.expense.dto.ExpenseTotalsResponse;
import com.cotra.expense.dto.ExpenseTotalsResponse.MemberTotal;

@Service
public class ExpenseService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");

    private final TransactionRunner transactionRunner;
    private final ExpenseDao expenseDao;

    public ExpenseService(TransactionRunner transactionRunner, ExpenseDao expenseDao) {
        this.transactionRunner = transactionRunner;
        this.expenseDao = expenseDao;
    }

    public ExpenseResponse create(long currentUserId, CreateExpenseRequest request) throws SQLException {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请填写支出信息");
        }
        int tripId = validateId(request.getTripId(), "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_READ_COMMITTED, false, conn -> {
            lockTrip(conn, tripId);
            Set<Long> members = expenseDao.findActiveMemberIds(conn, tripId);
            if (!members.contains(currentUserId)) {
                throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以记账");
            }
            if (!members.contains(request.getPayerId())) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "垫付人必须是旅行成员");
            }
            BigDecimal amount = validateAmount(request.getAmount(), "支出金额");
            String reason = validateText(request.getReason(), "支出事由", true);
            String location = validateText(request.getLocation(), "支出地点", false);
            var time = request.getExpenseTime();
            if (time == null || time.getYear() < 1000 || time.getYear() > 9999) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "请填写有效的消费时间，年份须在 1000 至 9999 之间");
            }
            List<ExpenseShare> shares = validateShares(request.getShares(), members, amount);
            Expense expense = new Expense(tripId, currentUserId, request.getPayerId(),
                    amount, reason, time.withNano(0), location);
            int expenseId = expenseDao.insert(conn, expense);
            expenseDao.insertShares(conn, expenseId, shares);
            return toResponse(requireExpense(conn, expenseId), shares);
        });
    }

    public ExpenseResponse getById(long currentUserId, int expenseId) throws SQLException {
        validateId(expenseId, "支出");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            Expense expense = requireExpense(conn, expenseId);
            checkMember(conn, expense.getTripId(), currentUserId);
            return toResponse(expense, expenseDao.findShares(conn, expenseId));
        });
    }

    public List<ExpenseResponse> listByTrip(long currentUserId, long tripId) throws SQLException {
        int id = validateId(tripId, "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            return loadExpenseList(conn, id, null);
        });
    }

    public void delete(long currentUserId, int expenseId) throws SQLException {
        validateId(expenseId, "支出");
        transactionRunner.executeWithoutResult(Connection.TRANSACTION_READ_COMMITTED, conn -> {
            // 首次读取只确定锁哪一趟旅行。等待行锁期间，支出可能已被删除或结算。
            int tripId = requireExpense(conn, expenseId).getTripId();
            lockTrip(conn, tripId);
            checkMember(conn, tripId, currentUserId);
            Expense expense = requireExpense(conn, expenseId);
            if (expense.getRecorderId() != currentUserId) {
                throw new ApiException(ErrorCode.FORBIDDEN, "只能删除自己记录的支出");
            }
            if (expense.isSettled()) {
                throw new ApiException(ErrorCode.CONFLICT, "已结算的支出不能删除");
            }
            if (!expenseDao.deleteById(conn, expenseId, tripId, currentUserId)) {
                throw new ApiException(ErrorCode.CONFLICT, "支出状态已变化，请刷新账本");
            }
        });
    }

    public ExpenseTotalsResponse totals(long currentUserId, long tripId) throws SQLException {
        int id = validateId(tripId, "旅行");
        // 成员、账单总额和每人累计都读取同一份快照，避免并发记账造成金额不符。
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            BigDecimal total = expenseDao.sumTotalAmount(conn, id);
            BigDecimal paid = BigDecimal.ZERO;
            BigDecimal shared = BigDecimal.ZERO;
            List<MemberTotal> members = new ArrayList<>();
            for (ExpenseDao.MemberAmounts row : expenseDao.findMemberTotals(conn, id)) {
                paid = paid.add(row.paidAmount());
                shared = shared.add(row.shareAmount());
                members.add(new MemberTotal(row.userId(), row.nickname(), row.activeMember(),
                        money(row.paidAmount()), money(row.shareAmount())));
            }
            if (paid.compareTo(total) != 0 || shared.compareTo(total) != 0) {
                throw new ApiException(ErrorCode.CONFLICT, "累计垫付或分摊与全程支出总额不一致，请核对账单");
            }
            return new ExpenseTotalsResponse(id, money(total), members);
        });
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    public List<ExpenseBalanceItem> balances(long currentUserId, long tripId) throws SQLException {
        int id = validateId(tripId, "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            return expenseDao.findBalances(conn, id);
        });
    }

    public SettlementPreview previewSettlement(long currentUserId, long tripId) throws SQLException {
        int id = validateId(tripId, "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            return loadSettlementPreview(conn, id);
        });
    }

    public SettlementDetail settle(long currentUserId, long tripId, SettlementRequest request)
            throws SQLException {
        int id = validateId(tripId, "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_READ_COMMITTED, false, conn -> {
            lockTrip(conn, id);
            checkMember(conn, id, currentUserId);
            Set<Integer> expectedIds = validateSettlement(request);
            SettlementPreview preview = loadSettlementPreview(conn, id);
            if (preview.unsettledExpenseCount() == 0) {
                throw new ApiException(ErrorCode.CONFLICT, "当前没有待结算的支出");
            }
            if (!expectedIds.equals(new HashSet<>(preview.unsettledExpenseIds()))) {
                throw new ApiException(ErrorCode.CONFLICT, "支出记录已变化，请重新预览结算");
            }
            checkBalances(preview);

            int settlementId = expenseDao.insertSettlement(conn, id, currentUserId,
                    preview.unsettledAmount(), preview.unsettledExpenseCount());
            expenseDao.insertSettlementBalances(conn, settlementId, preview.balances());
            if (expenseDao.settleAll(conn, id, settlementId) != preview.unsettledExpenseCount()) {
                throw new ApiException(ErrorCode.CONFLICT, "结算笔数与预览不一致，请刷新账本");
            }
            return loadSettlementDetail(conn, id, settlementId);
        });
    }

    public List<SettlementSummary> listSettlements(long currentUserId, long tripId) throws SQLException {
        int id = validateId(tripId, "旅行");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            return expenseDao.findSettlements(conn, id);
        });
    }

    public SettlementDetail getSettlementById(long currentUserId, long tripId, int settlementId)
            throws SQLException {
        int id = validateId(tripId, "旅行");
        validateId(settlementId, "结算");
        return transactionRunner.execute(Connection.TRANSACTION_REPEATABLE_READ, true, conn -> {
            checkMember(conn, id, currentUserId);
            return loadSettlementDetail(conn, id, settlementId);
        });
    }

    private int validateId(long value, String name) {
        if (value <= 0 || value > Integer.MAX_VALUE) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + "编号无效");
        }
        return (int) value;
    }

    private BigDecimal validateAmount(BigDecimal value, String name) {
        if (value == null || value.signum() <= 0 || value.compareTo(MAX_AMOUNT) > 0 || value.scale() > 2) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + "须在 0.01 至 99999999.99 元之间，最多两位小数");
        }
        return value.setScale(2);
    }

    private String validateText(String value, String name, boolean required) {
        String text = value == null ? "" : value.strip();
        if (text.isEmpty()) {
            if (required) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "请填写" + name);
            }
            return null;
        }
        if (text.codePointCount(0, text.length()) > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, name + "不能超过 100 个字符");
        }
        return text;
    }

    private List<ExpenseShare> validateShares(List<ExpenseShareItem> items,
            Set<Long> members, BigDecimal amount) {
        if (items == null || items.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请至少选择一位分摊人");
        }
        Set<Long> seen = new HashSet<>();
        List<ExpenseShare> shares = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ExpenseShareItem item : items) {
            if (item == null || !members.contains(item.getUserId())) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "分摊人必须是旅行成员");
            }
            if (!seen.add(item.getUserId())) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "分摊人不能重复");
            }
            BigDecimal share = validateAmount(item.getShareAmount(), "分摊金额");
            shares.add(new ExpenseShare(item.getUserId(), share));
            total = total.add(share);
        }
        if (total.compareTo(amount) != 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "分摊金额合计必须等于支出金额");
        }
        return shares;
    }

    private Set<Integer> validateSettlement(SettlementRequest request) {
        if (request == null || !request.confirmed()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请确认已经完成线下转账");
        }
        if (request.expectedExpenseIds() == null || request.expectedExpenseIds().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "请提供待结算的支出编号");
        }
        Set<Integer> ids = new HashSet<>();
        for (Integer id : request.expectedExpenseIds()) {
            if (id == null || id <= 0 || !ids.add(id)) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "待结算的支出编号须为不重复的正整数");
            }
        }
        return ids;
    }

    private void checkBalances(SettlementPreview preview) {
        // 旧数据中可能有已退出成员的未结账单。即使净额相抵，也须分别核对垫付和分摊。
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal shared = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        for (ExpenseBalanceItem item : preview.balances()) {
            paid = paid.add(item.getPaidAmount());
            shared = shared.add(item.getShareAmount());
            net = net.add(item.getNetAmount());
        }
        if (paid.compareTo(preview.unsettledAmount()) != 0
                || shared.compareTo(preview.unsettledAmount()) != 0 || net.signum() != 0) {
            throw new ApiException(ErrorCode.CONFLICT, "成员垫付或分摊与待结算金额不一致，请先核对账单和成员");
        }
    }

    private void lockTrip(Connection conn, int tripId) throws SQLException {
        if (!expenseDao.lockTrip(conn, tripId)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
        }
    }

    private void checkMember(Connection conn, int tripId, long currentUserId) throws SQLException {
        if (!expenseDao.isActiveMember(conn, tripId, currentUserId)) {
            if (!expenseDao.tripExists(conn, tripId)) {
                throw new ApiException(ErrorCode.NOT_FOUND, "旅行不存在");
            }
            throw new ApiException(ErrorCode.FORBIDDEN, "仅旅行成员可以访问账本");
        }
    }

    private Expense requireExpense(Connection conn, int expenseId) throws SQLException {
        Expense expense = expenseDao.findById(conn, expenseId);
        if (expense == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "支出不存在");
        }
        return expense;
    }

    /* 获取结算预览数据 */
    private SettlementPreview loadSettlementPreview(
            Connection conn, int tripId) throws SQLException {

        //旅行累计消费金额，包括已结算和未结算消费
        BigDecimal totalAmount =
                expenseDao.sumTotalAmount(conn, tripId);

        //获取全部未结算消费
        //key为消费编号，value为消费金额
        Map<Integer, BigDecimal> unsettledAmounts =
                expenseDao.findUnsettledAmounts(conn, tripId);

        //计算当前未结算消费总额
        BigDecimal unsettledAmount = new BigDecimal("0.00");

        for (BigDecimal amount : unsettledAmounts.values()) {
            unsettledAmount = unsettledAmount.add(amount);
        }

        //获取当前所有成员的余额
        List<ExpenseBalanceItem> balances =
                expenseDao.findBalances(conn, tripId);

        return new SettlementPreview(
                tripId,
                totalAmount,
                unsettledAmount,
                unsettledAmounts.size(),
                new ArrayList<>(unsettledAmounts.keySet()),
                balances
        );
    }

    /* 获取某一次结算的完整详情 */
    private SettlementDetail loadSettlementDetail(
            Connection conn, int tripId, int settlementId)
            throws SQLException {

        //查询结算基本信息
        SettlementSummary settlement =
                expenseDao.findSettlementById(
                        conn, tripId, settlementId
                );

        if (settlement == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "结算记录不存在");
        }

        //查询本次结算时保存的成员余额快照
        List<ExpenseBalanceItem> balances =
                expenseDao.findSettlementBalances(
                        conn, settlementId
                );

        //查询本次结算包含的全部消费
        List<ExpenseResponse> expenses =
                loadExpenseList(conn, tripId, settlementId);

        return new SettlementDetail(
                settlement,
                balances,
                expenses
        );
    }

    /* 查询消费列表并组装每笔消费的分摊明细
       settlementId为null时查询旅行全部消费
       settlementId不为null时查询某次结算中的消费 */
    private List<ExpenseResponse> loadExpenseList(
            Connection conn, int tripId, Integer settlementId)
            throws SQLException {

        //一次性查询消费主表
        List<Expense> expenses =
                expenseDao.findByTripId(
                        conn, tripId, settlementId
                );

        //一次性查询全部分摊明细
        List<ExpenseShare> allShares =
                expenseDao.findSharesByTripId(
                        conn, tripId, settlementId
                );

        //按照消费编号，将分摊明细进行分组
        Map<Integer, List<ExpenseShare>> sharesByExpense =
                new LinkedHashMap<>();

        for (ExpenseShare share : allShares) {

            int expenseId = share.getExpenseId();

            sharesByExpense
                    .computeIfAbsent(
                            expenseId,
                            id -> new ArrayList<>()
                    )
                    .add(share);
        }

        //组装返回给前端的消费列表
        List<ExpenseResponse> responses = new ArrayList<>();

        for (Expense expense : expenses) {

            List<ExpenseShare> shares =
                    sharesByExpense.getOrDefault(
                            expense.getExpenseId(),
                            List.of()
                    );

            responses.add(toResponse(expense, shares));
        }

        return responses;
    }

    /* 将支出实体和分摊明细转换为返回给前端的DTO */
    private ExpenseResponse toResponse(
            Expense expense, List<ExpenseShare> shares) {

        List<ShareDetail> details = new ArrayList<>();

        for (ExpenseShare share : shares) {

            details.add(new ShareDetail(
                    share.getUserId(),
                    share.getShareAmount()
            ));
        }

        return new ExpenseResponse(
                expense.getExpenseId(),
                expense.getTripId(),
                expense.getRecorderId(),
                expense.getPayerId(),
                expense.getAmount(),
                expense.getReason(),
                expense.getExpenseTime(),
                expense.getLocation(),
                expense.getSettlementId(),
                details
        );
    }
}
