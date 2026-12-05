<template>
  <a-modal
    :visible="visible"
    :footer="null"
    :width="320"
    centered
    :bodyStyle="{ padding: '4px 16px 12px', maxHeight: '52vh', overflowY: 'auto' }"
    @cancel="close">
    <div slot="title" class="mhm-title">
      <span>{{ text.pending }}</span>
      <span class="mhm-count">{{ pendingCountText }}</span>
    </div>
    <div v-if="holds.length === 0" class="mhm-empty">{{ text.noPending }}</div>
    <div v-for="h in holds" :key="h.id" class="mhm-item" @click="$emit('resume', h)">
      <div class="mhm-main">
        <div class="mhm-no">{{ h.number || text.pendingEmptyNumber }}</div>
        <div class="mhm-sub">{{ h.time }} {{ holdMetaText(h) }}</div>
      </div>
      <div class="mhm-money">¥{{ h.amount }}</div>
      <a class="mhm-del" @click.stop="$emit('remove', h)">{{ text.delete }}</a>
    </div>
  </a-modal>
</template>

<script>
  import { BILL_CONTEXT_KEY, defaultBillContext } from './context/billContext'

  /**
   * 手机端未结算单据（挂单）列表模块
   * 仅展示与发出操作事件，挂单数据读写由页面负责。
   */
  export default {
    name: 'MobileHoldModal',
    inject: {
      billCtx: { from: BILL_CONTEXT_KEY, default: () => defaultBillContext() }
    },
    props: {
      visible: { type: Boolean, default: false },
      holds: { type: Array, default: () => [] }
    },
    computed: {
      text () {
        return this.billCtx.text || {}
      },
      pendingCountText () {
        return this.billCtx.t('pendingCount', { n: this.holds.length })
      }
    },
    methods: {
      holdMetaText (hold) {
        return this.billCtx.t('holdMeta', { count: hold.count, qty: hold.qty })
      },
      close () {
        this.$emit('update:visible', false)
      }
    }
  }
</script>

<style lang="less" scoped>
  .mhm-title {
    display: flex;
    align-items: baseline;
  }
  .mhm-count {
    margin-left: 8px;
    font-size: 12px;
    font-weight: 400;
    color: var(--mb-text3, #8c8c8c);
  }
  .mhm-empty {
    padding: 28px 0;
    text-align: center;
    font-size: 13px;
    color: var(--mb-text3, #999);
  }
  .mhm-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    margin-bottom: 8px;
    background: var(--mb-surface, #fff);
    border: 1px solid var(--mb-border, #e3e7ee);
    border-radius: var(--mb-radius-control, 10px);
    cursor: pointer;
    &:active {
      background: #f2f7fd;
    }
  }
  .mhm-main {
    flex: 1 1 auto;
    min-width: 0;
  }
  .mhm-no {
    font-size: 13px;
    font-weight: 500;
    color: var(--mb-text, #1f2937);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .mhm-sub {
    margin-top: 3px;
    font-size: 11px;
    color: var(--mb-text3, #8c8c8c);
  }
  .mhm-money {
    flex: 0 0 auto;
    font-size: 14px;
    font-weight: 600;
    color: var(--mb-text, #1f2937);
  }
  .mhm-del {
    flex: 0 0 auto;
    padding: 3px 6px;
    font-size: 11px;
    color: var(--mb-text3, #999);
  }
</style>
