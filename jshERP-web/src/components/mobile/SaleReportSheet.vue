<template>
  <mobile-modal-page :visible="visible" title="销售报表" @close="$emit('close')">
    <div class="sr-page">
      <!-- 汇总：数量、零售价合计、成本合计、折扣、结算合计 -->
      <div class="sr-summary">
        <div class="sr-summary__date-row">
          <div class="sr-summary__date">{{ selectedDate }}</div>
          <!-- 日期选择：选择后重新汇总该日销售数据 -->
          <input class="sr-date-input" type="date" v-model="selectedDate" @change="onDateChange" />
        </div>
        <div class="sr-summary__grid">
          <div class="sr-kv">
            <span>数量</span>
            <em>{{ qty(totalQty) }}</em>
          </div>
          <div class="sr-kv">
            <span>零售价合计</span>
            <em>¥{{ fmt(retailTotal) }}</em>
          </div>
          <div class="sr-kv">
            <span>成本合计</span>
            <em>¥{{ fmt(costTotal) }}</em>
          </div>
          <div class="sr-kv">
            <span>折扣</span>
            <em>{{ totalDiscountText }}</em>
          </div>
          <div class="sr-kv sr-kv--total">
            <span>结算合计</span>
            <em>¥{{ fmt(settleTotal) }}</em>
          </div>
        </div>
      </div>

      <div v-if="loading" class="sr-empty">加载中...</div>
      <div v-else-if="rows.length === 0" class="sr-empty">今日暂无销售商品</div>
      <div v-else class="sr-list">
        <div v-for="(row, index) in rows" :key="row.number + '-' + index" class="sr-card">
          <div class="sr-card__head">
            <div class="sr-card__thumb">
              <img v-if="row.imgUrl" :src="row.imgUrl" loading="lazy" alt="" />
              <span v-else class="sr-card__thumb-empty"></span>
            </div>
            <div class="sr-card__main">
              <div class="sr-card__name">{{ row.mname }}</div>
              <div v-for="(line, i) in specLines(row)" :key="i" class="sr-card__spec">{{ line }}</div>
            </div>
            <div class="sr-card__qty">
              <span>数量</span>
              <em>{{ qty(row.operNumber) }}</em>
            </div>
          </div>
          <div class="sr-card__metrics">
            <div class="sr-kv">
              <span>成本价</span>
              <em>¥{{ fmt((Number(row.costPrice) || 0) * (Number(row.operNumber) || 0)) }}</em>
            </div>
            <div class="sr-kv">
              <span>单价</span>
              <em>¥{{ fmt(row.unitPrice) }}</em>
            </div>
            <div class="sr-kv">
              <span>折扣</span>
              <em>{{ discountText(row) }}</em>
            </div>
            <div class="sr-kv sr-kv--settle">
              <span>结算价</span>
              <em>¥{{ fmt((Number(row.realUnitPrice) || 0) * (Number(row.operNumber) || 0)) }}</em>
            </div>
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
  import { getSkuImgUrl } from '@/views/material/utils/materialDisplay'

  export default {
    name: 'SaleReportSheet',
    components: { MobileModalPage },
    props: {
      visible: { type: Boolean, default: false }
    },
    data() {
      return {
        loading: false,
        // 汇总日期（默认今天，可在日期行右侧切换）
        selectedDate: moment().format('YYYY-MM-DD'),
        rows: []
      }
    },
    computed: {
      totalQty() {
        return this.rows.reduce((sum, row) => sum + (Number(row.operNumber) || 0), 0)
      },
      // 零售价合计（原价）
      retailTotal() {
        return this.rows.reduce((sum, row) => sum + (Number(row.unitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 成本合计
      costTotal() {
        return this.rows.reduce((sum, row) => sum + (Number(row.costPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 结算合计（折后）
      settleTotal() {
        return this.rows.reduce((sum, row) => sum + (Number(row.realUnitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 整单折扣：结算合计/零售价合计
      totalDiscountText() {
        if (!this.retailTotal || !this.settleTotal) return '—'
        const discount = this.settleTotal / this.retailTotal * 10
        if (discount > 9.95) return '10折'
        if (discount < 0.05) return '0折'
        return parseFloat(discount.toFixed(1)) + '折'
      }
    },
    watch: {
      visible(val) {
        if (val) {
          // 每次打开默认汇总今天，可再通过右侧日期框切换
          this.selectedDate = moment().format('YYYY-MM-DD')
          this.loadData()
        }
      }
    },
    methods: {
      // 切换日期：重新汇总所选日期的销售数据
      onDateChange() {
        if (!this.selectedDate) return
        this.loadData()
      },
      // 所选日期已售商品：按单据顺序返回（最近在前）
      loadData() {
        const day = this.selectedDate
        this.loading = true
        getAction('/depotHead/findSaleItemList', {
          beginTime: day,
          endTime: day
        }).then(res => {
          const list = (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
          this.rows = list.map(row => Object.assign({}, row, { imgUrl: getSkuImgUrl(row.imgName) }))
          this.loading = false
        }).catch(() => {
          this.rows = []
          this.loading = false
        })
      },
      // 规格逐行展示：解析明细里的规格 JSON（如 花色：xx / 规格：xx），解析失败原文一行
      specLines(row) {
        const raw = row.sku
        if (!raw) return []
        try {
          const arr = JSON.parse(raw)
          if (Array.isArray(arr)) {
            return arr.map(item => item.name ? (item.name + '：' + (item.value || '')) : (item.value || '')).filter(Boolean)
          }
        } catch (e) {
          // 非 JSON 规格，按原文展示
        }
        return [raw]
      },
      // 数量：去掉多余小数位
      qty(value) {
        return String(Number(value) || 0)
      },
      fmt(value) {
        return (Number(value) || 0).toFixed(2)
      },
      // 折扣：按结算价/单价折算，保留一位小数，无折扣显示10折
      discountText(row) {
        const unit = Number(row.unitPrice) || 0
        const real = Number(row.realUnitPrice) || 0
        if (!unit || !real) return '—'
        const discount = real / unit * 10
        if (discount > 9.95) return '10折'
        if (discount < 0.05) return '0折'
        return parseFloat(discount.toFixed(1)) + '折'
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
.sr-summary__date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.sr-summary__date {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
/* 日期选择框：位于日期行右侧 */
.sr-date-input {
  flex: 0 0 auto;
  height: 28px;
  padding: 0 6px;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  background: #fafafa;
  color: #333;
  font-size: 12px;
  outline: none;
}
/* 汇总五项：列宽按下方数值的半角字符位分配（数量3/零售价10/成本10/折扣5/结算10），
   标题与数值在各自列内居中，列间剩余留白均分，数量列贴左 */
.sr-summary__grid {
  margin-top: 8px;
  display: grid;
  grid-template-columns: 3ch 10ch 10ch 5ch 10ch;
  justify-content: space-between;
  font-size: 13px;
}
.sr-summary__grid .sr-kv {
  align-items: center;
  text-align: center;
}
.sr-summary__grid .sr-kv span {
  font-size: 11px;
  color: #999;
  white-space: nowrap;
}
.sr-summary__grid .sr-kv em {
  font-style: normal;
  font-size: 13px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
}
.sr-summary__grid .sr-kv--total em {
  font-size: 15px;
  color: #f5222d;
}
.sr-empty {
  padding: 60px 0;
  text-align: center;
  font-size: 14px;
  color: #999;
}
.sr-card {
  padding: 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.sr-card__name {
  font-size: 14px;
  font-weight: 500;
  line-height: 20px;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.sr-card__spec {
  margin-top: 3px;
  font-size: 12px;
  line-height: 16px;
  color: #999;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.sr-card__head {
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: stretch;
  gap: 10px;
  /* 统一高度：名称 1 行 + 规格 2 行（规格不足时留白），保证所有卡片与图片尺寸一致 */
  height: 58px;
}
/* 图片：正方形，边长 = 卡片顶边到分割线的内容高度（卡片上下留白不计入） */
.sr-card__thumb {
  position: relative;
  height: 100%;
  aspect-ratio: 1 / 1;
  border-radius: 6px;
  overflow: hidden;
  background: #f5f5f5;
}
.sr-card__thumb img {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.sr-card__thumb-empty {
  display: block;
  width: 100%;
  height: 100%;
  background: #f5f5f5;
}
.sr-card__main {
  min-width: 0;
  overflow: hidden;
}
.sr-card__qty {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}
.sr-card__qty span {
  font-size: 12px;
  color: #999;
}
.sr-card__qty em {
  font-style: normal;
  font-size: 15px;
  font-weight: 600;
  color: #333;
}
/* 分割线下方四项：标题在上、数值在下，垂直对齐 */
.sr-card__metrics {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #f0f0f0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
}
.sr-card__metrics .sr-kv {
  align-items: center;
  text-align: center;
}
.sr-card__metrics .sr-kv span {
  font-size: 11px;
}
.sr-card__metrics .sr-kv em {
  font-size: 13px;
}
.sr-kv {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.sr-kv span {
  font-size: 12px;
  color: #999;
}
.sr-kv em {
  font-style: normal;
  font-size: 14px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
}
.sr-kv--settle em {
  color: #f5222d;
}
</style>
