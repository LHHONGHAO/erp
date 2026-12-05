/**
 * 商品属性统一获取模块（唯一入口）
 *
 * 所有业务需要的商品属性（图片、名称、规格、SKU 标识、价格、库存、单位）
 * 都必须经过 getGoodsAttributes 获取，业务层不再各自解析接口字段。
 *
 * 统一输出格式：
 * {
 *   goodsId, skuId, categoryId, skuCode,
 *   name,
 *   image,                         // 已补全的图片地址
 *   thumb,                         // 已补全的缩略图地址
 *   attributes: [{ name, values }], // 结构化规格属性，按属性逐条
 *   specBlocks,                     // 原始规格块（打印按规格名/序号取值的底层数据）
 *   specText,                       // 由 attributes 拼出的文本（兼容旧逻辑）
 *   specValuesText,                 // 规格值合并文本（标签打印「规格值」）
 *   price, stock, unit,
 *   raw                             // 原始行
 * }
 */
import { getRowImgUrl, getSkuImgUrl, getSkuThumbUrl, getSpecDisplay } from '@/views/material/utils/materialDisplay'
import { specBlocksFromRow } from '@/views/material/labelPrint/utils/goodsSpecBlocks'
import { billRowName, firstSpecValue, parseSpecLinesFromText } from '@/views/material/utils/goodsCardStandard'

/** 依次向上展开 row / row.raw / row.raw.raw，兼容商品流与购物车数据 */
function rowCandidates(row) {
  const list = []
  let current = row
  let depth = 0
  while (current && depth < 3) {
    list.push(current)
    current = current.raw
    depth++
  }
  return list
}

/** 取第一个有值的字段（0 视为有值，空串/null/undefined 跳过） */
function firstField(record, fields) {
  if (!record) return undefined
  for (let i = 0; i < fields.length; i++) {
    const value = record[fields[i]]
    if (value !== undefined && value !== null && value !== '') return value
  }
  return undefined
}

/** 沿 raw 链取第一个有值的字段 */
function pickField(row, fields) {
  const list = rowCandidates(row)
  for (let i = 0; i < list.length; i++) {
    const value = firstField(list[i], fields)
    if (value !== undefined) return value
  }
  return undefined
}

/** 沿 raw 链取第一个非空规格显示文本 */
function pickSpecText(row) {
  const list = rowCandidates(row)
  for (let i = 0; i < list.length; i++) {
    const text = getSpecDisplay(list[i])
    if (text) return text
  }
  return pickField(row, ['spec', 'specSummary', 'spec_summary', 'mstandard', 'MStandard']) || ''
}

/** 规格文本 → 属性数组（; / 换行分隔，每个属性取首值） */
function attributesFromText(text) {
  let normalized = String(text || '').trim()
  if (!normalized) return []
  if (normalized.indexOf('\n') === -1 && /[;；]/.test(normalized)) {
    normalized = normalized.replace(/[;；]/g, '\n')
  }
  const lines = parseSpecLinesFromText(normalized, 0)
  if (lines.length) {
    return lines.map(function(line) {
      return { specKey: '', name: line.label || '', values: [line.value] }
    }).filter(function(item) { return !!item.values[0] })
  }
  return [{ specKey: '', name: '规格', values: [firstSpecValue(normalized)] }]
}

/** 规格块 → 属性数组（每个属性只取首值，套餐组合串保留完整内容） */
function attributesFromBlocks(blocks) {
  return (blocks || []).map(function(block) {
    const name = (block && block.name) || ''
    const values = ((block && block.values) || []).map(function(value) {
      return value == null ? '' : String(value).trim()
    }).filter(function(value) { return !!value })
    // specKey/name 是规格唯一标识，仅用于业务匹配；界面展示只取 values
    return { specKey: (block && block.specKey) || '', name: name, values: values }
  }).filter(function(item) { return item.values.length > 0 })
}

