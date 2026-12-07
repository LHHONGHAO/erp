<template>
  <!-- AI添加商品：进入页面即展示识别结果确认页，选图/识别/属性选择均在结果页与图片编辑框内完成 -->
  <div class="ai-add-page" :class="{ 'is-mobile': device === 'mobile' }">
    <div class="aip-head" v-if="device !== 'mobile'">
      <a-button icon="left" @click="handleBack">返回</a-button>
      <span class="aip-head__title">AI添加商品</span>
    </div>

    <!-- 识别结果、图片编辑与保存均由商品表单承载；表单本体隐藏，仅展示识别结果弹层 -->
    <div class="aip-hidden-form">
      <material-modal ref="form" inline aiMode @ok="onSaved" @close="onFormClosed" />
    </div>
  </div>
</template>

<script>
  import MaterialModal from './modules/MaterialModal'
  import { mixinDevice } from '@/utils/mixin.js'
  import { setMobileHeaderActions, clearMobileHeaderActions, setMobileHeaderTitle, clearMobileHeaderTitle } from '@/utils/mobilePageHeader'

  export default {
    name: 'MaterialAiAdd',
    components: {
      MaterialModal
    },
    mixins: [mixinDevice],
    data() {
      return {
        // 识别结果页是否已打开，避免 keep-alive 激活时重复执行
        resultOpened: false
      }
    },
    mounted() {
      document.body.classList.add('mm-no-pull-refresh')
      this.registerMobileHeader()
      this.openResultPage()
    },
    // keep-alive 缓存页面返回时重新注册顶栏标题
    activated() {
      document.body.classList.add('mm-no-pull-refresh')
      this.registerMobileHeader()
      this.openResultPage()
    },
    // 离开本页清空顶栏标题，避免残留在首页等其它页面
    deactivated() {
      clearMobileHeaderActions()
      clearMobileHeaderTitle()
      document.body.classList.remove('mm-no-pull-refresh')
      // 重新进入时重新打开识别结果页
      this.resultOpened = false
    },
    beforeDestroy() {
      clearMobileHeaderActions()
      clearMobileHeaderTitle()
      document.body.classList.remove('mm-no-pull-refresh')
    },
    methods: {
      registerMobileHeader() {
        clearMobileHeaderActions()
        setMobileHeaderTitle('AI添加商品')
      },
      handleBack() {
        this.$router.back()
      },
      /** 初始化隐藏表单并直接打开识别结果页（初始只有识别卡片） */
      openResultPage() {
        if (this.resultOpened) return
        this.$nextTick(() => {
          const form = this.$refs.form
          if (!form) return
          this.resultOpened = true
          form.action = 'add'
          form.disableSubmit = false
          form.showOkFlag = true
          form.add()
          this.$nextTick(() => {
            if (form.openAggregateEmptyResult) form.openAggregateEmptyResult()
          })
        })
      },
      onSaved() {
        // 保存成功提示由商品表单统一处理，这里等待表单关闭后返回列表
      },
      onFormClosed() {
        this.$router.back()
      }
    }
  }
</script>

<style lang="less" scoped>
  .ai-add-page {
    display: flex;
    flex-direction: column;
    min-height: calc(100vh - 49px);
    background: #f2f4f7;
  }
  .aip-head {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    background: #fff;
    border-bottom: 1px solid #eef2f7;
    &__title {
      font-size: 16px;
      font-weight: 500;
      color: #1f2733;
    }
  }
  /* 承载识别流程的表单：保持全屏布局但不显示，识别结果以标准弹层呈现 */
  .aip-hidden-form {
    position: fixed;
    left: 0;
    top: 0;
    width: 100vw;
    height: 100vh;
    overflow: hidden;
    visibility: hidden;
    pointer-events: none;
    z-index: -1;
  }
</style>
