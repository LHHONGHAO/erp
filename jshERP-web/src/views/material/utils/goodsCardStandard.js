/**
 * 商品卡片 / 套餐规格标准模块（唯一定义，所有业务共用）
 *
 * 标准规则：
 * 1. 商品卡片规格每个属性只取第一个值；
 * 2. 套餐商品合并为一张卡片：名称=套餐名称、数量=套餐数量、规格=组合串；
 * 3. 套餐规格属性 = 「组合商品名（属性1首值/属性2首值）」完整字串；
 * 4. 标签预览 / 打印中，每个完整规格属性独占一行；
 * 5. 打印数据统一输出 specLines / specText / specJson，业务页面不再各写一份换算。
 */
import {
  specBlocksFromRow,
  isComboSpecBlocks,
  comboSpecValuesFromBlocks,
  comboSpecTextFromBlocks,
  isComboSpecName
} from '@/views/material/labelPrint/utils/goodsSpecBlocks'

export { isComboSpecName }

/** 属性值只取首值：多值以 / 等分隔时取第一段 */
export function firstSpecValue(value) {
  const text = value == null ? '' : String(value).trim()
  if (!text) return ''
  return text.split('/')[0].trim()
}

/** 套餐规格属性：组合商品名（属性1首值/属性2首值） */
export function buildComboSpecLine(name, values) {
  const title = name == null ? '' : String(name).trim()
  const list = (Array.isArray(values) ? values : [])
    .map(function(value) { return firstSpecValue(value) })
    .filter(function(value) { return !!value })
  return list.length ? title + '（' + list.join('/') + '）' : title
}

/**
 * 规格展示文本 → 规格行 [{ label, value }]
 * 普通属性只取首值；套餐「规格N」保留整条组合串
 */
export function parseSpecLinesFromText(specText, maxLines) {
  const limit = Number(maxLines) || 0
  const lines = []
  String(specText || '').split('\n').forEach(function(line) {
    if (limit && lines.length >= limit) return
    const text = line.trim()
    if (!text) return
    let label = ''
    let value = text
    const idx = text.search(/[：:]/)
    if (idx > -1) {
      label = text.slice(0, idx).trim()
      value = text.slice(idx + 1).trim()
    }
    if (!/^规格\d+$/.test(label)) value = firstSpecValue(value)
    if (!value) return
    lines.push({ label: label, value: value })
  })
  return lines
}

/** 单据行名称：兼容销售报表行(mname)、单据明细行(MName)、购物车(name) */
export function billRowName(row) {
  return (row && (row.mname || row.MName || row.name)) || ''
}

/** 单据行 SKU 规格数组（兼容 sku / specValues / specJson） */
function parseRowSpecArray(row) {
  const raw = row && (row.sku || row.specValues || row.specJson)
  if (!raw) return []
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return []
  }
}

/** 单据行各规格属性值（每个属性只取首值） */
function rowSpecValues(row) {
  const values = []
  parseRowSpecArray(row).forEach(function(item) {
    if (!item) return
    const childNames = item.childNames || []
    const subValues = item.subValues || {}
    if (childNames.length > 0) {
      childNames.forEach(function(name) {
        const value = subValues[name]
        if (value != null && String(value).trim() !== '') values.push(firstSpecValue(value))
      })
    } else {
      const value = item.valueText || item.value || ''
      if (value !== '') values.push(firstSpecValue(value))
    }
  })
  return values
}

/** 行规格块：优先结构化规格，其次 SKU JSON，最后规格文本 */
function rowSpecBlocks(row) {
  if (!row) return []
  let blocks = specBlocksFromRow(row)
  if (!blocks.length && row.sku) blocks = specBlocksFromRow({ specJson: row.sku })
  return blocks
}

/** 商品卡片规格行（字符串数组）：套餐=组合串，普通=属性首值逐行 */
export function buildGoodsCardSpecLines(row) {
  const blocks = rowSpecBlocks(row)
  if (isComboSpecBlocks(blocks)) return comboSpecValuesFromBlocks(blocks)
  if (blocks.length) {
    return blocks.map(function(block) {
      const value = (block.values || [])[0] || ''
      return block.name ? (block.name + '：' + value) : value
    }).filter(function(line) { return !!line })
  }
  // 没有结构化规格时退回规格展示文本（同样只取属性首值）
  const text = row && (row.specDisplay || row.specSummary || row.spec)
  return parseSpecLinesFromText(text).map(function(line) {
    return line.label ? (line.label + '：' + line.value) : line.value
  })
}

/** 商品卡片规格结构 [{ name, value }]，用于打印/标签按规格名匹配 */
export function buildGoodsCardSpecJson(row) {
  const blocks = rowSpecBlocks(row)
  if (isComboSpecBlocks(blocks)) return buildComboSpecJson(comboSpecValuesFromBlocks(blocks))
  if (blocks.length) {
    return blocks.map(function(block) {
      return { name: block.name || '', value: (block.values || [])[0] || '' }
    }).filter(function(item) { return !!item.name || !!item.value })
  }
  return buildGoodsCardSpecLines(row).map(function(line) {
    const idx = line.search(/[：:]/)
    return idx > -1
      ? { name: line.slice(0, idx).trim(), value: line.slice(idx + 1).trim() }
      : { name: '', value: line.trim() }
  })
}

