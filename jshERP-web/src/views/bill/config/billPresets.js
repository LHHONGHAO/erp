import {
  buildRetailOutColumns,
  RETAIL_OUT_DEFAULT_COLUMNS,
  buildDetailColumns,
  DETAIL_DEFAULT_COLUMNS
} from './detailColumns'

/**
 * 标准「商品单据添加」页业务配置
 *
 * 页面（GoodsBillAddPage）与表单（GoodsBillForm）只认这里的业务数据，
 * 新增一种单据时只需补充一份配置，不再复制页面代码。
 *
 * 字段说明：
 *   title                 页面/单据标题
 *   prefixNo              单据编号前缀，用于生成单号
 *   type                  单据大类：出库 / 入库
 *   subType               单据子类型：销售 / 其它 / 采购 ...
 *   partner               往来对象类型：member 会员 / customer 客户 / supplier 供应商
 *   partnerLabel          往来对象在抬头中的标签
 *   showHeaderDepot       抬头是否显示仓库选择
 *   showPayType           抬头是否显示收款类型
 *   collectPayment        是否显示收款金额、找零、收款账户
 *   priceField            明细单价取值字段（如 commodityDecimal 零售价）；为空取 billPrice
 *   totalPriceSign        单据总金额符号（入库类为 -1）
 *   tableKey              明细表列设置缓存键
 *   buildColumns          明细列定义生成函数
 *   defaultColumns        明细表默认显示的列
 *   mergeSameSkuOnSelect  选择商品时相同 SKU 是否只累加数量
 *   printBillType         打印按钮上的单据类型名称
 *   scanPlaceholder       明细工具条扫码输入框提示语
 */
function createBill(options) {
  return Object.assign({
    title: '',
    prefixNo: '',
    type: '',
    subType: '',
    partner: 'member',
    partnerLabel: '',
    showHeaderDepot: true,
    showPayType: true,
    collectPayment: true,
    priceField: '',
    totalPriceSign: 1,
    tableKey: '',
    buildColumns: buildDetailColumns,
    defaultColumns: DETAIL_DEFAULT_COLUMNS,
    mergeSameSkuOnSelect: false,
    printBillType: '',
    scanPlaceholder: '请输入商品码、SKU码或条码后回车/点搜索，直接加入明细'
  }, options)
}

/** 销售开单 */
export const SALE_ORDER_BILL = createBill({
  title: '销售开单',
  prefixNo: 'LSCK',
  type: '出库',
  subType: '销售',
  partner: 'member',
  partnerLabel: '会员卡号',
  showHeaderDepot: true,
  showPayType: true,
  collectPayment: true,
  // 销售按零售价计价
  priceField: 'commodityDecimal',
  totalPriceSign: 1,
  tableKey: 'bill_retail_out_detail_v2',
  buildColumns: buildRetailOutColumns,
  defaultColumns: RETAIL_OUT_DEFAULT_COLUMNS,
  mergeSameSkuOnSelect: false,
  printBillType: '销售出库'
})

/** 期初入库 */
export const INITIAL_STOCK_BILL = createBill({
  title: '期初入库',
  prefixNo: 'QTRK',
  type: '入库',
  subType: '其它',
  partner: 'supplier',
  partnerLabel: '供应商',
  showHeaderDepot: false,
  showPayType: false,
  collectPayment: false,
  // 期初按商品进货价（billPrice）计价
  priceField: '',
  totalPriceSign: -1,
  tableKey: 'bill_initial_stock_detail',
  buildColumns: buildDetailColumns,
  defaultColumns: DETAIL_DEFAULT_COLUMNS,
  mergeSameSkuOnSelect: true,
  printBillType: '其它入库'
})

/** 请购单（标准单据配置） */
export const PURCHASE_APPLY_BILL = createBill({
  title: '请购单',
  prefixNo: 'QGD',
  type: '其它',
  subType: '请购单',
  partner: 'supplier',
  partnerLabel: '供应商',
  showHeaderDepot: false,
  showPayType: false,
  collectPayment: false,
  // 请购按商品进货价计价
  priceField: 'purchaseDecimal',
  totalPriceSign: -1,
  tableKey: 'bill_purchase_apply_detail',
  buildColumns: buildDetailColumns,
  defaultColumns: DETAIL_DEFAULT_COLUMNS,
  mergeSameSkuOnSelect: true,
  printBillType: '请购单'
})

/**
 * 手机端标准单据添加页：销售开单
 * 在标准单据配置上补充手机端卡片、按钮与业务文案
 */
export const SALE_ORDER_MOBILE_BILL = Object.assign({}, SALE_ORDER_BILL, {
  key: 'saleOrder',
  partnerLabel: '会员信息',
  partnerPlaceholder: '请选择会员',
  partnerSearchPlaceholder: '请输入手机号搜索',
  partnerEmptyText: '暂无会员',
  // 快捷新增弹出会员表单
  partnerAdd: 'member',
  payTypeDefault: '现金',
  payOptions: ['现金', '微信', '支付宝', '银行卡', '抖音核销', '预付款'],
  amountLabel: '结算金额',
  primaryText: '结算',
  showHold: true,
  printReceipt: true,
  saveSuccessText: '销售单保存成功：',
  afterSave: 'reset',
  i18n: {
    'en-US': {
      title: 'Sales Order',
      partnerLabel: 'Member',
      partnerPlaceholder: 'Select member',
      partnerSearchPlaceholder: 'Search by phone',
      partnerEmptyText: 'No members',
      amountLabel: 'Amount due',
      primaryText: 'Checkout',
      saveSuccessText: 'Sales order saved: ',
      payOptionLabels: {
        '现金': 'Cash',
        '微信': 'WeChat',
        '支付宝': 'Alipay',
        '银行卡': 'Bank card',
        '抖音核销': 'Douyin',
        '预付款': 'Prepaid'
      }
    }
  }
})

