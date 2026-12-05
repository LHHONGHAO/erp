import Vue from 'vue'
import { USER_INFO } from '@/store/mutation-types'
import { getAction, postAction } from '@/api/manage'

/**
 * 商品使用记录数据模型（按登录账号隔离）
 * 所有页面（地址识别、销售开单等）共用同一份记录与次数统计，避免各页面口径不一致。
 * 记录结构：{ key, name, spec, time, raw }
 */
const STORAGE_KEY = 'jsh.goodsUsage'
// 最多保留的记录条数，避免本地存储无限增长
const MAX_RECORDS = 500

/**
 * 当前账号标识：租户 + 用户。
 * 换号后必须读写各自的记录，否则会把上一个账号（可能是另一个账套）的商品带过来，
 * 其中的 skuCode 在当前账套并不存在，结算时会报「商品SKU码不存在」。
 */
function currentScope() {
  try {
    var info = Vue.ls.get(USER_INFO)
    if (info) {
      var tenant = info.tenantId === undefined || info.tenantId === null ? '' : info.tenantId
      var user = info.id !== undefined && info.id !== null ? info.id : (info.userId !== undefined && info.userId !== null ? info.userId : (info.username || info.loginName || ''))
      if (tenant !== '' || user !== '') return String(tenant) + '_' + String(user)
    }
  } catch (e) {
    /* 读取用户信息失败时使用公共作用域 */
  }
  return 'default'
}

function storageKey() {
  return STORAGE_KEY + '.' + currentScope()
}
// 业务页面加入购物车所需的商品字段，避免完整商品对象撑爆本地存储
const RAW_FIELDS = [
  'id', 'meId', 'name', 'standard', 'model', 'commodityDecimal', 'skuCode', 'sku',
  'barCode', 'mBarCode', 'depotId', 'unit', 'stock', 'currentStock', 'imgName',
  'attribute', 'specValues', 'specJson', 'specSummary', 'retailPrice', 'commodityUnit', 'categoryId'
]

function compactRaw(raw) {
  if (!raw) return null
  var out = {}
  RAW_FIELDS.forEach(function(field) {
    if (raw[field] !== undefined) out[field] = raw[field]
  })
  return out
}

function readRecords() {
  var records = null
  try {
    records = JSON.parse(Vue.ls.get(storageKey()) || 'null')
  } catch (e) {
    records = null
  }
  if (!Array.isArray(records)) {
    records = []
  }
  return records
}

function writeRecords(records) {
  try {
    Vue.ls.set(storageKey(), JSON.stringify(records.slice(-MAX_RECORDS)))
  } catch (e) {
    /* 本地存储不可用时忽略 */
  }
}

/**
 * 记录一次商品选择
 * @param {{key, name, spec, raw}} goods
 */
export function recordGoodsUsage(goods) {
  if (!goods || !goods.name) return
  var records = readRecords()
  records.push({
    key: goods.key || (goods.name + '_' + (goods.spec || '')),
    name: goods.name,
    spec: goods.spec || '',
    time: Date.now(),
    raw: compactRaw(goods.raw)
  })
  writeRecords(records)
  // 同步写入店铺共享记录（同店铺所有用户可见）；失败时仅保留本地记录
  try {
    var raw = goods.raw || {}
    if (!raw.meId) return
    postAction('/goodsUsage/record', {
      skuId: raw.meId,
      materialId: raw.id,
      name: goods.name,
      spec: goods.spec || '',
      snapshot: JSON.stringify(compactRaw(raw))
    }).catch(function () {})
  } catch (e) {
    /* 网络异常时忽略，本地记录仍然可用 */
  }
}

/**
 * 统计近 N 天选择次数最多的商品
 * @param {{days?: number, limit?: number, requireRaw?: boolean}} options
 * @returns {Array<{key, name, spec, count, last, raw}>}
 */
export function getRecentGoods(options) {
  var opts = options || {}
  var span = (opts.days || 7) * 24 * 60 * 60 * 1000
  var limit = opts.limit || 20
  var requireRaw = !!opts.requireRaw
  var now = Date.now()
  var map = {}

  readRecords().forEach(function(h) {
    if (!h || !h.name) return
    if (now - (h.time || 0) > span) return
    if (requireRaw && !h.raw) return
    var k = h.key || (h.name + '_' + (h.spec || ''))
    if (!map[k]) {
      map[k] = { key: k, name: h.name, spec: h.spec || '', count: 0, last: 0, raw: null }
    }
    map[k].count++
    map[k].last = Math.max(map[k].last, h.time || 0)
    if (h.raw) map[k].raw = h.raw
  })

  return Object.keys(map).map(function(k) {
    return map[k]
  }).sort(function(a, b) {
    return b.count - a.count || b.last - a.last
  }).slice(0, limit)
}

/** 接口行 → 最近常选记录（与本地记录同结构，raw 为选择时的商品快照） */
function mapServerRecent(row) {
  var raw = null
  if (row && row.snapshot) {
    try { raw = JSON.parse(row.snapshot) } catch (e) { raw = null }
  }
  var name = (row && row.name) || (raw && raw.name) || ''
  var spec = (row && row.spec) || ''
  // 快照缺失时用接口返回的当前商品属性重建，保证卡片仍能显示完整规格
  if (row) {
    var current = {
      skuId: row.skuId,
      imgName: row.imgName,
      specJson: row.specJson,
      specValues: row.specValues,
      specSummary: row.specSummary,
      skuCode: row.skuCode,
      categoryId: row.categoryId,
      unit: row.unit,
      price: row.price,
      stock: row.stock
    }
    var hasCurrent = Object.keys(current).some(function(field) {
      return current[field] !== undefined && current[field] !== null && current[field] !== ''
    })
    if (hasCurrent) {
      current.name = name
      raw = Object.assign({}, raw || {}, current)
    }
  }
  var key = raw && raw.id !== undefined && raw.id !== null
    ? String(raw.id) + '_' + (raw.meId || 0)
    : (name + '_' + spec)
  var time = 0
  if (row && row.lastPickTime) {
    var parsed = new Date(String(row.lastPickTime).replace(/-/g, '/')).getTime()
    if (!isNaN(parsed)) time = parsed
  }
  return {
    key: key,
    name: name,
    spec: spec,
    count: Number(row && row.count) || 0,
    last: time,
    raw: raw
  }
}

/**
 * 读取店铺共享的最近常选（同店铺所有用户、所有设备一致）；
 * 接口不可用时回退到本地记录，保证离线仍可用。
 * @param {{days?: number, limit?: number, requireRaw?: boolean}} options
 * @returns {Promise<{list: Array, fromServer: boolean}>}
 */
export function fetchRecentGoods(options) {
  var opts = options || {}
  var limit = opts.limit || 20
  return getAction('/goodsUsage/recent', { limit: limit }).then(function(res) {
    if (!res || res.code !== 200 || !res.data || !Array.isArray(res.data.rows)) {
      throw new Error('recent goods unavailable')
    }
    var list = res.data.rows.map(mapServerRecent).filter(function(item) {
      if (!item.name) return false
      if (opts.requireRaw && !item.raw) return false
      return true
    })
    return { list: list, fromServer: true }
  }).catch(function() {
    return { list: getRecentGoods(opts), fromServer: false }
  })
}

/** 服务端同步成功后清空本机缓存，避免清除后的旧数据再次回显 */
export function clearLocalGoodsUsage() {
  try {
    Vue.ls.remove(storageKey())
  } catch (e) {
    /* 本地存储不可用时忽略 */
  }
}
