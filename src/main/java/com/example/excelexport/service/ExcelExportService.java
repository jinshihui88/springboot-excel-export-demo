package com.example.excelexport.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.example.excelexport.dto.DepartmentStatVO;
import com.example.excelexport.dto.EmployeeExportVO;
import com.example.excelexport.entity.Employee;
import com.example.excelexport.repository.EmployeeRepository;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 所有写出方法只依赖 OutputStream，便于单元测试直接写入内存流。 */
@Service
public class ExcelExportService {

    private static final int MAX_PAGE_SIZE = 5000;

    private final EmployeeRepository employeeRepository;
    private final int maxRows;
    private final int defaultPageSize;

    public ExcelExportService(EmployeeRepository employeeRepository,
                              @Value("${export.max-rows}") int maxRows,
                              @Value("${export.page-size}") int defaultPageSize) {
        this.employeeRepository = employeeRepository;
        this.maxRows = maxRows;
        this.defaultPageSize = defaultPageSize;
    }

    /** 普通导出：单 Sheet，一次性写出查询结果。 */
    public void writeSingleSheet(OutputStream out, String keyword) {
        List<EmployeeExportVO> data = query(keyword, maxRows);
        EasyExcel.write(out, EmployeeExportVO.class)
                .registerWriteHandler(styleStrategy())
                .sheet("员工信息")
                .doWrite(data);
    }

    /** 多 Sheet 导出：员工明细 + 部门统计，两个 Sheet 使用各自的 VO。 */
    public void writeMultiSheet(OutputStream out, String keyword) {
        List<Employee> employees = queryEntities(keyword, maxRows);
        List<EmployeeExportVO> data = employees.stream().map(EmployeeExportVO::from).toList();
        List<DepartmentStatVO> stats = aggregateByDepartment(employees);

        ExcelWriter writer = EasyExcel.write(out).build();
        try {
            WriteSheet employeeSheet = EasyExcel.writerSheet(0, "员工信息")
                    .head(EmployeeExportVO.class)
                    .registerWriteHandler(styleStrategy())
                    .build();
            writer.write(data, employeeSheet);

            WriteSheet statSheet = EasyExcel.writerSheet(1, "部门统计")
                    .head(DepartmentStatVO.class)
                    .registerWriteHandler(styleStrategy())
                    .build();
            writer.write(stats, statSheet);
        } finally {
            writer.finish();
        }
    }

    /** 大数据量导出：按主键稳定排序分页查询，逐批写入，不在内存里堆积全部数据。 */
    public void writePaged(OutputStream out, String keyword, Integer requestedPageSize) {
        int pageSize = requestedPageSize == null ? defaultPageSize : requestedPageSize;
        pageSize = Math.max(1, Math.min(pageSize, MAX_PAGE_SIZE));
        String kw = normalize(keyword);

        ExcelWriter writer = EasyExcel.write(out).build();
        try {
            WriteSheet sheet = EasyExcel.writerSheet("员工明细")
                    .head(EmployeeExportVO.class)
                    .registerWriteHandler(styleStrategy())
                    .build();

            int pageNo = 1;
            while ((long) (pageNo - 1) * pageSize < maxRows) {
                List<Employee> batch = employeeRepository.findForExport(
                        kw, PageRequest.of(pageNo - 1, pageSize));
                if (batch.isEmpty()) {
                    break;
                }
                writer.write(batch.stream().map(EmployeeExportVO::from).toList(), sheet);
                if (batch.size() < pageSize) {
                    break;
                }
                pageNo++;
            }
        } finally {
            writer.finish();
        }
    }

    public int getDefaultPageSize() {
        return defaultPageSize;
    }

    private List<EmployeeExportVO> query(String keyword, int limit) {
        return queryEntities(keyword, limit).stream().map(EmployeeExportVO::from).toList();
    }

    private List<Employee> queryEntities(String keyword, int limit) {
        return employeeRepository.findForExport(normalize(keyword), PageRequest.of(0, limit));
    }

    private String normalize(String keyword) {
        return keyword == null ? "" : keyword.trim();
    }

    private List<DepartmentStatVO> aggregateByDepartment(List<Employee> employees) {
        Map<String, List<Employee>> grouped = new LinkedHashMap<>();
        for (Employee employee : employees) {
            String department = employee.getDepartment() == null ? "未分配" : employee.getDepartment();
            grouped.computeIfAbsent(department, key -> new ArrayList<>()).add(employee);
        }
        return grouped.entrySet().stream()
                .map(entry -> new DepartmentStatVO(entry.getKey(), entry.getValue().size(),
                        averageSalary(entry.getValue())))
                .sorted(Comparator.comparing(DepartmentStatVO::getDepartment))
                .toList();
    }

    private BigDecimal averageSalary(List<Employee> employees) {
        BigDecimal sum = employees.stream()
                .map(Employee::getSalary)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(employees.size()), 2, RoundingMode.HALF_UP);
    }

    private HorizontalCellStyleStrategy styleStrategy() {
        WriteCellStyle headStyle = new WriteCellStyle();
        headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        headStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        headStyle.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        headStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        WriteFont headFont = new WriteFont();
        headFont.setBold(true);
        headFont.setFontHeightInPoints((short) 11);
        headFont.setFontName("微软雅黑");
        headStyle.setWriteFont(headFont);

        WriteCellStyle contentStyle = new WriteCellStyle();
        contentStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        contentStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        return new HorizontalCellStyleStrategy(headStyle, contentStyle);
    }
}
