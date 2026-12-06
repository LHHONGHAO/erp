<template>
  <div class="mbp" :style="themeStyle">
    <slot></slot>
    <slot name="bottom"></slot>
  </div>
</template>

<script>
  import { setMobileHeaderActions, clearMobileHeaderActions, setMobileHeaderTitle, clearMobileHeaderTitle } from '@/utils/mobilePageHeader'

  /**
   * 手机端单页表单标准页面壳：
   * 统一页面容器、底部安全区、全局蓝底顶栏的标题/按钮注册与清理。
   * 业务页面只需传入标题、顶栏按钮和内容插槽。
   */
  export default {
    name: 'MobileBillPage',
    props: {
      title: { type: String, default: '' },
      // [{ key, text, icon, title, handler }]
      headerActions: { type: Array, default: () => [] },
      // 主题 CSS 变量
      themeStyle: { type: Object, default: () => ({}) }
    },
    watch: {
      title () {
        this.registerHeader()
      },
      headerActions: {
        handler () {
          this.registerHeader()
        },
        deep: true
      }
    },
    mounted () {
      this.registerHeader()
    },
    // keep-alive 缓存页面返回时重新注册，避免顶栏按钮丢失
    activated () {
      this.registerHeader()
    },
    deactivated () {
      this.clearHeader()
    },
    beforeDestroy () {
      this.clearHeader()
    },
    methods: {
      registerHeader () {
        setMobileHeaderTitle(this.title)
        setMobileHeaderActions(this.headerActions)
      },
      clearHeader () {
        clearMobileHeaderActions()
        clearMobileHeaderTitle()
      }
    }
  }
</script>

<style lang="less" scoped>
  .mbp {
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    min-height: 100vh;
    /* 标准手机页面底色固定为灰色，不随单据主题变化 */
    background: #f5f5f5;
    // 底部只给标准底栏留位；内容底边延伸到底栏上沿
    padding-bottom: calc(var(--mb-bottom-bar-h, 58px) + env(safe-area-inset-bottom));
  }
</style>
