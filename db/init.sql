-- 首次运行前执行一次：创建项目使用的数据库。
-- 表结构与演示数据由应用启动时的 schema.sql / data.sql 自动加载。
CREATE DATABASE IF NOT EXISTS excel_export_demo
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
