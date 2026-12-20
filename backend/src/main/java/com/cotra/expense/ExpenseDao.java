package com.cotra.expense;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.cotra.expense.dto.ExpenseBalanceItem;
import com.cotra.expense.dto.ExpenseSettlementDto.SettlementSummary;

/** expenses / expense_shares 的读写。Connection 由调用方管理。 */
@Repository
public class ExpenseDao {

    private static final String EXPENSE_COLS =
            "expense_id, trip_id, recorder_id, payer_id, amount, "
          + "reason, expense_time, location, settlement_id";

    private static final String SETTLEMENT_COLS =
            "settlement_id, trip_id, operator_id, total_amount, "
          + "expense_count, settled_at";

    public boolean lockTrip(Connection conn, long tripId)
            throws SQLException {
        return findTrip(conn, tripId, true);
    }

    public boolean tripExists(Connection conn, long tripId) throws SQLException {
        return findTrip(conn, tripId, false);
    }

    private boolean findTrip(Connection conn, long tripId, boolean forUpdate) throws SQLException {
        String sql = "SELECT trip_id FROM trips WHERE trip_id = ?" + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 已锁定本趟旅行后，按未结账单检查实际垫付或分摊，不能只看净额。 */
    public boolean hasUnsettledParticipation(Connection conn, long tripId, long userId) throws SQLException {
        String sql = """
                SELECT 1
                FROM expenses e
                WHERE e.trip_id = ? AND e.settlement_id IS NULL
                  AND (e.payer_id = ? OR EXISTS (
                      SELECT 1 FROM expense_shares s
                      WHERE s.expense_id = e.expense_id AND s.user_id = ?
                  ))
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tripId);
            ps.setLong(2, userId);
            ps.setLong(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Set<Long> findActiveMemberIds(Connection conn, int tripId)
            throws SQLException {

        String sql = """
                SELECT tm.user_id
                FROM trip_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.trip_id = ?
                  AND u.is_deleted = 0
                """;

        Set<Long> memberIds = new HashSet<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    memberIds.add(rs.getLong("user_id"));
                }
            }
        }

        return memberIds;
    }

    public boolean isActiveMember(Connection conn, int tripId, long userId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM trip_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.trip_id = ?
                  AND tm.user_id = ?
                  AND u.is_deleted = 0
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setLong(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /* ---------------- 写入 ---------------- */

    /** 插入支出，返回生成的主键 */
    public int insert(Connection conn, Expense expense)
            throws SQLException {

        String sql = """
                INSERT INTO expenses (
                    trip_id, recorder_id, payer_id,
                    amount, reason, expense_time, location
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, expense.getTripId());
            ps.setLong(2, expense.getRecorderId());
            ps.setLong(3, expense.getPayerId());
            ps.setBigDecimal(4, expense.getAmount());
            ps.setString(5, expense.getReason());
            ps.setTimestamp(6, Timestamp.valueOf(expense.getExpenseTime()));
            ps.setString(7, expense.getLocation());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("插入 expenses 成功但未取回自增主键");
    }

    /* 批量插入分摊明细 */
    public void insertShares(Connection conn, int expenseId,
                             List<ExpenseShare> shares)
            throws SQLException {

        String sql = """
                INSERT INTO expense_shares (
                    expense_id, user_id, share_amount
                )
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (ExpenseShare share : shares) {
                ps.setInt(1, expenseId);
                ps.setLong(2, share.getUserId());
                ps.setBigDecimal(3, share.getShareAmount());
                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    /** 删除支出；分摊行由外键 ON DELETE CASCADE 一并清理 */
    public boolean deleteById(Connection conn, int expenseId,
                              int tripId, long recorderId)
            throws SQLException {

        String sql = """
                DELETE FROM expenses
                WHERE expense_id = ?
                  AND trip_id = ?
                  AND recorder_id = ?
                  AND settlement_id IS NULL
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);
            ps.setInt(2, tripId);
            ps.setLong(3, recorderId);

            return ps.executeUpdate() == 1;
        }
    }

    /* ---------------- 查询 ---------------- */

    public Expense findById(Connection conn, int expenseId)
            throws SQLException {

        String sql = "SELECT " + EXPENSE_COLS
                   + " FROM expenses WHERE expense_id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapExpense(rs) : null;
            }
        }
    }

    /** 某次行程的全部支出，按消费时间升序 */
    public List<Expense> findByTripId(Connection conn, int tripId,
                                      Integer settlementId)
            throws SQLException {

        String sql = "SELECT " + EXPENSE_COLS
                   + " FROM expenses WHERE trip_id = ?";

        if (settlementId != null) {
            sql += " AND settlement_id = ?";
        }

        sql += " ORDER BY expense_time, expense_id";

        List<Expense> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            if (settlementId != null) {
                ps.setInt(2, settlementId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapExpense(rs));
                }
            }
        }

        return list;
    }

    /** 单笔支出的分摊明细 */
    public List<ExpenseShare> findShares(Connection conn, int expenseId)
            throws SQLException {

        String sql = """
                SELECT expense_id, user_id, share_amount
                FROM expense_shares
                WHERE expense_id = ?
                ORDER BY user_id
                """;

        List<ExpenseShare> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapShare(rs));
                }
            }
        }

        return list;
    }

    /** 整个行程的分摊明细，用于列表页一次性组装，避免 N+1 */
    public List<ExpenseShare> findSharesByTripId(Connection conn,
                                                int tripId,
                                                Integer settlementId)
            throws SQLException {

        String sql = """
                SELECT s.expense_id, s.user_id, s.share_amount
                FROM expense_shares s
                JOIN expenses e ON e.expense_id = s.expense_id
                WHERE e.trip_id = ?
                """;

        if (settlementId != null) {
            sql += " AND e.settlement_id = ?";
        }

        sql += " ORDER BY s.expense_id, s.user_id";

        List<ExpenseShare> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            if (settlementId != null) {
                ps.setInt(2, settlementId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapShare(rs));
                }
            }
        }

        return list;
    }

    /* ---------------- 结算汇总 ---------------- */

    public BigDecimal sumTotalAmount(Connection conn, int tripId)
            throws SQLException {

        String sql = """
                SELECT COALESCE(SUM(amount), 0.00) AS total_amount
                FROM expenses
                WHERE trip_id = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("total_amount");
            }
        }
    }

    public record MemberAmounts(long userId, String nickname, boolean activeMember,
                                BigDecimal paidAmount, BigDecimal shareAmount) {
    }

    public List<MemberAmounts> findMemberTotals(Connection conn, int tripId) throws SQLException {
        try (CallableStatement call = conn.prepareCall("{call sp_trip_expense_totals(?)}")) {
            call.setInt(1, tripId);
            List<MemberAmounts> rows = null;
            // CALL 除了唯一的汇总结果集，还可能返回更新计数。读完全部结果后再复用连接。
            boolean hasRows = call.execute();
            while (hasRows || call.getUpdateCount() != -1) {
                if (hasRows) {
                    if (rows != null) {
                        throw new SQLException("全程支出汇总过程返回了多个结果集");
                    }
                    rows = new ArrayList<>();
                    try (ResultSet rs = call.getResultSet()) {
                        while (rs.next()) {
                            rows.add(new MemberAmounts(
                                    rs.getLong("user_id"), rs.getString("nickname"),
                                    rs.getBoolean("active_member"), rs.getBigDecimal("paid_amount"),
                                    rs.getBigDecimal("share_amount")));
                        }
                    }
                }
                hasRows = call.getMoreResults();
            }
            if (rows == null) {
                throw new SQLException("全程支出汇总过程没有返回结果集");
            }
            return rows;
        }
    }

    public Map<Integer, BigDecimal> findUnsettledAmounts(
            Connection conn, int tripId) throws SQLException {

        String sql = """
                SELECT expense_id, amount
                FROM expenses
                WHERE trip_id = ?
                  AND settlement_id IS NULL
                ORDER BY expense_id
                """;

        Map<Integer, BigDecimal> result = new LinkedHashMap<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(
                            rs.getInt("expense_id"),
                            rs.getBigDecimal("amount")
                    );
                }
            }
        }

        return result;
    }

    public List<ExpenseBalanceItem> findBalances(
            Connection conn, int tripId) throws SQLException {

        String sql = """
                SELECT
                    tm.user_id,
                    COALESCE(p.paid_amount, 0.00) AS paid_amount,
                    COALESCE(s.share_amount, 0.00) AS share_amount
                FROM trip_members tm

                LEFT JOIN (
                    SELECT
                        payer_id AS user_id,
                        SUM(amount) AS paid_amount
                    FROM expenses
                    WHERE trip_id = ?
                      AND settlement_id IS NULL
                    GROUP BY payer_id
                ) p ON p.user_id = tm.user_id

                LEFT JOIN (
                    SELECT
                        es.user_id,
                        SUM(es.share_amount) AS share_amount
                    FROM expense_shares es
                    JOIN expenses e ON e.expense_id = es.expense_id
                    WHERE e.trip_id = ?
                      AND e.settlement_id IS NULL
                    GROUP BY es.user_id
                ) s ON s.user_id = tm.user_id

                WHERE tm.trip_id = ?
                ORDER BY tm.user_id
                """;

        List<ExpenseBalanceItem> items = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, tripId);
            ps.setInt(3, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapBalance(rs));
                }
            }
        }

        return items;
    }

    public int insertSettlement(Connection conn, int tripId,
                                long operatorId, BigDecimal totalAmount,
                                int expenseCount)
            throws SQLException {

        String sql = """
                INSERT INTO expense_settlements (
                    trip_id, operator_id, total_amount, expense_count
                )
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, tripId);
            ps.setLong(2, operatorId);
            ps.setBigDecimal(3, totalAmount);
            ps.setInt(4, expenseCount);

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException(
                "插入 expense_settlements 成功但未取回自增主键"
        );
    }

    public void insertSettlementBalances(
            Connection conn, int settlementId,
            List<ExpenseBalanceItem> balances)
            throws SQLException {

        String sql = """
                INSERT INTO expense_settlement_balances (
                    settlement_id, user_id, paid_amount, share_amount
                )
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (ExpenseBalanceItem item : balances) {
                ps.setInt(1, settlementId);
                ps.setLong(2, item.getUserId());
                ps.setBigDecimal(3, item.getPaidAmount());
                ps.setBigDecimal(4, item.getShareAmount());
                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    public int settleAll(Connection conn, int tripId, int settlementId)
            throws SQLException {

        String sql = """
                UPDATE expenses
                SET settlement_id = ?
                WHERE trip_id = ?
                  AND settlement_id IS NULL
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, settlementId);
            ps.setInt(2, tripId);

            return ps.executeUpdate();
        }
    }

    public List<SettlementSummary> findSettlements(
            Connection conn, int tripId) throws SQLException {

        String sql = "SELECT " + SETTLEMENT_COLS
                   + " FROM expense_settlements"
                   + " WHERE trip_id = ?"
                   + " ORDER BY settled_at DESC, settlement_id DESC";

        List<SettlementSummary> list = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSettlement(rs));
                }
            }
        }

        return list;
    }

    public SettlementSummary findSettlementById(
            Connection conn, int tripId, int settlementId)
            throws SQLException {

        String sql = "SELECT " + SETTLEMENT_COLS
                   + " FROM expense_settlements"
                   + " WHERE trip_id = ? AND settlement_id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, settlementId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSettlement(rs) : null;
            }
        }
    }

    public List<ExpenseBalanceItem> findSettlementBalances(
            Connection conn, int settlementId)
            throws SQLException {

        String sql = """
                SELECT user_id, paid_amount, share_amount
                FROM expense_settlement_balances
                WHERE settlement_id = ?
                ORDER BY user_id
                """;

        List<ExpenseBalanceItem> items = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, settlementId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapBalance(rs));
                }
            }
        }

        return items;
    }

    /* ---------------- 映射 ---------------- */

    private Expense mapExpense(ResultSet rs) throws SQLException {

        Timestamp ts = rs.getTimestamp("expense_time");

        LocalDateTime expenseTime =
                (ts == null) ? null : ts.toLocalDateTime();

        return new Expense(
                rs.getInt("expense_id"),
                rs.getInt("trip_id"),
                rs.getLong("recorder_id"),
                rs.getLong("payer_id"),
                rs.getBigDecimal("amount"),
                rs.getString("reason"),
                expenseTime,
                rs.getString("location"),
                rs.getObject("settlement_id", Integer.class)
        );
    }

    private ExpenseShare mapShare(ResultSet rs) throws SQLException {
        return new ExpenseShare(
                rs.getInt("expense_id"),
                rs.getLong("user_id"),
                rs.getBigDecimal("share_amount")
        );
    }

    private ExpenseBalanceItem mapBalance(ResultSet rs)
            throws SQLException {

        BigDecimal paidAmount = rs.getBigDecimal("paid_amount");
        BigDecimal shareAmount = rs.getBigDecimal("share_amount");

        return new ExpenseBalanceItem(
                rs.getLong("user_id"),
                paidAmount,
                shareAmount,
                paidAmount.subtract(shareAmount)
        );
    }

    private SettlementSummary mapSettlement(ResultSet rs)
            throws SQLException {

        return new SettlementSummary(
                rs.getInt("settlement_id"),
                rs.getInt("trip_id"),
                rs.getLong("operator_id"),
                rs.getBigDecimal("total_amount"),
                rs.getInt("expense_count"),
                rs.getTimestamp("settled_at").toLocalDateTime()
        );
    }
}
