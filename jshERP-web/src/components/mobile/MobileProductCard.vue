<template>
  <!-- 手机端标准商品卡片：商品数据提取、规格和图片渲染统一在本组件内完成 -->
  <div class="mpc-card" :class="{ 'is-alt': alt, 'is-clickable': clickable, 'is-fill': fill }" :style="cardStyle" @click="onClick">
    <div class="mpc-card__thumb">
      <img v-if="showImage && !imgBroken" :src="imgSrc" loading="lazy" decoding="async" alt="" @error="onImgError" />
      <a-icon v-else type="picture" class="mpc-card__thumb-icon" />
      <!-- 选择框：固定在图片右上角，由 selectable/selected 控制 -->
      <span
        v-if="selectable"
        class="mpc-card__check"
        :class="{ 'is-on': selected }"
        @click.stop="toggleSelect">
        <a-icon v-if="selected" type="check" />
      </span>
    </div>
    <div class="mpc-card__main">
      <div class="mpc-card__name" :style="{ lineHeight: lineHeightAt(0) }">
        <span class="mpc-card__name-text">{{ card.name }}</span>
        <span v-if="order > 0" class="mpc-card__order">{{ order }}</span>
        <slot name="nameExtra"></slot>
      </div>
      <!-- 规格行只展示属性首值，不展示属性名 -->
      <div
        v-for="(line, index) in card.specLines"
        :key="'spec-' + index"
        class="mpc-card__spec"
        :style="{ lineHeight: lineHeightAt(index + 1) }"
        :class="{ 'is-hl': isSpecHit(line) }">
        <span class="mpc-card__spec-value">{{ line.value }}</span>
      </div>
      <!-- 信息行：数量等信息靠右；零售价定位于文字区左缘与名称对齐；组件间最小间距 16px，数值位最小宽 40px -->
      <div v-if="hasMeta" class="mpc-card__meta" :class="{ 'is-full': metaFullWidth }">
        <span v-for="(item, index) in items" :key="'kv-' + index" class="mpc-card__kv">
          <span class="mpc-card__kv-label">{{ item.label }}</span>
          <span class="mpc-card__kv-value">{{ item.value }}</span>
        </span>
        <slot name="metaExtra"></slot>
      </div>
      <!-- 零售价：绝对定位相对文字列，左缘与名称文本左缘严格对齐，底部贴卡片底边 -->
      <span v-if="hasPrice" class="mpc-card__price">¥{{ card.price }}</span>
    </div>
    <div v-if="hasSide" class="mpc-card__side">
      <slot name="side"></slot>
    </div>
  </div>
</template>

<script>
/**
 * 手机端标准商品卡片（唯一实现，所有商品卡片页面必须复用）
 *
 * 纯渲染组件：只接收 goodsCardModel.buildGoodsCardModel 组装好的卡片数据，
 * 不在组件内解析接口字段、规格结构或图片路径。
 *
 * 卡片数据（card）：
 *   { imgUrl, thumbUrl, name, specLines: [{ label, value }], price, items }
 *
 * 尺寸参数：imageSize（图片高度，宽度自动跟随）、contentHeight（内容区固定高度）、
 * specLineHeight（默认行高）、lineHeights（按行指定行高）、nameSize/specSize（字号），
 * 页面通过参数调整，不直接覆盖组件 CSS。
 *
 * props:
 *   card        卡片数据（必填，统一由商品卡片数据装配模块生成）
 *   imageSize   图片高度（px），默认 80；图片为正方形，内容区最小高度同步跟随
 *   contentHeight 内容区固定高度（px），默认 0 表示随名称/规格行数自适应
 *   specLineHeight 默认行高（px），默认 20
 *   lineHeights 每行行高数组（px）：0=名称，1..=规格行；缺省行回退 specLineHeight
 *   nameSize    名称字号（px），默认 17
 *   specSize    规格字号（px），默认 15
 *   selectable  是否显示图片右上角选择框
 *   selected    选择框选中态
 *   metaFullWidth 信息行是否占满内容宽度（业务操作行场景），默认按 44% 起始对齐库存信息
 *   alt         是否使用交替浅灰底色（列表偶数项）
 *   order       选中序号，大于 0 时显示在名称后
 *   fill        是否填满外部容器高度（虚拟列表等固定高度场景）
 *   hideImage   暂不加载图片（虚拟列表滚动中延迟加载）
 *   hidePrice   是否隐藏零售价（业务页面统一控制显示时机）
 *   side        插槽：卡片右侧操作区（垂直居中）
 *   metaExtra   插槽：信息行内追加内容（如数量加减器）
 */
