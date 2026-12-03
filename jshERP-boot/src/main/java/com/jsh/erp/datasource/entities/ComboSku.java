package com.jsh.erp.datasource.entities;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 套餐SKU（商品卡片笛卡尔积生成）
 */
public class ComboSku {

    private Long id;

    private Long comboId;

    /** 套餐SKU对应的sku表主键 */
    private Long skuId;

    /** 组合键：分组序号:skuId，用于回显价格 */
    private String comboKey;

    private String skuCode;

    private String skuName;

    private String specSummary;

    private BigDecimal price;

    private String headImage;

    private Integer sortNo;

    private Long tenantId;

    private String deleteFlag;

    /** 套餐SKU包含的子件SKU，查询详情时填充 */
    private List<Map<String, Object>> items;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getComboId() {
        return comboId;
    }

    public void setComboId(Long comboId) {
        this.comboId = comboId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getComboKey() {
        return comboKey;
    }

    public void setComboKey(String comboKey) {
        this.comboKey = comboKey;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public String getSkuName() {
        return skuName;
    }

    public void setSkuName(String skuName) {
        this.skuName = skuName;
    }

    public String getSpecSummary() {
        return specSummary;
    }

    public void setSpecSummary(String specSummary) {
        this.specSummary = specSummary;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getHeadImage() {
        return headImage;
    }

    public void setHeadImage(String headImage) {
        this.headImage = headImage;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getDeleteFlag() {
        return deleteFlag;
    }

    public void setDeleteFlag(String deleteFlag) {
        this.deleteFlag = deleteFlag;
    }

    public List<Map<String, Object>> getItems() {
        return items;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = items;
    }
}
