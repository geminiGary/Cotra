# Cotra - 旅行结伴助手

## 数据库初始化

### 初始化步骤

在项目根目录下打开终端（Windows 用 cmd/PowerShell，Mac 用终端），依次执行以下三条命令，每条都会提示输入 MySQL 密码：

mysql -u root -p < backend/database/init.sql
mysql -u root -p cotra --default-character-set=utf8mb4 < backend/database/schema.sql
mysql -u root -p cotra --default-character-set=utf8mb4 < backend/database/seed.sql

### 什么时候需要重新执行

- 只是表结构变了（比如新增字段）→ 重新执行第 2、3 条命令（`schema.sql` 和 `seed.sql`）
- 第一次在新电脑上配置环境 → 三条命令都要执行
- `schema.sql` 执行一次会清空所有旧数据，所以执行完一定要紧接着再执行一遍 `seed.sql`
(seed.sql是测试脚本，插入新数据使用)