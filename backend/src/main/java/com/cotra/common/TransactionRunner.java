package com.cotra.common;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.stereotype.Component;

@Component
public class TransactionRunner {
    private final DataSource dataSource;

    public TransactionRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @FunctionalInterface
    public interface SqlCallback<T> {
        T execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlAction {
        void execute(Connection conn) throws SQLException;
    }

    public <T> T execute(SqlCallback<T> callback) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            return runTransaction(conn, callback);
        }
    }

    /** 在事务开始前设置隔离级别和只读模式，归还连接前恢复原设置。 */
    public <T> T execute(int isolation, boolean readOnly, SqlCallback<T> callback) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            int originalIsolation = conn.getTransactionIsolation();
            boolean originalReadOnly = conn.isReadOnly();
            try {
                if (isolation != originalIsolation) {
                    conn.setTransactionIsolation(isolation);
                }
                if (readOnly != originalReadOnly) {
                    conn.setReadOnly(readOnly);
                }
                return runTransaction(conn, callback);
            } finally {
                try {
                    if (readOnly != originalReadOnly) {
                        conn.setReadOnly(originalReadOnly);
                    }
                } finally {
                    if (isolation != originalIsolation) {
                        conn.setTransactionIsolation(originalIsolation);
                    }
                }
            }
        }
    }

    private <T> T runTransaction(Connection conn, SqlCallback<T> callback) throws SQLException {
        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            T result = callback.execute(conn);
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException | Error ex) {
            try {
                conn.rollback();
            } catch (SQLException rollbackEx) {
                ex.addSuppressed(rollbackEx);
            }
            throw ex;
        } finally {
            try {
                conn.setAutoCommit(originalAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    public void executeWithoutResult(int isolation, SqlAction action) throws SQLException {
        execute(isolation, false, conn -> {
            action.execute(conn);
            return null;
        });
    }

    public void executeWithoutResult(SqlAction action) throws SQLException {
        execute(conn -> {
            action.execute(conn);
            return null;
        });
    }
}
