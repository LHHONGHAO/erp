/**
 * 商品规格块规则（小票 / 标签编辑、打印预览共用）
 *
 * 一个规格块 = 1 个规格名 + N 个规格值，例如：
 *   规格 = 花色：被套 床单 枕套
 *   → [{ name: '花色', values: ['被套', '床单', '枕套'] }]
 *
 * 数据形态：
 * 1. 优先取 spec1 / spec2 / spec3，为空时取合并字段 spec；
 * 2. 字段内容按换行、全角空格拆成段；
 * 3. 段内形如「名称：值」时开启新的规格块，值内用 、，,/／| 连接时拆成多个规格值；
 * 4. 后续不带名称的段（如 床单、枕套）追加到当前规格块；
 * 5. 没有规格名时，值单独成块（name 为空）。
 *
 * 元素 key：
 *   规格名 item{行}_specname{块}
 *   规格值 item{行}_specvalue{块}（第一个值，兼容旧模板）
 *          item{行}_specvalue{块}_{值}（第二个及之后的值）
 */

const SPEC_NAME_RE = /^item(\d+)_specname(\d+)$/
const SPEC_VALUE_RE = /^item(\d+)_specvalue(\d+)(?:_(\d+))?$/
const SPEC_NAME_TEXT_RE = /^([^：:]+)[：:]\s*(.*)$/
const VALUE_SEPARATOR_RE = /[、,，／/|]/

/** 属性值只取首值：多值以分隔符连接时取第一段 */
function firstSpecValue(value) {
  const text = value == null ? '' : String(value).trim()
  if (!text) return ''
  return text.split(VALUE_SEPARATOR_RE)[0].trim()
}
// 尺寸表达式：数字 × 数字，乘号支持 * x X ×，可带 cm/mm/m/厘米/毫米/米
const SIZE_TAIL_RE = /[\s]*\d+(?:\.\d+)?\s*[*xX×]\s*\d+(?:\.\d+)?\s*(?:cm|mm|m|厘米|毫米|米)?$/i
const SIZE_ONLY_RE = /^\d+(?:\.\d+)?\s*[*xX×]\s*\d+(?:\.\d+)?\s*(?:cm|mm|m|厘米|毫米|米)?$/i

/** 规格名元素 key */
export function specNameKey(rowNo, blockNo, categoryId, blockIdentity) {
  if (categoryId != null && categoryId !== '') {
    const identity = blockIdentity == null ? '' : '_n' + encodeURIComponent(String(blockIdentity))
    return 'item' + rowNo + '_specname_c' + encodeURIComponent(String(categoryId)) + '_b' + blockNo + identity
  }
  return 'item' + rowNo + '_specname' + blockNo
}

/** 规格值元素 key（第一个值不带序号后缀，兼容已保存的模板） */
export function specValueKey(rowNo, blockNo, valueNo, categoryId, blockIdentity, valueIdentity) {
  const no = valueNo || 1
  if (categoryId != null && categoryId !== '') {
    const blockPart = blockIdentity == null ? '' : '_n' + encodeURIComponent(String(blockIdentity))
    const valuePart = valueIdentity == null ? '' : '_i' + encodeURIComponent(String(valueIdentity))
    return 'item' + rowNo + '_specvalue_c' + encodeURIComponent(String(categoryId)) + '_b' + blockNo + blockPart + '_v' + no + valuePart
  }
  return no > 1
    ? 'item' + rowNo + '_specvalue' + blockNo + '_' + no
    : 'item' + rowNo + '_specvalue' + blockNo
}

/** 解析规格元素 key，非规格元素返回 null */
export function parseSpecItemKey(key) {
  const text = key == null ? '' : String(key)
  let matched = /^item(\d+)_specname_c(.+)_b(\d+?)(?:_n(.*))?$/.exec(text)
  if (matched) {
    return { kind: 'name', rowNo: Number(matched[1]), categoryId: decodeURIComponent(matched[2]), blockNo: Number(matched[3]), blockIdentity: matched[4] ? decodeURIComponent(matched[4]) : null, valueNo: 0 }
  }
  matched = /^item(\d+)_specvalue_c(.+)_b(\d+?)(?:_n(.*?))?_v(\d+)(?:_i(.*))?$/.exec(text)
  if (matched) {
    return { kind: 'value', rowNo: Number(matched[1]), categoryId: decodeURIComponent(matched[2]), blockNo: Number(matched[3]), blockIdentity: matched[4] ? decodeURIComponent(matched[4]) : null, valueNo: Number(matched[5]), valueIdentity: matched[6] ? decodeURIComponent(matched[6]) : null }
  }
  matched = SPEC_NAME_RE.exec(text)
  if (matched) {
    return {
      kind: 'name',
      rowNo: Number(matched[1]),
      blockNo: Number(matched[2]),
      valueNo: 0
    }
  }
  matched = SPEC_VALUE_RE.exec(text)
  if (matched) {
    return {
      kind: 'value',
      rowNo: Number(matched[1]),
      blockNo: Number(matched[2]),
      valueNo: Number(matched[3] || 1)
    }
  }
  return null
}

