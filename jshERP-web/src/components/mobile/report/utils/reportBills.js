import { groupBillGoodsRows } from '@/views/material/utils/materialDisplay'
import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'

/**
 * 标准报表数据装配：单据明细行 → 商品卡片行
 * 套餐子件合并为一张卡片，规格只保留属性首值，卡片不显示价格。
 */
export function buildReportGoods(items) {
  const goods = groupBillGoodsRows(items)
  goods.forEach(good => {
    const cardOptions = {
      name: good.name,
      specLines: (good.specJson && good.specJson.length) ? good.specJson : good.specLines,
      price: ''
    }
    if (good.imgUrl) cardOptions.image = good.imgUrl
    good.card = buildGoodsCardModel(good, cardOptions)
  })
  return goods
}

function toNumber(value) {
  return Number(value) || 0
}

/**
 * 标准报表分组：按单据键把明细行聚合成单据卡片数据
 * @param {Array} rows 明细行（需带单据头字段）
 * @param {Object} [options] { groupKey: 字段名或 (row)=>键 }
 */
export function groupReportBills(rows, options) {
  const opt = options || {}
  const groupKey = opt.groupKey || 'number'
  const map = new Map()
  ;(rows || []).forEach(row => {
    if (!row) return
    const key = typeof groupKey === 'function' ? groupKey(row) : row[groupKey]
    let bill = map.get(key)
    if (!bill) {
      bill = {
        key: key,
        billId: row.billId,
        number: row.number,
        status: row.status,
        operTime: row.operTime,
        userName: row.userName,
        customerName: row.customerName,
        organId: row.organId,
        organName: row.organName,
        partnerName: row.partnerName || row.organName || row.customerName || '',
        linkApply: row.linkApply,
        items: []
      }
      map.set(key, bill)
    }
    bill.items.push(row)
  })
  const bills = Array.from(map.values())
  bills.forEach(bill => {
    bill.goods = buildReportGoods(bill.items)
    bill.qty = bill.goods.reduce((sum, good) => sum + toNumber(good.qty), 0)
    bill.finishQty = bill.items.reduce((sum, item) => sum + toNumber(item.finishNumber), 0)
    bill.pendingQty = bill.items.reduce((sum, item) => {
      return sum + Math.max(0, toNumber(item.operNumber) - toNumber(item.finishNumber))
    }, 0)
  })
  return bills
}
