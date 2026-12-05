package com.jsh.erp.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.constants.BusinessConstants;
import com.jsh.erp.datasource.entities.Combo;
import com.jsh.erp.datasource.entities.ComboGroup;
import com.jsh.erp.datasource.entities.ComboGroupItem;
import com.jsh.erp.datasource.entities.ComboSku;
import com.jsh.erp.datasource.entities.ComboSkuItem;
import com.jsh.erp.datasource.entities.Material;
import com.jsh.erp.datasource.entities.Sku;
import com.jsh.erp.datasource.entities.User;
import com.jsh.erp.datasource.mappers.ComboMapper;
import com.jsh.erp.datasource.mappers.SkuMapper;
import com.jsh.erp.exception.BusinessRunTimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private SkuMapper skuMapper;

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

        ensureColumn("jsh_combo", "material_id",
                "ALTER TABLE `jsh_combo` ADD COLUMN `material_id` bigint DEFAULT NULL COMMENT '套餐商品SPU' AFTER `id`");
        ensureColumn("jsh_combo", "create_time",
                "ALTER TABLE `jsh_combo` ADD COLUMN `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'");
        ensureColumn("jsh_combo_group", "name",
                "ALTER TABLE `jsh_combo_group` ADD COLUMN `name` varchar(100) DEFAULT NULL COMMENT '卡片名称'");
        ensureColumn("jsh_combo_group", "show_image",
                "ALTER TABLE `jsh_combo_group` ADD COLUMN `show_image` bit(1) DEFAULT b'0' COMMENT '是否显示商品图片'");
        ensureColumn("jsh_combo_group", "sort_no",
                "ALTER TABLE `jsh_combo_group` ADD COLUMN `sort_no` int DEFAULT 0 COMMENT '排序'");
        ensureColumn("jsh_combo_group_item", "qty",
                "ALTER TABLE `jsh_combo_group_item` ADD COLUMN `qty` decimal(24,6) NOT NULL DEFAULT 1 COMMENT '每套数量'");
        ensureColumn("jsh_combo_group_item", "sort_no",
                "ALTER TABLE `jsh_combo_group_item` ADD COLUMN `sort_no` int DEFAULT 0 COMMENT '排序'");
        ensureColumn("jsh_combo_sku", "sku_id",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `sku_id` bigint DEFAULT NULL COMMENT 'sku表主键' AFTER `combo_id`");
        ensureColumn("jsh_combo_sku", "combo_key",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `combo_key` varchar(500) DEFAULT NULL COMMENT '组合键'");
        ensureColumn("jsh_combo_sku", "sku_code",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `sku_code` varchar(50) DEFAULT NULL COMMENT '套餐SKU编码'");
        ensureColumn("jsh_combo_sku", "sku_name",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `sku_name` varchar(255) DEFAULT NULL COMMENT '套餐SKU名称'");
        ensureColumn("jsh_combo_sku", "spec_summary",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `spec_summary` varchar(500) DEFAULT NULL COMMENT '规格'");
        ensureColumn("jsh_combo_sku", "price",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `price` decimal(24,6) NOT NULL DEFAULT 0 COMMENT '组合价'");
        ensureColumn("jsh_combo_sku", "head_image",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `head_image` varchar(1000) DEFAULT NULL COMMENT '头图'");
        ensureColumn("jsh_combo_sku", "sort_no",
                "ALTER TABLE `jsh_combo_sku` ADD COLUMN `sort_no` int DEFAULT 0 COMMENT '排序'");
        ensureColumn("jsh_combo_sku_item", "qty",
                "ALTER TABLE `jsh_combo_sku_item` ADD COLUMN `qty` decimal(24,6) NOT NULL DEFAULT 1 COMMENT '每套用量'");
        ensureColumn("jsh_material", "is_combo",
                "ALTER TABLE `jsh_material` ADD COLUMN `is_combo` varchar(1) DEFAULT '0' COMMENT '是否套餐商品'");
        ensureColumn("jsh_depot_item", "combo_id",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_id` bigint DEFAULT NULL COMMENT '套餐ID'");
        ensureColumn("jsh_depot_item", "combo_sku_id",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_sku_id` bigint DEFAULT NULL COMMENT '套餐SKU ID'");
        ensureColumn("jsh_depot_item", "combo_name",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_name` varchar(255) DEFAULT NULL COMMENT '套餐名称快照'");
        ensureColumn("jsh_depot_item", "combo_price",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_price` decimal(24,6) DEFAULT NULL COMMENT '整包成交价'");
        ensureColumn("jsh_depot_item", "combo_qty",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_qty` decimal(24,6) DEFAULT NULL COMMENT '套餐数量'");
        ensureColumn("jsh_depot_item", "combo_group",
                "ALTER TABLE `jsh_depot_item` ADD COLUMN `combo_group` varchar(100) DEFAULT NULL COMMENT '套餐行分组'");
    }

    private void ensureColumn(String table, String column, String alterSql) {
        if (hasColumn(table, column)) {
            return;
        }
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(alterSql);
            logger.info("已补充列: {}.{}", table, column);
        } catch (Exception e) {
            logger.error("补充列失败: {}.{} - {}", table, column, e.getMessage());
        }
    }

    private boolean hasColumn(String table, String column) {
        String sql = "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            logger.error("检查列失败: {}.{} - {}", table, column, e.getMessage());
            return false;
        }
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

        Long materialId = null;
        List<ComboSku> oldSkus = new ArrayList<>();
        if (isNew) {
            Combo combo = new Combo();
            combo.setName(name);
            combo.setEnabled(enabled);
            combo.setTenantId(tenantId);
            comboMapper.insertCombo(combo);
            id = combo.getId();
        } else {
            Combo existing = comboMapper.selectCombo(id, tenantId);
            if (existing == null) {
                throw new Exception("套餐不存在或无权修改");
            }
            materialId = existing.getMaterialId();
            oldSkus = comboMapper.selectSkus(id, tenantId);
            Combo combo = new Combo();
            combo.setId(id);
            combo.setMaterialId(materialId);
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
        materialId = syncComboMaterial(id, materialId, name, enabled, tenantId);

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
                Long itemMaterialId = itemJson.getLong("materialId");
                Long itemSkuId = itemJson.getLong("skuId");
                if (itemMaterialId == null || itemSkuId == null) {
                    throw new Exception("套餐商品缺少商品或SKU信息");
                }
                ComboGroupItem item = new ComboGroupItem();
                item.setComboId(id);
                item.setGroupId(group.getId());
                item.setMaterialId(itemMaterialId);
                item.setSkuId(itemSkuId);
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
        Map<String, ComboSku> oldSkuByKey = new HashMap<>();
        for (ComboSku oldSku : oldSkus) {
            if (oldSku.getComboKey() != null) {
                oldSkuByKey.put(oldSku.getComboKey(), oldSku);
            }
        }
        Set<Long> reusedSkuIds = new HashSet<>();
        for (int i = 0; i < skus.size(); i++) {
            JSONObject skuJson = skus.getJSONObject(i);
            BigDecimal price = skuJson.getBigDecimal("price");
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new Exception("套餐SKU价格必须大于0");
            }
            String comboKey = truncate(skuJson.getString("key"), 500);
            String skuName = truncate(skuJson.getString("name"), 255);
            String headImage = truncate(skuJson.getString("headImage"), 1000);
            // 套餐规格约定：按组合顺序，第 N 个组合商品的规格串 → 规格N
            JSONArray specValues = skuJson.getJSONArray("specs");
            String specSummary;
            String specJsonStr;
            if (specValues != null && !specValues.isEmpty()) {
                specSummary = truncate(joinSpecSummary(specValues), 500);
                specJsonStr = buildSpecJson(specValues);
            } else {
                // 兼容旧客户端：仅传单个 spec 时按一条「规格」保存
                specSummary = truncate(skuJson.getString("spec"), 500);
                specJsonStr = buildSpecJson(specSummary);
            }
            String skuCode = truncate(skuJson.getString("code"), 50);
            if (skuCode == null || skuCode.trim().isEmpty()) {
                skuCode = "TC" + id + "-" + (i + 1);
            }
            ComboSku oldSku = comboKey == null ? null : oldSkuByKey.get(comboKey);
            Long skuRowId = oldSku == null ? null : oldSku.getSkuId();
            skuCode = ensureUniqueSkuCode(skuCode, id, tenantId, skuRowId);

            Sku skuRow = new Sku();
            skuRow.setId(skuRowId);
            skuRow.setSpuId(materialId);
            skuRow.setSkuCode(skuCode);
            skuRow.setSkuName(skuName == null ? name : skuName);
            skuRow.setSpecJson(specJsonStr);
            skuRow.setSpecSummary(specSummary == null ? "" : specSummary);
            skuRow.setCommodityDecimal(price);
            skuRow.setImageUrl(truncate(headImage, 500));
            skuRow.setDefaultFlag(i == 0 ? "1" : "0");
            skuRow.setTenantId(tenantId);
            if (skuRowId == null) {
                skuMapper.insert(skuRow);
                skuRowId = skuRow.getId();
            } else {
                comboMapper.reviveSku(skuRow);
            }
            reusedSkuIds.add(skuRowId);

            ComboSku sku = new ComboSku();
            sku.setComboId(id);
            sku.setSkuId(skuRowId);
            sku.setComboKey(comboKey);
            sku.setSkuCode(skuCode);
            sku.setSkuName(skuName);
            sku.setSpecSummary(specSummary);
            sku.setPrice(price);
            sku.setHeadImage(headImage);
            sku.setSortNo(i);
            sku.setTenantId(tenantId);
            comboMapper.insertSku(sku);

            JSONArray items = skuJson.getJSONArray("items");
            if (items == null || items.isEmpty()) {
                throw new Exception("套餐SKU组成不能为空");
            }
            for (int j = 0; j < items.size(); j++) {
                JSONObject itemJson = items.getJSONObject(j);
                Long itemMaterialId = itemJson.getLong("materialId");
                Long itemSkuId = itemJson.getLong("skuId");
                if (itemMaterialId == null || itemSkuId == null) {
                    throw new Exception("套餐SKU缺少子件信息");
                }
                ComboSkuItem item = new ComboSkuItem();
                item.setComboId(id);
                item.setComboSkuId(sku.getId());
                item.setMaterialId(itemMaterialId);
                item.setSkuId(itemSkuId);
                item.setQty(itemJson.getBigDecimal("qty") == null ? BigDecimal.ONE : itemJson.getBigDecimal("qty"));
                item.setTenantId(tenantId);
                comboMapper.insertSkuItem(item);
            }
        }
        for (ComboSku oldSku : oldSkus) {
            if (oldSku.getSkuId() != null && !reusedSkuIds.contains(oldSku.getSkuId())) {
                comboMapper.softDeleteSku(oldSku.getSkuId(), tenantId);
            }
        }

        logService.insertLog("套餐", (isNew ? "新增套餐：" : "修改套餐：") + name, request);
        return 1;
    }

    public List<Map<String, Object>> getList(String name, Long tenantId) {
        return comboMapper.selectComboList(tenantId, name);
    }

    public List<Map<String, Object>> getComboSaleReport(String beginTime, String endTime, Long tenantId) {
        return comboMapper.selectComboSaleReport(tenantId, beginTime, endTime);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private Long syncComboMaterial(Long comboId, Long materialId, String name, Boolean enabled, Long tenantId) {
        if (materialId == null) {
            Material material = new Material();
            material.setName(truncate(name, 100));
            material.setUnit("套");
            material.setTenantId(tenantId);
            comboMapper.insertComboMaterial(material);
            materialId = material.getId();
            comboMapper.updateComboMaterialId(comboId, materialId, tenantId);
        } else {
            Material material = new Material();
            material.setId(materialId);
            material.setName(truncate(name, 100));
            material.setEnabled(enabled);
            material.setTenantId(tenantId);
            comboMapper.updateComboMaterial(material);
        }
        return materialId;
    }

    private String ensureUniqueSkuCode(String code, Long comboId, Long tenantId, Long excludeSkuId) {
        String base = truncate(code, 50);
        if (comboMapper.countActiveSkuCode(base, tenantId, excludeSkuId) == 0) {
            return base;
        }
        int suffixNo = 1;
        while (true) {
            String suffix = "-" + comboId + (suffixNo == 1 ? "" : "-" + suffixNo);
            String candidate = truncate(base, 50 - suffix.length()) + suffix;
            if (comboMapper.countActiveSkuCode(candidate, tenantId, excludeSkuId) == 0) {
                return candidate;
            }
            suffixNo++;
        }
    }

    private String buildSpecJson(String specSummary) {
        JSONArray arr = new JSONArray();
        if (specSummary != null && !specSummary.trim().isEmpty()) {
            JSONObject spec = new JSONObject();
            spec.put("combo", true);
            spec.put("value", specSummary);
            arr.add(spec);
        }
        return arr.toJSONString();
    }

    /**
     * 套餐规格：按组合顺序生成带 combo 标记的规格值（不再写规格名）
     */
    private String buildSpecJson(JSONArray specValues) {
        JSONArray arr = new JSONArray();
        if (specValues != null) {
            for (int i = 0; i < specValues.size(); i++) {
                String value = specValues.getString(i);
                if (value == null || value.trim().isEmpty()) {
                    value = "默认规格";
                }
                JSONObject spec = new JSONObject();
                spec.put("combo", true);
                spec.put("value", value.trim());
                arr.add(spec);
            }
        }
        return arr.toJSONString();
    }

    /** 规格摘要：各组合商品规格串用分号拼接，便于按规格搜索 */
    private String joinSpecSummary(JSONArray specValues) {
        StringBuilder sb = new StringBuilder();
        if (specValues != null) {
            for (int i = 0; i < specValues.size(); i++) {
                String value = specValues.getString(i);
                if (value == null || value.trim().isEmpty()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(";");
                }
                sb.append(value.trim());
            }
        }
        return sb.toString();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return new BigDecimal(value.toString());
    }

    /**
     * 销售单保存前，把套餐SKU行展开成子件SKU行。
     * 子件行负责扣库存，同时携带套餐信息用于报表分组。
     */
    public JSONArray expandComboRows(JSONArray rowArr, String type, String subType) throws Exception {
        Long tenantId = getCurrentTenantId();
        boolean saleBill = BusinessConstants.SUB_TYPE_SALES.equals(subType)
                || BusinessConstants.SUB_TYPE_RETAIL.equals(subType)
                || BusinessConstants.SUB_TYPE_SALES_RETURN.equals(subType)
                || BusinessConstants.SUB_TYPE_RETAIL_RETURN.equals(subType);
        JSONArray result = new JSONArray();
        for (int i = 0; i < rowArr.size(); i++) {
            JSONObject row = rowArr.getJSONObject(i);
            Long skuId = row.getLong("meId");
            ComboSku combo = skuId == null ? null : comboMapper.selectComboSkuBySkuId(skuId, tenantId);
            if (combo == null) {
                String skuCode = row.getString("skuCode");
                if (skuCode != null && !skuCode.trim().isEmpty()) {
                    combo = comboMapper.selectComboSkuByCode(skuCode, tenantId);
                }
            }
            if (combo == null) {
                result.add(row);
                continue;
            }
            if (!saleBill) {
                throw new BusinessRunTimeException(500, "套餐商品只能用于销售出库、零售出库及对应退货单");
            }
            result.addAll(expandComboRow(row, combo, tenantId, i));
        }
        return result;
    }

    private JSONArray expandComboRow(JSONObject row, ComboSku combo, Long tenantId, int rowIndex) throws Exception {
        List<Map<String, Object>> items = comboMapper.selectSkuItemDetails(combo.getId(), tenantId);
        if (items == null || items.isEmpty()) {
            throw new BusinessRunTimeException(500, "套餐「" + combo.getSkuName() + "」没有配置子件");
        }
        BigDecimal comboQty = row.getBigDecimal("operNumber");
        if (comboQty == null) {
            comboQty = BigDecimal.ONE;
        }
        BigDecimal comboAmount = row.getBigDecimal("allPrice");
        if (comboAmount == null) {
            BigDecimal unitPrice = row.getBigDecimal("unitPrice");
            if (unitPrice == null) {
                unitPrice = combo.getPrice() == null ? BigDecimal.ZERO : combo.getPrice();
            }
            comboAmount = unitPrice.multiply(comboQty);
        }

        List<BigDecimal> weights = new ArrayList<>();
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            BigDecimal qty = toBigDecimal(item.get("qty"));
            BigDecimal retailPrice = toBigDecimal(item.get("retailPrice"));
            BigDecimal weight = retailPrice.multiply(qty);
            if (weight.compareTo(BigDecimal.ZERO) <= 0) {
                weight = qty;
            }
            if (weight.compareTo(BigDecimal.ZERO) <= 0) {
                weight = BigDecimal.ONE;
            }
            weights.add(weight);
            totalWeight = totalWeight.add(weight);
        }

        JSONArray children = new JSONArray();
        BigDecimal allocated = BigDecimal.ZERO;
        String comboGroup = combo.getId() + "-" + rowIndex;
        for (int k = 0; k < items.size(); k++) {
            Map<String, Object> item = items.get(k);
            BigDecimal itemQty = comboQty.multiply(toBigDecimal(item.get("qty")));
            BigDecimal amount;
            if (k == items.size() - 1) {
                amount = comboAmount.subtract(allocated).setScale(2, RoundingMode.HALF_UP);
            } else {
                amount = comboAmount.multiply(weights.get(k))
                        .divide(totalWeight, 2, RoundingMode.HALF_UP);
                allocated = allocated.add(amount);
            }
            BigDecimal unitPrice = itemQty.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : amount.divide(itemQty, 6, RoundingMode.HALF_UP);

            JSONObject child = new JSONObject();
            child.put("barCode", item.get("barCode"));
            child.put("skuCode", item.get("skuCode"));
            child.put("sku", item.get("sku"));
            child.put("unit", item.get("unit"));
            child.put("operNumber", itemQty);
            child.put("unitPrice", unitPrice);
            child.put("allPrice", amount);
            child.put("depotId", row.get("depotId"));
            child.put("taxRate", row.get("taxRate"));
            child.put("comboId", combo.getComboId());
            child.put("comboSkuId", combo.getId());
            child.put("comboName", combo.getSkuName());
            child.put("comboPrice", combo.getPrice());
            child.put("comboQty", comboQty);
            child.put("comboGroup", comboGroup);
            if (row.get("remark") != null) {
                child.put("remark", row.get("remark"));
            }
            children.add(child);
        }
        return children;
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
