package com.example.excelexport;

import com.alibaba.excel.EasyExcel;
import com.example.excelexport.dto.EmployeeExportVO;
import com.example.excelexport.repository.EmployeeRepository;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EmployeeExportIntegrationTest {

    private static final List<String> EXPECTED_HEADERS =
            List.of("员工编号", "姓名", "年龄", "邮箱", "入职日期", "月薪（元）", "在职状态");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void singleSheetExportContainsAllSeedRowsWithExpectedFormat() throws Exception {
        ResponseEntity<byte[]> response = restTemplate.getForEntity("/api/employees/export", byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("filename*=UTF-8''"));
        int expectedRows = (int) employeeRepository.count();

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))) {
            assertEquals(1, workbook.getNumberOfSheets());
            Sheet sheet = workbook.getSheet("员工信息");
            assertNotNull(sheet);
            assertEquals(expectedRows + 1, sheet.getPhysicalNumberOfRows());

            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            Row header = sheet.getRow(0);
            for (int i = 0; i < EXPECTED_HEADERS.size(); i++) {
                assertEquals(EXPECTED_HEADERS.get(i), formatter.formatCellValue(header.getCell(i)));
            }
            assertEquals(EXPECTED_HEADERS.size(), header.getPhysicalNumberOfCells());

            Row first = sheet.getRow(1);
            assertEquals("EX2026001", formatter.formatCellValue(first.getCell(0)));
            assertEquals("沈书言", formatter.formatCellValue(first.getCell(1)));
            assertEquals("2024-03-11", formatter.formatCellValue(first.getCell(4)));
            assertEquals("13,800.50", formatter.formatCellValue(first.getCell(5)));
            assertEquals("在职", formatter.formatCellValue(first.getCell(6)));
        }

        List<EmployeeExportVO> rows = EasyExcel.read(new ByteArrayInputStream(response.getBody()),
                EmployeeExportVO.class, null).sheet().doReadSync();
        assertEquals(expectedRows, rows.size());
    }

    @Test
    void keywordFilterReturnsOnlyMatchingRows() {
        ResponseEntity<byte[]> response = restTemplate.getForEntity(
                "/api/employees/export?keyword=技术", byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<EmployeeExportVO> rows = EasyExcel.read(new ByteArrayInputStream(response.getBody()),
                EmployeeExportVO.class, null).sheet().doReadSync();
        int expected = employeeRepository.findForExport("技术", PageRequest.of(0, 10000)).size();
        assertEquals(expected, rows.size());
        assertTrue(expected > 0 && expected < employeeRepository.count());
    }

    @Test
    void fullExportWritesTwoSheetsWithDepartmentStatistics() throws Exception {
        ResponseEntity<byte[]> response = restTemplate.getForEntity("/api/employees/export/full", byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))) {
            assertEquals(2, workbook.getNumberOfSheets());
            Sheet employeeSheet = workbook.getSheet("员工信息");
            Sheet statSheet = workbook.getSheet("部门统计");
            assertNotNull(employeeSheet);
            assertNotNull(statSheet);

            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            assertEquals("部门", formatter.formatCellValue(statSheet.getRow(0).getCell(0)));
            assertEquals("人数", formatter.formatCellValue(statSheet.getRow(0).getCell(1)));
            assertEquals("平均月薪", formatter.formatCellValue(statSheet.getRow(0).getCell(2)));

            int total = 0;
            for (int i = 1; i < statSheet.getPhysicalNumberOfRows(); i++) {
                total += Integer.parseInt(formatter.formatCellValue(statSheet.getRow(i).getCell(1)));
            }
            assertEquals(employeeRepository.count(), total);
        }
    }

    @Test
    void pagedExportWritesEveryRowExactlyOnce() {
        ResponseEntity<byte[]> response = restTemplate.getForEntity(
                "/api/employees/export/paged?pageSize=2", byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<EmployeeExportVO> rows = EasyExcel.read(new ByteArrayInputStream(response.getBody()),
                EmployeeExportVO.class, null).sheet().doReadSync();
        long uniqueNumbers = rows.stream().map(EmployeeExportVO::getEmployeeNo).distinct().count();
        assertEquals(employeeRepository.count(), rows.size());
        assertEquals(rows.size(), uniqueNumbers);
        assertTrue(rows.get(0).getEmployeeNo().compareTo(rows.get(rows.size() - 1).getEmployeeNo()) < 0);
    }

    @Test
    void unmatchedKeywordProducesHeaderOnlySheet() throws Exception {
        ResponseEntity<byte[]> response = restTemplate.getForEntity(
                "/api/employees/export?keyword=完全不存在的部门", byte[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))) {
            Sheet sheet = workbook.getSheet("员工信息");
            assertNotNull(sheet);
            assertEquals(1, sheet.getPhysicalNumberOfRows());
            assertEquals("员工编号", new DataFormatter(Locale.ROOT)
                    .formatCellValue(sheet.getRow(0).getCell(0)));
        }
        List<EmployeeExportVO> rows = EasyExcel.read(new ByteArrayInputStream(response.getBody()),
                EmployeeExportVO.class, null).sheet().doReadSync();
        assertTrue(rows.isEmpty());
        assertFalse(rows.iterator().hasNext());
    }
}
