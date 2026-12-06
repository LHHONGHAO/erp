import moment from 'moment'

/**
 * 生成手机端单据提交 payload（info + rows）
 * 业务差异全部来自 bill 配置（type/subType/showPayType/totalPriceSign）。
 */
export function buildBillPayload (source) {
  const bill = source.bill || {}
  const billForm = source.billForm || {}
  // 数量为 0 的商品行不提交
  const cartList = (source.cartList || []).filter(function (item) {
    return (item.operNumber - 0) > 0
  })
  const total = source.cartTotal - 0
  const getAmount = source.settleDisplay - 0
  const backAmount = getAmount > total ? getAmount - total : 0
  const debt = total > getAmount ? total - getAmount : 0
  const realAmount = getAmount
  const rows = cartList.map(function (item) {
    const price = item.unitPrice - 0 || 0
    const qty = item.operNumber - 0
    return {
      barCode: item.barCode,
      skuCode: item.skuCode,
      sku: item.sku,
      unit: item.unit,
      depotId: billForm.depotId,
      operNumber: qty,
      unitPrice: price,
      // 本行金额写入明细金额（未改写时即单价×数量）
      allPrice: source.lineSettle(item).toFixed(2)
    }
  })
  const info = {
    type: bill.type,
    subType: bill.subType,
    number: billForm.number,
    operTime: moment(billForm.operTime).format('YYYY-MM-DD HH:mm:ss'),
    organId: billForm.organId,
    // 关联单据：请购单转采购订单时带出
    linkApply: billForm.linkApply || undefined,
    payType: bill.showPayType ? billForm.payType : undefined,
    totalPrice: (total * (bill.totalPriceSign == null ? 1 : bill.totalPriceSign)).toFixed(2),
    changeAmount: total.toFixed(2),
    getAmount: getAmount.toFixed(2),
    backAmount: backAmount.toFixed(2),
    debt: debt.toFixed(2),
    realAmount: realAmount.toFixed(2),
    discount: source.discount,
    discountMoney: (total - getAmount).toFixed(2),
    discountLastMoney: getAmount.toFixed(2),
    otherMoney: 0,
    remark: '',
    status: '0'
  }
  return { info: info, rows: rows }
}
