<template>
  <!-- 按钮模块：蓝色分段按钮条，固定在下部数据条上方 -->
  <mobile-bottom-actions
    class="mba-bill"
    style="background: transparent"
    grouped
    :buttons="buttons"
    @click="$emit('action', $event)" />
</template>

<script>
  import MobileBottomActions from '@/components/mobile/MobileBottomActions'

  /**
   * 单据底部按钮模块：结算/挂单/添加三段式蓝色按钮
   * 只负责按钮展示与点击事件，主操作逻辑由页面处理。
   */
  export default {
    name: 'MobileBillActions',
    components: { MobileBottomActions },
    props: {
      buttons: { type: Array, default: () => [] }
    }
  }
</script>
