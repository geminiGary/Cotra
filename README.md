# Cotra - 旅行结伴助手

## 数据库初始化

使用 MySQL 8 和 UTF-8。数据库脚本需要手动执行，`mvn spring-boot:run` 不会自动运行 `backend/database` 中的 SQL 文件。

**已有数据的库不要重跑 `schema.sql`，脚本开头会删表。** 已具备当前费用表结构的环境只需按下方“安装或更新累计支出过程”操作。更早版本先核对[迁移说明](docs/开发进度.md)并备份。

### 全新空库

在 MySQL Workbench 中按下面顺序打开并完整执行各文件。运行 `init.sql` 后刷新 Schemas，选择 `cotra` 为默认库并确认是空库，再执行其余文件。也可以从仓库根目录启动 MySQL 命令行客户端，在 `mysql>` 中逐条执行以下命令。

```sql
SOURCE backend/database/init.sql
USE cotra;
SHOW TABLES;
SOURCE backend/database/schema.sql
SOURCE backend/database/trigger.sql
SOURCE backend/database/view.sql
SOURCE backend/database/procedure.sql
SOURCE backend/database/regions.sql
```

初始化后应有 12 张业务表、触发器 `trip_trigger`、视图 `user_trip_overview`、过程 `sp_trip_expense_totals` 和 421 条地区记录。测试账号可通过注册页面创建。

### 安装或更新累计支出过程

1. 已有库用具备例程管理权限的账号执行 [procedure.sql](backend/database/procedure.sql)。脚本在 `cotra` 库中重建同名过程，不修改表或账单。新库在上一步已执行过，无需重复安装。
2. 过程使用 `SQL SECURITY INVOKER`。应用账号需要读取 `users`、`trip_members`、`expenses` 和 `expense_shares` 的权限。每次重建后核对过程的 `EXECUTE` 授权。若缺少该权限，管理员可将示例中的用户名和主机替换为实际应用账号后执行。

```sql
GRANT EXECUTE ON PROCEDURE cotra.sp_trip_expense_totals TO 'app_user'@'localhost';
```

3. 使用应用账号执行 `CALL cotra.sp_trip_expense_totals(1);`，将 1 替换为实际旅行编号。用该旅行的成员账号打开“费用分摊”，核对每人的累计分摊和累计垫付。两列各自的合计应等于全程支出，结算后累计值保持不变。过程缺失或权限不足时，累计统计区可单独重试，原账本和结算仍可使用。
