<template>
  <div class="mbc">
    <div v-if="items.length === 0" class="mbc-empty">
      <a-icon type="shopping-cart" />
      <p>{{ text.noGoods }}</p>
    </div>
    <div v-else class="mbc-list">
      <div v-for="(item, index) in items" :key="item.id || index" class="mbc-swipe">
        <!-- 左滑后从卡片右侧滑出的删除按钮 -->
        <div class="mbc-swipe-del" @click.stop="removeItem(index)">{{ text.delete }}</div>
        <div
          class="mbc-goods-card"
          :class="{ 'is-alt': index % 2 === 1 }"
          :style="swipeTranslateStyle(index)"
          @touchstart="onSwipeStart(index, $event)"
          @touchmove="onSwipeMove($event)"
          @touchend="onSwipeEnd"
          @touchcancel="onSwipeEnd">
          <!-- 商品主体统一使用标准商品卡片，业务金额/数量操作放在信息行插槽 -->
          <mobile-product-card
            :card="item.card"
            :image-size="72"
            :spec-line-height="18"
            meta-full-width>
            <template #metaExtra>
              <div class="mbc-meta">
                <span class="mbc-price">¥{{ cartPrice(item) }}</span>
                <span class="mbc-discount" @click.stop="$emit('edit-line', index)">
                  <a-icon type="edit" class="mbc-discount-edit" />
                  <span>{{ lineDiscountText(item) }}</span>
                  <span class="mbc-discount-unit">{{ text.discountUnit }}</span>
                </span>
                <span class="mbc-amount" @click.stop="$emit('edit-line', index)">
                  <span class="mbc-amount-val">¥{{ lineSettleText(item) }}</span>
                  <a-icon type="edit" class="mbc-amount-edit" />
                </span>
              </div>
            </template>
          </mobile-product-card>
          <!-- 数量调节：复用标准数字调节器，底边贴卡片垂直中线 -->
          <mobile-qty-stepper
            class="mbc-stepper"
            :value="item.operNumber"
            :min="0"
            @change="delta => $emit('change-qty', index, delta)" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import MobileQtyStepper from '@/components/mobile/MobileQtyStepper'
  import { cartPrice as calcCartPrice, lineSettleText as calcLineSettleText, lineDiscountText as calcLineDiscountText } from './utils/billCart'
  import { BILL_CONTEXT_KEY, defaultBillContext } from './context/billContext'

  /**
   * 手机端单据商品明细模块：标准商品卡片 + 左滑删除 + 行金额/折扣/数量交互
   * 只展示与发出操作事件，购物车数据由页面维护。
   */
  export default {
    name: 'MobileBillCart',
    components: { MobileProductCard, MobileQtyStepper },
    inject: {
      billCtx: { from: BILL_CONTEXT_KEY, default: () => defaultBillContext() }
    },
    props: {
      items: { type: Array, default: () => [] },
      amountLabel: { type: String, default: '结算金额' },
      priceField: { type: String, default: '' }
    },
    data () {
      return {
        // 卡片左滑删除：当前滑开的行、位移、删除按钮宽度
        swipeIndex: -1,
        swipeOffset: 0,
        swipeStartX: 0,
        swipeStartY: 0,
        swipeStartOffset: 0,
        swipeActive: false,
        swipeWidth: 64
      }
    },
    computed: {
      text () {
        return this.billCtx.text || {}
      }
    },
    methods: {
      cartPrice (item) {
        return calcCartPrice(item, this.priceField)
      },
      lineSettleText (item) {
        return calcLineSettleText(item)
      },
      lineDiscountText (item) {
        return calcLineDiscountText(item)
      },
      removeItem (index) {
        this.$emit('remove', index)
        this.resetSwipe()
      },
      // 左滑删除：卡片位移 = 当前滑开的行才应用位移
      swipeTranslateStyle (index) {
        const offset = this.swipeIndex === index ? this.swipeOffset : 0
        return { transform: 'translateX(' + offset + 'px)' }
      },
      onSwipeStart (index, e) {
        const t = e.touches && e.touches[0]
        if (!t) return
        this.swipeStartX = t.clientX
        this.swipeStartY = t.clientY
        if (this.swipeIndex === index) {
          this.swipeStartOffset = this.swipeOffset
        } else {
          this.swipeIndex = index
          this.swipeOffset = 0
          this.swipeStartOffset = 0
        }
        this.swipeActive = false
      },
      onSwipeMove (e) {
        if (this.swipeIndex === -1) return
        const t = e.touches && e.touches[0]
        if (!t) return
        const dx = t.clientX - this.swipeStartX
        const dy = t.clientY - this.swipeStartY
        // 未判定方向前，纵向滑动仍交给页面滚动
        if (!this.swipeActive) {
          if (Math.abs(dx) < 6 || Math.abs(dx) <= Math.abs(dy)) return
          this.swipeActive = true
        }
        this.swipeOffset = Math.min(0, Math.max(-this.swipeWidth, this.swipeStartOffset + dx))
      },
      onSwipeEnd () {
        if (this.swipeIndex === -1) return
        const open = this.swipeOffset <= -this.swipeWidth / 2
        this.swipeOffset = open ? -this.swipeWidth : 0
        if (!open) this.swipeIndex = -1
        this.swipeActive = false
      },
      resetSwipe () {
        this.swipeIndex = -1
        this.swipeOffset = 0
        this.swipeActive = false
      }
    }
  }
