package com.jsh.erp.service;

import com.jsh.erp.datasource.entities.SkuSpec;

import java.math.BigDecimal;
import java.util.List;

/**
 * SKU 统一保存命令
 *
 * 所有商品属性与 SKU 的保存入口最终都转换成该命令，交给 SkuService.save 执行，
 * 保证 sku_spec（事实表）与 sku 冗余字段在同一事务内写入。
 */
public class SkuSaveCommand {

    public enum Kind {
        /** 普通商品：写入规格并重建冗余字段 */
        NORMAL,
        /** 套餐 SKU：写入规格，spec_json 保留 combo 标记，展示名优先前端长名称 */
        COMBO,
        /** 仅更新价格/条码/图片等扩展字段，不动规格 */
        PRICE_ONLY
    }

    private Kind kind = Kind.NORMAL;

    private Long skuId;

    private Long spuId;

    private String skuCode;

    private Long tenantId;

    private String operator;

    /** 规格明细：顺序即业务录入顺序，sort_no 由保存服务重排 */
    private List<SkuSpec> specs;

    /** spec_json 是否输出 {"combo":true} */
    private boolean combo;

    /** 套餐复用软删除 SKU 时置 true */
    private boolean revive;

    /** 展示名覆盖值（套餐保持前端长名称），为空则按规格拼接 */
    private String skuNameOverride;

    private BigDecimal purchaseDecimal;

    private BigDecimal commodityDecimal;

    private BigDecimal marketPrice;

    private BigDecimal wholesaleDecimal;

    private BigDecimal lowDecimal;

    private String imageUrl;

    private String defaultFlag;

    /** 复刻旧 updatePrices 语义：采购/零售/划线价为空时显式写 0 */
    private boolean clearNullPrices;

    private Long expectedVersion;

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind == null ? Kind.NORMAL : kind;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public Long getSpuId() {
        return spuId;
    }

    public void setSpuId(Long spuId) {
        this.spuId = spuId;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public List<SkuSpec> getSpecs() {
        return specs;
    }

    public void setSpecs(List<SkuSpec> specs) {
        this.specs = specs;
    }

    public boolean isCombo() {
        return combo;
    }

    public void setCombo(boolean combo) {
        this.combo = combo;
    }

    public boolean isRevive() {
        return revive;
    }

    public void setRevive(boolean revive) {
        this.revive = revive;
    }

    public String getSkuNameOverride() {
        return skuNameOverride;
    }

    public void setSkuNameOverride(String skuNameOverride) {
        this.skuNameOverride = skuNameOverride;
    }

    public BigDecimal getPurchaseDecimal() {
        return purchaseDecimal;
    }

    public void setPurchaseDecimal(BigDecimal purchaseDecimal) {
        this.purchaseDecimal = purchaseDecimal;
    }

    public BigDecimal getCommodityDecimal() {
        return commodityDecimal;
    }

    public void setCommodityDecimal(BigDecimal commodityDecimal) {
        this.commodityDecimal = commodityDecimal;
    }

    public BigDecimal getMarketPrice() {
        return marketPrice;
    }

    public void setMarketPrice(BigDecimal marketPrice) {
        this.marketPrice = marketPrice;
    }

    public BigDecimal getWholesaleDecimal() {
        return wholesaleDecimal;
    }

    public void setWholesaleDecimal(BigDecimal wholesaleDecimal) {
        this.wholesaleDecimal = wholesaleDecimal;
    }

    public BigDecimal getLowDecimal() {
        return lowDecimal;
    }

    public void setLowDecimal(BigDecimal lowDecimal) {
        this.lowDecimal = lowDecimal;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDefaultFlag() {
        return defaultFlag;
    }

    public void setDefaultFlag(String defaultFlag) {
        this.defaultFlag = defaultFlag;
    }

    public boolean isClearNullPrices() {
        return clearNullPrices;
    }

    public void setClearNullPrices(boolean clearNullPrices) {
        this.clearNullPrices = clearNullPrices;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }
}
