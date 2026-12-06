/**
 * 标准个人信息添加页字段配置（唯一数据源）
 * 会员 / 客户 / 供货商共用同一页面模板，仅字段与文案不同。
 */

export const MEMBER_INFO_FIELDS = [
  { field: 'supplier', label: '会员卡号', type: 'input', required: true, min: 2, max: 60 },
  { field: 'contacts', label: '联系人', type: 'input' },
  { field: 'telephone', label: '电话', type: 'input', multiple: true },
  { field: 'email', label: '电子邮箱', type: 'input' },
  { field: 'wechatAccount', label: '微信账户', type: 'input' },
  { field: 'douyinAccount', label: '抖音账户', type: 'input' },
  { field: 'alipayAccount', label: '支付宝账户', type: 'input' },
  { field: 'otherAccount', label: '其它账户', type: 'input' },
  { field: 'description', label: '备注', type: 'textarea' },
  { field: 'address', label: '联系地址', type: 'input', multiple: true }
]

export const VENDOR_INFO_FIELDS = [
  { field: 'supplier', label: '名称', type: 'input', required: true, min: 2, max: 60 },
  { field: 'contacts', label: '联系人', type: 'input' },
  { field: 'telephone', label: '手机号码', type: 'input' },
  { field: 'phoneNum', label: '联系电话', type: 'input' },
  { field: 'email', label: '电子邮箱', type: 'input' },
  { field: 'fax', label: '传真', type: 'input' },
  { field: 'beginNeedPay', label: '期初应付', type: 'input' },
  { field: 'allNeedPay', label: '期末应付', readonly: true, placeholder: '自动计算' },
  { field: 'taxNum', label: '纳税人识别号', type: 'input' },
  { field: 'taxRate', label: '税率(%)', type: 'input' },
  { field: 'bankName', label: '开户行', type: 'input' },
  { field: 'accountNumber', label: '账号', type: 'input' },
  { field: 'address', label: '地址', type: 'textarea' },
  { field: 'sort', label: '排序', type: 'input' },
  { field: 'description', label: '备注', type: 'textarea' }
]

export const CUSTOMER_INFO_FIELDS = [
  { field: 'supplier', label: '名称', type: 'input', required: true, min: 2, max: 60 },
  { field: 'contacts', label: '联系人', type: 'input' },
  { field: 'telephone', label: '手机号码', type: 'input' },
  { field: 'phoneNum', label: '联系电话', type: 'input' },
  { field: 'email', label: '电子邮箱', type: 'input' },
  { field: 'fax', label: '传真', type: 'input' },
  { field: 'beginNeedGet', label: '期初应收', type: 'input' },
  { field: 'allNeedGet', label: '期末应收', readonly: true, placeholder: '自动计算' },
  { field: 'taxNum', label: '纳税人识别号', type: 'input' },
  { field: 'taxRate', label: '税率(%)', type: 'input' },
  { field: 'bankName', label: '开户行', type: 'input' },
  { field: 'accountNumber', label: '账号', type: 'input' },
  { field: 'address', label: '地址', type: 'textarea' },
  { field: 'sort', label: '排序', type: 'input' },
  { field: 'description', label: '备注', type: 'textarea' }
]

/** 表单类页面底部按钮：取消 + 保存；只读时仅取消 */
export function buildSaveActions(readOnly) {
  if (readOnly) {
    return [{ key: 'cancel', text: '取消' }]
  }
  return [
    { key: 'cancel', text: '取消' },
    { key: 'save', text: '保存', primary: true }
  ]
}