</script>

<style lang="less" scoped>
  .mbc {
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    margin: 0 12px;
    padding-bottom: 60px;
    background: transparent;
  }
  .mbc-empty {
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
    padding: 40px 0;
    color: var(--mb-text3, #bbb);
    .anticon {
      font-size: 40px;
    }
    p {
      margin-top: 10px;
      font-size: 13px;
    }
  }
  .mbc-swipe {
    position: relative;
    margin-bottom: 8px;
    border-radius: var(--mb-radius-card, 12px);
    overflow: hidden;
  }
  .mbc-swipe-del {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    font-weight: 600;
    color: #fff;
    background: var(--mb-danger, #ff4d4f);
    border-radius: 0 12px 12px 0;
  }
  .mbc-goods-card {
    position: relative;
    z-index: 1;
    display: block;
    padding: 8px;
    margin-bottom: 0;
    background: var(--mb-surface, #fff);
    border: 1px solid var(--mb-border, #e3e7ee);
    border-radius: var(--mb-radius-card, 12px);
    transition: transform 0.2s ease;
    &.is-alt {
      background: #eceff3;
      border-color: #e0e4ea;
    }
    ::v-deep .mpc-card {
      margin-bottom: 0;
      padding-right: 0;
      /* 外层 .mbc-goods-card 是唯一卡片：内层标准卡片重置为透明行 */
      background: transparent;
      border: 0;
      border-radius: 0;
    }
    // 名称、规格右侧给中线步进器留位
    ::v-deep .mpc-card__name,
    ::v-deep .mpc-card__spec {
      padding-right: 76px;
    }
  }
  // 结算行三段等分：左对齐 / 居中 / 右对齐
  .mbc-meta {
    flex: 1;
    min-width: 0;
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    align-items: center;
  }
  .mbc-price {
    justify-self: start;
    font-size: 12px;
    line-height: 18px;
    color: var(--mb-primary, #1890ff);
    font-weight: 600;
    white-space: nowrap;
  }
  .mbc-discount {
    justify-self: center;
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: var(--mb-primary, #1890ff);
    font-size: 12px;
    line-height: 18px;
    font-weight: 600;
    cursor: pointer;
    white-space: nowrap;
  }
  .mbc-discount-edit {
    font-size: 12px;
    opacity: 0.7;
  }
  .mbc-discount-unit {
    font-weight: 400;
  }
  .mbc-amount {
    justify-self: end;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    cursor: pointer;
    white-space: nowrap;
  }
  .mbc-amount-val {
    color: var(--mb-text, #1d2129);
    font-size: 15px;
    line-height: 20px;
    font-weight: 700;
    border-bottom: 1px dashed #1890ff;
  }
  .mbc-amount-edit {
    font-size: 12px;
    color: var(--mb-primary, #1890ff);
    opacity: 0.7;
  }
  // 数字调节器：右缘与结算行对齐，底边贴卡片垂直中线
  .mbc-stepper {
    position: absolute;
    z-index: 2;
    right: 8px;
    top: 50%;
    transform: translateY(-100%);
  }
</style>
