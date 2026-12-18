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

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.cotra.expense.dto.CreateExpenseRequest;
import com.cotra.expense.dto.ExpenseBalanceItem;
import com.cotra.expense.dto.ExpenseResponse;
import com.cotra.expense.dto.ExpenseResponse.ShareDetail;
import com.cotra.expense.dto.ExpenseShareItem;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementDetail;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementPreview;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementRequest;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementSummary;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ExpenseService {

    private final JdbcTemplate jdbcTemplate;
    private final ExpenseDao expenseDao;

    public ExpenseService(DataSource dataSource, ExpenseDao expenseDao) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.expenseDao = expenseDao;
    }

    /* ---------------- 创建支出 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponse create(Long currentUserId,
                                  CreateExpenseRequest request) {

        return jdbcTemplate.execute((Connection conn) -> {

            int tripId = request.getTripId();

            //锁定当前旅行，防止记账和结算同时进行
            expenseDao.lockTrip(conn, tripId);

            //获取当前旅行的全部有效成员
            Set<Long> memberIds =
                    expenseDao.findActiveMemberIds(conn, tripId);

            Assert.isTrue(memberIds.contains(currentUserId),
                    "记账人必须是旅行成员");

            Assert.isTrue(memberIds.contains(request.getPayerId()),
                    "垫付人必须是旅行成员");

            //组装分摊明细
            List<ExpenseShare> shares = new ArrayList<>();

            BigDecimal sum = BigDecimal.ZERO;

            for (ExpenseShareItem item : request.getShares()) {

                Assert.isTrue(memberIds.contains(item.getUserId()),
                        "分摊人必须是旅行成员");

                BigDecimal shareAmount =
                        item.getShareAmount().setScale(2);

                sum = sum.add(shareAmount);

                shares.add(new ExpenseShare(
                        item.getUserId(),
                        shareAmount
                ));
            }

            //分摊金额合计必须等于消费总额
            Assert.isTrue(sum.compareTo(request.getAmount()) == 0,
                    "分摊金额合计必须等于消费总额");

            //创建支出对象，当前登录用户自动成为记账人
            Expense expense = new Expense(
                    tripId,
                    currentUserId,
                    request.getPayerId(),
                    request.getAmount().setScale(2),
                    request.getReason(),
                    request.getExpenseTime(),
                    request.getLocation()
            );

            //插入支出主表
            int expenseId = expenseDao.insert(conn, expense);

            //插入分摊明细
            expenseDao.insertShares(conn, expenseId, shares);

            //返回创建后的支出详情
            return toResponse(
                    expenseDao.findById(conn, expenseId),
                    shares
            );
        });
    }

    /* ---------------- 查询单笔支出 ---------------- */

    public ExpenseResponse getById(Long currentUserId, int expenseId) {

        return jdbcTemplate.execute((Connection conn) -> {

            Expense expense = expenseDao.findById(conn, expenseId);

            Assert.notNull(expense, "支出不存在");

            checkMember(conn, expense.getTripId(), currentUserId);

            List<ExpenseShare> shares =
                    expenseDao.findShares(conn, expenseId);

            return toResponse(expense, shares);
        });
    }

    /* ---------------- 查询旅行全部支出 ---------------- */

    public List<ExpenseResponse> listByTrip(Long currentUserId,
                                            long tripId) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            checkMember(conn, id, currentUserId);

            //settlementId传入null，查询全部消费
            return loadExpenseList(conn, id, null);
        });
    }

    /* ---------------- 删除支出 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long currentUserId, int expenseId) {

        jdbcTemplate.execute((Connection conn) -> {

            Expense expense = expenseDao.findById(conn, expenseId);

            Assert.notNull(expense, "支出不存在");

            int tripId = expense.getTripId();

            expenseDao.lockTrip(conn, tripId);

            checkMember(conn, tripId, currentUserId);

            //DAO中的删除语句已经限制了记账人和未结算状态
            boolean deleted = expenseDao.deleteById(
                    conn,
                    expenseId,
                    tripId,
                    currentUserId
            );

            Assert.isTrue(deleted,
                    "只能删除自己记录的未结算支出");

            return null;
        });
    }

    /* ---------------- 查询当前成员余额 ---------------- */

    public List<ExpenseBalanceItem> balances(Long currentUserId,
                                              long tripId) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            checkMember(conn, id, currentUserId);

            //仅统计未结算消费
            return expenseDao.findBalances(conn, id);
        });
    }

    /* ---------------- 统一结算预览 ---------------- */

    public SettlementPreview previewSettlement(Long currentUserId,
                                                 long tripId) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            checkMember(conn, id, currentUserId);

            return loadSettlementPreview(conn, id);
        });
    }

    /* ---------------- 执行统一结算 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SettlementDetail settle(Long currentUserId,
                                   long tripId,
                                   SettlementRequest request) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            //锁定当前旅行，防止重复结算
            expenseDao.lockTrip(conn, id);

            checkMember(conn, id, currentUserId);

            //确认成员已经完成线下转账
            Assert.isTrue(request.confirmed(),
                    "请确认已经完成线下转账");

            //获取当前待结算消费及成员余额
            SettlementPreview preview =
                    loadSettlementPreview(conn, id);

            Assert.isTrue(preview.unsettledExpenseCount() > 0,
                    "当前没有待结算消费");

            //检查预览之后是否有消费被新增或删除
            Set<Integer> expectedIds =
                    new HashSet<>(request.expectedExpenseIds());

            Set<Integer> actualIds =
                    new HashSet<>(preview.unsettledExpenseIds());

            Assert.isTrue(expectedIds.equals(actualIds),
                    "消费记录发生变化，请重新确认");

            //第一步：创建结算记录
            int settlementId = expenseDao.insertSettlement(
                    conn,
                    id,
                    currentUserId,
                    preview.unsettledAmount(),
                    preview.unsettledExpenseCount()
            );

            //第二步：保存结算前每个成员的余额快照
            expenseDao.insertSettlementBalances(
                    conn,
                    settlementId,
                    preview.balances()
            );

            //第三步：将全部未结算消费关联到本次结算记录
            expenseDao.settleAll(conn, id, settlementId);

            //返回本次结算详情
            return loadSettlementDetail(conn, id, settlementId);
        });
    }

    /* ---------------- 查询历史结算列表 ---------------- */

    public List<SettlementSummary> listSettlements(
            Long currentUserId, long tripId) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            checkMember(conn, id, currentUserId);

            return expenseDao.findSettlements(conn, id);
        });
    }

    /* ---------------- 查询历史结算详情 ---------------- */

    public SettlementDetail getSettlementById(
            Long currentUserId, long tripId, int settlementId) {

        return jdbcTemplate.execute((Connection conn) -> {

            int id = Math.toIntExact(tripId);

            checkMember(conn, id, currentUserId);

            return loadSettlementDetail(conn, id, settlementId);
        });
    }

    /* ---------------- 以下为内部辅助方法 ---------------- */

    /* 检查当前用户是否属于该旅行 */
    private void checkMember(Connection conn, int tripId,
                             Long currentUserId) throws SQLException {

        Assert.isTrue(
                currentUserId != null
                        && expenseDao.isActiveMember(
                                conn, tripId, currentUserId),
                "当前用户不是该旅行的成员"
        );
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

        Assert.notNull(settlement, "结算记录不存在");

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