/** 采购订单（标准单据配置） */
export const PURCHASE_ORDER_BILL = createBill({
  title: '采购订单',
  prefixNo: 'CGDD',
  type: '其它',
  subType: '采购订单',
  partner: 'supplier',
  partnerLabel: '供应商',
  showHeaderDepot: false,
  showPayType: false,
  collectPayment: false,
  // 采购按商品进货价计价
  priceField: 'purchaseDecimal',
  totalPriceSign: -1,
  tableKey: 'bill_purchase_order_detail',
  buildColumns: buildDetailColumns,
  defaultColumns: DETAIL_DEFAULT_COLUMNS,
  mergeSameSkuOnSelect: true,
  printBillType: '采购订单'
})

/**
 * 手机端标准单据添加页：采购订单
 * 由请购单报表生成时进入，带入请购单商品并关联请购单号
 */
export const PURCHASE_ORDER_MOBILE_BILL = Object.assign({}, PURCHASE_ORDER_BILL, {
  key: 'purchaseOrder',
  partnerPlaceholder: '请选择供应商',
  partnerSearchPlaceholder: '请输入供应商名称搜索',
  partnerEmptyText: '暂无供应商',
  partnerAdd: 'vendor',
  payTypeDefault: '',
  payOptions: [],
  amountLabel: '采购金额',
  primaryText: '保存',
  showHold: true,
  printReceipt: false,
  saveSuccessText: '采购订单保存成功：',
  // 保存后停留在本页，由外层容器切回报表
  afterSave: 'stay',
  i18n: {
    'en-US': {
      title: 'Purchase Order',
      partnerLabel: 'Supplier',
      partnerPlaceholder: 'Select supplier',
      partnerSearchPlaceholder: 'Search by supplier name',
      partnerEmptyText: 'No suppliers',
      amountLabel: 'Purchase amount',
      primaryText: 'Save',
      saveSuccessText: 'Purchase order saved: '
    }
  }
})

/** 采购入库（标准单据配置） */
export const PURCHASE_IN_BILL = createBill({
  title: '采购入库',
  prefixNo: 'CGRK',
  type: '入库',
  subType: '采购',
  partner: 'supplier',
  partnerLabel: '供应商',
  showHeaderDepot: true,
  showPayType: false,
  collectPayment: false,
  // 采购按商品进货价计价
  priceField: 'purchaseDecimal',
  totalPriceSign: -1,
  tableKey: 'bill_purchase_in_detail',
  buildColumns: buildDetailColumns,
  defaultColumns: DETAIL_DEFAULT_COLUMNS,
  mergeSameSkuOnSelect: true,
  printBillType: '采购入库'
})

/**
 * 手机端标准单据添加页：采购入库
 * 由请购单报表「订单入库」进入，带入未采购明细
 */
export const PURCHASE_IN_MOBILE_BILL = Object.assign({}, PURCHASE_IN_BILL, {
  key: 'purchaseIn',
  partnerPlaceholder: '请选择供应商',
  partnerSearchPlaceholder: '请输入供应商名称搜索',
  partnerEmptyText: '暂无供应商',
  partnerAdd: 'vendor',
  payTypeDefault: '',
  payOptions: [],
  amountLabel: '采购金额',
  primaryText: '保存',
  showHold: true,
  printReceipt: false,
  saveSuccessText: '采购入库单保存成功：',
  // 保存后停留在本页，由外层容器切回报表
  afterSave: 'stay',
  i18n: {
    'en-US': {
      title: 'Purchase Inbound',
      partnerLabel: 'Supplier',
      partnerPlaceholder: 'Select supplier',
      partnerSearchPlaceholder: 'Search by supplier name',
      partnerEmptyText: 'No suppliers',
      amountLabel: 'Purchase amount',
      primaryText: 'Save',
      saveSuccessText: 'Purchase inbound saved: '
    }
  }
})

export const PURCHASE_APPLY_MOBILE_BILL = Object.assign({}, PURCHASE_APPLY_BILL, {  key: 'purchaseApply',
  partnerPlaceholder: '请选择供应商',
  partnerSearchPlaceholder: '请输入供应商名称搜索',
  partnerEmptyText: '暂无供应商',
  // 快捷新增弹出供应商表单
  partnerAdd: 'vendor',
  payTypeDefault: '',
  payOptions: [],
  amountLabel: '采购金额',
  primaryText: '采购',
  showHold: true,
  printReceipt: false,
  saveSuccessText: '请购单保存成功：',
  afterSave: 'back',
  i18n: {
    'en-US': {
      title: 'Purchase Request',
      partnerLabel: 'Supplier',
      partnerPlaceholder: 'Select supplier',
      partnerSearchPlaceholder: 'Search by supplier name',
      partnerEmptyText: 'No suppliers',
      amountLabel: 'Purchase amount',
      primaryText: 'Purchase',
      saveSuccessText: 'Purchase request saved: '
    }
  }
})
