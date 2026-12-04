package com.jsh.erp.controller;

import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.base.BaseController;
import com.jsh.erp.base.TableDataInfo;
import com.jsh.erp.service.ComboService;
import com.jsh.erp.utils.Constants;
import com.jsh.erp.utils.ErpInfo;
import com.jsh.erp.utils.StringUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.jsh.erp.utils.ResponseJsonUtil.returnJson;
import static com.jsh.erp.utils.ResponseJsonUtil.returnStr;

/**
 * 套餐
 */
@RestController
@RequestMapping(value = "/combo")
@Api(tags = {"套餐"})
public class ComboController extends BaseController {

    private Logger logger = LoggerFactory.getLogger(ComboController.class);

    @Resource
    private ComboService comboService;

    @PostMapping(value = "/save")
    @ApiOperation(value = "保存套餐")
    public String save(@RequestBody JSONObject obj, HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        try {
            int result = comboService.saveCombo(obj, request);
            return returnStr(objectMap, result);
        } catch (Exception e) {
            logger.error("套餐保存失败: " + e.getMessage(), e);
            String message = e.getMessage() == null ? "套餐保存失败" : e.getMessage();
            return returnJson(objectMap, message, ErpInfo.ERROR.code);
        }
    }

    @GetMapping(value = "/list")
    @ApiOperation(value = "套餐列表")
    public TableDataInfo list(@RequestParam(value = Constants.SEARCH, required = false) String search,
                              HttpServletRequest request) throws Exception {
        String name = StringUtil.getInfo(search, "name");
        Long tenantId = comboService.getCurrentTenantId();
        startPage();
        List<Map<String, Object>> list = comboService.getList(name, tenantId);
        return getDataTable(list);
    }

    @GetMapping(value = "/detail")
    @ApiOperation(value = "套餐详情")
    public String detail(@RequestParam("id") Long id,
                         HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        Map<String, Object> detail = comboService.getDetail(id, comboService.getCurrentTenantId());
        if (detail == null) {
            return returnJson(objectMap, ErpInfo.ERROR.name, ErpInfo.ERROR.code);
        }
        objectMap.putAll(detail);
        return returnJson(objectMap, ErpInfo.OK.name, ErpInfo.OK.code);
    }

    @DeleteMapping(value = "/delete")
    @ApiOperation(value = "删除套餐")
    public String delete(@RequestParam("id") Long id,
                         HttpServletRequest request) throws Exception {
        Map<String, Object> objectMap = new HashMap<>();
        int result = comboService.deleteCombo(id, comboService.getCurrentTenantId(), request);
        return returnStr(objectMap, result);
    }

    @GetMapping(value = "/saleReport")
    @ApiOperation(value = "套餐销售统计")
    public TableDataInfo saleReport(@RequestParam(value = "beginTime", required = false) String beginTime,
                                    @RequestParam(value = "endTime", required = false) String endTime,
                                    HttpServletRequest request) throws Exception {
        List<Map<String, Object>> list = comboService.getComboSaleReport(
                beginTime, endTime, comboService.getCurrentTenantId());
        return getDataTable(list);
    }
}
