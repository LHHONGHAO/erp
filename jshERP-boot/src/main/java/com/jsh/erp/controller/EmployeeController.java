package com.jsh.erp.controller;

import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.base.BaseController;
import com.jsh.erp.datasource.entities.Employee;
import com.jsh.erp.service.EmployeeService;
import com.jsh.erp.utils.BaseResponseInfo;
import com.jsh.erp.utils.ErpInfo;
import com.jsh.erp.utils.StringUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.jsh.erp.utils.ResponseJsonUtil.returnJson;
import static com.jsh.erp.utils.ResponseJsonUtil.returnStr;

/**
 * 员工管理
 */
@RestController
@RequestMapping(value = "/employee")
@Api(tags = {"员工管理"})
public class EmployeeController extends BaseController {

    private Logger logger = LoggerFactory.getLogger(EmployeeController.class);

    @Resource
    private EmployeeService employeeService;

    @GetMapping(value = "/list")
    @ApiOperation(value = "获取员工列表")
    public BaseResponseInfo list(@RequestParam(value = "search", required = false) String search,
                                 @RequestParam(value = "currentPage", required = false, defaultValue = "1") Integer currentPage,
                                 @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize,
                                 HttpServletRequest request) throws Exception {
        BaseResponseInfo res = new BaseResponseInfo();
        Map<String, Object> map = new HashMap<>();
        try {
            String name = null;
            String phone = null;
            String department = null;
            String enabled = null;
            if (StringUtil.isNotEmpty(search)) {
                JSONObject searchObj = JSONObject.parseObject(search);
                name = searchObj.getString("name");
                phone = searchObj.getString("phone");
                department = searchObj.getString("department");
                enabled = searchObj.getString("enabled");
            }
            List<Employee> rows = employeeService.selectList(name, phone, department, enabled, currentPage, pageSize);
            int total = employeeService.countList(name, phone, department, enabled);
            map.put("total", total);
            map.put("rows", rows);
            res.code = 200;
            res.data = map;
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            res.code = 500;
            res.data = "获取数据失败";
        }
        return res;
    }

    @GetMapping(value = "/info")
    @ApiOperation(value = "根据id获取员工信息")
    public String info(@RequestParam("id") Long id, HttpServletRequest request) throws Exception {
        Employee employee = employeeService.getEmployee(id);
        Map<String, Object> objectMap = new HashMap<>();
        if (employee != null) {
            objectMap.put("info", employee);
            return returnJson(objectMap, ErpInfo.OK.name, ErpInfo.OK.code);
        }
        return returnJson(objectMap, ErpInfo.ERROR.name, ErpInfo.ERROR.code);
    }

    @PostMapping(value = "/add")
    @ApiOperation(value = "新增员工")
    public String add(@RequestBody JSONObject obj, HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int insert = employeeService.insertEmployee(obj, request);
        return returnStr(objectMap, insert);
    }

    @PutMapping(value = "/update")
    @ApiOperation(value = "修改员工")
    public String update(@RequestBody JSONObject obj, HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int update = employeeService.updateEmployee(obj, request);
        return returnStr(objectMap, update);
    }

    @DeleteMapping(value = "/delete")
    @ApiOperation(value = "删除员工")
    public String delete(@RequestParam("id") Long id, HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int delete = employeeService.deleteEmployee(id, request);
        return returnStr(objectMap, delete);
    }

    @DeleteMapping(value = "/deleteBatch")
    @ApiOperation(value = "批量删除员工")
    public String deleteBatch(@RequestParam("ids") String ids, HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int delete = employeeService.batchDeleteEmployee(ids, request);
        return returnStr(objectMap, delete);
    }

    @GetMapping(value = "/checkIsNameExist")
    @ApiOperation(value = "检查员工姓名是否存在")
    public String checkIsNameExist(@RequestParam Long id,
                                   @RequestParam(value = "name", required = false) String name,
                                   HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int exist = employeeService.checkIsNameExist(id, name);
        objectMap.put("status", exist > 0);
        return returnJson(objectMap, ErpInfo.OK.name, ErpInfo.OK.code);
    }

    @PostMapping(value = "/batchSetStatus")
    @ApiOperation(value = "批量启用/停用员工")
    public String batchSetStatus(@RequestBody JSONObject jsonObject, HttpServletRequest request) throws Exception {
        Boolean status = jsonObject.getBoolean("status");
        String ids = jsonObject.getString("ids");
        Map<String, Object> objectMap = new HashMap<>();
        int res = employeeService.batchSetStatus(status, ids);
        if (res > 0) {
            return returnJson(objectMap, ErpInfo.OK.name, ErpInfo.OK.code);
        }
        return returnJson(objectMap, ErpInfo.ERROR.name, ErpInfo.ERROR.code);
    }
}
