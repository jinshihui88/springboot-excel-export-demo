CREATE TABLE IF NOT EXISTS employee (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    employee_no  VARCHAR(32)  NOT NULL COMMENT '员工编号',
    name         VARCHAR(50)  NOT NULL COMMENT '姓名',
    age          INT          NOT NULL COMMENT '年龄',
    email        VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    hire_date    DATE         DEFAULT NULL COMMENT '入职日期',
    salary       DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '月薪',
    status       INT          NOT NULL DEFAULT 1 COMMENT '0待入职 1在职 2离职',
    department   VARCHAR(50)  DEFAULT NULL COMMENT '部门',
    PRIMARY KEY (id),
    CONSTRAINT uk_export_employee_no UNIQUE (employee_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
