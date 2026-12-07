<template>
  <!-- 采购订单报表：标准报表页面 + 请购单转采购单业务插槽 -->
  <mobile-report-sheet
    :visible="visible"
    :title="title"
    :loader="loadApplyRows"
    empty-text="所选日期暂无待采购请购单"
    partner-fallback="未指定供应商"
    @close="$emit('close')">
    <!-- 汇总：请购单数、请购数量、已采购、待采购 -->
    <template #summary="{ rows, bills }">
      <div class="pr-summary__grid">
        <div class="pr-kv">
          <span>请购单</span>
          <em>{{ bills.length }}</em>
        </div>
        <div class="pr-kv">
          <span>请购数量</span>
          <em>{{ qty(totalOper(rows)) }}</em>
        </div>
        <div class="pr-kv">
          <span>已采购</span>
          <em>{{ qty(totalFinish(rows)) }}</em>
        </div>
        <div class="pr-kv pr-kv--total">
          <span>待采购</span>
          <em>{{ qty(totalPending(rows)) }}</em>
        </div>
      </div>
    </template>

    <!-- 单据头：请购单号/日期/供应商/状态 -->
    <template #bill-header="{ bill }">
      <div class="pr-bill__head">
        <span class="pr-bill__number">{{ bill.number }}</span>
        <span class="pr-bill__time">{{ bill.operTime }}</span>
        <span class="pr-bill__supplier"><i>供应商：</i>{{ bill.organName || '-' }}</span>
        <span v-if="String(bill.status) !== '0'" class="pr-bill__status" :class="'pr-bill__status--' + bill.status">{{ statusText(bill.status) }}</span>
      </div>
    </template>

    <!-- 商品明细：右侧显示请购数量与已采购数量 -->
    <template #goods="{ bill }">
      <mobile-product-card
        v-for="(good, index) in bill.goods"
        :key="index"
        class="pr-goods"
        :card="good.card">
        <template #side>
          <div class="pr-goods__qty">
            <span>数量</span>
            <em>{{ qty(good.qty) }}</em>
            <span class="pr-goods__finish">已采 {{ qty(goodFinish(good)) }}</span>
          </div>
        </template>
      </mobile-product-card>
    </template>

    <!-- 单据汇总 -->
    <template #bill-summary="{ bill }">
      <div class="pr-bill__summary">
        <div class="pr-kv">
          <span>数量</span>
          <em>{{ qty(bill.qty) }}</em>
        </div>
        <div class="pr-kv">
          <span>已采购</span>
          <em>{{ qty(bill.finishQty) }}</em>
        </div>
        <div class="pr-kv pr-kv--total">
          <span>待采购</span>
          <em>{{ qty(bill.pendingQty) }}</em>
        </div>
      </div>
    </template>

    <!-- 单据操作：订单入库 / 生成采购单 -->
    <template #bill-actions="{ bill }">
      <div class="pr-bill__actions">
        <span class="pr-bill__foot">开单：{{ bill.userName || '-' }}</span>
        <a-button
          size="small"
          :disabled="bill.pendingQty <= 0"
          @click="generateInbound(bill)">订单入库</a-button>
        <a-button
          size="small"
          type="primary"
          :disabled="bill.pendingQty <= 0"
          @click="generateOrder(bill)">生成采购单</a-button>
      </div>
    </template>
  </mobile-report-sheet>
</template>

