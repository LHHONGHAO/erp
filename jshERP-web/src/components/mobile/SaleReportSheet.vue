<template>
  <!-- 销售报表：标准报表页面 + 销售单业务插槽 -->
  <mobile-report-sheet
    ref="reportSheet"
    :visible="visible"
    :title="title"
    :loader="loadReport"
    empty-text="今日暂无销售单"
    partner-fallback="零售"
    @close="$emit('close')">
    <!-- 汇总：数量、零售价合计、成本合计、折扣、结算合计 -->
    <template #summary="{ rows, bills, meta }">
      <div class="sr-summary__grid" :class="{ 'sr-summary__grid--no-cost': isCostHidden(meta) }">
        <div class="sr-kv">
          <span>数量</span>
          <em>{{ qty(totalQty(bills)) }}</em>
        </div>
        <div class="sr-kv">
          <span>零售价合计</span>
          <em>¥{{ fmt(retailTotal(rows)) }}</em>
        </div>
        <div v-if="!isCostHidden(meta)" class="sr-kv">
          <span>成本合计</span>
          <em>¥{{ fmt(costTotal(rows)) }}</em>
        </div>
        <div class="sr-kv">
          <span>折扣</span>
          <em>{{ totalDiscountText(rows) }}</em>
        </div>
        <div class="sr-kv sr-kv--total">
          <span>结算合计</span>
          <em>¥{{ fmt(settleTotal(rows)) }}</em>
        </div>
      </div>
    </template>

    <!-- 单据头：单号/日期/客户 -->
    <template #bill-header="{ bill }">
      <div class="sr-bill__head">
        <span class="sr-bill__number">{{ bill.number }}</span>
        <span class="sr-bill__time">{{ bill.operTime }}</span>
        <span class="sr-bill__customer">{{ bill.customerName || '零售' }}</span>
      </div>
    </template>

    <!-- 商品明细：数量显示在卡片右侧 -->
    <template #goods="{ bill }">
      <mobile-product-card
        v-for="(good, index) in bill.goods"
        :key="index"
        class="sr-goods"
        :card="good.card">
        <template #side>
          <div class="sr-goods__qty">
            <span>数量</span>
            <em>{{ qty(good.qty) }}</em>
          </div>
        </template>
      </mobile-product-card>
    </template>

    <!-- 单据汇总 -->
    <template #bill-summary="{ bill }">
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
    </template>

    <!-- 单据操作：打印与审核 -->
    <template #bill-actions="{ bill }">
      <div class="sr-bill__actions">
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
    </template>

    <!-- 小票 / 发货单打印弹层：按单号取详情后直接预览打印 -->
    <template #extra>
      <label-print-modal ref="receiptPrintModal" />
      <label-print-modal ref="deliveryPrintModal" />
    </template>
  </mobile-report-sheet>
</template>

<script>
  import Vue from 'vue'
  import { getAction, postAction } from '@/api/manage'
  import { findBillDetailByNumber } from '@/api/api'
  import { getMpListShort } from '@/utils/util'
  import MobileReportSheet from '@/components/mobile/report/MobileReportSheet'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import { LabelPrintModal } from '@/views/material/labelPrint'
  import { extractDeliveryValues, extractDeliveryRows } from '@/views/material/labelPrint/config/formFields/deliveryForm'
  import { extractAddressValues } from '@/views/material/labelPrint/utils/addressFormFields'
  import { extractRetailSaleValues, extractReceiptRows } from '@/views/material/labelPrint/utils/retailSaleFormFields'
  import { saveLabelEditSnapshot } from '@/views/material/labelPrint/utils/labelEditSnapshot'
  import { groupBillGoodsRows } from '@/views/material/utils/materialDisplay'
  import { buildPrintGoodsItems } from '@/views/material/utils/goodsCardStandard'

  export default {
    name: 'SaleReportSheet',
    components: { MobileReportSheet, MobileProductCard, LabelPrintModal },
    props: {
      visible: { type: Boolean, default: false },
      // 页面标题：默认销售报表，复用页面（如销售退货）可覆盖
      title: { type: String, default: '销售报表' }
    },
    methods: {
      // 标准报表数据加载：所选区间已售商品，按单据顺序返回（最近在前）
      loadReport(params) {
        return getAction('/depotHead/findSaleItemList', {
          beginTime: params.beginTime,
          endTime: params.endTime
        })
      },
      // 后端明确返回 false 时隐藏成本合计，缺省保持可见以兼容旧接口
      isCostHidden(meta) {
        return !!meta && meta.showCost === false
      },
      totalQty(bills) {
        return (bills || []).reduce((sum, bill) => sum + (Number(bill.qty) || 0), 0)
      },
      // 零售价合计（原价）
      retailTotal(rows) {
        return (rows || []).reduce((sum, row) => sum + (Number(row.unitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 成本合计
      costTotal(rows) {
        return (rows || []).reduce((sum, row) => sum + (Number(row.costPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 结算合计（折后）
      settleTotal(rows) {
        return (rows || []).reduce((sum, row) => sum + (Number(row.realUnitPrice) || 0) * (Number(row.operNumber) || 0), 0)
      },
      // 整单折扣：结算合计/零售价合计
      totalDiscountText(rows) {
        return this.discountTextByAmount(this.retailTotal(rows), this.settleTotal(rows))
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
          // 手机端报表演板页层级为 2900/3000，默认 1000 的确认弹层会被压在页面下方
          zIndex: 3500,
          onOk () {
            return postAction('/depotHead/batchSetStatus', { status: status, ids: bill.billId + ',' }).then(res => {
              if (res && res.code === 200) {
                that.$message.success(status === 1 ? '审核成功' : '反审核成功')
                that.triggerReload()
              } else if (res && res.data) {
                that.$message.warning(res.data.message || res.data)
              }
            })
          }
        })
      },
      // 审核后刷新标准报表：通过重新加载当前日期区间
      triggerReload() {
        const sheet = this.$refs.reportSheet
        if (sheet && typeof sheet.loadData === 'function') sheet.loadData()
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
/* 顶部汇总五项：列宽按下方数值的半角字符位分配（数量3/零售价10/成本10/折扣5/结算10），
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
/* 卡片根节点本身是 flex：这里必须显式保持 flex，否则会把左图右文覆盖成上下排列 */
.sr-goods {
  display: flex;
  height: auto;
  margin: 0;
  /* 外层单据白卡是唯一卡片：内层标准卡片重置为透明行 */
  background: transparent;
  border: 0;
  border-radius: 0;
}
.sr-goods + .sr-goods {
  margin-top: 8px;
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
</style>
