<template>
  <!-- 手机端标准数字调节器：橙色描边圆环，与添加商品页保持同一尺寸 -->
  <span class="mqs" :class="{ 'is-disabled': value <= min }">
    <span class="mqs__btn mqs__btn--minus" :class="{ 'is-disabled': value <= min }" @click.stop="change(-1)"></span>
    <span class="mqs__num">{{ value }}</span>
    <span class="mqs__btn mqs__btn--plus" :class="{ 'is-disabled': value >= max }" @click.stop="change(1)"></span>
  </span>
</template>

<script>
  /**
   * 手机端数字调节器
   * 16px 橙色圆环 + 17px 数字，商品卡片/商品流/开单明细共用。
   */
  export default {
    name: 'MobileQtyStepper',
    props: {
      value: { type: Number, default: 1 },
      min: { type: Number, default: 1 },
      max: { type: Number, default: Infinity }
    },
    methods: {
      change (delta) {
        const next = this.value + delta
        if (next < this.min || next > this.max) return
        this.$emit('change', delta, next)
      }
    }
  }
</script>

<style lang="less" scoped>
  .mqs {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    white-space: nowrap;
  }
  .mqs__num {
    min-width: 20px;
    text-align: center;
    font-size: 17px;
    line-height: 20px;
    font-weight: 600;
    color: var(--mb-text, #1d2129);
  }
  .mqs__btn {
    position: relative;
    width: 16px;
    height: 16px;
    border-radius: 50%;
    border: 1.5px solid #ff7a00;
    background: var(--mb-surface, #fff);
    box-sizing: border-box;
    flex: none;
    cursor: pointer;

    &.is-disabled {
      opacity: 0.35;
    }

    &::after {
      content: '';
      position: absolute;
      left: 50%;
      top: 50%;
      transform: translate(-50%, -50%);
      width: 8px;
      height: 1.5px;
      background: #ff7a00;
      border-radius: 1px;
    }
  }
  .mqs__btn--plus::before {
    content: '';
    position: absolute;
    left: 50%;
    top: 50%;
    transform: translate(-50%, -50%);
    width: 1.5px;
    height: 8px;
    background: #ff7a00;
    border-radius: 1px;
  }
</style>
