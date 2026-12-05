/**
 * 快递单表单字段配置
 *
 * 快递单与地址打印使用同一套数据采集（收件人 / 电话 / 地址 / 商品行），
 * 仅模板归属独立（type = express，存储 key = express_layout），互不覆盖。
 */
import { buildAddressAttrs } from '@/views/material/labelPrint/utils/addressFormFields'
import { appendCategorySpecAttrs } from '@/views/material/labelPrint/utils/categorySpec'

/** 快递单表单标题：编辑页元素与模板签名均以此为准 */
export const EXPRESS_FORM_TITLE = '快递单信息'

/** 姓名脱敏：两字保留首字；三字及以上保留首尾；单字全部隐藏 */
function maskPersonName(name) {
  var text = name == null ? '' : String(name).trim()
  if (!text) return ''
  if (text.length <= 1) return '*'
  if (text.length === 2) return text.slice(0, 1) + '*'
  return text.slice(0, 1) + new Array(text.length - 1).join('*') + text.slice(-1)
}

/** 电话脱敏：只显示后四位，其余用星号 */
function maskTelephone(telephone) {
  var text = telephone == null ? '' : String(telephone).trim()
  if (!text) return ''
  if (text.length <= 4) return new Array(text.length + 1).join('*')
  return new Array(text.length - 3).join('*') + text.slice(-4)
}

export default {
  type: 'express',
  title: EXPRESS_FORM_TITLE,
  buildAttrs(context) {
    var record = (context && context.record) || {}
    return appendCategorySpecAttrs(buildAddressAttrs(record)).map(function(attr) {
      if (attr.key === 'contacts') {
        return Object.assign({}, attr, { value: maskPersonName(attr.value) })
      }
      if (attr.key === 'telephone') {
        return Object.assign({}, attr, { value: maskTelephone(attr.value) })
      }
      return attr
    })
  }
}
