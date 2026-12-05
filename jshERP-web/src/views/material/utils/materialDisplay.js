/**
 * 商品信息展示工具（图片地址、规格显示）
 * 商品信息页、库存页、单据明细等所有引用商品字段的表格统一使用这里的方法，避免各处重复实现
 */

import { MATERIAL_COLUMNS } from '@/views/material/config/materialColumns'
import { specBlocksFromRow, isComboSpecBlocks, comboSpecValuesFromBlocks } from '@/views/material/labelPrint/utils/goodsSpecBlocks'
import { firstSpecValue, groupBillGoodsRows as groupBillGoodsRowsStandard } from '@/views/material/utils/goodsCardStandard'

/**
 * 拼接 SKU 图片完整地址
 * 说明：不使用 getFileAccessHttpUrl，因其会过滤含 '[' 等特殊字符的路径
 */
export function getSkuImgUrl(imgUrl) {
  if (!imgUrl) return ''
  // imgName 可能存储逗号分隔的多张图，展示统一取第一张
  const path = String(imgUrl).split(',')[0].trim()
  if (!path) return ''
  if (path.startsWith('http') || path.startsWith('//')) return path
  const base = (window._CONFIG && window._CONFIG['domianURL']) ? window._CONFIG['domianURL'] : ''
  // 后端图片预览接口为 /systemConfig/static/**，imgUrl 存储的是相对路径
  // 去掉可能的开头斜杠，保证函数可重复调用（缩略图会在此基础上再调用一次），
  // 否则会拼出 //systemConfig/... 被浏览器当成协议相对地址而加载失败
  const relPath = path.replace(/^\/+/, '')
  if (relPath.indexOf('systemConfig/static/') === -1) {
    return base + '/systemConfig/static/' + relPath
  }
  return base + '/' + relPath
}

/**
 * 拼接 SKU 缩略图地址
 * 说明：与 getSkuImgUrl 同源，仅把 /systemConfig/static/ 切到后端 mini 缩略图目录；
 * 商品卡片、单据明细、打印预览等所有缩略图统一走这里，避免各处手写路径。
 */
export function getSkuThumbUrl(imgUrl) {
  const url = getSkuImgUrl(imgUrl)
  if (!url) return ''
  if (url.indexOf('/systemConfig/static/mini/') > -1) return url
  return url.replace('/systemConfig/static/', '/systemConfig/static/mini/')
}

/**
 * 行图片地址：优先 extend.img_url（imgName），为空时从旧规格值结构中匹配规格图
 */
export function getRowImgUrl(record) {
  if (!record) return ''
  // 兼容各接口的图片字段命名，统一取第一张
  const candidates = [
    record.imgName,
    record.img_name,
    record.imageUrl,
    record.image_url,
    record.imgUrl,
    record.img_url
  ]
  const pic = candidates.find(value => typeof value === 'string' && value.trim())
  if (pic) return getSkuImgUrl(pic)
  if (record.attribute && record.specValues) {
    try {
      const attrObj = JSON.parse(record.attribute)
      const modules = attrObj.specModules || []
      const specVals = JSON.parse(record.specValues)
      for (let i = 0; i < specVals.length; i++) {
        const text = specVals[i].valueText
        for (let j = 0; j < modules.length; j++) {
          const values = modules[j].values || []
          for (let k = 0; k < values.length; k++) {
            if (values[k].text === text && values[k].image) {
              return getSkuImgUrl(values[k].image)
            }
          }
        }
      }
    } catch (e) { /* 旧数据格式异常时忽略 */ }
  }
  return ''
}

/**
 * 规格显示：每个子规格一行，格式「子规格名：子规格值」，多行左对齐
 * 例：颜色：蘑菇
 *     被套：220*230cm
 * 取值优先级：spec_values（含子规格明细）> sku.spec_json > sku.spec_summary
 */
export function getSpecDisplay(record) {
  if (!record) return ''
  // 1. spec_values 里保存了每个规格大类的子规格名与子规格值，可精确还原
  if (record.specValues) {
    try {
      const arr = JSON.parse(record.specValues)
      if (Array.isArray(arr) && arr.length > 0) {
        const lines = []
        arr.forEach(function(item) {
          const childNames = item.childNames || []
          const subValues = item.subValues || {}
          if (childNames.length > 0) {
            // 组合规格：每个子规格单独一行
            childNames.forEach(function(childName) {
              const value = subValues[childName]
              if (value != null && String(value).trim() !== '') {
                lines.push(childName + '：' + String(value).trim())
              }
            })
          } else {
            const value = item.valueText || item.value || ''
            if (value !== '') {
              lines.push(String(value))
            }
          }
        })
        if (lines.length > 0) return lines.join('\n')
      }
    } catch (e) { /* 解析失败继续走兜底 */ }
  }
  if (record.specJson) {
    try {
      const arr = JSON.parse(record.specJson)
      if (Array.isArray(arr) && arr.length > 0) {
        return arr.map(function(item) {
          return item.value || item.valueText || ''
        }).filter(function(t) { return t !== '' }).join('\n')
      }
    } catch (e) { /* 解析失败继续走兜底 */ }
  }
  if (record.specSummary) {
    return record.specSummary.split(';').filter(function(t) { return t !== '' }).join('\n')
  }
  return ''
}