/** 组合串列表 → 规格1/规格2… 结构化数据 */
export function buildComboSpecJson(lines) {
  return (lines || []).map(function(line, index) {
    return { name: '规格' + (index + 1), value: line }
  })
}

/** 套餐子件行 → 完整组合串列表（缺失时退回后端 comboSpec） */
export function buildComboSpecLines(rows) {
  const list = rows || []
  const lines = list.map(function(row) {
    const values = rowSpecValues(row)
    const name = billRowName(row)
    return values.length ? buildComboSpecLine(name, values) : name
  }).filter(function(line) { return !!line })
  if (lines.length) return lines
  const comboSpec = (list[0] || {}).comboSpec
  if (!comboSpec) return []
  return String(comboSpec).split(/[;；]/).map(function(value) { return value.trim() }).filter(Boolean)
}

/**
 * 单据明细 → 商品卡片行（销售报表、销售单卡片共用）
 *
 * 套餐子件按 comboGroup 合并为一张卡片：名称取套餐名称、规格取组合串（每行一条）、
 * 数量取套餐数量；普通商品一行一张卡片。返回顺序与明细一致。
 *
 * @param {Array} items 单据明细行
 * @param {Object} [options] { imageUrl(row) } 图片地址解析
 */
export function groupBillGoodsRows(items, options) {
  const imageUrl = (options && options.imageUrl) || function(row) {
    return (row && row.imgUrl) || ''
  }
  const result = []
  const comboMap = {}
  ;(items || []).forEach(function(row) {
    const group = row && row.comboGroup
    if (!group) {
      const operNumber = Number(row && row.operNumber) || 0
      const unitPrice = Number(row && row.unitPrice) || 0
      const realUnitPrice = Number(row && (row.realUnitPrice != null ? row.realUnitPrice : row.unitPrice)) || 0
      result.push({
        isCombo: false,
        name: billRowName(row),
        specLines: buildGoodsCardSpecLines(row),
        specJson: buildGoodsCardSpecJson(row),
        qty: operNumber,
        imgUrl: imageUrl(row),
        retailAmount: unitPrice * operNumber,
        amount: realUnitPrice * operNumber,
        rows: [row]
      })
      return
    }
    let combo = comboMap[group]
    if (!combo) {
      combo = { isCombo: true, comboGroup: group, rows: [] }
      comboMap[group] = combo
      result.push(combo)
    }
    combo.rows.push(row)
  })
  return result.map(function(goods) {
    if (!goods.isCombo) return goods
    const rows = goods.rows
    const first = rows[0] || {}
    let amount = 0
    let retailAmount = 0
    let childQty = 0
    rows.forEach(function(row) {
      const operNumber = Number(row.operNumber) || 0
      const unitPrice = Number(row.unitPrice) || 0
      const realUnitPrice = Number(row.realUnitPrice != null ? row.realUnitPrice : row.unitPrice) || 0
      amount += realUnitPrice * operNumber
      retailAmount += unitPrice * operNumber
      childQty += operNumber
    })
    const comboLines = buildComboSpecLines(rows)
    return {
      isCombo: true,
      comboGroup: goods.comboGroup,
      name: first.comboTitle || first.comboName || billRowName(first),
      specLines: comboLines,
      specJson: buildComboSpecJson(comboLines),
      // 套餐数量：组合内各子件相同，取第一条；缺失时退回子件数量之和
      qty: first.comboQty != null ? (Number(first.comboQty) || 0) : childQty,
      imgUrl: imageUrl(first),
      retailAmount: retailAmount,
      amount: amount,
      rows: rows
    }
  })
}

/** 商品卡片行 → 打印商品行（名称/数量/单价/金额/规格统一换算） */
export function buildPrintGoodsItems(cards) {
  return (cards || []).map(function(good) {
    const qty = Number(good.qty) || 0
    const retailAmount = Number(good.retailAmount) || 0
    const amount = Number(good.amount) || 0
    const first = (good.rows && good.rows[0]) || {}
    const specLines = (good.specLines || []).slice()
    return {
      name: good.name,
      operNumber: qty,
      unitPrice: qty ? retailAmount / qty : 0,
      allPrice: amount,
      settle: amount,
      categoryId: first.categoryId,
      specJson: good.specJson,
      specLines: specLines,
      specText: specLines.join('/')
    }
  })
}

/** 标签/打印规格文本：套餐每个完整规格属性一行，普通商品属性首值逐行 */
export function buildLabelSpecText(row) {
  const blocks = rowSpecBlocks(row)
  if (isComboSpecBlocks(blocks)) return comboSpecTextFromBlocks(blocks)
  return buildGoodsCardSpecLines(row).join('\n')
}
