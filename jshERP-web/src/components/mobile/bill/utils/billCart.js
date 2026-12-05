import { getGoodsAttributes } from '@/views/material/utils/goodsAttributes'

/**
 * 手机端单据商品行计算（销售开单/请购单等共用）
 * 只做纯计算，不依赖页面状态，便于页面与商品行组件复用。
 */

/** 本行合计：单价 × 数量（数量为 0 时本行合计为 0） */
export function lineTotal (item) {
  const price = (item.unitPrice - 0) || (item.commodityDecimal - 0) || 0
  const qty = item.operNumber - 0
  return price * qty
}

/** 本行结算金额：手工改写值优先，否则等于本行合计 */
export function lineSettle (item) {
  if (item.settlePrice === null || item.settlePrice === undefined || item.settlePrice === '') {
    return lineTotal(item)
  }
  return item.settlePrice - 0
}

export function lineSettleText (item) {
  return lineSettle(item).toFixed(2)
}

/** 本行折扣：结算金额 ÷ 本行合计，按 10 折制保留一位 */
export function lineDiscountText (item) {
  const total = lineTotal(item)
  if (!total) return '10.0'
  return (lineSettle(item) / total * 10).toFixed(1)
}

/** 卡片展示价：销售展示零售价，其它单据展示计价单价 */
export function cartPrice (item, priceField) {
  if (priceField === 'commodityDecimal' && item.retailPrice != null) return item.retailPrice
  return item.unitPrice != null ? item.unitPrice : '-'
}

/** 商品规格展示文本 */
export function cartSpec (item) {
  const spec = getGoodsAttributes(item).specText
  if (spec) return spec
  const parts = [item.standard, item.model].filter(function (v) { return v })
  return parts.join(' / ')
}

/** 规格展示文本 → 每个属性一行（值只取第一个） */
export function cartSpecLines (item) {
  const spec = cartSpec(item)
  const lines = []
  String(spec || '').split('\n').forEach(function (line) {
    const text = line.trim()
    if (!text) return
    let label = ''
    let value = text
    const idx = text.search(/[：:]/)
    if (idx > -1) {
      label = text.slice(0, idx).trim()
      value = text.slice(idx + 1).trim()
    }
    value = value.split('/')[0].trim()
    if (!value) return
    lines.push({ label: label, value: value })
  })
  return lines
}
