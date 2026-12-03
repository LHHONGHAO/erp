package com.jsh.erp.datasource.mappers;

import com.jsh.erp.datasource.entities.Employee;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface EmployeeMapper {

    List<Employee> selectList(@Param("name") String name,
                              @Param("phone") String phone,
                              @Param("department") String department,
                              @Param("enabled") Boolean enabled,
                              @Param("tenantId") Long tenantId,
                              @Param("offset") Integer offset,
                              @Param("rows") Integer rows);

    int countList(@Param("name") String name,
                  @Param("phone") String phone,
                  @Param("department") String department,
                  @Param("enabled") Boolean enabled,
                  @Param("tenantId") Long tenantId);

    Employee selectById(@Param("id") Long id, @Param("tenantId") Long tenantId);

    int insert(Employee employee);

    int update(Employee employee);

    int batchDelete(@Param("ids") List<Long> ids, @Param("tenantId") Long tenantId);

    int batchSetStatus(@Param("enabled") Boolean enabled,
                       @Param("ids") List<Long> ids,
                       @Param("tenantId") Long tenantId);

    int checkNameExist(@Param("id") Long id,
                       @Param("name") String name,
                       @Param("tenantId") Long tenantId);
}
