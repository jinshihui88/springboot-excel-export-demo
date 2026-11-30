package com.example.excelexport.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.NumberFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;

import java.math.BigDecimal;

/** 多 Sheet 导出时使用的部门统计 VO。 */
public class DepartmentStatVO {

    @ExcelProperty(value = "部门", index = 0)
    @ColumnWidth(18)
    private String department;

    @ExcelProperty(value = "人数", index = 1)
    @ColumnWidth(10)
    private Integer headcount;

    @ExcelProperty(value = "平均月薪", index = 2)
    @NumberFormat("#,##0.00")
    @ColumnWidth(16)
    private BigDecimal averageSalary;

    public DepartmentStatVO() {
    }

    public DepartmentStatVO(String department, Integer headcount, BigDecimal averageSalary) {
        this.department = department;
        this.headcount = headcount;
        this.averageSalary = averageSalary;
    }

    public String getDepartment() {
        return department;
    }

    public Integer getHeadcount() {
        return headcount;
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }
}
