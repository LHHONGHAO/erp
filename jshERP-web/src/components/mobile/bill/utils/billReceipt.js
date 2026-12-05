import moment from 'moment'
import { extractRetailSaleValues, extractReceiptRows } from '@/views/material/labelPrint/utils/retailSaleFormFields'
import { saveLabelEditSnapshot } from '@/views/material/labelPrint/utils/labelEditSnapshot'

/**
 * 结算成功：写入小票快照（receipt 类型，80mm 纸宽）
 * 页面仅负责随后打开标准小票弹层。
 */
export function saveReceiptSnapshot (source) {
  const depot = (source.depotList || []).find(function (item) {
    return String(item.id) === String(source.billForm.depotId)
  }) || {}
  // 数量为 0 的商品行不出现在小票上
  const cartList = (source.cartList || []).filter(function (item) {
    return (item.operNumber - 0) > 0
  })
  const goodsAmount = source.cartTotal - 0
  const amountTotal = source.settleDisplay - 0
  const values = extractRetailSaleValues({
    number: source.number,
    date: moment().format('YYYY-MM-DD HH:mm'),
    memberName: source.selectedPartner ? (source.selectedPartner.supplier || source.selectedPartner.contacts || '') : '',
    depotName: depot.name || '',
    payType: source.billForm.payType,
    qtyTotal: source.cartCount,
    goodsAmount: goodsAmount.toFixed(2),
    discount: source.discountDisplay + (source.discountUnit || '折'),
    discountAmount: Math.max(0, goodsAmount - amountTotal).toFixed(2),
    amountTotal: amountTotal.toFixed(2),
    items: cartList
  })
  const rows = extractReceiptRows(cartList, {
    specLines: source.cartSpecLines,
    settle: source.lineSettle
  })
  saveLabelEditSnapshot({
    type: 'receipt',
    number: source.number || '',
    values: values,
    rows: rows
  })
}
