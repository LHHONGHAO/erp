package com.jsh.erp.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.datasource.entities.Combo;
import com.jsh.erp.datasource.entities.ComboGroup;
import com.jsh.erp.datasource.entities.ComboGroupItem;
import com.jsh.erp.datasource.entities.ComboSku;
import com.jsh.erp.datasource.entities.ComboSkuItem;
import com.jsh.erp.datasource.entities.User;
import com.jsh.erp.datasource.mappers.ComboMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 套餐 Service
 * 负责套餐主表、商品卡片、套餐SKU及子件映射的保存与查询。
 */
@Service
public class ComboService {

    private Logger logger = LoggerFactory.getLogger(ComboService.class);

    @Resource
    private ComboMapper comboMapper;

    @Resource
    private UserService userService;

    @Resource
    private LogService logService;

    @Resource
    private DataSource dataSource;

    /**
     * 启动时自愈表结构，避免新库缺表。
     */
    @PostConstruct
    public void initSchema() {
        execute("CREATE TABLE IF NOT EXISTS `jsh_combo` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`name` varchar(100) NOT NULL COMMENT '套餐名称'," +
                "`enabled` bit(1) DEFAULT b'1' COMMENT '是否启用'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "`create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "PRIMARY KEY (`id`), KEY `idx_combo_tenant` (`tenant_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐'");

        execute("CREATE TABLE IF NOT EXISTS `jsh_combo_group` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`combo_id` bigint NOT NULL COMMENT '套餐ID'," +
                "`name` varchar(100) DEFAULT NULL COMMENT '卡片名称'," +
                "`show_image` bit(1) DEFAULT b'0' COMMENT '是否显示商品图片'," +
                "`sort_no` int DEFAULT 0 COMMENT '排序'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "PRIMARY KEY (`id`), KEY `idx_combo_group` (`combo_id`, `tenant_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐商品卡片'");

        execute("CREATE TABLE IF NOT EXISTS `jsh_combo_group_item` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`combo_id` bigint NOT NULL COMMENT '套餐ID'," +
                "`group_id` bigint NOT NULL COMMENT '卡片ID'," +
                "`material_id` bigint NOT NULL COMMENT '商品ID'," +
                "`sku_id` bigint NOT NULL COMMENT 'SKU ID'," +
                "`qty` decimal(24,6) NOT NULL DEFAULT 1 COMMENT '每套数量'," +
                "`sort_no` int DEFAULT 0 COMMENT '排序'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "PRIMARY KEY (`id`), KEY `idx_combo_group_item` (`group_id`), KEY `idx_combo_item_combo` (`combo_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐商品卡片明细'");

        execute("CREATE TABLE IF NOT EXISTS `jsh_combo_sku` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`combo_id` bigint NOT NULL COMMENT '套餐ID'," +
                "`combo_key` varchar(500) DEFAULT NULL COMMENT '组合键'," +
                "`sku_code` varchar(50) DEFAULT NULL COMMENT '套餐SKU编码'," +
                "`sku_name` varchar(255) DEFAULT NULL COMMENT '套餐SKU名称'," +
                "`spec_summary` varchar(500) DEFAULT NULL COMMENT '规格'," +
                "`price` decimal(24,6) NOT NULL DEFAULT 0 COMMENT '组合价'," +
                "`head_image` varchar(1000) DEFAULT NULL COMMENT '头图'," +
                "`sort_no` int DEFAULT 0 COMMENT '排序'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "PRIMARY KEY (`id`), KEY `idx_combo_sku` (`combo_id`, `tenant_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐SKU'");

        execute("CREATE TABLE IF NOT EXISTS `jsh_combo_sku_item` (" +
                "`id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                "`combo_id` bigint NOT NULL COMMENT '套餐ID'," +
                "`combo_sku_id` bigint NOT NULL COMMENT '套餐SKU ID'," +
                "`material_id` bigint NOT NULL COMMENT '子件商品ID'," +
                "`sku_id` bigint NOT NULL COMMENT '子件SKU ID'," +
                "`qty` decimal(24,6) NOT NULL DEFAULT 1 COMMENT '每套用量'," +
                "`tenant_id` bigint DEFAULT NULL COMMENT '租户ID'," +
                "`delete_flag` varchar(1) DEFAULT '0' COMMENT '删除标记'," +
                "PRIMARY KEY (`id`), KEY `idx_combo_sku_item` (`combo_sku_id`), KEY `idx_combo_sku_item_combo` (`combo_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐SKU子件映射'");
    }

    private void execute(String sql) {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (Exception e) {
            logger.error("初始化套餐表失败: " + e.getMessage(), e);
        }
    }

    public Long getCurrentTenantId() throws Exception {
        User user = userService.getCurrentUser();
        if (user == null || user.getTenantId() == null) {
            throw new Exception("租户信息不存在");
        }
        return user.getTenantId();
    }

    @Transactional(rollbackFor = Exception.class)
    public int saveCombo(JSONObject obj, HttpServletRequest request) throws Exception {
        Long tenantId = getCurrentTenantId();
        String name = obj.getString("name");
        if (name == null || name.trim().isEmpty()) {
            throw new Exception("套餐名称不能为空");
        }
        name = name.trim();
        Boolean enabled = obj.containsKey("enabled") ? obj.getBoolean("enabled") : Boolean.TRUE;
        Long id = obj.getLong("id");
        boolean isNew = id == null;

        if (isNew) {
            Combo combo = new Combo();
            combo.setName(name);
            combo.setEnabled(enabled);
            combo.setTenantId(tenantId);
            comboMapper.insertCombo(combo);
            id = combo.getId();
        } else {
            Combo combo = new Combo();
            combo.setId(id);
            combo.setName(name);
            combo.setEnabled(enabled);
            combo.setTenantId(tenantId);
            if (comboMapper.updateCombo(combo) == 0) {
                throw new Exception("套餐不存在或无权修改");
            }
            comboMapper.deleteGroupsByComboId(id, tenantId);
            comboMapper.deleteGroupItemsByComboId(id, tenantId);
            comboMapper.deleteSkusByComboId(id, tenantId);
            comboMapper.deleteSkuItemsByComboId(id, tenantId);
        }

        JSONArray groups = obj.getJSONArray("groups");
        if (groups == null || groups.isEmpty()) {
            throw new Exception("请添加套餐商品卡片");
        }
        for (int i = 0; i < groups.size(); i++) {
            JSONObject groupJson = groups.getJSONObject(i);
            JSONArray items = groupJson.getJSONArray("items");
            String groupName = groupJson.getString("name");
            if (items == null || items.isEmpty()) {
                throw new Exception((groupName == null ? "套餐商品" : groupName) + "还没有添加商品");
            }
            ComboGroup group = new ComboGroup();
            group.setComboId(id);
            group.setName(truncate(groupName == null ? ("套餐商品" + (i + 1)) : groupName, 100));
            group.setShowImage(groupJson.getBooleanValue("showImage"));
            group.setSortNo(i);
            group.setTenantId(tenantId);
            comboMapper.insertGroup(group);

            for (int j = 0; j < items.size(); j++) {
                JSONObject itemJson = items.getJSONObject(j);
                Long materialId = itemJson.getLong("materialId");
                Long skuId = itemJson.getLong("skuId");
                if (materialId == null || skuId == null) {
                    throw new Exception("套餐商品缺少商品或SKU信息");
                }
                ComboGroupItem item = new ComboGroupItem();
                item.setComboId(id);
                item.setGroupId(group.getId());
                item.setMaterialId(materialId);
                item.setSkuId(skuId);
                item.setQty(itemJson.getBigDecimal("qty") == null ? BigDecimal.ONE : itemJson.getBigDecimal("qty"));
                item.setSortNo(j);
                item.setTenantId(tenantId);
                comboMapper.insertGroupItem(item);
            }
        }

        JSONArray skus = obj.getJSONArray("skus");
        if (skus == null || skus.isEmpty()) {
            throw new Exception("套餐SKU不能为空");
        }
        for (int i = 0; i < skus.size(); i++) {
            JSONObject skuJson = skus.getJSONObject(i);
            BigDecimal price = skuJson.getBigDecimal("price");
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new Exception("套餐SKU价格必须大于0");
            }
            ComboSku sku = new ComboSku();
            sku.setComboId(id);
            sku.setComboKey(truncate(skuJson.getString("key"), 500));
            sku.setSkuCode(truncate(skuJson.getString("code"), 50));
            sku.setSkuName(truncate(skuJson.getString("name"), 255));
            sku.setSpecSummary(truncate(skuJson.getString("spec"), 500));
            sku.setPrice(price);
            sku.setHeadImage(truncate(skuJson.getString("headImage"), 1000));
            sku.setSortNo(i);
            sku.setTenantId(tenantId);
            comboMapper.insertSku(sku);

            JSONArray items = skuJson.getJSONArray("items");
            if (items == null || items.isEmpty()) {
                throw new Exception("套餐SKU组成不能为空");
            }
            for (int j = 0; j < items.size(); j++) {
                JSONObject itemJson = items.getJSONObject(j);
                Long materialId = itemJson.getLong("materialId");
                Long skuId = itemJson.getLong("skuId");
                if (materialId == null || skuId == null) {
                    throw new Exception("套餐SKU缺少子件信息");
                }
                ComboSkuItem item = new ComboSkuItem();
                item.setComboId(id);
                item.setComboSkuId(sku.getId());
                item.setMaterialId(materialId);
                item.setSkuId(skuId);
                item.setQty(itemJson.getBigDecimal("qty") == null ? BigDecimal.ONE : itemJson.getBigDecimal("qty"));
                item.setTenantId(tenantId);
                comboMapper.insertSkuItem(item);
            }
        }

        logService.insertLog("套餐", (isNew ? "新增套餐：" : "修改套餐：") + name, request);
        return 1;
    }

    public List<Map<String, Object>> getList(String name, Long tenantId) {
        return comboMapper.selectComboList(tenantId, name);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    public Map<String, Object> getDetail(Long id, Long tenantId) {
        Combo combo = comboMapper.selectCombo(id, tenantId);
        if (combo == null) {
            return null;
        }
        List<ComboGroup> groups = comboMapper.selectGroups(id, tenantId);
        for (ComboGroup group : groups) {
            group.setItems(comboMapper.selectGroupItems(group.getId(), tenantId));
        }
        List<ComboSku> skus = comboMapper.selectSkus(id, tenantId);
        for (ComboSku sku : skus) {
            sku.setItems(comboMapper.selectSkuItems(sku.getId(), tenantId));
        }
        Map<String, Object> result = new HashMap<>();
        result.put("info", combo);
        result.put("groups", groups);
        result.put("skus", skus);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteCombo(Long id, Long tenantId, HttpServletRequest request) throws Exception {
        Combo combo = comboMapper.selectCombo(id, tenantId);
        if (combo == null) {
            return 0;
        }
        comboMapper.deleteCombo(id, tenantId);
        comboMapper.deleteGroupsByComboId(id, tenantId);
        comboMapper.deleteGroupItemsByComboId(id, tenantId);
        comboMapper.deleteSkusByComboId(id, tenantId);
        comboMapper.deleteSkuItemsByComboId(id, tenantId);
        logService.insertLog("套餐", "删除套餐：" + combo.getName(), request);
        return 1;
    }
}
