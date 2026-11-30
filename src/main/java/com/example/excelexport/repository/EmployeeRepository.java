package com.example.excelexport.repository;

import com.example.excelexport.entity.Employee;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * 导出专用查询：关键字为空时返回全部；排序固定按主键，保证分页导出不漏行、不重复。
     */
    @Query("""
            select e from Employee e
            where (:keyword is null or :keyword = ''
                   or e.employeeNo like concat('%', :keyword, '%')
                   or e.name like concat('%', :keyword, '%')
                   or e.department like concat('%', :keyword, '%'))
            order by e.id asc
            """)
    List<Employee> findForExport(@Param("keyword") String keyword, Pageable pageable);
}
