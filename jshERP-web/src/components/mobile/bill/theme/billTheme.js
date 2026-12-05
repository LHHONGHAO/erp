/**
 * 手机端单据模块主题 token
 * 默认值保持现有视觉；bill.theme 与页面 theme prop 可逐项覆盖。
 */
export const DEFAULT_BILL_THEME = {
  primary: '#1890ff',
  primaryActive: '#096dd9',
  primarySoft: '#e8f3ff',
  danger: '#ff4d4f',
  price: '#fa2c19',
  text: '#1d2129',
  text2: '#666666',
  text3: '#999999',
  surface: '#ffffff',
  bg: '#f5f5f5',
  border: '#f0f0f0',
  radiusCard: '12px',
  radiusControl: '8px',
  bottomBarHeight: '58px'
}

/** 合并顺序：默认值 < bill.theme < 页面 theme */
export function resolveBillTheme (bill, theme) {
  return Object.assign({}, DEFAULT_BILL_THEME, (bill && bill.theme) || {}, theme || {})
}

/** token 对象 → CSS 变量内联样式（--mb-primary 等） */
export function themeToStyle (theme) {
  const source = theme || DEFAULT_BILL_THEME
  const style = {}
  Object.keys(source).forEach(function (key) {
    const name = '--mb-' + key.replace(/[A-Z]/g, function (letter) {
      return '-' + letter.toLowerCase()
    })
    style[name] = source[key]
  })
  return style
}