export function isSpecNameKey(key) {
  const parsed = parseSpecItemKey(key)
  return !!parsed && parsed.kind === 'name'
}

export function isSpecItemKey(key) {
  return !!parseSpecItemKey(key)
}

/** 商品行 → 规格段列表 */
function splitSpecSegments(row) {
  if (!row) return []
  const raw = []
  ;['spec1', 'spec2', 'spec3'].forEach(function(field) {
    const value = row[field] == null ? '' : String(row[field]).trim()
    if (value) raw.push(value)
  })
  if (!raw.length) {
    const spec = row.spec == null ? '' : String(row.spec).trim()
    if (spec) raw.push(spec)
  }
  const segments = []
  raw.forEach(function(text) {
    // 半角/全角空格、换行都视为分段：花色：被套 床单 枕套 → 名称 + 两个无名称的追加值
    String(text).split(/[\s　]+/).forEach(function(part) {
      const value = part.trim()
      if (value) segments.push(value)
    })
  })
  return segments
}

/**
 * 去掉规格文本末尾的尺寸描述（只服务编辑态，打印仍用原值）
 *   被套 200*230cm / 床单245*250 / 枕套 48×74cm / 被套 200x230CM → 被套 / 床单 / 枕套
 * 纯尺寸段（如 200*230cm）返回空串，由调用方丢弃。
 */
function stripSpecSize(text) {
  const value = text == null ? '' : String(text).trim()
  if (!value) return ''
  if (SIZE_ONLY_RE.test(value)) return ''
  return value.replace(SIZE_TAIL_RE, '').trim()
}

/** 规格块结构归一化：[{ name, values: [] }]，过滤空值；规格名已移除，仅套餐标记保留名称 */
export function normalizeSpecBlocks(blocks) {
  const list = Array.isArray(blocks) ? blocks : []
  return list.map(function(block) {
    // 规格名已从业务移除：普通规格块名称一律为空，仅套餐组合串（规格N）保留名称
    const combo = !!(block && (block.combo === true || isComboSpecName(block.name)))
    const name = combo && block.name != null ? String(block.name).replace(/：$/, '').trim() : ''
    const values = (block && Array.isArray(block.values) ? block.values : [])
      .map(function(value) { return value == null ? '' : String(value).trim() })
    const normalized = { name: name, values: values.filter(function(value) { return value !== '' }) }
    if (block && block.categoryId != null) normalized.categoryId = String(block.categoryId)
    if (block && block.categoryName) normalized.categoryName = String(block.categoryName)
    if (block && Array.isArray(block.categoryMemberIds)) normalized.categoryMemberIds = block.categoryMemberIds.map(function(id) { return String(id) })
    if (block && block.blockNo != null) normalized.blockNo = Number(block.blockNo)
    if (block && Array.isArray(block.sourceValues)) normalized.sourceValues = block.sourceValues.map(function(value) { return String(value == null ? '' : value) })
    if (combo) normalized.combo = true
    return normalized
  }).filter(function(block) { return block.values.length > 0 || block.combo === true })
}

/**
 * 编辑页重复属性折叠
 *
 * 会按单据条数重复出现的属性（如商品明细），编辑页只保留第一组用于排版；
 * 打印时再按打印规则展开全部行。
 *
 * @param {Array} rows 明细行
 * @param {Function} [hasValue] 判断行是否有内容
 * @returns {Array} 最多一行的数组
 */
export function firstRowForEdit(rows, hasValue) {
  const list = Array.isArray(rows) ? rows : []
  const valid = typeof hasValue === 'function' ? list.filter(hasValue) : list
  return valid.length ? [valid[0]] : []
}

/**
 * 商品行 → 规格块列表
 *
 * @param {Object} row 商品行
 * @param {Object} [options] { stripSize: true } 仅编辑态使用：去掉尺寸描述，只留属性名
 */
