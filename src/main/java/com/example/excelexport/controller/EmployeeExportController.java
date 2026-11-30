package com.example.excelexport.controller;

import com.example.excelexport.service.ExcelExportService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/employees")
public class EmployeeExportController {

    private static final String CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ExcelExportService exportService;

    public EmployeeExportController(ExcelExportService exportService) {
        this.exportService = exportService;
    }

    /** 普通导出：GET /api/employees/export?keyword=技术 */
    @GetMapping("/export")
    public void export(@RequestParam(required = false) String keyword,
                       HttpServletResponse response) throws IOException {
        prepareResponse(response, "employees.xlsx", "员工信息表");
        exportService.writeSingleSheet(response.getOutputStream(), keyword);
    }

    /** 多 Sheet 导出：员工明细 + 部门统计。 */
    @GetMapping("/export/full")
    public void exportFull(@RequestParam(required = false) String keyword,
                           HttpServletResponse response) throws IOException {
        prepareResponse(response, "employees-full.xlsx", "员工信息含部门统计");
        exportService.writeMultiSheet(response.getOutputStream(), keyword);
    }

    /** 分页导出：pageSize 缺省取配置值，服务端限制在 1～5000。 */
    @GetMapping("/export/paged")
    public void exportPaged(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer pageSize,
                            HttpServletResponse response) throws IOException {
        prepareResponse(response, "employees-paged.xlsx", "员工明细分页导出");
        exportService.writePaged(response.getOutputStream(), keyword, pageSize);
    }

    private void prepareResponse(HttpServletResponse response,
                                 String asciiName, String chineseName) {
        response.setContentType(CONTENT_TYPE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Cache-Control", "no-store");
        String encoded = URLEncoder.encode(chineseName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + asciiName
                + "\"; filename*=UTF-8''" + encoded + ".xlsx");
    }
}