/** 规格显示（每个属性只取首值），用于商品卡片、标签预览与打印 */
export function getFirstSpecDisplay(record) {
  const text = getSpecDisplay(record)
  if (!text) return ''
  return text.split('\n').map(function(line) {
    const value = String(line || '').trim()
    if (!value) return ''
    const idx = value.search(/[：:]/)
    if (idx === -1) return firstSpecValue(value)
    const label = value.slice(0, idx)
    return label + '：' + firstSpecValue(value.slice(idx + 1))
  }).filter(function(line) { return !!line }).join('\n')
}

/**
 * 套餐组合规格值列表（非套餐返回空数组）
 *
 * 套餐商品按组合顺序把每个商品的组合串（商品名（规格值/规格值））保存为规格1/规格2…，
 * 打印/单据取值时直接使用这些组合串，不再套用品类规格映射。
 */
export function getComboSpecValues(record) {
  const row = record || {}
  let blocks = specBlocksFromRow(row)
  // 单据明细行的 SKU 可能是 JSON 字符串
  if (!isComboSpecBlocks(blocks) && typeof row.sku === 'string' && row.sku.trim()) {
    blocks = specBlocksFromRow({ specJson: row.sku })
  }
  return isComboSpecBlocks(blocks) ? comboSpecValuesFromBlocks(blocks) : []
}

/** 打印/单据规格：套餐每个组合串独占一行，其它沿用首值规格显示 */
export function getPrintSpecDisplay(record) {
  const combo = getComboSpecValues(record)
  return combo.length ? combo.join('\n') : getFirstSpecDisplay(record)
}

/**
 * 单据明细 → 商品卡片行（标准模块实现，图片走本模块解析）
 */
export function groupBillGoodsRows(items) {
  return groupBillGoodsRowsStandard(items, { imageUrl: getRowImgUrl })
}

/**
 * 规格值合并为一列，用 / 分割，如 "蓝色/200*230/250*230"
 */
export function getSpecValueMerged(sku) {
  if (!sku || !sku.specValues) return ''
  try {
    const arr = JSON.parse(sku.specValues)
    if (!Array.isArray(arr)) return sku.specValues || ''
    return arr.map(function(item) { return item.valueText || item.value || '' }).filter(function(v) { return v !== '' }).join('/')
  } catch (e) {
    return sku.specValues || ''
  }
}

/**
 * 标签可选属性：商品信息表格的全部列（商品基础信息 + SKU 信息 + 库存）
 * 标签编辑页与打印标签预览页共用，保证两处属性、取值完全一致
 * 取值 SKU 优先、商品行其次；列值为空也保留，避免模板里的属性在打印页丢失
 * 末尾追加表格之外的旧属性键，兼容历史标签模板
 */
export function buildLabelAttrs(record, sku) {
  var row = record || {}
  var skuRow = sku || {}
  var list = []
  var exists = {}
  var resolve = function(field) {
    var skuVal = skuRow[field]
    if (skuVal != null && skuVal !== '') return skuVal
    return row[field]
  }
  MATERIAL_COLUMNS.forEach(function(col) {
    if (!col.field || col.field === 'action' || col.field === 'imgName' || exists[col.field]) return
    var value = col.field === 'specDisplay'
      ? getPrintSpecDisplay(Object.assign({}, row, skuRow))
      : resolve(col.field)
    exists[col.field] = true
    var group = (col.dimensions || []).indexOf('spu') > -1
      ? '商品基础属性'
      : ((col.dimensions || []).indexOf('sku') > -1 ? 'SKU属性' : '库存属性')
    list.push({ key: col.field, label: col.title, value: value == null ? '' : String(value), isCustom: false, group: group })
  })
  var legacy = [
    { key: 'standard', label: '规格型号', value: row.standard, group: '商品基础属性' },
    { key: 'model', label: '型号', value: row.model, group: '商品基础属性' },
    { key: 'color', label: '颜色', value: row.color, group: '商品基础属性' },
    { key: 'commodityUnit', label: '单位', value: row.commodityUnit, group: '商品基础属性' },
    { key: 'otherField1', label: '扩展1', value: row.otherField1, group: '商品基础属性' },
    { key: 'otherField2', label: '扩展2', value: row.otherField2, group: '商品基础属性' },
    { key: 'otherField3', label: '扩展3', value: row.otherField3, group: '商品基础属性' },
    { key: 'specValues', label: '规格值', value: skuRow.specValuesText, group: 'SKU属性' },
    { key: 'wholesaleDecimal', label: '销售价', value: skuRow.wholesaleDecimal, group: 'SKU属性' },
    { key: 'lowDecimal', label: '最低售价', value: skuRow.lowDecimal, group: 'SKU属性' }
  ]
  legacy.forEach(function(attr) {
    if (exists[attr.key]) return
    exists[attr.key] = true
    list.push({ key: attr.key, label: attr.label, value: attr.value == null ? '' : String(attr.value), isCustom: false, group: attr.group })
  })
  return list
}
