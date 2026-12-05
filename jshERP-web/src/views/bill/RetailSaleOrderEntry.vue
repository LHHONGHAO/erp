<template>
  <div class="retail-sale-order-entry">
    <!-- 手机端：标准手机单据添加页，注入销售开单业务配置 -->
    <mobile-bill-order-page v-if="isMobile" :bill="mobileBill" :locale="mobileBill.locale" :theme="mobileBill.theme" />
    <!-- 电脑端：标准商品单据添加页，注入销售开单业务配置 -->
    <goods-bill-add-page v-else :bill="bill" />
  </div>
</template>

<script>
  import GoodsBillAddPage from './GoodsBillAddPage'
  import { MobileBillOrderPage } from '@/components/mobile/bill'
  import { SALE_ORDER_BILL, SALE_ORDER_MOBILE_BILL } from './config/billPresets'

  export default {
    name: 'RetailSaleOrderEntry',
    components: {
      GoodsBillAddPage,
      MobileBillOrderPage
    },
    data () {
      return {
        // 销售开单业务配置（电脑端 / 手机端）
        bill: SALE_ORDER_BILL,
        mobileBill: SALE_ORDER_MOBILE_BILL,
        // 是否手机宽度（<=768px 视为手机端）
        isMobile: window.matchMedia('(max-width: 768px)').matches
      }
    },
    mounted () {
      window.addEventListener('resize', this.updateDevice)
    },
    beforeDestroy () {
      window.removeEventListener('resize', this.updateDevice)
    },
    methods: {
      // 根据屏幕宽度切换手机端/电脑端页面
      updateDevice () {
        this.isMobile = window.matchMedia('(max-width: 768px)').matches
      }
    }
  }
</script>
