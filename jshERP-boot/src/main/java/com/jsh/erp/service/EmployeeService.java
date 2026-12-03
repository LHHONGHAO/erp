package com.jsh.erp.service;

import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.datasource.entities.Employee;
import com.jsh.erp.datasource.entities.User;
import com.jsh.erp.datasource.mappers.EmployeeMapper;
import com.jsh.erp.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 员工管理 Service
 */
@Service
public class EmployeeService {

    private Logger logger = LoggerFactory.getLogger(EmployeeService.class);

    @Resource
    private EmployeeMapper employeeMapper;

    @Resource
    private UserService userService;

    @Resource
    private LogService logService;

    @Resource
    private DataSource dataSource;

    /**
     * 启动时自愈表结构，并把「商品属性」菜单迁移为「员工管理」。
     */
    @PostConstruct
    public void init() {
        execute("CREATE TABLE IF NOT EXISTS `jsh_employee` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`emp_no` varchar(50) DEFAULT NULL COMMENT '工号'," +
                "`name` varchar(50) NOT NULL COMMENT '姓名'," +
                "`phone` varchar(20) DEFAULT NULL COMMENT '手机号'," +
                "`department` varchar(100) DEFAULT NULL COMMENT '部门'," +
                "`position` varchar(100) DEFAULT NULL COMMENT '岗位'," +
                "`entry_date` varchar(20) DEFAULT NULL COMMENT '入职日期'," +
                "`enabled` bit(1) DEFAULT b'1' COMMENT '是否启用'," +
                "`remark` varchar(255) DEFAULT NULL COMMENT '备注'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "`create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "`update_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间'," +
                "PRIMARY KEY (`id`), KEY `idx_employee_tenant` (`tenant_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工'");
        initMenu();
    }

    private void initMenu() {
        String employeeUrl = "/system/employee";
        String propertyUrl = "/material/material_property";
        try {
            Long propertyId = findFunctionId(propertyUrl);
            Long employeeId = findFunctionId(employeeUrl);
            if (employeeId == null) {
                execute("INSERT INTO `jsh_function` " +
                        "(`number`, `name`, `parent_number`, `url`, `component`, `state`, `sort`, `enabled`, `type`, `push_btn`, `icon`, `delete_flag`) " +
                        "VALUES ('010207', '员工管理', '0102', '/system/employee', '/system/EmployeeList', b'0', '0285', b'1', '电脑版', '1', 'profile', '0')");
                employeeId = findFunctionId(employeeUrl);
            } else {
                execute("UPDATE `jsh_function` SET `delete_flag`='0', `enabled`=b'1' WHERE `id`=" + employeeId);
            }
            if (employeeId == null) {
                return;
            }
            if (propertyId != null) {
                // 把原「商品属性」的角色菜单权限平移到「员工管理」
                migrateRoleFunctions(propertyId, employeeId);
                execute("UPDATE `jsh_function` SET `delete_flag`='1', `enabled`=b'0' WHERE `id`=" + propertyId);
            } else {
                grantEmployeeMenu(employeeId);
            }
        } catch (Exception e) {
            logger.error("初始化员工管理菜单失败: " + e.getMessage(), e);
        }
    }