export default {
  name: 'MobileProductCard',
  props: {
    card: { type: Object, required: true },
    /** 图片边长（px），默认 80；内容区最小高度同步跟随 */
    imageSize: { type: [Number, String], default: 80 },
    /** 内容区固定高度（px），默认 0 表示随名称/规格行数自适应 */
    contentHeight: { type: [Number, String], default: 0 },
    /** 名称与规格行高（px），默认 20 */
    specLineHeight: { type: [Number, String], default: 20 },
    /** 信息行是否占满内容宽度（业务操作行场景），默认按 44% 起始对齐库存信息 */
    metaFullWidth: { type: Boolean, default: false },
    alt: { type: Boolean, default: false },
    order: { type: Number, default: 0 },
    fill: { type: Boolean, default: false },
    hideImage: { type: Boolean, default: false },
    /** 是否隐藏零售价（业务页面统一控制显示时机） */
    hidePrice: { type: Boolean, default: false },
    /** 需要高亮底色的规格值（常用规格点击后定位到该规格，卡片内对应规格行高亮） */
    highlightSpec: { type: String, default: '' },
    /** 每行文字行高（px），按行下标指定：0=名称，1..=规格行；缺省的行回退 specLineHeight */
    lineHeights: { type: Array, default: () => [] },
    /** 名称字号（px），0 表示使用默认 17 */
    nameSize: { type: [Number, String], default: 0 },
    /** 规格字号（px），0 表示使用默认 15 */
    specSize: { type: [Number, String], default: 0 },
    /** 是否显示图片右上角选择框 */
    selectable: { type: Boolean, default: false },
    /** 选择框选中态 */
    selected: { type: Boolean, default: false }
  },
  data() {
    return {
      /** 缩略图加载失败后改用原图，原图仍失败则显示占位图标 */
      imgUseFull: false,
      imgBroken: false
    }
  },
  watch: {
    'card.imgUrl'() {
      this.imgUseFull = false
      this.imgBroken = false
    }
  },
  computed: {
    /** 尺寸参数：统一转成 CSS 变量，页面只传数字即可 */
    cardStyle() {
      const size = Math.min(160, Math.max(40, Number(this.imageSize) || 80))
      const lineHeight = Math.min(32, Math.max(16, Number(this.specLineHeight) || 20))
      const contentHeight = Math.max(0, Number(this.contentHeight) || 0)
      const nameSize = Math.min(32, Math.max(11, Number(this.nameSize) || 17))
      const specSize = Math.min(32, Math.max(11, Number(this.specSize) || 15))
      return {
        '--mpc-thumb-size': size + 'px',
        '--mpc-line-height': lineHeight + 'px',
        '--mpc-content-height': contentHeight ? contentHeight + 'px' : 'auto',
        '--mpc-name-size': nameSize + 'px',
        '--mpc-spec-size': specSize + 'px'
      }
    },
    /** 是否展示图片：支持虚拟列表延迟加载 */
    showImage() {
      return !this.hideImage && !!(this.card && this.card.imgUrl)
    },
    imgSrc() {
      const card = this.card || {}
      if (!card.imgUrl) return ''
      return this.imgUseFull ? card.imgUrl : (card.thumbUrl || card.imgUrl)
    },
    /** 信息行：由卡片数据装配模块统一提供 */
    items() {
      return (this.card && this.card.items) || []
    },
    clickable() {
      return !!(this.$listeners && this.$listeners.click)
    },
    hasSide() {
      return !!(this.$slots.side || this.$scopedSlots.side)
    },
    hasMeta() {
      return this.items.length > 0 || this.hasPrice || !!(this.$slots.metaExtra || this.$scopedSlots.metaExtra)
    },
    hasPrice() {
      if (this.hidePrice) return false
      const price = this.card && this.card.price
      return price !== '' && price !== null && price !== undefined
    }
  },
  methods: {
    /** 规格行是否命中高亮值（忽略空白差异，与左侧常用规格标签的取值规则一致） */
    isSpecHit(line) {
      if (!this.highlightSpec || !line) return false
      return String(line.value || '').replace(/\s+/g, '') === this.highlightSpec
    },
    /** 指定行的行高：优先 lineHeights[index]，否则回退 specLineHeight */
    lineHeightAt(index) {
      const custom = Number((this.lineHeights || [])[index])
      if (custom > 0) return custom + 'px'
      const fallback = Math.min(32, Math.max(16, Number(this.specLineHeight) || 20))
      return fallback + 'px'
    },
    /** 点击图片右上角选择框：仅通知父级切换选中态 */
    toggleSelect() {
      this.$emit('update:selected', !this.selected)
      this.$emit('select', !this.selected)
    },
    onClick(event) {
      if (this.clickable) this.$emit('click', event)
    },
    /** 缩略图失败先回退原图，原图再失败才显示占位图标 */
    onImgError() {
      if (!this.imgUseFull) {
        this.imgUseFull = true
      } else {
        this.imgBroken = true
      }
    }
  }
}
</script>

