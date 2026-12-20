USE cotra;

DROP PROCEDURE IF EXISTS sp_trip_expense_totals;

-- 调用前由服务端校验当前用户的旅行成员身份。
-- 已结账单仍在原表中，不再叠加结算快照，也不按 settlement_id 过滤。
CREATE PROCEDURE sp_trip_expense_totals(IN p_trip_id INT)
    READS SQL DATA
    SQL SECURITY INVOKER
    WITH amounts AS (
        -- 在队且无消费的成员保留零金额行。历史参与者即使离队也有下方的明细行。
        SELECT tm.user_id, 1 AS active_member, 0.00 AS paid, 0.00 AS shared_amount
        FROM trip_members tm
        JOIN users u ON u.id = tm.user_id
        WHERE tm.trip_id = p_trip_id AND u.is_deleted = 0

        UNION ALL

        -- 一笔支出只计一次垫付，避免按分摊人数重复累加整笔金额。
        SELECT e.payer_id, 0, e.amount, 0.00
        FROM expenses e
        WHERE e.trip_id = p_trip_id

        UNION ALL

        SELECT s.user_id, 0, 0.00, s.share_amount
        FROM expenses e
        JOIN expense_shares s ON s.expense_id = e.expense_id
        WHERE e.trip_id = p_trip_id
    )
    SELECT a.user_id,
           CASE WHEN u.is_deleted = 0 THEN u.nickname ELSE '已注销用户' END AS nickname,
           MAX(a.active_member) AS active_member,
           CAST(SUM(a.paid) AS DECIMAL(20, 2)) AS paid_amount,
           CAST(SUM(a.shared_amount) AS DECIMAL(20, 2)) AS share_amount
    FROM amounts a
    JOIN users u ON u.id = a.user_id
    GROUP BY a.user_id, u.is_deleted, u.nickname
    ORDER BY active_member DESC, a.user_id;