<script>
  import Vue from 'vue'
  import moment from 'moment'
  import { getAction } from '@/api/manage'
  import { getMpListShort } from '@/utils/util'
  import MobileReportSheet from '@/components/mobile/report/MobileReportSheet'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import { savePurchaseOrderPrefill, savePurchaseInPrefill } from '@/components/mobile/bill/utils/billPrefill'

  /**
   * 采购订单报表（手机端）
   * 数据源：未审核/已审核/部分采购的请购单，按请购单汇总商品与数量；
   * 操作：把请购单中尚未采购的明细带入采购订单开单页或采购入库开单页。
   */
  export default {
    name: 'PurchaseReportSheet',
    components: { MobileReportSheet, MobileProductCard },
    props: {
      visible: { type: Boolean, default: false },
      title: { type: String, default: '采购订单' }
    },
    methods: {
      // 先加载请购单头，再逐单加载明细，拼成标准报表明细行
      loadApplyRows(params) {
        return getAction('/depotHead/list', {
          search: JSON.stringify({
            type: '其它',
            subType: '请购单',
            // 请购单实际保存为未审核(0)，需与已审核(1)、部分采购(3)一起加载，否则列表为空
            status: '0,1,3',
            beginTime: params.beginTime,
            endTime: params.endTime
          }),
          currentPage: 1,
          pageSize: 50,
          field: 'id,number,organId,organName,operTime,operTimeStr,userName,status'
        }).then(res => {
          const headers = (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
          if (!headers.length) return { code: 200, data: { rows: [] } }
          return Promise.all(headers.map(header => this.loadApplyItems(header))).then(groups => {
            const rows = groups.reduce((list, items) => list.concat(items), [])
            return { code: 200, data: { rows: rows } }
          })
        })
      },
      // 单张请购单明细：把单据头字段并入每一行，供报表分组使用
      loadApplyItems(header) {
        return getAction('/depotItem/getDetailList', {
          headerId: header.id,
          mpList: getMpListShort(Vue.ls.get('materialPropertyList')),
          linkType: 'basic',
          isReadOnly: '0'
        }).then(res => {
          const items = (res && res.code === 200 && res.data && res.data.rows) ? res.data.rows : []
          return items.map(item => Object.assign({}, item, {
            billId: header.id,
            number: header.number,
            status: header.status,
            operTime: header.operTimeStr || (header.operTime ? moment(header.operTime).format('YYYY-MM-DD HH:mm') : ''),
            userName: header.userName,
            organId: header.organId,
            organName: header.organName,
            linkApply: header.linkApply
          }))
        }).catch(() => [])
      },
      statusText(status) {
        const map = { '0': '未审核', '1': '已审核', '2': '完成采购', '3': '部分采购', '9': '审核中' }
        return map[String(status)] || '已审核'
      },
      // 商品卡片已采购数量：套餐合并后按子件累加
      goodFinish(good) {
        return (good.rows || []).reduce((sum, row) => sum + (Number(row.finishNumber) || 0), 0)
      },
      totalOper(rows) {
        return (rows || []).reduce((sum, row) => sum + (Number(row.operNumber) || 0), 0)
      },
      totalFinish(rows) {
        return (rows || []).reduce((sum, row) => sum + (Number(row.finishNumber) || 0), 0)
      },
      totalPending(rows) {
        return (rows || []).reduce((sum, row) => {
          return sum + Math.max(0, (Number(row.operNumber) || 0) - (Number(row.finishNumber) || 0))
        }, 0)
      },
      // 尚未采购的明细：数量取 请购数量 - 已采购数量
      pendingItems(bill) {
        return (bill.items || [])
          .filter(item => (Number(item.operNumber) || 0) > (Number(item.finishNumber) || 0))
          .map(item => Object.assign({}, item, {
            operNumber: (Number(item.operNumber) || 0) - (Number(item.finishNumber) || 0)
          }))
      },
      // 生成采购单：只带入尚未采购的数量，写入预填数据后切换到标准开单页
      generateOrder(bill) {
        if (!bill) return
        if (bill.pendingQty <= 0) {
          this.$message.warning('该请购单已全部采购')
          return
        }
        const items = this.pendingItems(bill)
        if (!items.length) {
          this.$message.warning('该请购单已全部采购')
          return
        }
        savePurchaseOrderPrefill({
          applyNumber: bill.number,
          organId: bill.organId,
          organName: bill.organName,
          items: items
        })
        this.$emit('generate', { bill: bill, items: items })
      },
      // 订单入库：把尚未采购的明细带入采购入库开单页
      generateInbound(bill) {
        if (!bill) return
        if (bill.pendingQty <= 0) {
          this.$message.warning('该请购单已无待入库数量')
          return
        }
        const items = this.pendingItems(bill)
        if (!items.length) {
          this.$message.warning('该请购单已无待入库数量')
          return
        }
        savePurchaseInPrefill({
          applyNumber: bill.number,
          organId: bill.organId,
          organName: bill.organName,
          items: items
        })
        this.$emit('inbound', { bill: bill, items: items })
      },
      qty(value) {
        return String(Number(value) || 0)
      }
    }
  }
</script>

<style scoped>
/* 顶部汇总四项 */
.pr-summary__grid {
  margin-top: 8px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
  font-size: 13px;
}
.pr-summary__grid .pr-kv {
  align-items: center;
  text-align: center;
}
.pr-summary__grid .pr-kv span {
  font-size: 11px;
  color: #999;
  white-space: nowrap;
}
.pr-summary__grid .pr-kv em {
  font-style: normal;
  font-size: 13px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
}
.pr-summary__grid .pr-kv--total em {
  font-size: 15px;
  color: #f5222d;
}
/* 单据头 */
.pr-bill__head {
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
.pr-bill__number {
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
.pr-bill__supplier {
  font-size: 12px;
  font-weight: 600;
  color: #1890ff;
}
.pr-bill__supplier i {
  font-style: normal;
  font-weight: 400;
  color: #999;
  margin-right: 1px;
}
.pr-bill__status {
  padding: 0 6px;
  border-radius: 4px;
  font-size: 10px;
  line-height: 18px;
  background: #f6ffed;
  color: #52c41a;
}
.pr-bill__status--3 {
  background: #e6f7ff;
  color: #1890ff;
}
.pr-bill__status--0,
.pr-bill__status--9 {
  background: #fff1f0;
  color: #f5222d;
}
/* 商品卡片 */
.pr-goods {
  display: flex;
  height: auto;
  margin: 0;
  /* 外层 .pr-bill 白卡是唯一卡片：内层标准卡片重置为透明行 */
  background: transparent;
  border: 0;
  border-radius: 0;
}
.pr-goods + .pr-goods {
  margin-top: 8px;
}
.pr-goods__qty {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 2px;
}
.pr-goods__qty span {
  font-size: 12px;
  color: #999;
}
.pr-goods__qty em {
  font-style: normal;
  font-size: 15px;
  font-weight: 600;
  color: #333;
}
.pr-goods__finish {
  font-size: 10px !important;
  color: #8c8c8c !important;
}
/* 单据汇总 */
.pr-bill__summary {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 4px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #f0f0f0;
}
.pr-bill__summary .pr-kv {
  align-items: center;
  text-align: center;
}
.pr-bill__summary .pr-kv span {
  font-size: 11px;
}
.pr-bill__summary .pr-kv em {
  font-size: 13px;
}
/* 操作 */
.pr-bill__actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}
.pr-bill__actions .ant-btn {
  margin-left: 0;
}
.pr-bill__foot {
  margin-right: auto;
  font-size: 11px;
  color: #999;
  white-space: nowrap;
}
.pr-kv {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.pr-kv span {
  font-size: 12px;
  color: #999;
}
.pr-kv em {
  font-style: normal;
  font-size: 14px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
}
.pr-kv--total em {
  color: #f5222d;
}
</style>
