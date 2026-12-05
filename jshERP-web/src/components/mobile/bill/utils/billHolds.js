import moment from 'moment'

/** 挂单存储 key：按「租户 + 账号」隔离，避免不同账套同名账号串数据 */
export function holdStorageKey (bill, userInfo) {
  const user = userInfo || {}
  const tenant = user.tenantId === undefined || user.tenantId === null ? '' : user.tenantId
  const account = user.id !== undefined && user.id !== null ? user.id : (user.username || user.loginName || '')
  return 'jsh.mobileBill.holds.' + ((bill && bill.key) || 'bill') + '.' + (tenant || '') + '_' + (account || 'default')
}

export function readHolds (key) {
  try {
    const list = JSON.parse(localStorage.getItem(key) || '[]')
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

export function writeHolds (key, holds) {
  try {
    localStorage.setItem(key, JSON.stringify(holds || []))
    return true
  } catch (e) {
    return false
  }
}

/** 生成挂单快照（深拷贝，避免后续编辑影响已挂单据） */
export function buildHold (source) {
  const snapshot = JSON.parse(JSON.stringify({
    billForm: source.billForm,
    cartList: source.cartList,
    selectedPartner: source.selectedPartner,
    settleAmount: source.settleAmount,
    discount: source.discount
  }))
  return {
    id: Date.now(),
    time: moment().format('MM-DD HH:mm'),
    number: source.billForm.number,
    count: source.cartList.length,
    qty: source.cartCount,
    amount: source.settleDisplay,
    data: snapshot
  }
}

/** 恢复挂单：日期字符串还原为 moment，商品行交由页面补充 card */
export function restoreHold (hold, mapCartItem) {
  const data = hold.data || {}
  const list = Array.isArray(data.cartList) ? JSON.parse(JSON.stringify(data.cartList)) : []
  const billForm = Object.assign({}, data.billForm || {})
  billForm.operTime = (data.billForm && data.billForm.operTime) ? moment(data.billForm.operTime) : moment()
  return {
    cartList: mapCartItem ? list.map(mapCartItem) : list,
    billForm: billForm,
    selectedPartner: data.selectedPartner ? Object.assign({}, data.selectedPartner) : null,
    settleAmount: data.settleAmount === undefined ? null : data.settleAmount,
    discount: data.discount === undefined ? 10 : data.discount
  }
}