    private Long findFunctionId(String url) throws Exception {
        String sql = "SELECT `id` FROM `jsh_function` WHERE `url` = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, url);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    /**
     * 将角色菜单里的旧功能id替换为新功能id（含按钮权限JSON）。
     */
    private void migrateRoleFunctions(Long oldId, Long newId) throws Exception {
        String sql = "SELECT `id`, `value`, `btn_str` FROM `jsh_user_business` " +
                "WHERE `type`='RoleFunctions' AND ifnull(`delete_flag`,'0') != '1'";
        List<Object[]> updates = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                String value = rs.getString("value");
                String btnStr = rs.getString("btn_str");
                if (value == null || !value.contains("[" + oldId + "]")) {
                    continue;
                }
                String newValue = value.replace("[" + oldId + "]", "[" + newId + "]");
                String newBtnStr = appendBtn(replaceFunId(btnStr, oldId, newId), newId);
                updates.add(new Object[]{id, newValue, newBtnStr});
            }
        }
        if (updates.isEmpty()) {
            return;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE `jsh_user_business` SET `value`=?, `btn_str`=? WHERE `id`=?")) {
            for (Object[] row : updates) {
                ps.setString(1, (String) row[1]);
                ps.setString(2, (String) row[2]);
                ps.setLong(3, (Long) row[0]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        logger.info("已将商品属性菜单权限迁移到员工管理: {} -> {}", oldId, newId);
    }

    private String replaceFunId(String btnStr, Long oldId, Long newId) {
        if (btnStr == null) {
            return null;
        }
        return btnStr.replace("\"funId\":" + oldId, "\"funId\":" + newId)
                .replace("\"funId\":\"" + oldId + "\"", "\"funId\":\"" + newId + "\"");
    }

    /**
     * 没有历史商品属性菜单时，默认授权给管理员/租户角色，保证入口可见。
     */
    private void grantEmployeeMenu(Long employeeId) throws Exception {
        String sql = "SELECT ub.`id`, ub.`value`, ub.`btn_str` FROM `jsh_user_business` ub " +
                "JOIN `jsh_role` r ON r.`id` = ub.`key_id` " +
                "WHERE ub.`type`='RoleFunctions' AND ifnull(ub.`delete_flag`,'0') != '1' " +
                "AND r.`name` IN ('管理员', '租户')";
        List<Object[]> updates = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                String value = rs.getString("value");
                String btnStr = rs.getString("btn_str");
                String newValue = appendValue(value, employeeId);
                String newBtnStr = appendBtn(btnStr, employeeId);
                updates.add(new Object[]{id, newValue, newBtnStr});
            }
        }
        if (updates.isEmpty()) {
            return;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE `jsh_user_business` SET `value`=?, `btn_str`=? WHERE `id`=?")) {
            for (Object[] row : updates) {
                ps.setString(1, (String) row[1]);
                ps.setString(2, (String) row[2]);
                ps.setLong(3, (Long) row[0]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private String appendValue(String value, Long funId) {
        if (value == null) {
            value = "";
        }
        if (value.contains("[" + funId + "]")) {
            return value;
        }
        return value + "[" + funId + "]";
    }

    private String appendBtn(String btnStr, Long funId) {
        if (btnStr == null || btnStr.trim().isEmpty()) {
            btnStr = "[]";
        }
        if (btnStr.contains("\"funId\":" + funId) || btnStr.contains("\"funId\":\"" + funId + "\"")) {
            return btnStr;
        }
        int idx = btnStr.lastIndexOf(']');
        if (idx < 0) {
            return btnStr;
        }
        String inside = btnStr.substring(0, idx).trim();
        String item = "{\"funId\":" + funId + ",\"btnStr\":\"1\"}";
        if (inside.endsWith("[")) {
            return inside + item + "]";
        }
        return inside + "," + item + "]";
    }

    private void execute(String sql) {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (Exception e) {
            logger.error("执行SQL失败: " + e.getMessage(), e);
        }
    }

    private Long getTenantId() throws Exception {
        User user = userService.getCurrentUser();
        if (user == null || user.getTenantId() == null) {
            throw new Exception("租户信息不存在");
        }
        return user.getTenantId();
    }

    private Boolean toEnabled(String enabled) {
        if (StringUtil.isEmpty(enabled)) {
            return null;
        }
        return "1".equals(enabled) || "true".equalsIgnoreCase(enabled);
    }

    public List<Employee> selectList(String name, String phone, String department, String enabled,
                                     Integer currentPage, Integer pageSize) throws Exception {
        Long tenantId = getTenantId();
        int page = currentPage == null || currentPage < 1 ? 1 : currentPage;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        return employeeMapper.selectList(name, phone, department, toEnabled(enabled), tenantId, (page - 1) * size, size);
    }

    public int countList(String name, String phone, String department, String enabled) throws Exception {
        return employeeMapper.countList(name, phone, department, toEnabled(enabled), getTenantId());
    }

    public Employee getEmployee(Long id) throws Exception {
        return employeeMapper.selectById(id, getTenantId());
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertEmployee(JSONObject obj, HttpServletRequest request) throws Exception {
        Employee employee = JSONObject.parseObject(obj.toJSONString(), Employee.class);
        employee.setTenantId(getTenantId());
        if (employee.getEnabled() == null) {
            employee.setEnabled(true);
        }
        if (employeeMapper.checkNameExist(null, employee.getName(), employee.getTenantId()) > 0) {
            throw new Exception("员工姓名已存在");
        }
        int res = employeeMapper.insert(employee);
        logService.insertLog("员工", "新增员工:" + employee.getName(), request);
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateEmployee(JSONObject obj, HttpServletRequest request) throws Exception {
        Employee employee = JSONObject.parseObject(obj.toJSONString(), Employee.class);
        employee.setTenantId(getTenantId());
        if (employee.getEnabled() == null) {
            employee.setEnabled(true);
        }
        if (employeeMapper.checkNameExist(employee.getId(), employee.getName(), employee.getTenantId()) > 0) {
            throw new Exception("员工姓名已存在");
        }
        int res = employeeMapper.update(employee);
        logService.insertLog("员工", "编辑员工:" + employee.getName(), request);
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteEmployee(Long id, HttpServletRequest request) throws Exception {
        Employee employee = getEmployee(id);
        int res = employeeMapper.batchDelete(java.util.Collections.singletonList(id), getTenantId());
        logService.insertLog("员工", "删除员工:" + (employee == null ? id : employee.getName()), request);
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchDeleteEmployee(String ids, HttpServletRequest request) throws Exception {
        List<Long> idList = StringUtil.strToLongList(ids);
        int res = employeeMapper.batchDelete(idList, getTenantId());
        logService.insertLog("员工", "批量删除员工:" + ids, request);
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchSetStatus(Boolean status, String ids) throws Exception {
        List<Long> idList = StringUtil.strToLongList(ids);
        return employeeMapper.batchSetStatus(status, idList, getTenantId());
    }

    public int checkIsNameExist(Long id, String name) throws Exception {
        return employeeMapper.checkNameExist(id, name, getTenantId());
    }
}
