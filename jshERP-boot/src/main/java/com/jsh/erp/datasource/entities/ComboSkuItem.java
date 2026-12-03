package com.jsh.erp.datasource.entities;

import java.math.BigDecimal;

/**
 * 套餐SKU与子件SKU的映射（销售扣库存使用）
 */
public class ComboSkuItem {

    private Long id;

    private Long comboId;

    private Long comboSkuId;

    private Long materialId;

    private Long skuId;

    private BigDecimal qty;

    private Long tenantId;

    private String deleteFlag;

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

    public Long getComboSkuId() {
        return comboSkuId;
    }

    public void setComboSkuId(Long comboSkuId) {
        this.comboSkuId = comboSkuId;
    }

    public Long getMaterialId() {
        return materialId;
    }

    public void setMaterialId(Long materialId) {
        this.materialId = materialId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public BigDecimal getQty() {
        return qty;
    }

    public void setQty(BigDecimal qty) {
        this.qty = qty;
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
}
