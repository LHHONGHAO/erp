<template>
  <div class="sr-root">
    <mobile-modal-page :visible="visible" :title="title" @close="$emit('close')">
      <div class="sr-page">
        <!-- 汇总：数量、零售价合计、成本合计、折扣、结算合计 -->
        <div class="sr-summary">
          <div class="sr-summary__date-row">
            <div class="sr-summary__date">{{ dateRangeText }}</div>
            <!-- 日期区间：两次点同一日期统计单日，点不同日期统计区间 -->
            <div class="sr-date-trigger" @click="openPicker">
              <a-icon type="calendar" />
              <span>选择日期</span>
            </div>
          </div>
          <div class="sr-summary__grid" :class="{ 'sr-summary__grid--no-cost': !showCost }">
            <div class="sr-kv">
              <span>数量</span>
              <em>{{ qty(totalQty) }}</em>
            </div>
            <div class="sr-kv">
              <span>零售价合计</span>
              <em>¥{{ fmt(retailTotal) }}</em>
            </div>
            <div v-if="showCost" class="sr-kv">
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
        <div v-else-if="bills.length === 0" class="sr-empty">今日暂无销售单</div>
        <div v-else>
          <!-- 当日销售单卡片：顶部单号/日期/开单人，下方商品明细 + 单据汇总 + 操作按钮 -->
          <div v-for="bill in bills" :key="bill.key" class="sr-bill">
            <div class="sr-bill__head">
              <span class="sr-bill__number">{{ bill.number }}</span>
              <span class="sr-bill__time">{{ bill.operTime }}</span>
              <span class="sr-bill__customer">{{ bill.customerName || '零售' }}</span>
            </div>
            <mobile-product-card
              v-for="(good, index) in bill.goods"
              :key="index"
              class="sr-goods"
              :card="good.card"
              :image-size="48"
              :spec-line-height="16">
              <template #side>
                <div class="sr-goods__qty">
                  <span>数量</span>
                  <em>{{ qty(good.qty) }}</em>
                </div>
              </template>
            </mobile-product-card>
            <div class="sr-bill__summary">
              <div class="sr-kv">
                <span>数量</span>
                <em>{{ qty(billQty(bill)) }}</em>
              </div>
              <div class="sr-kv">
                <span>零售价合计</span>
                <em>¥{{ fmt(billRetail(bill)) }}</em>
              </div>
              <div class="sr-kv">
                <span>折扣</span>
                <em>{{ billDiscountText(bill) }}</em>
              </div>
              <div class="sr-kv sr-kv--settle">
                <span>结算合计</span>
                <em>¥{{ fmt(billSettle(bill)) }}</em>
              </div>
            </div>
            <div class="sr-bill__actions">
              <!-- 开单人：与操作按钮同一行，左侧 -->
              <span class="sr-bill__foot">开单：{{ bill.userName || '-' }}</span>
              <a-button size="small" @click="printReceipt(bill)">小票</a-button>
              <a-button size="small" @click="deliverBill(bill)">发货单</a-button>
              <a-button size="small" @click="printExpress(bill)">快递单</a-button>
              <a-button
                v-if="bill.status === '0'"
                size="small"
                type="primary"
                @click="billSetStatus(bill, 1)">审核</a-button>
              <a-button
                v-else
                size="small"
                @click="billSetStatus(bill, 0)">反审核</a-button>
            </div>
          </div>
        </div>
      </div>
    </mobile-modal-page>

    <!-- 小票 / 发货单打印弹层：按单号取详情后直接预览打印 -->
    <label-print-modal ref="receiptPrintModal" />
    <label-print-modal ref="deliveryPrintModal" />

    <!-- 日期区间选择：第一次点选起点，第二次点选终点；两次点同一日期即统计单日 -->
    <div v-if="pickerVisible" class="sr-cal-mask" @click.self="closePicker">
      <div class="sr-cal">
        <div class="sr-cal__head">
          <div class="sr-cal__month">{{ pickerMonth.format('YYYY年M月') }}</div>
          <div class="sr-cal__nav">
            <a-icon type="left" @click="prevMonth" />
            <a-icon type="right" @click="nextMonth" />
          </div>
        </div>
        <div class="sr-cal__week">
          <span v-for="week in weekLabels" :key="week">{{ week }}</span>
        </div>
        <div class="sr-cal__grid">
          <div
            v-for="cell in calendarDays"
            :key="cell.key"
            class="sr-cal__cell"
            :class="{
              'sr-cal__cell--other': !cell.inMonth,
              'sr-cal__cell--start': cell.isStart,
              'sr-cal__cell--end': cell.isEnd,
              'sr-cal__cell--today': cell.isToday && !cell.isStart && !cell.isEnd
            }"
            @click="onPickDay(cell.date)"
          >
            <span class="sr-cal__day">{{ cell.day }}</span>
          </div>
        </div>
        <div class="sr-cal__foot">
          <span class="sr-cal__reset" @click="resetPicker">还原</span>
          <span class="sr-cal__tip">{{ pickTip }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import moment from 'moment'
  import Vue from 'vue'
  import { getAction, postAction } from '@/api/manage'
  import { findBillDetailByNumber } from '@/api/api'
  import { getMpListShort } from '@/utils/util'
  import MobileModalPage from '@/components/mobile/MobileModalPage'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import { LabelPrintModal } from '@/views/material/labelPrint'
  import { extractDeliveryValues, extractDeliveryRows } from '@/views/material/labelPrint/config/formFields/deliveryForm'
  import { extractAddressValues } from '@/views/material/labelPrint/utils/addressFormFields'
  import { extractRetailSaleValues, extractReceiptRows } from '@/views/material/labelPrint/utils/retailSaleFormFields'
  import { saveLabelEditSnapshot } from '@/views/material/labelPrint/utils/labelEditSnapshot'
  import { groupBillGoodsRows } from '@/views/material/utils/materialDisplay'
  import { buildPrintGoodsItems } from '@/views/material/utils/goodsCardStandard'
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'

  export default {
    name: 'SaleReportSheet',
    components: { MobileModalPage, MobileProductCard, LabelPrintModal },
    props: {
      visible: { type: Boolean, default: false },
      // 页面标题：默认销售报表，复用页面（如销售退货）可覆盖
      title: { type: String, default: '销售报表' }
    },
    data() {
      return {
        loading: false,
        // 统计区间：默认今天（起点=终点即单日）
        dateStart: moment().format('YYYY-MM-DD'),
        dateEnd: moment().format('YYYY-MM-DD'),
        // 日期区间选择面板
        pickerVisible: false,
        pickerMonth: moment(),
        pickStart: null,
        pickEnd: null,
        // 0=等待点击起点，1=等待点击终点
        pickStage: 0,
        weekLabels: ['周日', '周一', '周二', '周三', '周四', '周五', '周六'],
        // 成本合计是否可见（由后端按角色「屏蔽库存成本价」授权返回）
        showCost: true,
        rows: []
      }
    },
    computed: {
      // 区间文案：同一天显示单日，否则显示起止
      dateRangeText() {
        if (this.dateStart === this.dateEnd) return this.dateStart
        return this.dateStart + ' ~ ' + this.dateEnd
      },
      // 选择提示：第一次点击提示选起点，第二次点击提示选终点
      pickTip() {
        return this.pickStage === 0 ? '请选择开始日期' : '再点一次同一日期为单日，点其他日期统计区间'
      },
      // 当月日历：周日开头的 6 行
      calendarDays() {
        const month = this.pickerMonth || moment()
        const first = month.clone().startOf('month')
        // 固定周日开头（不依赖 moment locale）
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
      // 按单据号分组：一单一张卡片，保持接口返回的倒序
      bills() {
        const map = new Map()
        this.rows.forEach(row => {
          const key = row.number
          let bill = map.get(key)
          if (!bill) {
            bill = {
              key: key,
              billId: row.billId,
              number: row.number,
              status: row.status,
              operTime: row.operTime,
              userName: row.userName,
              customerName: row.customerName,
              items: []
            }
            map.set(key, bill)
          }
          bill.items.push(row)
        })
        const bills = Array.from(map.values())
        // 商品卡片行：套餐子件合并为一张套餐卡片，普通商品一行一张
        bills.forEach(bill => {
          bill.goods = groupBillGoodsRows(bill.items)
          // 商品卡片数据统一由装配模块生成（套餐组合串走 specJson 保留完整内容）
          bill.goods.forEach(good => {
            const cardOptions = {
              name: good.name,
              specLines: (good.specJson && good.specJson.length) ? good.specJson : good.specLines,
              price: ''
            }
            if (good.imgUrl) cardOptions.image = good.imgUrl
            good.card = buildGoodsCardModel(good, cardOptions)
          })
          bill.qty = bill.goods.reduce((sum, good) => sum + (Number(good.qty) || 0), 0)
        })
        return bills
      },
      totalQty() {
        return this.bills.reduce((sum, bill) => sum + (Number(bill.qty) || 0), 0)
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
        return this.discountTextByAmount(this.retailTotal, this.settleTotal)
      }
    },
    watch: {
      visible(val) {
        if (val) {
          // 每次打开默认统计今天
          this.dateStart = moment().format('YYYY-MM-DD')
          this.dateEnd = this.dateStart
          this.pickerVisible = false
          this.loadData()
        }
      }
    },
    methods: {
      // 打开日期区间面板，从当前区间所在月份开始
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
      // 还原到本月，重新开始选择
      resetPicker() {
        this.pickerMonth = moment()
        this.pickStart = null
        this.pickEnd = null
        this.pickStage = 0
      },
      // 点选日期：第一次为起点；第二次点同一日期统计单日，点不同日期统计区间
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
      // 应用区间并重新汇总
      applyRange(start, end) {
        this.dateStart = start.format('YYYY-MM-DD')
        this.dateEnd = end.format('YYYY-MM-DD')
        this.pickerVisible = false
        this.pickStage = 0
        this.loadData()
      },
      // 所选区间已售商品：按单据顺序返回（最近在前）
      loadData() {
        this.loading = true
        getAction('/depotHead/findSaleItemList', {
          beginTime: this.dateStart,
          endTime: this.dateEnd
        }).then(res => {
          const data = (res && res.code === 200 && res.data) ? res.data : {}
          const list = (data.rows) ? data.rows : []
          // 后端明确返回 false 时隐藏成本合计，缺省保持可见以兼容旧接口
          this.showCost = data.showCost !== false
          this.rows = list
          this.loading = false
        }).catch(() => {
          this.rows = []
          this.loading = false
        })
      },
      // 审核 / 反审核：按单据 id 批量设置状态，成功后刷新报表
      billSetStatus(bill, status) {
        if (!bill || !bill.billId) {
          this.$message.warning('单据信息缺失，无法操作')
          return
        }
        const that = this
        this.$confirm({
          title: '确认操作',
          content: status === 1 ? '是否审核该单据?' : '是否反审核该单据?',
          onOk () {
            return postAction('/depotHead/batchSetStatus', { status: status, ids: bill.billId + ',' }).then(res => {
              if (res && res.code === 200) {
                that.$message.success(status === 1 ? '审核成功' : '反审核成功')
                that.loadData()
              } else if (res && res.data) {
                that.$message.warning(res.data.message || res.data)
              }
            })
          }
        })
      },
      // 打印小票：取单据详情补全会员/仓库/收银方式，按报表行组装小票快照后打开打印预览
      printReceipt(bill) {
        if (!bill || !bill.number) {
          this.$message.warning('单据编号缺失，无法打印小票')
          return
        }
        findBillDetailByNumber({ number: bill.number }).then(res => {
          this.openReceiptPrint(bill, (res && res.code === 200 && res.data) ? res.data : {})
        }).catch(() => this.openReceiptPrint(bill, {}))
      },
      openReceiptPrint(bill, detail) {
        const d = detail || {}
        const retail = this.billRetail(bill)
        const settle = this.billSettle(bill)
        // 套餐商品按一行输出（名称=套餐名称，规格=组合串），不拆分子件
        const items = this.printGoods(bill)
        const values = extractRetailSaleValues({
          number: bill.number,
          date: bill.operTime,
          memberName: d.organName || '',
          depotName: d.depotName || '',
          payType: d.payType || '',
          qtyTotal: this.qty(this.billQty(bill)),
          goodsAmount: this.fmt(retail),
          discount: this.billDiscountText(bill),
          discountAmount: this.fmt(Math.max(0, retail - settle)),
          amountTotal: this.fmt(settle),
          items: items
        })
        const rows = extractReceiptRows(items, {
          specLines: item => item.specLines,
          settle: item => item.settle
        })
        saveLabelEditSnapshot({
          type: 'receipt',
          number: bill.number,
          values: values,
          rows: rows
        })
        const modal = this.$refs.receiptPrintModal
        if (modal && typeof modal.openByType === 'function') {
          this.$nextTick(() => modal.openByType('receipt'))
        }
      },
      // 发货：取单据详情与商品明细，组装发货单快照后打开打印预览
      deliverBill(bill) {
        if (!bill || !bill.number) {
          this.$message.warning('单据编号缺失，无法打印发货单')
          return
        }
        findBillDetailByNumber({ number: bill.number }).then(res => {
          this.openDeliveryPrint(bill, (res && res.code === 200 && res.data) ? res.data : {})
        }).catch(() => this.openDeliveryPrint(bill, {}))
      },
      openDeliveryPrint(bill, detail) {
        const d = detail || {}
        const headerId = d.id || bill.billId
        if (!headerId) {
          this.$message.warning('单据信息缺失，无法打印发货单')
          return
        }
        getAction('/depotItem/getDetailList', {
          headerId: headerId,
          mpList: getMpListShort(Vue.ls.get('materialPropertyList')),
          linkType: 'basic',
          isReadOnly: '0'
        }).then(res => {
          const items = (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
          if (items.length === 0) {
            this.$message.warning('商品明细为空，无法打印发货单')
            return
          }
          // 套餐子件合并为一行（名称=套餐名称，规格=组合串），不拆分
          const goods = buildPrintGoodsItems(groupBillGoodsRows(items))
          const values = extractDeliveryValues({
            bill: Object.assign({}, bill, d),
            member: {
              contacts: d.contacts || bill.contacts,
              telephone: d.telephone || bill.telephone,
              address: d.address || bill.address
            },
            items: goods
          })
          const rows = extractDeliveryRows(goods, { spec: item => item.specText })
          rows.forEach((row, i) => {
            row.raw = goods[i]
          })
          saveLabelEditSnapshot({
            type: 'delivery',
            number: bill.number,
            values: values,
            rows: rows
          })
          const modal = this.$refs.deliveryPrintModal
          if (modal && typeof modal.openByType === 'function') {
            this.$nextTick(() => modal.openByType('delivery'))
          }
        }).catch(() => {
          this.$message.warning('商品明细加载失败，无法打印发货单')
        })
      },
      // 快递单：取单据详情补全收件信息，商品明细按套餐合并后打开快递单模板
      printExpress(bill) {
        if (!bill || !bill.number) {
          this.$message.warning('单据编号缺失，无法打印快递单')
          return
        }
        findBillDetailByNumber({ number: bill.number }).then(res => {
          this.openExpressPrint(bill, (res && res.code === 200 && res.data) ? res.data : {})
        }).catch(() => this.openExpressPrint(bill, {}))
      },
      openExpressPrint(bill, detail) {
        const d = detail || {}
        const goods = this.printGoods(bill)
        if (goods.length === 0) {
          this.$message.warning('商品明细为空，无法打印快递单')
          return
        }
        const rows = extractDeliveryRows(goods, {
          spec: item => item.specText
        })
        rows.forEach((row, i) => {
          row.raw = goods[i]
        })
        const values = extractAddressValues({
          form: {
            contacts: d.contacts || '',
            telephone: d.telephone || '',
            address: d.address || '',
            account: '',
            remark: d.remark || ''
          },
          goods: rows.map(row => row.name).filter(Boolean).join('、'),
          goodsRows: rows
        })
        saveLabelEditSnapshot({
          type: 'express',
          number: bill.number,
          values: values,
          rows: rows
        })
        const modal = this.$refs.receiptPrintModal
        if (modal && typeof modal.openByType === 'function') {
          this.$nextTick(() => modal.openByType('express', { title: '快递单打印', record: values }))
        }
      },
      // 打印用商品行：套餐合并为一行（单价按零售额折算、金额按结算额）
      printGoods(bill) {
        return buildPrintGoodsItems((bill && bill.goods) || [])
      },
      // 单据汇总：数量
      billQty(bill) {
        return bill.qty
      },
      // 单据汇总：零售价合计
      billRetail(bill) {
        return bill.items.reduce((sum, row) => sum + (Number(row.unitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 单据汇总：结算合计
      billSettle(bill) {
        return bill.items.reduce((sum, row) => sum + (Number(row.realUnitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 单据折扣：结算合计/零售价合计
      billDiscountText(bill) {
        return this.discountTextByAmount(this.billRetail(bill), this.billSettle(bill))
      },
      // 折扣：按金额折算，保留一位小数，无折扣显示10折
      discountTextByAmount(retail, settle) {
        if (!retail || !settle) return '—'
        const discount = settle / retail * 10
        if (discount > 9.95) return '10折'
        if (discount < 0.05) return '0折'
        return parseFloat(discount.toFixed(1)) + '折'
      },
      // 数量：去掉多余小数位
      qty(value) {
        return String(Number(value) || 0)
      },
      fmt(value) {
        return (Number(value) || 0).toFixed(2)
      }
    }
  }
</script>

<style scoped>
.sr-root {
  position: relative;
}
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
/* 日期区间触发按钮：位于日期行右侧 */
.sr-date-trigger {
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
/* 汇总五项：列宽按下方数值的半角字符位分配（数量3/零售价10/成本10/折扣5/结算10），
   标题与数值在各自列内居中，列间剩余留白均分，数量列贴左；
   未授权成本合计时少一列，列宽同步收缩 */
.sr-summary__grid {
  margin-top: 8px;
  display: grid;
  grid-template-columns: 3ch 10ch 10ch 5ch 10ch;
  justify-content: space-between;
  font-size: 13px;
}
.sr-summary__grid--no-cost {
  grid-template-columns: 3ch 10ch 5ch 10ch;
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
/* 当日销售单卡片 */
.sr-bill {
  padding: 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 10px;
}
.sr-goods {
  display: block;
  height: auto;
  margin: 0;
}
.sr-goods + .sr-goods {
  margin-top: 8px;
}
/* 报表卡片：商品名称比标准商品卡片小两个字号；规格比名称小一个字号 */
.sr-goods ::v-deep .mpc-card__name {
  font-size: 15px;
}
.sr-goods ::v-deep .mpc-card__spec {
  font-size: 14px;
}
.sr-goods__qty {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 2px;
}
.sr-goods__qty span {
  font-size: 12px;
  color: #999;
}
.sr-goods__qty em {
  font-style: normal;
  font-size: 15px;
  font-weight: 600;
  color: #333;
}
/* 虚线分隔后：单据汇总 */
.sr-bill__summary {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #f0f0f0;
}
.sr-bill__summary .sr-kv {
  align-items: center;
  text-align: center;
}
.sr-bill__summary .sr-kv span {
  font-size: 11px;
}
.sr-bill__summary .sr-kv em {
  font-size: 13px;
}
/* 顶部：单号/日期/开单人 */
.sr-bill__head {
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
.sr-bill__head .sr-bill__number {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
/* 客户/会员：位于日期右侧 */
.sr-bill__customer {
  font-size: 12px;
  font-weight: 600;
  color: #1890ff;
}
/* 开单人：卡片最下方左侧 */
/* 开单人：与按钮同行，靠左；按钮靠右 */
.sr-bill__foot {
  margin-right: auto;
  font-size: 11px;
  color: #999;
  white-space: nowrap;
}
/* 底部：审核/反审核、打印小票、发货 */
.sr-bill__actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}
.sr-bill__actions .ant-btn {
  margin-left: 0;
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
/* 日期区间选择面板：位于销售报表演板页之上 */
.sr-cal-mask {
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
.sr-cal {
  width: 100%;
  max-width: 360px;
  padding: 16px 14px 12px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.18);
}
.sr-cal__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 4px 10px;
}
.sr-cal__month {
  font-size: 17px;
  font-weight: 600;
  color: #222;
}
.sr-cal__nav {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 17px;
  color: #333;
}
.sr-cal__nav .anticon {
  cursor: pointer;
}
.sr-cal__week {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  padding-bottom: 6px;
  font-size: 13px;
  color: #666;
  text-align: center;
}
.sr-cal__grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  row-gap: 6px;
}
.sr-cal__cell {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 40px;
  cursor: pointer;
}
.sr-cal__day {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  font-size: 17px;
  color: #222;
}
.sr-cal__cell--other .sr-cal__day {
  color: #c8c8c8;
}
.sr-cal__cell--today .sr-cal__day {
  color: #1677ff;
  font-weight: 600;
}
.sr-cal__cell--start .sr-cal__day,
.sr-cal__cell--end .sr-cal__day {
  background: #d6e9ff;
  color: #1f6fe5;
  font-weight: 600;
}
.sr-cal__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}
.sr-cal__reset {
  padding: 6px 14px;
  border-radius: 16px;
  background: #f2f4f7;
  font-size: 14px;
  color: #333;
  cursor: pointer;
}
.sr-cal__tip {
  flex: 1;
  text-align: right;
  font-size: 12px;
  color: #999;
}
</style>
