/**
 * 单据跨页面预填数据载体（sessionStorage）
 *
 * 库存预警「已选」→ 请购单：库存预警页写入已选商品，请购单页面打开/激活时读取并回填，
 * 读取后立即清除，避免返回列表后再次进入时重复回填。
 */
const PURCHASE_APPLY_KEY = 'jsh.purchaseApply.prefill'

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
