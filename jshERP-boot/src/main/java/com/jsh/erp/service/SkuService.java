package com.jsh.erp.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.datasource.entities.Sku;
import com.jsh.erp.datasource.entities.SkuSpec;
import com.jsh.erp.datasource.entities.User;
import com.jsh.erp.datasource.mappers.SkuMapper;
import com.jsh.erp.datasource.mappers.SkuSpecMapper;
import com.jsh.erp.utils.SkuSpecUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SKU 保存服务
 *
 * 严格按交接文档执行：
 * 1. 保存/修改 SKU 必须开启事务
 * 2. 先保存/更新 sku_spec（唯一事实来源）
 * 3. 查出该 SKU 最新的所有规格，按 sort_no 排序
 * 4. 代码自动生成 spec_json 与 spec_summary，严禁前端传入
 * 5. 更新 sku 主表
 */
@Service
public class SkuService {

    private Logger logger = LoggerFactory.getLogger(SkuService.class);

    @Resource
    private SkuMapper skuMapper;

    @Resource
    private SkuSpecMapper skuSpecMapper;

    @Resource
    private UserService userService;

    /**
     * 兼容旧调用：普通商品保存（等价于 NORMAL 命令）
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public Long saveSku(Sku sku, List<SkuSpec> specs) throws Exception {
        if (sku == null) {
            throw new IllegalArgumentException("保存SKU失败：参数不能为空");
        }
        SkuSaveCommand command = new SkuSaveCommand();
        command.setKind(SkuSaveCommand.Kind.NORMAL);
        command.setSkuId(sku.getId());
        command.setSpuId(sku.getSpuId());
        command.setSkuCode(sku.getSkuCode());
        command.setTenantId(sku.getTenantId());
        command.setOperator(sku.getUpdateSerial() != null ? sku.getUpdateSerial() : sku.getCreateSerial());
        command.setSpecs(specs);
        command.setPurchaseDecimal(sku.getPurchaseDecimal());
        command.setCommodityDecimal(sku.getCommodityDecimal());
        command.setMarketPrice(sku.getMarketPrice());
        command.setWholesaleDecimal(sku.getWholesaleDecimal());
        command.setLowDecimal(sku.getLowDecimal());
        command.setImageUrl(sku.getImageUrl());
        command.setDefaultFlag(sku.getDefaultFlag());
        return save(command).getId();
    }

    /**
     * 统一保存入口：所有商品属性与 SKU 的保存最终都走这里
     *
     * 1. 锁定 SKU 行（含软删行，供套餐复用）
     * 2. 覆盖写 sku_spec（唯一事实来源）
     * 3. 查回规格并重建 spec_json / spec_summary / sku_name
     * 4. 带版本条件更新 sku 主表
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public SkuSaveResult save(SkuSaveCommand command) throws Exception {
        if (command == null) {
            throw new IllegalArgumentException("保存SKU失败：参数不能为空");
        }
        if (SkuSaveCommand.Kind.PRICE_ONLY == command.getKind()) {
            return savePriceOnly(command);
        }
        if (command.getSpuId() == null || isBlank(command.getSkuCode())) {
            throw new IllegalArgumentException("保存SKU失败：spuId 与 skuCode 不能为空");
        }
        Long tenantId = command.getTenantId();
        String operator = command.getOperator();
        if (tenantId == null || operator == null) {
            User user = userService.getCurrentUser();
            if (user != null) {
                if (tenantId == null) {
                    tenantId = user.getTenantId();
                }
                if (operator == null) {
                    operator = user.getLoginName();
                }
            }
        }
        command.setTenantId(tenantId);
        command.setOperator(operator);

        Long skuId = command.getSkuId();
        Sku current;
        if (skuId == null) {
            // 新增：先插入占位记录，拿到自增主键
            Sku insert = new Sku();
            insert.setSpuId(command.getSpuId());
            insert.setSkuCode(command.getSkuCode());
            insert.setTenantId(tenantId);
            insert.setSkuName("");
            insert.setSpecJson("[]");
            insert.setSpecSummary("");
            insert.setPurchaseDecimal(command.getPurchaseDecimal());
            insert.setCommodityDecimal(command.getCommodityDecimal());
            insert.setMarketPrice(command.getMarketPrice());
            insert.setWholesaleDecimal(command.getWholesaleDecimal());
            insert.setLowDecimal(command.getLowDecimal());
            insert.setImageUrl(command.getImageUrl());
            insert.setDefaultFlag(command.getDefaultFlag());
            insert.setCreateSerial(operator);
            insert.setUpdateSerial(operator);
            skuMapper.insert(insert);
            skuId = insert.getId();
            current = skuMapper.selectByPrimaryKey(skuId);
        } else {
            current = skuMapper.selectAnyByIdForUpdate(skuId);
            if (current == null) {
                throw new IllegalStateException("保存SKU失败：记录不存在");
            }
            if (current.getDeletedAt() != null) {
                if (!command.isRevive()) {
                    throw new IllegalStateException("保存SKU失败：记录已删除");
                }
                skuMapper.reviveById(skuId);
                current = skuMapper.selectAnyByIdForUpdate(skuId);
            }
        }

        // 覆盖写规格事实表：sort_no 强制重编号，仅第一行允许携带图片
        skuSpecMapper.deleteBySkuId(skuId);
        int sortNo = 1;
        boolean imageAssigned = false;
        // 规格名是维度唯一标识，同一 SKU 下不允许重复
        Set<String> seenSpecNames = new HashSet<>();
        if (command.getSpecs() != null) {
            for (SkuSpec spec : command.getSpecs()) {
                if (spec == null || isBlank(spec.getSpecValue())) {
                    continue;
                }
                String specName = isBlank(spec.getSpecName()) ? "" : spec.getSpecName().trim();
                if (!specName.isEmpty() && !seenSpecNames.add(specName)) {
                    throw new IllegalStateException("保存SKU失败：规格名称重复 " + specName);
                }
                SkuSpec item = new SkuSpec();
                item.setSkuId(skuId);
                // 规格名是维度唯一标识，必须原样落库，读取/回填都按它匹配
                item.setSpecName(specName);
                item.setSpecValue(spec.getSpecValue().trim());
                if (!imageAssigned && !isBlank(spec.getImageUrl())) {
                    item.setImageUrl(spec.getImageUrl().trim());
                    imageAssigned = true;
                }
                item.setSortNo(sortNo++);
                item.setTenantId(tenantId);
                skuSpecMapper.insert(item);
            }
        }

        List<SkuSpec> latest = skuSpecMapper.selectBySkuId(skuId);
        Sku update = new Sku();
        update.setId(skuId);
        update.setSkuName(SkuSpecUtils.buildSkuName(latest, command.getSkuNameOverride()));
        update.setSpecJson(SkuSpecUtils.buildSpecJson(latest, command.isCombo()));
        update.setSpecSummary(SkuSpecUtils.buildSpecSummary(latest));
        update.setPurchaseDecimal(command.getPurchaseDecimal());
        update.setCommodityDecimal(command.getCommodityDecimal());
        update.setMarketPrice(command.getMarketPrice());
        update.setWholesaleDecimal(command.getWholesaleDecimal());
        update.setLowDecimal(command.getLowDecimal());
        update.setImageUrl(command.getImageUrl());
        update.setDefaultFlag(command.getDefaultFlag());
        update.setUpdateSerial(operator);
        update.setVersion(resolveVersion(command, current));

        int rows = command.isClearNullPrices()
                ? skuMapper.updateSpecFieldsResetPrices(update)
                : skuMapper.updateSpecFields(update);
        if (rows == 0) {
            throw new IllegalStateException("保存SKU失败：数据已被其它操作修改，请刷新后重试");
        }
        Sku latestRow = skuMapper.selectByPrimaryKey(skuId);
        return buildResult(latestRow);
    }

    /**
     * 存量修复：只重算冗余字段，不覆盖 sku_spec（普通商品使用）
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public SkuSaveResult rebuildRedundant(Long skuId, boolean combo, String skuNameOverride, String specSummaryOverride) {
        if (skuId == null) {
            return null;
        }
        Sku current = skuMapper.selectAnyByIdForUpdate(skuId);
        if (current == null || current.getDeletedAt() != null) {
            return null;
        }
        List<SkuSpec> latest = skuSpecMapper.selectBySkuId(skuId);
        Sku update = new Sku();
        update.setId(skuId);
        update.setSkuName(SkuSpecUtils.buildSkuName(latest, skuNameOverride));
        update.setSpecJson(SkuSpecUtils.buildSpecJson(latest, combo));
        update.setSpecSummary(specSummaryOverride != null ? specSummaryOverride : SkuSpecUtils.buildSpecSummary(latest));
        update.setVersion(current.getVersion());
        if (skuMapper.updateSpecFields(update) == 0) {
            throw new IllegalStateException("重建SKU规格失败：数据已被其它操作修改，请重试");
        }
        Sku latestRow = skuMapper.selectByPrimaryKey(skuId);
        return buildResult(latestRow);
    }

    /**
     * 仅更新价格/条码/图片等扩展字段（对应旧 updateExtendFields 语义，不动规格）
     */
    private SkuSaveResult savePriceOnly(SkuSaveCommand command) {
        if (command.getSkuId() == null) {
            throw new IllegalArgumentException("保存SKU失败：skuId 不能为空");
        }
        Sku current = skuMapper.selectAnyByIdForUpdate(command.getSkuId());
        if (current == null || current.getDeletedAt() != null) {
            throw new IllegalStateException("保存SKU失败：记录不存在或已删除");
        }
        Sku patch = new Sku();
        patch.setId(command.getSkuId());
        patch.setSkuCode(command.getSkuCode());
        patch.setPurchaseDecimal(command.getPurchaseDecimal());
        patch.setCommodityDecimal(command.getCommodityDecimal());
        patch.setMarketPrice(command.getMarketPrice());
        patch.setWholesaleDecimal(command.getWholesaleDecimal());
        patch.setLowDecimal(command.getLowDecimal());
        patch.setImageUrl(command.getImageUrl());
        patch.setDefaultFlag(command.getDefaultFlag());
        patch.setUpdateSerial(command.getOperator());
        if (skuMapper.updateExtendFields(patch) == 0) {
            throw new IllegalStateException("保存SKU失败：记录不存在或已删除");
        }
        Sku latestRow = skuMapper.selectByPrimaryKey(command.getSkuId());
        SkuSaveResult result = new SkuSaveResult();
        result.setId(command.getSkuId());
        result.setSkuCode(latestRow.getSkuCode());
        result.setSkuName(latestRow.getSkuName());
        result.setSpecSummary(latestRow.getSpecSummary());
        result.setVersion(latestRow.getVersion());
        return result;
    }

    private Integer resolveVersion(SkuSaveCommand command, Sku current) {
        if (command.getExpectedVersion() != null) {
            return command.getExpectedVersion().intValue();
        }
        return current == null ? null : current.getVersion();
    }

    private SkuSaveResult buildResult(Sku latestRow) {
        SkuSaveResult result = new SkuSaveResult();
        if (latestRow != null) {
            result.setId(latestRow.getId());
            result.setSkuCode(latestRow.getSkuCode());
            result.setSkuName(latestRow.getSkuName());
            result.setSpecSummary(latestRow.getSpecSummary());
            result.setVersion(latestRow.getVersion());
        }
        return result;
    }

    /**
     * 软删除 SKU（禁止物理删除）
     */
    @Transactional(value = "transactionManager", rollbackFor = Exception.class)
    public void deleteSku(Long id) {
        if (id == null) {
            return;
        }
        skuMapper.softDelete(id);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