export function parseGoodsSpecBlocks(row, options) {
  const stripSize = !!(options && options.stripSize)
  const blocks = []
  splitSpecSegments(row).forEach(function(text) {
    const segment = stripSize ? stripSpecSize(text) : text
    // 编辑态：纯尺寸段（200*230cm 等）不进入规格块
    if (!segment) return
    const matched = SPEC_NAME_TEXT_RE.exec(segment)
    if (matched) {
      const name = matched[1].trim()
      const rawText = String(matched[2] || '').trim()
      // 套餐组合串（规格N）保留完整内容；普通属性只取第一个值
      const valueText = isComboSpecName(name) ? rawText : firstSpecValue(rawText)
      if (!valueText) return
      const last = blocks[blocks.length - 1]
      if (last && last.name === name) {
        // 同名属性只保留首值，不再追加后续值
        return
      }
      blocks.push({ name: name, values: [valueText] })
      return
    }
    const last = blocks[blocks.length - 1]
    if (last) {
      // 无属性名的后续段属于同一属性的更多值，按标准只保留首值
      return
    }
    const firstValue = firstSpecValue(segment)
    if (firstValue) blocks.push({ name: '', values: [firstValue] })
  })
  return blocks
}

/**
 * SKU 规格 JSON（sku.spec_json）→ 规格块
 *
 * 两种形态都支持：
 * 1. [{ name: '花色', value: '浅灰' }, { name: '尺寸', value: '200x230cm' }]
 * 2. [{ attributeName: '花色', childNames: ['颜色'], subValues: { 颜色: '浅灰' } }]
 */
function specBlocksFromJson(source) {
  let list = source
  if (typeof list === 'string') {
    try {
      list = JSON.parse(list)
    } catch (e) {
      return []
    }
  }
  if (!Array.isArray(list)) return []
  const blocks = []
  list.forEach(function(item) {
    if (!item || typeof item !== 'object') return
    // 规格唯一标识：与保存落库的 sku_spec.spec_name 一致，只认 specKey / specName
    const specKey = String(item.specKey || item.specName || '').trim()
    const childNames = Array.isArray(item.childNames) ? item.childNames : []
    const subValues = item.subValues || {}
    if (childNames.length) {
      childNames.forEach(function(child) {
        const name = String(child == null ? '' : child).trim()
        const value = subValues[child]
        const text = firstSpecValue(value)
        if (name && text) blocks.push({ specKey: specKey, name: name, values: [text] })
      })
      return
    }
    // 普通规格：规格值无名称，仅套餐组合串保留「规格N」标记
    const name = String(item.specName || '').trim()
    const value = item.value != null ? item.value : item.valueText
    const text = value == null ? '' : String(value).trim()
    if (!text) return
    const block = {
      specKey: specKey,
      name: name,
      // 套餐组合串（规格N）保留完整内容；普通属性只取第一个值
      values: [(isComboSpecName(name) || item.combo) ? text : firstSpecValue(text)]
    }
    // 套餐标记（规格名移除后用于识别套餐组合串，不参与规格名展示）
    if (item.combo) block.combo = true
    blocks.push(block)
  })
  return blocks
}

/**
 * 商品行 → 规格块（打印取值专用）
 *
 * 优先使用 SKU 的结构化规格数据（sku.spec_json / specValues），
 * 没有时才退回规格显示文本，避免「行里只有文本、文本为空就取不到规格」。
 */
export function specBlocksFromRow(row) {
  if (!row) return []
  const raw = row.raw || null
  // 商品流里 raw 有时还嵌一层原始行数据
  const holder = (raw && raw.raw) || raw
  const sources = [
    row.specJson,
    holder && holder.specJson,
    holder && holder.spec_json,
    holder && holder.specValues
  ]
  for (let i = 0; i < sources.length; i++) {
    const blocks = specBlocksFromJson(sources[i])
    if (blocks.length) return blocks
  }
  return parseGoodsSpecBlocks(row)
}

/** 套餐组合规格名：规格1、规格2…（套餐保存约定） */
const COMBO_SPEC_NAME_RE = /^规格([0-9]+)$/

/** 规格名是否为套餐组合规格 */
export function isComboSpecName(name) {
  return COMBO_SPEC_NAME_RE.test(String(name == null ? '' : name).trim())
}

/**
 * 规格块是否为套餐组合规格：非空且全部为「规格1/规格2…」
 * 套餐商品按组合顺序把每个商品的组合串（商品名（规格值/规格值））保存为规格N，
 * 打印时直接按顺序输出组合串，不套用品类规格映射。
 */
export function isComboSpecBlocks(blocks) {
  const list = Array.isArray(blocks) ? blocks : []
  if (!list.length) return false
  return list.every(function(block) {
    return !!block && (block.combo === true || isComboSpecName(block.name))
  })
}

