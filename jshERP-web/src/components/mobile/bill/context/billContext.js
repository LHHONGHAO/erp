/**
 * 手机端单据模块的 provide/inject 上下文键。
 * 模块通过该上下文获取单据配置、国际化文案与主题样式。
 */
export const BILL_CONTEXT_KEY = 'mobileBillContext'

export function defaultBillContext () {
  return {
    bill: {},
    text: {},
    themeStyle: {},
    t: function (key) { return key }
  }
}
