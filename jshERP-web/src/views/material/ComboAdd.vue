<template>
  <combo-config-page
    :visible="true"
    :record="record"
    @close="handleClose"
    @ok="handleOk" />
</template>

<script>
import ComboConfigPage from './modules/ComboConfigPage'
import { saveCombo, getComboDetail } from '@/api/combo'

/**
 * 商品信息 -> 新增套餐 / 编辑套餐 子页面
 */
export default {
  name: 'ComboAdd',
  components: { ComboConfigPage },
  data() {
    return {
      record: {},
      saving: false
    }
  },
  created() {
    const id = this.$route.query && this.$route.query.id
    if (id) {
      this.loadDetail(id)
    }
  },
  methods: {
    loadDetail(id) {
      getComboDetail({ id }).then(res => {
        if (res && res.code === 200) {
          this.record = {
            id: res.data.info.id,
            name: res.data.info.name,
            enabled: res.data.info.enabled,
            groups: res.data.groups || [],
            skus: res.data.skus || []
          }
        } else {
          this.$message.error((res && res.message) || '套餐不存在')
        }
      }).catch(() => {
        this.$message.error('套餐加载失败')
      })
    },
    handleClose() {
      this.goBack()
    },
    handleOk(payload) {
      if (this.saving) return
      this.saving = true
      saveCombo(payload).then(res => {
        if (res && res.code === 200) {
          this.$message.success('套餐保存成功')
          this.goBack()
        } else {
          this.$message.error((res && res.message) || '套餐保存失败')
        }
      }).catch(error => {
        const data = error && error.response && error.response.data
        const message = (data && (data.message || data.error)) || (error && error.message) || '套餐保存失败'
        this.$message.error(message)
      }).finally(() => {
        this.saving = false
      })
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
