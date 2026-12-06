<template>
  <div class="rpt-root">
    <mobile-modal-page :visible="visible" :title="title" @close="$emit('close')">
      <div class="rpt-page">
        <!-- 报表顶部：统计区间 + 汇总插槽 -->
        <div v-if="!hideSummary" class="rpt-summary">
          <div class="rpt-summary__date-row">
            <div class="rpt-summary__date">{{ dateRangeText }}</div>
            <div v-if="dateRange" class="rpt-date-trigger" @click="openPicker">
              <a-icon type="calendar" />
              <span>选择日期</span>
            </div>
          </div>
          <slot
            name="summary"
            :rows="rows"
            :bills="bills"
            :meta="meta"
            :show-cost="showCost"
            :date-start="dateStart"
            :date-end="dateEnd"
            :date-range-text="dateRangeText"
            :open-picker="openPicker"
            :reload="loadData"></slot>
        </div>

        <div v-if="loading" class="rpt-empty">加载中...</div>
        <div v-else-if="bills.length === 0" class="rpt-empty">
          <slot name="empty">{{ emptyText }}</slot>
        </div>
        <div v-else>
          <!-- 单据卡片：单据头 + 商品明细 + 单据汇总 + 操作 -->
          <div v-for="bill in bills" :key="bill.key" class="rpt-bill">
            <slot name="bill-header" :bill="bill">
              <div class="rpt-bill__head">
                <span class="rpt-bill__number">{{ bill.number }}</span>
                <span class="rpt-bill__time">{{ bill.operTime }}</span>
                <span class="rpt-bill__partner">{{ bill.partnerName || partnerFallback }}</span>
              </div>
            </slot>

            <slot name="goods" :bill="bill">
              <mobile-product-card
                v-for="(good, index) in bill.goods"
                :key="index"
                class="rpt-goods"
                :card="good.card">
                <template #side>
                  <div class="rpt-goods__qty">
                    <span>数量</span>
                    <em>{{ qty(good.qty) }}</em>
                  </div>
                </template>
              </mobile-product-card>
            </slot>

            <slot name="bill-summary" :bill="bill"></slot>
            <slot name="bill-actions" :bill="bill"></slot>
          </div>
        </div>
      </div>
    </mobile-modal-page>

    <!-- 页面级附加弹层（打印预览等） -->
    <slot name="extra"></slot>

    <!-- 日期区间选择：第一次点选起点，第二次点选终点；两次点同一日期即统计单日 -->
    <div v-if="pickerVisible" class="rpt-cal-mask" @click.self="closePicker">
      <div class="rpt-cal">
        <div class="rpt-cal__head">
          <div class="rpt-cal__month">{{ pickerMonth.format('YYYY年M月') }}</div>
          <div class="rpt-cal__nav">
            <a-icon type="left" @click="prevMonth" />
            <a-icon type="right" @click="nextMonth" />
          </div>
        </div>
        <div class="rpt-cal__week">
          <span v-for="week in weekLabels" :key="week">{{ week }}</span>
        </div>
        <div class="rpt-cal__grid">
          <div
            v-for="cell in calendarDays"
            :key="cell.key"
            class="rpt-cal__cell"
            :class="{
              'rpt-cal__cell--other': !cell.inMonth,
              'rpt-cal__cell--start': cell.isStart,
              'rpt-cal__cell--end': cell.isEnd,
              'rpt-cal__cell--today': cell.isToday && !cell.isStart && !cell.isEnd
            }"
            @click="onPickDay(cell.date)"
          >
            <span class="rpt-cal__day">{{ cell.day }}</span>
          </div>
        </div>
        <div class="rpt-cal__foot">
          <span class="rpt-cal__reset" @click="resetPicker">还原</span>
          <span class="rpt-cal__tip">{{ pickTip }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import moment from 'moment'
  import MobileModalPage from '@/components/mobile/MobileModalPage'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import { groupReportBills } from './utils/reportBills'

  /**
   * 手机端标准报表页面（唯一实现）
   *
   * 负责：演板页容器、统计区间选择、数据加载、按单据分组、商品卡片渲染。
   * 业务差异通过 props 与插槽注入：
   *   loader            数据加载函数 (params) => Promise<res>
   *   rowsFrom          res → 明细行数组
   *   groupKey          单据分组键（字段名或函数）
   *   metadataFrom      res → 报表元信息（如 showCost）
   *   summary           顶部汇总插槽（scope: rows/bills/meta/openPicker/reload）
   *   bill-header       单据头插槽（scope: bill）
   *   goods             商品明细插槽（scope: bill）
   *   bill-summary      单据汇总插槽（scope: bill）
   *   bill-actions      单据操作插槽（scope: bill）
   *   empty             空状态插槽
   *   extra             页面级附加内容（打印弹层等）
   */
  export default {
    name: 'MobileReportSheet',
    components: { MobileModalPage, MobileProductCard },
    props: {
      visible: { type: Boolean, default: false },
      title: { type: String, default: '报表' },
      emptyText: { type: String, default: '暂无数据' },
      // 数据加载：返回接口 res，组件统一从 rowsFrom 取明细行
      loader: { type: Function, required: true },
      rowsFrom: {
        type: Function,
        default: res => (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
      },
      // 报表元信息，默认取 res.data（如 showCost）
      metadataFrom: {
        type: Function,
        default: res => (res && res.data) ? res.data : {}
      },
      groupKey: { type: [String, Function], default: 'number' },
      // 是否显示顶部日期选择
      dateRange: { type: Boolean, default: true },
      // 是否显示顶部汇总卡片
      hideSummary: { type: Boolean, default: false },
      // 单据头缺省往来对象文案
      partnerFallback: { type: String, default: '-' },
      // 每次打开是否重置为今天
      resetOnOpen: { type: Boolean, default: true }
    },
    data() {
      return {
        loading: false,
        dateStart: moment().format('YYYY-MM-DD'),
        dateEnd: moment().format('YYYY-MM-DD'),
        pickerVisible: false,
        pickerMonth: moment(),
        pickStart: null,
        pickEnd: null,
        // 0=等待点击起点，1=等待点击终点
        pickStage: 0,
        weekLabels: ['周日', '周一', '周二', '周三', '周四', '周五', '周六'],
        rows: [],
        meta: {}
      }
    },
    computed: {
      dateRangeText() {
        if (this.dateStart === this.dateEnd) return this.dateStart
        return this.dateStart + ' ~ ' + this.dateEnd
      },
      pickTip() {
        return this.pickStage === 0 ? '请选择开始日期' : '再点一次同一日期为单日，点其他日期统计区间'
      },
      showCost() {
        return !this.meta || this.meta.showCost !== false
      },
      // 当月日历：周日开头的 6 行
      calendarDays() {
        const month = this.pickerMonth || moment()
        const first = month.clone().startOf('month')
        const start = first.clone().subtract(first.day(), 'day')
        const days = []
        for (let i = 0; i < 42; i++) {
          const date = start.clone().add(i, 'day')
          days.push({
            key: date.format('YYYY-MM-DD'),
            day: date.date(),
            date: date,
            inMonth: date.month() === month.month(),
            isToday: date.isSame(moment(), 'day'),
            isStart: !!this.pickStart && date.isSame(this.pickStart, 'day'),
            isEnd: !!this.pickEnd && date.isSame(this.pickEnd, 'day')
          })
        }
        return days
      },
      // 按单据键分组：一单一张卡片，保持接口返回顺序
      bills() {
        return groupReportBills(this.rows, { groupKey: this.groupKey })
      }
    },
    watch: {
      visible: {
        immediate: true,
        handler(val) {
          if (!val) return
          if (this.resetOnOpen) {
            this.dateStart = moment().format('YYYY-MM-DD')
            this.dateEnd = this.dateStart
          }
          this.pickerVisible = false
          this.loadData()
        }
      }
    },
    methods: {
      openPicker() {
        this.pickerMonth = moment(this.dateStart)
        this.pickStart = null
        this.pickEnd = null
        this.pickStage = 0
        this.pickerVisible = true
      },
      closePicker() {
        this.pickerVisible = false
      },
      prevMonth() {
        this.pickerMonth = this.pickerMonth.clone().subtract(1, 'month')
      },
      nextMonth() {
        this.pickerMonth = this.pickerMonth.clone().add(1, 'month')
      },
      resetPicker() {
        this.pickerMonth = moment()
        this.pickStart = null
        this.pickEnd = null
        this.pickStage = 0
      },
      onPickDay(day) {
        if (this.pickStage === 0) {
          this.pickStart = day.clone()
          this.pickEnd = null
          this.pickStage = 1
          return
        }
        let start = this.pickStart.clone()
        let end = day.clone()
        if (end.isBefore(start, 'day')) {
          const temp = start
          start = end
          end = temp
        }
        this.pickStart = start
        this.pickEnd = end
        this.applyRange(start, end)
      },
      applyRange(start, end) {
        this.dateStart = start.format('YYYY-MM-DD')
        this.dateEnd = end.format('YYYY-MM-DD')
        this.pickerVisible = false
        this.pickStage = 0
        this.loadData()
      },
      // 加载数据：业务只提供 loader，日期参数由标准报表统一传入
      loadData() {
        this.loading = true
        const params = { beginTime: this.dateStart, endTime: this.dateEnd }
        return Promise.resolve(this.loader(params)).then(res => {
          this.meta = this.metadataFrom(res) || {}
          this.rows = this.rowsFrom(res) || []
          this.loading = false
        }).catch(() => {
          this.meta = {}
          this.rows = []
          this.loading = false
        })
      },
      qty(value) {
        return String(Number(value) || 0)
      }
    }
  }
</script>

<style scoped>
.rpt-root {
  position: relative;
}
.rpt-page {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  background: #f5f5f5;
  padding: 10px 12px 16px;
  box-sizing: border-box;
}
.rpt-summary {
  padding: 10px 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.rpt-summary__date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.rpt-summary__date {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.rpt-date-trigger {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 28px;
  padding: 0 8px;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  background: #fafafa;
  color: #333;
  font-size: 12px;
  cursor: pointer;
}
.rpt-empty {
  padding: 60px 0;
  text-align: center;
  font-size: 14px;
  color: #999;
}
.rpt-bill {
  padding: 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.rpt-bill__head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 10px;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f0f0;
  font-size: 11px;
  color: #999;
}
.rpt-bill__number {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
.rpt-bill__partner {
  font-size: 12px;
  font-weight: 600;
  color: #1890ff;
}
.rpt-goods {
  display: flex;
  height: auto;
  margin: 0;
  /* 外层 .rpt-bill 是唯一卡片：内层标准卡片重置为透明行 */
  background: transparent;
  border: 0;
  border-radius: 0;
}
.rpt-goods + .rpt-goods {
  margin-top: 8px;
}
.rpt-goods__qty {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 2px;
}
.rpt-goods__qty span {
  font-size: 12px;
  color: #999;
}
.rpt-goods__qty em {
  font-style: normal;
  font-size: 15px;
  font-weight: 600;
  color: #333;
}
.rpt-kv {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.rpt-kv span {
  font-size: 12px;
  color: #999;
}
.rpt-kv em {
  font-style: normal;
  font-size: 14px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
}
.rpt-kv--total em {
  color: #f5222d;
}
/* 日期区间选择面板：位于报表演板页之上 */
.rpt-cal-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 3100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 16px;
  background: rgba(0, 0, 0, 0.35);
}
.rpt-cal {
  width: 100%;
  max-width: 360px;
  padding: 16px 14px 12px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.18);
}
.rpt-cal__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4px 10px;
}
.rpt-cal__month {
  font-size: 17px;
  font-weight: 600;
  color: #222;
}
.rpt-cal__nav {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 17px;
  color: #333;
}
.rpt-cal__nav .anticon {
  cursor: pointer;
}
.rpt-cal__week {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  padding-bottom: 6px;
  font-size: 13px;
  color: #666;
  text-align: center;
}
.rpt-cal__grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  row-gap: 6px;
}
.rpt-cal__cell {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 40px;
  cursor: pointer;
}
.rpt-cal__day {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  font-size: 17px;
  color: #222;
}
.rpt-cal__cell--other .rpt-cal__day {
  color: #c8c8c8;
}
.rpt-cal__cell--today .rpt-cal__day {
  color: #1677ff;
  font-weight: 600;
}
.rpt-cal__cell--start .rpt-cal__day,
.rpt-cal__cell--end .rpt-cal__day {
  background: #d6e9ff;
  color: #1f6fe5;
  font-weight: 600;
}
.rpt-cal__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}
.rpt-cal__reset {
  padding: 6px 14px;
  border-radius: 16px;
  background: #f2f4f7;
  font-size: 14px;
  color: #333;
  cursor: pointer;
}
.rpt-cal__tip {
  flex: 1;
  text-align: right;
  font-size: 12px;
  color: #999;
}
</style>
