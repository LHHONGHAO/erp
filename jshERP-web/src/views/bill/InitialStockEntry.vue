<template>
  <!-- 期初入库：标准商品单据添加页，仅注入期初入库业务配置 -->
  <goods-bill-add-page :bill="bill" />
</template>

<script>
  import GoodsBillAddPage from './GoodsBillAddPage'
  import { INITIAL_STOCK_BILL } from './config/billPresets'

  export default {
    name: 'InitialStockEntry',
    components: { GoodsBillAddPage },
    data () {
      return {
        // 期初入库业务配置
        bill: INITIAL_STOCK_BILL
      }
    }
  }
</script>
