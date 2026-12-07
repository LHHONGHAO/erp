/**
 * 单据跨页面预填数据载体（sessionStorage）
 *
 * 库存预警「已选」→ 请购单：库存预警页写入已选商品，请购单页面打开/激活时读取并回填，
 * 读取后立即清除，避免返回列表后再次进入时重复回填。
 */
const PURCHASE_APPLY_KEY = 'jsh.purchaseApply.prefill'
const PURCHASE_ORDER_KEY = 'jsh.purchaseOrder.prefill'
const PURCHASE_IN_KEY = 'jsh.purchaseIn.prefill'

function writeList (key, list) {
  try {
    window.sessionStorage.setItem(key, JSON.stringify(list || []))
  } catch (e) {
    // 隐私模式/存储被禁用时忽略，页面仍可手动添加商品
  }
}

function takeList (key) {
  try {
    const raw = window.sessionStorage.getItem(key)
    if (!raw) return []
    window.sessionStorage.removeItem(key)
    const list = JSON.parse(raw)
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

/** 写入请购单预填商品（库存预警页调用） */
export function savePurchaseApplyPrefill (list) {
  writeList(PURCHASE_APPLY_KEY, list)
}

/** 取出并清空请购单预填商品（请购单页面调用） */
export function takePurchaseApplyPrefill () {
  return takeList(PURCHASE_APPLY_KEY)
}

/** 写入采购订单预填数据（请购单转采购订单时调用） */
export function savePurchaseOrderPrefill (payload) {
  try {
    window.sessionStorage.setItem(PURCHASE_ORDER_KEY, JSON.stringify(payload || {}))
  } catch (e) {
    // 隐私模式/存储被禁用时忽略
  }
}

/** 取出并清空采购订单预填数据（采购订单开单页调用） */
export function takePurchaseOrderPrefill () {
  try {
    const raw = window.sessionStorage.getItem(PURCHASE_ORDER_KEY)
    if (!raw) return null
    window.sessionStorage.removeItem(PURCHASE_ORDER_KEY)
    const data = JSON.parse(raw)
    return data && typeof data === 'object' ? data : null
  } catch (e) {
    return null
  }
}

/** 写入采购入库预填数据（请购单直接入库时调用） */
export function savePurchaseInPrefill (payload) {
  try {
    window.sessionStorage.setItem(PURCHASE_IN_KEY, JSON.stringify(payload || {}))
  } catch (e) {
    // 隐私模式/存储被禁用时忽略
  }
}

/** 取出并清空采购入库预填数据（采购入库开单页调用） */
export function takePurchaseInPrefill () {
  try {
    const raw = window.sessionStorage.getItem(PURCHASE_IN_KEY)
    if (!raw) return null
    window.sessionStorage.removeItem(PURCHASE_IN_KEY)
    const data = JSON.parse(raw)
    return data && typeof data === 'object' ? data : null
  } catch (e) {
    return null
  }
}
