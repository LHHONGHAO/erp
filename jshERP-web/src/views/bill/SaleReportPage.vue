<template>
  <!-- 销售报表页面：复用移动端销售报表（销售单卡片） -->
  <sale-report-sheet :visible="true" title="销售报表" @close="onClose" />
</template>

<script>
  import SaleReportSheet from '@/components/mobile/SaleReportSheet'

  export default {
    name: 'SaleReportPage',
    components: { SaleReportSheet },
    methods: {
      // 关闭：返回上一页
      onClose() {
        if (window.history.length > 1) {
          this.$router.back()
        } else {
          this.$router.push('/')
        }
      }
    }
  }
</script>
