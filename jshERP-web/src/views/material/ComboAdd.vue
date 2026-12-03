<template>
  <combo-config-page
    :visible="true"
    @close="handleClose"
    @ok="handleOk" />
</template>

<script>
import ComboConfigPage from './modules/ComboConfigPage'

/**
 * 商品信息 -> 新增套餐 子页面
 * 负责页面级导航；套餐表单与商品选择逻辑都在 ComboConfigPage 内。
 */
export default {
  name: 'ComboAdd',
  components: { ComboConfigPage },
  methods: {
    handleClose() {
      this.goBack()
    },
    handleOk(payload) {
      // 套餐保存接口尚未接入，这里先把结果写入会话，保证页面流程可走通。
      // 接入后端后，将这里替换为 saveCombo(payload) 即可。
      try {
        sessionStorage.setItem('comboDraft', JSON.stringify(payload))
      } catch (e) { /* 忽略 */ }
      this.$message.success('已生成 ' + payload.skus.length + ' 个套餐SKU')
      this.goBack()
    },
    goBack() {
      if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/material/material')
      }
    }
  }
}
</script>
