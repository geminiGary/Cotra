# Cotra - 旅行结伴助手

## 数据库初始化

数据库脚本需要手动执行，`mvn spring-boot:run` 不会自动运行 `backend/database` 中的 SQL 文件。

### 使用 MySQL Workbench

1. 连接后端使用的 MySQL 服务，打开并执行 `backend/database/init.sql`，创建 `cotra` 数据库。
2. 刷新 Schemas 列表，双击 `cotra` 将其设为默认数据库。
3. 仅在首次初始化或明确需要清空重建时，执行 `backend/database/schema.sql`，创建表结构。
4. 需要测试账号时，执行完整的 `backend/database/seed.sql`，包括最后的 `COMMIT`。

如果数据库和表已经存在，只导入 `seed.sql` 即可。`schema.sql` 开头会删除现有表，不能为了导入种子数据再次执行它。

### 使用 MySQL 命令行

在安装了 `mysql` 客户端的终端中，从项目根目录执行以下命令。下面的输入重定向适用于 Bash/WSL 或 Windows cmd，不适用于直接粘贴到 PowerShell。`root` 应替换为实际的 MySQL 用户名，每条命令都会提示输入数据库密码。

以下三条适用于新环境或明确清空重建；数据库和表已存在时，只执行第三条导入种子数据。

```bash
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < backend/database/init.sql
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 cotra < backend/database/schema.sql
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 cotra < backend/database/trigger.sql
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 cotra < backend/database/view.sql
```

### 什么时候需要重新执行

- 新环境：先执行 `init.sql`，再执行 `schema.sql`

- 表结构发生变化且需要保留数据：编写有针对性的迁移 SQL；不要直接重跑 `schema.sql`。
- 明确需要清空重建数据库：备份需要保留的数据后执行 `schema.sql`