/** 套餐组合串列表：有规格序号时按序号排序，否则保持原有顺序 */
export function comboSpecValuesFromBlocks(blocks) {
  const list = (Array.isArray(blocks) ? blocks : [])
    .filter(function(block) { return !!block && (block.combo === true || isComboSpecName(block.name)) })
  if (list.some(function(block) { return isComboSpecName(block.name) })) {
    list.sort(function(a, b) {
      return comboSpecNo(a.name) - comboSpecNo(b.name)
    })
  }
  return list
    .reduce(function(list, block) {
      ;(block.values || []).forEach(function(value) {
        const text = value == null ? '' : String(value).trim()
        if (text) list.push(text)
      })
      return list
    }, [])
}

/** 套餐组合串文本：每个组合商品一行（商品名（属性1首值/属性2首值）） */
export function comboSpecTextFromBlocks(blocks) {
  return comboSpecValuesFromBlocks(blocks).join('\n')
}

/** 规格序号：规格1 → 1 */
function comboSpecNo(name) {
  const matched = COMBO_SPEC_NAME_RE.exec(String(name == null ? '' : name).trim())
  return matched ? Number(matched[1]) : 0
}

/**
 * 去掉规格块内的尺寸描述（编辑态回填规则）
 *
 * 模板只保存属性名 / 属性值名，尺寸属于单据业务描述，不进入编辑数据。
 */
function stripSpecBlockSizes(blocks) {
  return normalizeSpecBlocks(blocks).map(function(block) {
    const item = {
      name: block.name,
      values: block.values.map(stripSpecSize).filter(function(value) { return value !== '' })
    }
    if (block.categoryId != null) item.categoryId = block.categoryId
    if (block.categoryName) item.categoryName = block.categoryName
    if (block.categoryMemberIds) item.categoryMemberIds = block.categoryMemberIds.slice()
    if (block.blockNo != null) item.blockNo = block.blockNo
    if (block.sourceValues) item.sourceValues = block.sourceValues.slice()
    if (block.combo) item.combo = true
    return item
  }).filter(function(block) { return block.values.length > 0 || block.combo === true })
}

/**
 * 商品品类设置的规格配置 → 规格块
 *
 * 品类保存的 specConfig 为 [{ name, enableImage, childNames }]（兼容 JSON 字符串），
 * 规格块只取规格名与规格值名，编辑态不关心图片开关。
 */
export function buildSpecBlocksFromCategory(specConfig) {
  let config = specConfig
  if (typeof config === 'string') {
    try {
      config = JSON.parse(config)
    } catch (e) {
      config = null
    }
  }
  if (!Array.isArray(config)) return []
  const blocks = []
  config.forEach(function(item) {
    let childNames = []
    if (typeof item === 'string') {
      childNames = [item]
    } else if (item && typeof item === 'object') {
      childNames = Array.isArray(item.childNames) ? item.childNames : []
    }
    const values = childNames.map(function(value) {
      return String(value == null ? '' : value).trim()
    }).filter(function(value) { return value !== '' })
    if (!values.length) return
    // 规格名已移除：规格块只保留位置与值，不再生成任何名称
    blocks.push({ name: '', values: values })
  })
  return blocks
}

/**
 * 模板编辑页数据回填规则（编辑态专用，打印不调用）
 *
 * 1. 已保存且非通用占位的 specBlocks 是模板结构，保留用户编辑过的规格名/子属性名；
 * 2. 无已保存规格块，或只有“规格值1/规格值”一类旧占位时，以商品品类 specConfig 初始化；
 * 3. 品类无配置时保留有效的模板规格块；不从单据行的实际规格值推导编辑属性；
 * 4. 尺寸等商品业务值不进入编辑模板。
 *
 * 编辑页只编辑模板结构，不回填单据业务值；打印时仍按真实单据值展开。
 *
 * @param {Array} savedBlocks 模板保存的规格块
 * @param {Array} [categoryBlocks] 商品品类设置的规格块
 * @returns {Array} [{ name, values: [] }]
 */
export function resolveEditSpecBlocks(savedBlocks, categoryBlocks) {
  const saved = stripSpecBlockSizes(savedBlocks)
  const category = normalizeSpecBlocks(categoryBlocks)
  const isGeneric = function(text) {
    return /^(?:规格(?:值)?\s*\d*|规格)$/i.test(String(text || '').trim())
  }
  const onlyGenericPlaceholders = saved.length > 0 && saved.every(function(block) {
    return isGeneric(block.name) && block.values.every(isGeneric)
  })
  if (saved.length && !onlyGenericPlaceholders) return saved
  if (category.length) return category
  return saved
}
