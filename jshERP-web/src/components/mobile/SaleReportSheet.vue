<template>
  <mobile-modal-page :visible="visible" title="销售报表" @close="$emit('close')">
    <div class="sr-page">
      <!-- 汇总：当日销售流水笔数、数量与金额 -->
      <div class="sr-summary">
        <div class="sr-summary__date">{{ today }}</div>
        <div class="sr-summary__meta">
          <span>共 {{ billsCount }} 笔</span>
          <span>数量 {{ totalQty }}</span>
          <span>金额 <em>¥{{ totalAmount }}</em></span>
        </div>
      </div>

      <div v-if="loading" class="sr-empty">加载中...</div>
      <div v-else-if="rows.length === 0" class="sr-empty">今日暂无销售流水</div>
      <div v-else class="sr-list">
        <div v-for="(row, index) in rows" :key="row.number + '-' + index" class="sr-card">
          <div class="sr-card__head">
            <span class="sr-card__number">{{ row.number }}</span>
            <span class="sr-card__type" :class="{ 'is-retail': row.newType === '零售出库' }">{{ row.newType }}</span>
          </div>
          <div class="sr-card__name">{{ row.mname }}</div>
          <div v-if="rowSpec(row)" class="sr-card__spec">{{ rowSpec(row) }}</div>
          <div class="sr-card__foot">
            <span class="sr-card__kv">数量 {{ row.operNumber }}</span>
            <span class="sr-card__kv">单价 ¥{{ fmt(row.unitPrice) }}</span>
            <span class="sr-card__amount">¥{{ fmt(row.allPrice) }}</span>
          </div>
          <div class="sr-card__sub">
            <span>{{ row.operTime }}</span>
            <span>{{ row.sname || '散客' }}</span>
            <span v-if="row.dname">{{ row.dname }}</span>
          </div>
        </div>
      </div>
    </div>
  </mobile-modal-page>
</template>

<script>
  import moment from 'moment'
  import { getAction } from '@/api/manage'
  import MobileModalPage from '@/components/mobile/MobileModalPage'

  // 销售流水只取销售出库与零售出库，排除采购、退货、调拨、领用等其它出库
  const SALE_TYPES = ['销售出库', '零售出库']

  export default {
    name: 'SaleReportSheet',
    components: { MobileModalPage },
    props: {
      visible: { type: Boolean, default: false }
    },
    data() {
      return {
        loading: false,
        rows: []
      }
    },
    computed: {
      today() {
        return moment().format('YYYY-MM-DD')
      },
      billsCount() {
        const numbers = {}
        this.rows.forEach(row => { numbers[row.number] = true })
        return Object.keys(numbers).length
      },
      totalQty() {
        return this.rows.reduce((sum, row) => sum + (Number(row.operNumber) || 0), 0)
      },
      totalAmount() {
        const total = this.rows.reduce((sum, row) => sum + (Number(row.allPrice) || 0), 0)
        return total.toFixed(2)
      }
    },
    watch: {
      visible(val) {
        if (val) this.loadData()
      }
    },
    methods: {
      // 当日销售流水：按出库明细接口一次取回，再按销售类型过滤
      loadData() {
        this.loading = true
        getAction('/depotHead/findInOutDetail', {
          currentPage: 1,
          pageSize: 500,
          number: '',
          materialParam: '',
          beginTime: this.today,
          endTime: this.today,
          type: '出库',
          remark: '',
          column: 'createTime',
          order: 'desc'
        }).then(res => {
          const rows = (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
          this.rows = rows.filter(row => SALE_TYPES.indexOf(row.newType) > -1)
          this.loading = false
        }).catch(() => {
          this.rows = []
          this.loading = false
        })
      },
      // 规格展示：品牌/厂家为空的项自动跳过，规格值取 sku
      rowSpec(row) {
        return [row.brand, row.sku, row.mfrs].filter(Boolean).join(' / ')
      },
      fmt(value) {
        return (Number(value) || 0).toFixed(2)
      }
    }
  }
</script>

<style scoped>
.sr-page {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  background: #f2f4f7;
  padding: 10px 12px 16px;
  box-sizing: border-box;
}
.sr-summary {
  padding: 10px 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.sr-summary__date {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.sr-summary__meta {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  font-size: 12px;
  color: #888;
}
.sr-summary__meta em {
  font-style: normal;
  font-weight: 600;
  color: #f5222d;
}
.sr-empty {
  padding: 60px 0;
  text-align: center;
  font-size: 14px;
  color: #999;
}
.sr-card {
  padding: 10px 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.sr-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.sr-card__number {
  font-size: 13px;
  font-weight: 600;
  color: #1890ff;
}
.sr-card__type {
  padding: 1px 6px;
  font-size: 11px;
  color: #1890ff;
  background: rgba(24, 144, 255, 0.1);
  border-radius: 4px;
}
.sr-card__type.is-retail {
  color: #fa8c16;
  background: rgba(250, 140, 22, 0.12);
}
.sr-card__name {
  margin-top: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  word-break: break-all;
}
.sr-card__spec {
  margin-top: 4px;
  font-size: 12px;
  color: #999;
  word-break: break-all;
}
.sr-card__foot {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 12px;
  color: #666;
}
.sr-card__amount {
  margin-left: auto;
  font-size: 15px;
  font-weight: 600;
  color: #f5222d;
}
.sr-card__sub {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #f0f0f0;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  font-size: 12px;
  color: #999;
}
</style>
