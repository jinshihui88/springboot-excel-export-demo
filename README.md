# Spring Boot 3 Excel 导出示例

## 1、项目简介

基于 Spring Boot 3 + EasyExcel 的可运行导出项目：从本地 MySQL 查询员工数据，生成格式化的 `.xlsx` 文件并通过 HTTP 响应流下载。提供三种导出模式：单 Sheet 普通导出、员工明细 + 部门统计双 Sheet 导出、按主键稳定排序的分页导出。

## 2、技术栈与版本

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17.0.12 | Java 17 LTS |
| Spring Boot | 3.5.16 | 3.x 最新稳定版 |
| EasyExcel | 4.0.3 | Maven Central 最新稳定版；仓库已归档，版本不再更新 |
| Apache POI | 5.2.5 | 由 EasyExcel 4.0.3 传递引入，未单独声明 |
| MySQL | 8.0.45 | 本地数据库，utf8mb4 |
| Spring Data JPA | Boot BOM | Hibernate 6.6.x |

## 3、快速开始

### 3.1 环境要求

- JDK 17+、Maven 3.8+
- MySQL 8.x，本机 `localhost:3306`，账号 `root` / 密码 `123456`（可用 `DB_USER` / `DB_PASSWORD` 覆盖）

### 3.2 初始化数据库

执行 `db/init.sql` 创建数据库；表结构和 12 条演示数据由应用启动时自动加载：

```bash
mysql -u root -p < db/init.sql
```

### 3.3 启动与验证

```bash
cd D:/project/springboot-excel-export-demo
mvn clean package
mvn spring-boot:run
# 或
java -jar target/springboot-excel-export-demo-1.0.0.jar
```

```bash
# 单 Sheet 导出
curl -o employee.xlsx "http://localhost:8080/api/employees/export"

# 中文关键字必须先 URL 编码；curl 推荐用 --data-urlencode
curl --get --data-urlencode 'keyword=技术' \
  -o employee-tech.xlsx "http://localhost:8080/api/employees/export"

# 双 Sheet 导出
curl -o employee-full.xlsx "http://localhost:8080/api/employees/export/full"

# 分页导出，每批 2 行（便于验证分页逻辑）
curl -o employee-paged.xlsx "http://localhost:8080/api/employees/export/paged?pageSize=2"
```

## 4、接口清单

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/employees/export` | `keyword`（可选） | 单 Sheet 导出员工信息 |
| GET | `/api/employees/export/full` | `keyword`（可选） | 双 Sheet：员工信息 + 部门统计 |
| GET | `/api/employees/export/paged` | `keyword`、`pageSize`（可选） | 分页查询、逐批写入 |

`pageSize` 服务端限制在 1～5000，缺省取 `export.page-size`。异常响应为 `{"code":状态码,"message":"原因"}`。

## 5、Excel 列规则

| 列 | 表头 | 格式 |
| --- | --- | --- |
| A | 员工编号 | 文本 |
| B | 姓名 | 文本 |
| C | 年龄 | 整数 |
| D | 邮箱 | 文本 |
| E | 入职日期 | `yyyy-MM-dd` |
| F | 月薪（元） | `#,##0.00` 千分位 |
| G | 在职状态 | 中文：待入职 / 在职 / 离职 |

实体主键 `id` 被 `@ExcelIgnore` 排除，不会出现在 Excel 中。

## 6、工程结构

```text
src/main/java/com/example/excelexport/
├── ExcelExportApplication.java
├── controller/EmployeeExportController.java   # 三个下载接口 + 响应头
├── service/ExcelExportService.java             # 三种写出模式 + 样式策略
├── dto/
│   ├── EmployeeExportVO.java                   # 字段白名单与格式注解
│   └── DepartmentStatVO.java                   # 部门统计 Sheet
├── entity/{Employee.java, EmployeeStatus.java}
├── repository/EmployeeRepository.java           # 带关键字筛选的稳定排序查询
└── exception/GlobalExceptionHandler.java
src/main/resources/
├── application.yml
├── schema.sql
└── data.sql
docs/export_sample_*.xlsx                        # 实测导出的样例文件
```

## 7、关键配置

- `spring.sql.init.mode: always` + `encoding: UTF-8`：每次启动建表并写入种子数据；**Windows 下必须显式指定 UTF-8**，否则按平台 GBK 读取脚本，中文会乱码。
- `spring.jpa.hibernate.ddl-auto: validate`：表结构由 SQL 脚本管理。
- `export.max-rows: 10000`：普通导出与多 Sheet 导出的上限。
- `export.page-size: 1000`：分页导出默认批大小。
- EasyExcel 依赖排除了自带的 `slf4j-api`，统一使用 Spring Boot 管理的 SLF4J 2.x，避免与 Logback 版本冲突。

## 8、测试

```bash
mvn test
```

实测结果：`Tests run: 5, Failures: 0, Errors: 0`。测试覆盖单 Sheet 表头与格式、关键字筛选、双 Sheet 统计、分页不重不漏、无匹配数据只输出表头；使用随机端口和真实 MySQL。

## 9、踩坑备忘

1. `data.sql` 中文乱码：根因是 Spring SQL 初始化默认按平台编码读脚本，显式设置 `spring.sql.init.encoding: UTF-8`。
2. 查询参数中的中文必须 URL 编码；浏览器和 RestTemplate 会自动处理，直接拼原始中文到 curl URL 会被 Tomcat 返回 400。
3. EasyExcel 仓库已归档（GitHub API `archived: true`，最后提交 2024-10-29），新项目选 4.0.3 是目前 Maven Central 上最新稳定版。
4. `MethodArgumentTypeMismatchException` 需显式映射 400，否则非法 `pageSize` 会落到 500。

## 10、生产化建议

- 导出接口加登录鉴权与数据权限，敏感字段脱敏，记录导出审计日志。
- 几十万行数据改为异步任务：后台生成文件 → 对象存储 → 返回带有效期的下载链接。
- 限制单次导出行数、超时时间和并发数；分页导出务必按主键等稳定字段排序。
- 表结构变更交给 Flyway / Liquibase，数据库连接信息通过环境变量或密钥管理服务注入。
