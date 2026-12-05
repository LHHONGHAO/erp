<template>
  <!-- 底部数据模块：合计数量 / 合计金额 / 折扣 / 结算金额 -->
  <mobile-bottom-bar>
    <template #left>
      <div class="mbd-metrics">
        <div class="mbd-item">
          <span class="mbd-label">{{ text.totalQty }}</span>
          <span class="mbd-value">{{ count }}</span>
        </div>
        <div class="mbd-item">
          <span class="mbd-label">{{ text.totalAmount }}</span>
          <span class="mbd-value mbd-value--amount">¥{{ totalText }}</span>
        </div>
        <div class="mbd-item mbd-item--editable" @click="$emit('edit-discount')">
          <span class="mbd-label">{{ text.discount }}</span>
          <span class="mbd-value mbd-value--discount">
            {{ discountText }}<span class="mbd-unit">{{ text.discountUnit }}</span>
            <a-icon type="edit" class="mbd-edit" />
          </span>
        </div>
        <div class="mbd-item mbd-item--editable" @click="$emit('edit-settle')">
          <span class="mbd-label">{{ amountLabel }}</span>
          <span class="mbd-value mbd-value--amount">
            ¥{{ settleText }}
            <a-icon type="edit" class="mbd-edit" />
          </span>
        </div>
      </div>
    </template>
  </mobile-bottom-bar>
</template>

<script>
  import MobileBottomBar from '@/components/mobile/MobileBottomBar'
  import { BILL_CONTEXT_KEY, defaultBillContext } from './context/billContext'

  /**
   * 单据底部数据模块：数量、合计、折扣、结算金额
   * 只负责展示与编辑事件，金额计算由页面维护。
   */
  export default {
    name: 'MobileBillData',
    components: { MobileBottomBar },
    inject: {
      billCtx: { from: BILL_CONTEXT_KEY, default: () => defaultBillContext() }
    },
    props: {
      count: { type: [Number, String], default: 0 },
      totalText: { type: String, default: '0.00' },
      discountText: { type: String, default: '10.0' },
      settleText: { type: String, default: '0.00' },
      amountLabel: { type: String, default: '结算金额' }
    },
    computed: {
      text () {
        return this.billCtx.text || {}
      }
    }
  }
</script>

<style lang="less" scoped>
  .mbd-metrics {
    width: 100%;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    align-items: flex-end;
  }
  .mbd-item {
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
  }
  .mbd-label {
    font-size: 12px;
    line-height: 18px;
    color: var(--mb-text3, #999);
    white-space: nowrap;
  }
  .mbd-value {
    font-size: 16px;
    line-height: 24px;
    font-weight: 600;
    color: var(--mb-text, #333);
    white-space: nowrap;
  }
  .mbd-value--amount {
    color: var(--mb-danger, #f5222d);
  }
  .mbd-value--discount {
    display: flex;
    align-items: center;
    gap: 2px;
    color: var(--mb-primary, #1890ff);
  }
  .mbd-unit {
    font-size: 11px;
    font-weight: 400;
    color: var(--mb-text3, #999);
  }
  .mbd-item--editable {
    cursor: pointer;
    .mbd-edit {
      margin-left: 2px;
      font-size: 12px;
      color: var(--mb-danger, #f5222d);
      opacity: 0.65;
    }
  }
</style>
