import zhCN from './zh-CN'
import enUS from './en-US'

export const MESSAGES = {
  'zh-CN': zhCN,
  'en-US': enUS
}

// 单据配置中仍由 bill 驱动的文案字段
const BILL_TEXT_FIELDS = [
  'title',
  'partnerLabel',
  'partnerPlaceholder',
  'partnerSearchPlaceholder',
  'partnerEmptyText',
  'amountLabel',
  'primaryText',
  'saveSuccessText',
  'payOptions',
  'payTypeDefault'
]

/**
 * 生成通用单据页文案
 * 默认中文 < 对应语言字典 < bill 字段 < bill.i18n[locale]
 * 英文缺少的键自动回退中文，保证新增文案不会出现空白。
 */
export function createBillText (bill, locale) {
  const language = locale || (bill && bill.locale) || 'zh-CN'
  const base = MESSAGES['zh-CN'] || {}
  const localized = MESSAGES[language] || base
  const billFields = {}
  BILL_TEXT_FIELDS.forEach(function (key) {
    if (bill && bill[key] !== undefined) billFields[key] = bill[key]
  })
  const overrides = (bill && bill.i18n && bill.i18n[language]) || {}
  return Object.assign({}, base, localized, billFields, overrides)
}

/** 取文案并做简单的 {n} 插值 */
export function formatText (text, params) {
  const source = text === undefined || text === null ? '' : String(text)
  if (!params) return source
  return source.replace(/\{(\w+)\}/g, function (match, key) {
    return params[key] === undefined || params[key] === null ? '' : params[key]
  })
}
