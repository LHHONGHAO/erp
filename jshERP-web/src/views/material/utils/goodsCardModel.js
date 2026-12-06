/**
 * 商品卡片数据装配模块
 *
 * 职责：调用商品属性统一获取模块，按商品卡片需要组合图片、名称、规格、价格、信息行，
 * 输出给 MobileProductCard 直接渲染。卡片组件不再解析任何业务字段。
 */
import { getGoodsAttributes } from '@/views/material/utils/goodsAttributes'
import { parseSpecLinesFromText, firstSpecValue } from '@/views/material/utils/goodsCardStandard'

/** 规格行统一成 [{ label, value }]，套餐组合串保留完整内容 */
function normalizeSpecLines(specLines) {
  const result = []
  ;(specLines || []).forEach(function(line) {
    if (typeof line === 'string') {
      parseSpecLinesFromText(line, 0).forEach(function(item) {
        result.push({ label: item.label || '', value: item.value })
      })
      return
    }
    if (!line) return
    const label = line.label || line.name || ''
    const rawValue = line.value == null ? '' : String(line.value).trim()
    if (!rawValue) return
    const value = /^规格\d+$/.test(label) ? rawValue : firstSpecValue(rawValue)
    if (value) result.push({ label: label, value: value })
  })
  return result
}

/**
 * 组装商品卡片数据
 * @param {Object} row 任意商品行
 * @param {Object} [options]
 *   name/image/price/stock/unit/skuId/goodsId/categoryId/skuCode  属性覆盖
 *   specLines  已整理好的规格行（如销售报表套餐组合串）
 *   items      卡片信息行 [{ label, value }]
 */
export function buildGoodsCardModel(row, options) {
  const opt = options || {}
  const attributes = getGoodsAttributes(row, opt)

  let specLines
  if (opt.specLines && opt.specLines.length) {
    // 卡片规格只展示属性首值：统一丢弃规格名
    specLines = normalizeSpecLines(opt.specLines).map(function(line) {
      return { label: '', value: line.value }
    })
  } else {
    specLines = attributes.attributes.map(function(item) {
      const value = (item.values || [])[0] || ''
      // 界面只展示规格值；规格名/specKey 仅在 attributes 里作为业务标识使用
      return { label: '', value: value }
    }).filter(function(line) { return !!line.value })
  }

  const price = opt.price !== undefined ? opt.price : attributes.price

  return {
    imgUrl: attributes.image,
    thumbUrl: attributes.thumb,
    name: attributes.name,
    specLines: specLines,
    price: price == null ? '' : price,
    items: opt.items || [],
    // 下游业务需要时可直接复用统一属性，不再回读原始行
    goodsId: attributes.goodsId,
    skuId: attributes.skuId,
    categoryId: attributes.categoryId,
    skuCode: attributes.skuCode,
    stock: attributes.stock,
    unit: attributes.unit,
    attributes: attributes.attributes,
    raw: attributes.raw
  }
}
