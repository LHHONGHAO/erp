<template>
  <div class="mbi">
    <!-- 单号 / 日期 -->
    <div class="mbi-row">
      <div class="mbi-cell">
        <span class="mbi-label">{{ text.number }}</span>
        <span class="mbi-readonly">{{ number || text.autoNumber }}</span>
      </div>
      <div class="mbi-cell">
        <span class="mbi-label">{{ text.date }}</span>
        <span class="mbi-readonly">{{ billTime }}</span>
      </div>
    </div>
    <!-- 店铺 / 开单员 -->
    <div class="mbi-row">
      <div class="mbi-cell">
        <span class="mbi-label">{{ text.shop }}</span>
        <span class="mbi-readonly">{{ shopName }}</span>
      </div>
      <div class="mbi-cell">
        <span class="mbi-label">{{ text.operator }}</span>
        <span class="mbi-readonly">{{ operatorName }}</span>
      </div>
    </div>
    <!-- 收银方式 / 往来对象 -->
    <div class="mbi-row">
      <div v-if="bill.showPayType" class="mbi-cell mbi-cell--pay">
        <span class="mbi-label">{{ text.payType }}</span>
        <div class="mbi-field-wrap">
          <a-input :value="payOptionLabel(payType)" readOnly class="mbi-pay-input" @click="openPay">
            <a-icon slot="suffix" type="down" class="mbi-arrow" />
          </a-input>
          <div v-if="payVisible" class="mbi-mask" @click="payVisible = false"></div>
          <div v-if="payVisible" class="mbi-pay-panel">
            <div v-for="p in payOptions" :key="p" class="mbi-pay-option"
                 :class="{ active: payType === p }" @click="pickPay(p)">
              <span>{{ payOptionLabel(p) }}</span>
              <a-icon v-if="payType === p" type="check" />
            </div>
          </div>
        </div>
      </div>
      <div class="mbi-cell mbi-cell--partner">
        <span class="mbi-label">{{ text.partnerLabel }}</span>
        <div class="mbi-partner">
          <a-input :value="partnerText" readOnly :placeholder="text.partnerPlaceholder"
                   class="mbi-partner-input" @click="openPartner">
            <a-icon slot="suffix" type="down" class="mbi-arrow" />
          </a-input>
          <a-button v-if="bill.partnerAdd" icon="user-add" class="mbi-partner-add" @click="$emit('add-partner')" />
          <mobile-partner-picker
            ref="picker"
            :visible="partnerVisible"
            :value="partner"
            :type="bill.partner"
            :search-placeholder="text.partnerSearchPlaceholder"
            :empty-text="text.partnerEmptyText"
            :add-text="addText"
            @input="onPartnerInput"
            @close="partnerVisible = false"
            @add="$emit('add-partner')" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import MobilePartnerPicker from './MobilePartnerPicker'
  import { BILL_CONTEXT_KEY, defaultBillContext } from './context/billContext'

  /**
   * 手机端单据信息模块：单号/日期/店铺/开单员/收银方式/往来对象
   * 只负责展示与选择交互，单据数据保存由页面处理。
   */
  export default {
    name: 'MobileBillInfo',
    components: { MobilePartnerPicker },
    inject: {
      billCtx: { from: BILL_CONTEXT_KEY, default: () => defaultBillContext() }
    },
    props: {
      bill: { type: Object, required: true },
      number: { type: String, default: '' },
      billTime: { type: String, default: '' },
      shopName: { type: String, default: '' },
      operatorName: { type: String, default: '' },
      payType: { type: String, default: '' },
      partner: { type: Object, default: null }
    },
    data () {
      return {
        payVisible: false,
        partnerVisible: false
      }
    },
    computed: {
      text () {
        return this.billCtx.text || {}
      },
      payOptions () {
        return this.bill.payOptions || []
      },
      addText () {
        const map = {
          member: this.text.addMember,
          vendor: this.text.addSupplier,
          customer: this.text.addCustomer
        }
        return map[this.bill.partnerAdd] || ''
      },
      partnerText () {
        const p = this.partner
        if (!p) return ''
        if (this.bill.partner === 'supplier' || this.bill.partner === 'customer') {
          return [p.supplier, p.contacts].filter(Boolean).join(' ')
        }
        return [p.contacts, p.telephone].filter(Boolean).join(' ')
      }
    },
    methods: {
      // 收银方式展示文案可翻译，提交值仍使用原始业务值
      payOptionLabel (payType) {
        const labels = this.text.payOptionLabels || {}
        return labels[payType] || payType
      },
      openPay () {
        this.partnerVisible = false
        this.payVisible = true
      },
      pickPay (payType) {
        this.$emit('update:pay-type', payType)
        this.payVisible = false
      },
      openPartner () {
        this.payVisible = false
        this.partnerVisible = !this.partnerVisible
      },
      onPartnerInput (partner) {
        this.$emit('update:partner', partner)
        this.partnerVisible = false
      },
      // 新增往来对象后，按编号回查完整记录
      resolvePartner (keyword) {
        return this.$refs.picker ? this.$refs.picker.resolve(keyword) : Promise.resolve(null)
      },
      reloadPartners () {
        if (this.$refs.picker) this.$refs.picker.load()
      }
    }
  }
