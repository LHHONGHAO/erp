import { getAction, postAction, deleteAction } from '@/api/manage'

/**
 * 套餐接口
 */
export function saveCombo(parameter) {
  return postAction('/combo/save', parameter)
}

export function getComboList(parameter) {
  return getAction('/combo/list', parameter)
}

export function getComboDetail(parameter) {
  return getAction('/combo/detail', parameter)
}

export function deleteCombo(parameter) {
  return deleteAction('/combo/delete', parameter)
}