/** 外部已整理好的规格行 → 属性数组 */
function attributesFromSpecLines(specLines) {
  if (!Array.isArray(specLines)) return []
  const result = []
  specLines.forEach(function(line) {
    if (typeof line === 'string') {
      const parsed = parseSpecLinesFromText(line, 0)
      parsed.forEach(function(item) {
        result.push({ specKey: '', name: item.label || '', values: [item.value] })
      })
      return
    }
    if (!line) return
    const name = line.label || line.name || ''
    const rawValue = line.value == null ? '' : String(line.value).trim()
    if (!rawValue) return
    // 套餐组合规格「规格N」保留完整组合串，普通属性只取首值
    const value = /^规格\d+$/.test(name) ? rawValue : firstSpecValue(rawValue)
    if (value) result.push({ specKey: line.specKey || '', name: name, values: [value] })
  })
  return result
}

/** 图片地址：完整地址直接使用，相对路径统一补全 */
function resolveImage(value) {
  if (!value) return ''
  const path = String(value).trim()
  if (!path) return ''
  if (/^(https?:|blob:|data:|\/\/)/i.test(path)) return path
  return getSkuImgUrl(path)
}

/** 图片地址：沿 raw 链取第一张可解析的图片 */
function pickImage(row) {
  const list = rowCandidates(row)
  for (let i = 0; i < list.length; i++) {
    // 优先直接字段，兼容 blob/data 预览地址
    const direct = firstField(list[i], ['imgUrl', 'imageUrl', 'image_url', 'img_url', 'imgName', 'img_name'])
    if (direct) return resolveImage(direct)
    // 旧规格值结构中的规格图
    const url = getRowImgUrl(list[i])
    if (url) return url
  }
  return ''
}

/**
 * 获取统一商品属性
 * @param {Object} row 任意接口行/购物车行/商品流条目
 * @param {Object} [options] 业务覆盖项：name/image/price/stock/unit/skuId/goodsId/categoryId/skuCode
 *                           attributes 直接指定属性；specLines 指定已整理规格行
 */
export function getGoodsAttributes(row, options) {
  const opt = options || {}
  // 规格块是其他派生数据（属性、规格文本）的唯一底层来源
  const specBlocks = specBlocksFromRow(row)
  const attributes = opt.attributes
    ? attributesFromBlocks(opt.attributes)
    : (opt.specLines ? attributesFromSpecLines(opt.specLines) : (function() {
      const blocks = attributesFromBlocks(specBlocks)
      return blocks.length ? blocks : attributesFromText(pickSpecText(row))
    })())

  const name = opt.name != null ? opt.name : billRowName(row)
  const image = opt.image != null ? resolveImage(opt.image) : pickImage(row)
  // 展示文本只拼接规格值；规格名/标识仅在 attributes 里供业务匹配
  const specText = attributes.map(function(item) {
    return item.values.join('/')
  }).join('\n')

  return {
    goodsId: opt.goodsId !== undefined ? opt.goodsId : pickField(row, ['goodsId', 'materialId', 'material_id', 'mId', 'mid', 'id']),
    skuId: opt.skuId !== undefined ? opt.skuId : pickField(row, ['skuId', 'sku_id', 'meId', 'me_id', 'materialExtendId']),
    categoryId: opt.categoryId !== undefined ? opt.categoryId : pickField(row, ['categoryId', 'category_id']),
    skuCode: opt.skuCode !== undefined ? opt.skuCode : pickField(row, ['skuCode', 'sku_code', 'code']),
    name: name,
    image: image,
    thumb: image ? getSkuThumbUrl(image) : '',
    attributes: attributes,
    specBlocks: specBlocks,
    specText: specText,
    // 规格值合并文本（标签打印「规格值」属性用，兼容旧的 getSpecValueMerged）
    specValuesText: attributes.map(function(item) {
      return item.values.join('/')
    }).join('/'),
    price: opt.price !== undefined
      ? opt.price
      : pickField(row, ['commodityDecimal', 'commodity_decimal', 'price', 'retailPrice', 'wholesaleDecimal', 'unitPrice']),
    stock: opt.stock !== undefined ? opt.stock : pickField(row, ['stock', 'currentNumber', 'current_number', 'currentStock', 'current_stock']),
    unit: opt.unit !== undefined ? opt.unit : pickField(row, ['unit', 'commodityUnit', 'materialUnit', 'unit_name', 'unitName']),
    raw: row
  }
}