</script>

<style lang="less" scoped>
  .mbi {
    flex: none;
    margin: 8px 12px 6px;
    padding: 2px 12px;
    background: var(--mb-surface, #fff);
    border-radius: var(--mb-radius-card, 12px);
  }
  .mbi-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    padding: 4px 0;
    border-bottom: 1px solid var(--mb-border, #f0f0f0);
    &:last-child {
      border-bottom: none;
    }
  }
  .mbi-cell {
    position: relative;
    flex: 1 1 0;
    min-width: 0;
    display: flex;
    flex-direction: row;
    align-items: center;
  }
  .mbi-label {
    flex: 0 0 48px;
    width: 48px;
    margin-right: 6px;
    color: var(--mb-text3, #999);
    font-size: 12px;
    line-height: 16px;
    white-space: nowrap;
    text-align: left;
  }
  .mbi-readonly {
    flex: 1 1 0;
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    color: var(--mb-text, #1d2129);
    font-size: 13px;
    line-height: 20px;
  }
  .mbi-arrow {
    color: var(--mb-text3, #999);
    font-size: 11px;
  }
  .mbi-cell--pay {
    flex: 0 0 auto;
    .mbi-pay-input {
      flex: 0 0 84px;
      width: 84px;
    }
  }
  .mbi-field-wrap {
    position: relative;
    flex: 1;
    min-width: 0;
  }
  .mbi-cell--partner {
    flex: 1 1 0;
  }
  .mbi-partner {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    position: relative;
  }
  .mbi-partner-input {
    flex: 1;
    min-width: 0;
  }
  .mbi-partner-add {
    flex-shrink: 0;
    margin-left: 8px;
  }
  ::v-deep .ant-input {
    flex: 1 1 0;
    width: auto;
    min-width: 0;
    padding-left: 2px;
    padding-right: 2px;
    font-size: 13px !important;
  }  .mbi-mask {
    position: fixed;
    top: 0;
    right: 0;
    bottom: 0;
    left: 0;
    z-index: 9;
  }
  .mbi-pay-panel {
    position: absolute;
    top: calc(100% + 6px);
    left: 0;
    z-index: 10;
    width: 150px;
    padding: 6px;
    background: var(--mb-surface, #fff);
    border-radius: var(--mb-radius-card, 12px);
    box-shadow: 0 6px 20px rgba(0, 0, 0, 0.14);
  }
  .mbi-pay-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 44px;
    margin-top: 4px;
    padding: 0 12px;
    border: 1px solid var(--mb-border, #e5e6eb);
    border-radius: var(--mb-radius-control, 8px);
    font-size: 14px;
    color: var(--mb-text, #1d2129);
    &:first-child {
      margin-top: 0;
    }
    &.active {
      border-color: var(--mb-primary, #1890ff);
      background: var(--mb-primary-soft, #e8f3ff);
      color: var(--mb-primary, #1890ff);
      font-weight: 500;
    }
  }
</style>
