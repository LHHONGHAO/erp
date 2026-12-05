<template>
  <!-- 固定高度容器，内容超出时页面内滚动（与商品类别等列表页一致的显示方式） -->
  <div class="sale-order-page" :style="cardStyle">
    <!-- 页面头部：标题 + 操作按钮，滚动时固定在顶部；手机端由全局蓝底顶栏承载（返回+标题+顶部按钮） -->
    <div class="so-header" v-if="device !== 'mobile'">
      <span class="so-title">{{ bill.title }}</span>
      <div class="so-actions">
        <a-button icon="import" @click="handleImport">导入明细</a-button>
        <a-button icon="setting" style="margin-left: 8px" @click="handleColumnSetting">列设置</a-button>
        <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        <a-button type="primary" style="margin-left: 8px" @click="handleOk">保存（Ctrl+S）</a-button>
      </div>
    </div>
    <!-- 商品单据表单直接铺在页面中，非弹窗 -->
    <div class="so-body">
      <goods-bill-form ref="form" inline :bill="bill" @close="onClose" @ok="onSaved" />
    </div>
  </div>
</template>

<script>
  import GoodsBillForm from './modules/GoodsBillForm'
  import { mixinDevice } from '@/utils/mixin.js'
  import {
    setMobileHeaderActions,
    clearMobileHeaderActions,
    setMobileHeaderTitle,
    clearMobileHeaderTitle
  } from '@/utils/mobilePageHeader'

  export default {
    name: 'GoodsBillAddPage',
    components: {
      GoodsBillForm
    },
    mixins: [mixinDevice],
    props: {
      // 业务配置：页面标题、单据类型、明细列、价格字段等均由调用方注入
      bill: { type: Object, required: true }
    },
    data () {
      return {
        // 容器高度，页面内容超出时出现滚动条
        cardStyle: ''
      }
    },
    mounted () {
      this.setHeight()
      window.addEventListener('resize', this.setHeight)
      this.registerMobileHeader()
      // 进入页面即初始化新增单据表单
      this.$nextTick(() => {
        this.openForm()
      })
    },
    // keep-alive 返回时重新注册手机端顶栏按钮
    activated () {
      this.registerMobileHeader()
    },
    deactivated () {
      this.clearMobileHeader()
    },
    beforeDestroy () {
      window.removeEventListener('resize', this.setHeight)
      this.clearMobileHeader()
    },
    methods: {
      // 手机端：把保存、重置注册到全局蓝色顶栏
      registerMobileHeader () {
        if (this.device !== 'mobile') return
        setMobileHeaderTitle(this.bill.title)
        setMobileHeaderActions([
          { key: 'reset', text: '重置', handler: this.handleReset },
          { key: 'save', text: '保存', type: 'primary', handler: this.handleOk }
        ])
      },
      clearMobileHeader () {
        clearMobileHeaderActions()
        clearMobileHeaderTitle()
      },
      // 按窗口高度计算内容区高度（与商品信息列表页保持一致）
      setHeight () {
        this.cardStyle = 'height:' + (document.documentElement.clientHeight - 100) + 'px'
      },
      // 初始化新增单据表单
      openForm () {
        const form = this.$refs.form
        if (!form) return
        form.action = 'add'
        form.title = this.bill.title
        form.disableSubmit = false
        form.add()
      },
      // 保存
      handleOk () {
        const form = this.$refs.form
        if (!form) return
        form.handleOkOnly()
      },
      // 表单关闭（取消或保存成功后）重新初始化为空白单据，便于连续开单
      onClose () {
        this.openForm()
      },
      // 保存成功后给出提示（内嵌页面没有列表页的提示，需在此显示）
      onSaved () {
        this.$message.success('保存成功')
      },
      // 重置单据
      handleReset () {
        const form = this.$refs.form
        if (!form) return
        form.close()
      },
      // 导入明细（调用单据表单内的导入弹窗）
      handleImport () {
        const form = this.$refs.form
        if (form && typeof form.onImport === 'function') {
          form.onImport(form.prefixNo)
        }
      },
      // 打开明细表的列设置弹窗
      handleColumnSetting () {
        const form = this.$refs.form
        const table = form && form.$refs.materialDataTable
        if (table && typeof table.openColumnSetting === 'function') {
          table.openColumnSetting()
        }
      }
    }
  }
</script>

<style scoped>
  .sale-order-page {
    background: #fff;
    overflow: auto;
    padding: 0 12px 40px;
  }
  .so-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 0;
    margin-bottom: 8px;
    border-bottom: 1px solid #e8e8e8;
    background: #fff;
    position: sticky;
    top: 0;
    z-index: 2;
  }
  .so-title {
    font-size: 16px;
    font-weight: 600;
    color: rgba(0, 0, 0, 0.85);
  }
  .so-body {
    padding-bottom: 24px;
  }
</style>