<style scoped>
/* ===== 标准：图片高度由参数控制（默认 80，正方形）；名称默认 17px、规格默认 15px，
   行高与字号均由参数驱动；文字列与图片等高，首行贴顶、末行贴底 ===== */
.mpc-card {
  position: relative;
  display: flex;
  align-items: flex-start;
  min-height: var(--mpc-thumb-size, 80px);
  padding: 0 12px 0 0;
  margin-bottom: 8px;
  /* 标准卡片样式固定：白底 + 标准描边 + 标准圆角（--mb-radius-card，缺省 12px），不用阴影 */
  background: #fff;
  border: 1px solid var(--mb-border, #e3e7ee);
  border-radius: var(--mb-radius-card, 12px);
  overflow: hidden;
}
/* 固定高度场景：撑满外部容器；名称单行省略，规格行超出裁掉 */
.mpc-card.is-fill {
  height: 100%;
  margin-bottom: 0;
  overflow: hidden;
}
.mpc-card.is-fill .mpc-card__main {
  height: 100%;
}
.mpc-card.is-fill .mpc-card__name {
  flex-wrap: nowrap;
  overflow: hidden;
}
.mpc-card.is-fill .mpc-card__name-text {
  flex: 1 1 auto;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
/* 固定高度：规格单行省略，避免挤压信息行 */
.mpc-card.is-fill .mpc-card__spec {
  white-space: nowrap;
  overflow: hidden;
}
/* 固定高度：序/批徽标压进名称行 18px 行高内，保证文字总高估算与实际渲染一致 */
.mpc-card.is-fill .mpc-card__name .ant-tag {
  height: 18px;
  margin: 0 0 0 6px;
  padding: 0 5px;
  line-height: 16px;
  font-size: 11px;
}
.mpc-card.is-clickable {
  cursor: pointer;
}
/* 缩略图：固定 80×80 正方形，图片铺满裁切 */
.mpc-card__thumb {
  flex: none;
  align-self: center;
  width: var(--mpc-thumb-size, 80px);
  height: var(--mpc-thumb-size, 80px);
  position: relative;
  margin-right: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 12px;
  background: #edf3fb;
}
/* 图片铺满正方形区域，超出部分按顶部居中裁掉（新增图片时已按该比例裁剪） */
.mpc-card__thumb img {
  display: block;
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center top;
}
.mpc-card__thumb-icon {
  font-size: 20px;
  color: #c3d4e8;
}
/* 选择框：固定在图片右上角；未选为白底描边，选中为主色填充 */
.mpc-card__check {
  position: absolute;
  top: 4px;
  right: 4px;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 1px solid #d9d9d9;
  background: #fff;
  color: #fff;
  font-size: 12px;
  line-height: 1;
}
.mpc-card__check.is-on {
  border-color: #1890ff;
  background: #1890ff;
}
/* 右侧内容列：名称贴顶，规格逐行，内容多时自然增高（缩略图仍保持 80×80） */
.mpc-card__main {
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: var(--mpc-thumb-size, 80px);
  height: var(--mpc-content-height, auto);
  overflow: hidden;
  padding: 0;
}
/* 名称：默认 17px，字号由页面参数调整 */
.mpc-card__name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  font-size: var(--mpc-name-size, 17px);
  font-weight: 400;
  line-height: var(--mpc-line-height, 20px);
  color: #111827;
}
.mpc-card__name-text {
  word-break: break-all;
}
/* 零售价：绝对定位细体小字，相对文字列 left:0 —— 盒子左缘与名称左缘一致，不再依赖图片宽度的固定偏移 */
.mpc-card__price {
  position: absolute;
  left: 0;
  bottom: 0;
  font-size: 14px;
  line-height: var(--mpc-line-height, 20px);
  font-weight: 400;
  color: #FA2C19;
  white-space: nowrap;
}
/* 选中序号徽标 */
.mpc-card__order {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  margin-left: 6px;
  padding: 0 4px;
  border-radius: 9px;
  background: #1890ff;
  color: #fff;
  font-size: 12px;
  line-height: 18px;
  font-weight: 600;
}
/* 规格行：默认 15px，每个属性一行，只显示属性首值 */
.mpc-card__spec {
  display: flex;
  align-items: flex-start;
  margin-top: 0;
  font-size: var(--mpc-spec-size, 15px);
  line-height: var(--mpc-line-height, 20px);
  color: #999999;
  text-align: left;
  word-break: break-all;
}
.mpc-card__spec-value {
  flex: 1;
  min-width: 0;
  word-break: break-all;
}
/* 常用规格点击定位后：命中的规格值加底色高亮；收缩到文字宽度，并用负外边距抵消内边距，不改变文字位置 */
.mpc-card__spec.is-hl .mpc-card__spec-value {
  flex: none;
  display: inline-block;
  max-width: 100%;
  margin: 0 -4px;
  padding: 0 4px;
  border-radius: 3px;
  background: #e3f0ff;
  color: #1554ad;
}
/* 信息行：与规格行保持同样行距，四行内容（名称/花色/规格/价格）垂直间距均匀；
   空信息行（仅零售价模式）也须占住 18px 行高，否则高度塌陷会让贴底价格与规格行重叠 */
.mpc-card__meta {
  min-height: var(--mpc-line-height, 20px);
  margin-top: 0;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  flex-wrap: nowrap;
  padding-left: 44%;
  gap: 12px;
  font-size: 14px;
  line-height: var(--mpc-line-height, 20px);
  color: #999999;
  text-align: left;
}
.mpc-card__kv {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}
.mpc-card__kv-label {
  flex: none;
}
.mpc-card__kv-value {
  display: inline-block;
  min-width: 0;
  padding: 0 2px;
  text-align: left;
}
.mpc-card__meta.is-full {
  padding-left: 0;
  gap: 6px;
}
/* 右侧操作列：垂直居中，与卡片内容等高 */
.mpc-card__side {
  flex: none;
  align-self: stretch;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: 10px;
}
</style>
