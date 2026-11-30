package com.example.excelexport.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.format.NumberFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.write.style.ContentRowHeight;
import com.alibaba.excel.annotation.write.style.HeadRowHeight;
import com.example.excelexport.entity.Employee;
import com.example.excelexport.entity.EmployeeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/** 导出专用 DTO：字段白名单 + 固定列顺序，避免把数据库实体直接暴露给 Excel。 */
@ExcelIgnoreUnannotated
@HeadRowHeight(25)
@ContentRowHeight(20)
public class EmployeeExportVO {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @ExcelIgnore
    private Long id;

    @ExcelProperty(value = "员工编号", index = 0)
    @ColumnWidth(18)
    private String employeeNo;

    @ExcelProperty(value = "姓名", index = 1)
    @ColumnWidth(14)
    private String name;

    @ExcelProperty(value = "年龄", index = 2)
    @ColumnWidth(10)
    private Integer age;

    @ExcelProperty(value = "邮箱", index = 3)
    @ColumnWidth(28)
    private String email;

    @ExcelProperty(value = "入职日期", index = 4)
    @DateTimeFormat("yyyy-MM-dd")
    @ColumnWidth(16)
    private Date hireDate;

    @ExcelProperty(value = "月薪（元）", index = 5)
    @NumberFormat("#,##0.00")
    @ColumnWidth(16)
    private BigDecimal salary;

    @ExcelProperty(value = "在职状态", index = 6)
    @ColumnWidth(14)
    private String statusName;

    public static EmployeeExportVO from(Employee employee) {
        EmployeeExportVO vo = new EmployeeExportVO();
        vo.setId(employee.getId());
        vo.setEmployeeNo(employee.getEmployeeNo());
        vo.setName(employee.getName());
        vo.setAge(employee.getAge());
        vo.setEmail(employee.getEmail());
        LocalDate hireDate = employee.getHireDate();
        vo.setHireDate(hireDate == null ? null
                : Date.from(hireDate.atStartOfDay(BUSINESS_ZONE).toInstant()));
        vo.setSalary(employee.getSalary());
        vo.setStatusName(EmployeeStatus.displayNameOf(employee.getStatus()));
        return vo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public void setEmployeeNo(String employeeNo) {
        this.employeeNo = employeeNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Date getHireDate() {
        return hireDate;
    }

    public void setHireDate(Date hireDate) {
        this.hireDate = hireDate;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public void setSalary(BigDecimal salary) {
        this.salary = salary;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }
}
