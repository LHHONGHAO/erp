package com.jsh.erp.datasource.vo;

import java.math.BigDecimal;

/**
 * 销售商品明细报表（按单据顺序展示已售商品）
 */
public class SaleItemReportVo {

    private Long billId;

    private String status;

    private String number;

    private String operTime;

    private String userName;

    /** 客户/会员名称：无客户时为空，前端显示“零售” */
    private String customerName;

    private String mname;

    private String sku;

    /** 统一商品属性：SKU 标识与结构化规格 */
    private Long skuId;

    private String skuCode;

    private String specJson;

    private Long categoryId;

    private String unit;

    /** 套餐行：套餐名称、分组、套餐数量、组合串（规格1;规格2…） */
    private String comboTitle;

    private String comboName;

    private String comboGroup;

    private BigDecimal comboQty;

    private String comboSpec;

    private String imgName;

    private BigDecimal operNumber;

    private BigDecimal unitPrice;

    private BigDecimal realUnitPrice;

    private BigDecimal costPrice;

    public Long getBillId() {
        return billId;
    }

    public void setBillId(Long billId) {
        this.billId = billId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public String getOperTime() {
        return operTime;
    }

    public void setOperTime(String operTime) {
        this.operTime = operTime;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getMname() {
        return mname;
    }

    public void setMname(String mname) {
        this.mname = mname;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(Long skuId) {
        this.skuId = skuId;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public String getSpecJson() {
        return specJson;
    }

    public void setSpecJson(String specJson) {
        this.specJson = specJson;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getComboTitle() {
        return comboTitle;
    }

    public void setComboTitle(String comboTitle) {
        this.comboTitle = comboTitle;
    }

    public String getComboName() {
        return comboName;
    }

    public void setComboName(String comboName) {
        this.comboName = comboName;
    }

    public String getComboGroup() {
        return comboGroup;
    }

    public void setComboGroup(String comboGroup) {
        this.comboGroup = comboGroup;
    }

    public BigDecimal getComboQty() {
        return comboQty;
    }

    public void setComboQty(BigDecimal comboQty) {
        this.comboQty = comboQty;
    }

    public String getComboSpec() {
        return comboSpec;
    }

    public void setComboSpec(String comboSpec) {
        this.comboSpec = comboSpec;
    }

    public String getImgName() {
        return imgName;
    }

    public void setImgName(String imgName) {
        this.imgName = imgName;
    }

    public BigDecimal getOperNumber() {
        return operNumber;
    }

    public void setOperNumber(BigDecimal operNumber) {
        this.operNumber = operNumber;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getRealUnitPrice() {
        return realUnitPrice;
    }

    public void setRealUnitPrice(BigDecimal realUnitPrice) {
        this.realUnitPrice = realUnitPrice;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice;
    }
}
