import { getGoodsAttributes } from '@/views/material/utils/goodsAttributes'
import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'

/**
 * 标准商品流卡片数据适配模块（商品信息页 / 添加商品弹层 / 标签打印共用）
 *
 * 商品属性统一由 goodsAttributes 获取，卡片展示数据统一由 goodsCardModel 装配，
 * 本模块只负责把接口行转换成商品流条目和已选商品对象。
 */

/** 规格展示文本：异常兜底返回空串，调用方无需再包 try/catch */
export function specTextOf(record) {
  try {
    return getGoodsAttributes(record).specText || ''
  } catch (e) {
    return ''
  }
}

/** 卡片唯一键：SKU 主键（缺失时退回名称）+ 类目 */
export function goodsKeyOf(row) {
  const id = (row.id === 0 || row.id) ? row.id : row.name
  return String(id) + '_' + (row.meId || 0)
}

/** 标准信息行：库存 */
export function buildInfoItems(record) {
  return [
    { label: '库存', value: record.stock == null ? '-' : record.stock }
  ]
}

/**
 * 卡片高度：与缩略图保持一致固定 80px
 * 名称/花色/规格/价格四行在 80px 内均匀分布（名称顶边对齐图片顶边，价格底边对齐图片底边）
 */
export function cardHeightOf(item) {
  return 80
}

/** 接口行 → 已选商品标准对象（卡片点击回填 / 最近使用 / 初始选中共用同一结构） */
export function toStandardGoods(row) {
  const attributes = getGoodsAttributes(row)
  const values = attributes.attributes.map(function(item) {
    return (item.values || [])[0] || ''
  }).filter(function(value) { return !!value })
  return {
    key: goodsKeyOf(row),
    name: attributes.name,
    spec: attributes.specText,
    spec1: values[0] || '',
    spec2: values[1] || '',
    spec3: values[2] || '',
    // 商品类别：标签打印按类别匹配规格映射表
    categoryId: attributes.categoryId || '',
    // SKU 主键：标签打印按 SKU 读取规格明细
    skuId: attributes.skuId || '',
    imgUrl: attributes.image,
    specLines: attributes.attributes.map(function(item) {
      // 界面只展示规格值
      return { label: '', value: (item.values || [])[0] || '' }
    }).filter(function(line) { return !!line.value }),
    price: attributes.price == null ? '-' : attributes.price,
    stock: attributes.stock == null ? '-' : attributes.stock,
    unit: attributes.unit || '',
    raw: row
  }
}

/** 接口行 → 标准卡片数据（skuRowKey 作为虚拟列表唯一键）：card 由统一装配模块生成 */
export function toGoodsFeedItem(row) {
  const goods = toStandardGoods(row)
  const card = buildGoodsCardModel(row, {
    name: goods.name,
    image: goods.imgUrl,
    price: goods.price === '-' ? '' : goods.price,
    items: buildInfoItems(goods)
  })
  return {
    skuRowKey: goods.key,
    raw: row,
    name: goods.name,
    imgUrl: goods.imgUrl,
    specs: goods.specLines,
    items: buildInfoItems(goods),
    // 零售价：卡片名称行右侧显示
    price: goods.price,
    enableSerialNumber: row.enableSerialNumber,
    enableBatchNumber: row.enableBatchNumber,
    // 已选商品对象：加载时一次算好，点击回填不再二次换算
    goods: goods,
    // 卡片渲染数据：统一由商品卡片数据装配模块生成
    card: card
  }
}
