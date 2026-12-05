<template>
  <!-- 手机端标准商品卡片：商品数据提取、规格和图片渲染统一在本组件内完成 -->
  <div class="mpc-card" :class="{ 'is-alt': alt, 'is-clickable': clickable, 'is-fill': fill }" :style="cardStyle" @click="onClick">
    <div class="mpc-card__thumb">
      <img v-if="cardImgUrl && !imgBroken" :src="imgSrc" loading="lazy" decoding="async" alt="" @error="onImgError" />
      <a-icon v-else type="picture" class="mpc-card__thumb-icon" />
    </div>
    <div class="mpc-card__main">
      <div class="mpc-card__name">
        <span class="mpc-card__name-text">{{ cardName }}</span>
        <span v-if="order > 0" class="mpc-card__order">{{ order }}</span>
        <slot name="nameExtra"></slot>
      </div>
      <div
        v-for="(line, index) in cardSpecs"
        :key="'spec-' + index"
        class="mpc-card__spec"
        :class="{ 'is-hl': isSpecHit(line) }">
        <span class="mpc-card__spec-label">{{ line.label ? line.label + '：' : '' }}</span>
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
      <span v-if="hasPrice" class="mpc-card__price">¥{{ price }}</span>
    </div>
    <div v-if="hasSide" class="mpc-card__side">
      <slot name="side"></slot>
    </div>
  </div>
</template>

<script>
import { getRowImgUrl, getSkuImgUrl, getSkuThumbUrl } from '@/views/material/utils/materialDisplay'
import {
  billRowName,
  buildGoodsCardSpecJson,
  firstSpecValue
} from '@/views/material/utils/goodsCardStandard'

/**
 * 手机端标准商品卡片（唯一实现，所有商品卡片页面必须复用）
 *
 * 硬性标准（业务页面不得覆盖）：
 * 1. 图片：item.imgName / imageUrl / imgUrl 统一经 getSkuImgUrl 解析，缩略图默认 80×80；
 * 2. 名称：mname / MName / name，字号 17px；
 * 3. 规格：buildGoodsCardSpecJson 提取，每个属性独占一行、只取首值，字号 15px；
 * 4. 规格无结构化数据时兼容 mstandard（; / 换行分隔）。
 * 尺寸参数：imageSize（图片边长）、contentHeight（内容区固定高度）、specLineHeight（行高），
 * 页面通过参数调整，不直接覆盖组件 CSS。
 *
 * props:
 *   item        商品原始行或标准商品行（必填），组件内部统一取数
 *   imageSize   图片边长（px），默认 80；内容区最小高度同步跟随
 *   contentHeight 内容区固定高度（px），默认 0 表示随名称/规格行数自适应
 *   specLineHeight 名称与规格行高（px），默认 20
 *   items       信息行数组 [{ label, value }]，值紧跟标签、左对齐
 *   price       零售价，左边缘对齐卡片水平中点、与库存行同行显示
 *   alt         是否使用交替浅灰底色（列表偶数项）
 *   order       选中序号，大于 0 时显示在名称后
 *   fill        是否填满外部容器高度（虚拟列表等固定高度场景）
 *   hideImage   暂不加载图片（虚拟列表滚动中延迟加载）
 *   side        插槽：卡片右侧操作区（垂直居中）
 *   metaExtra   插槽：信息行内追加内容（如数量加减器）
 */
export default {
  name: 'MobileProductCard',
  props: {
    item: { type: Object, required: true },
    /** 图片边长（px），默认 80；内容区最小高度同步跟随 */
    imageSize: { type: [Number, String], default: 80 },
    /** 内容区固定高度（px），默认 0 表示随名称/规格行数自适应 */
    contentHeight: { type: [Number, String], default: 0 },
    /** 名称与规格行高（px），默认 20 */
    specLineHeight: { type: [Number, String], default: 20 },
    /** 信息行是否占满内容宽度（业务操作行场景），默认按 44% 起始对齐库存信息 */
    metaFullWidth: { type: Boolean, default: false },
    items: { type: Array, default: () => [] },
    /** 零售价：独立定位于卡片水平 1/2 处（与库存行同行），为空不显示 */
    price: { type: [String, Number], default: '' },
    alt: { type: Boolean, default: false },
    order: { type: Number, default: 0 },
    fill: { type: Boolean, default: false },
    hideImage: { type: Boolean, default: false },
    /** 需要高亮底色的规格值（常用规格点击后定位到该规格，卡片内对应规格行高亮） */
    highlightSpec: { type: String, default: '' }
  },
  data() {
    return {
      /** 缩略图加载失败后改用原图，原图仍失败则显示占位图标 */
      imgUseFull: false,
      imgBroken: false
    }
  },
  watch: {
    cardImgUrl() {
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
      return {
        '--mpc-thumb-size': size + 'px',
        '--mpc-line-height': lineHeight + 'px',
        '--mpc-content-height': contentHeight ? contentHeight + 'px' : 'auto'
      }
    },
    /** 原始商品行：标准商品流会带 raw，其余页面直接传接口行 */
    source() {
      return (this.item && this.item.raw) || this.item || {}
    },
    cardName() {
      return billRowName(this.source) || (this.item && this.item.name) || ''
    },
    /** 卡片缩略图：统一由图片工具拼出完整地址，再切到后端缩略图接口 */
    cardImgUrl() {
      if (this.hideImage) return ''
      const row = this.source
      const item = this.item || {}
      const raw = row.imgUrl || row.imageUrl || row.image_url || row.img_url || row.imgName || row.img_name ||
        item.imgUrl || item.imageUrl || item.image_url || item.img_url || item.imgName || item.img_name
      if (raw) {
        // 完整地址 / 本地预览地址直接使用，其余相对路径统一补全
        if (/^(https?:|blob:|data:|\/\/|\/)/i.test(raw)) return raw
        return getSkuImgUrl(raw)
      }
      return getRowImgUrl(row) || getRowImgUrl(item)
    },
    imgSrc() {
      return this.imgUseFull ? getSkuImgUrl(this.cardImgUrl) : getSkuThumbUrl(this.cardImgUrl)
    },
    /** 规格：结构化规格优先；其次 specSummary/spec 文本；最后使用调用方已整理好的 specs */
    cardSpecs() {
      const row = this.source
      const json = buildGoodsCardSpecJson(row)
      let built = json
        .map(item => ({ label: item.name || '', value: firstSpecValue(item.value) }))
        .filter(line => !!line.value)
      // specSummary 常用 ; 分隔多个属性，结构化结果仍带分号时改按文本拆分
      const hasSemicolon = built.some(line => /[;；]/.test(line.value))
      if (built.length && !hasSemicolon) return built
      const text = row.specSummary || row.specDisplay || row.spec
      if (text) return this.parseSpecText(text)
      if (row.mstandard) return [{ label: '规格', value: firstSpecValue(row.mstandard) }]
      if (built.length) return built
      const provided = (this.item && (this.item.specs || this.item.specLines)) || []
      return provided
        .map(line => this.normalizeSpecLine(line))
        .filter(line => !!line.value)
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
      return this.price !== '' && this.price !== null && this.price !== undefined
    }
  },
  methods: {
    /** 规格文本 → 每属性一行，值只取首个（; 、换行分隔） */
    parseSpecText(text) {
      return String(text || '')
        .split(/[;；\n]/)
        .map(part => String(part || '').trim())
        .filter(part => !!part)
        .map(part => {
          const idx = part.search(/[：:]/)
          if (idx > -1) {
            return { label: part.slice(0, idx).trim(), value: firstSpecValue(part.slice(idx + 1)) }
          }
          return { label: '', value: firstSpecValue(part) }
        })
        .filter(line => !!line.value)
    },
    /** 兼容已整理好的规格行：{label,value} 或 "标签：值" 字符串 */
    normalizeSpecLine(line) {
      if (typeof line === 'string') {
        const text = line.trim()
        const idx = text.search(/[：:]/)
        if (idx > -1) {
          return { label: text.slice(0, idx).trim(), value: firstSpecValue(text.slice(idx + 1)) }
        }
        return { label: '', value: firstSpecValue(text) }
      }
      return {
        label: (line && (line.label || line.name)) || '',
        value: firstSpecValue(line && line.value) || ''
      }
    },
    /** 规格行是否命中高亮值（忽略空白差异，与左侧常用规格标签的取值规则一致） */
    isSpecHit(line) {
      if (!this.highlightSpec || !line) return false
      return String(line.value || '').replace(/\s+/g, '') === this.highlightSpec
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
/* ===== 硬性标准：缩略图 80×80，名称 17px，规格 15px；业务页面不得覆盖 ===== */
.mpc-card {
  position: relative;
  display: flex;
  align-items: flex-start;
  min-height: var(--mpc-thumb-size, 80px);
  padding: 0 12px 0 0;
  margin-bottom: 8px;
  background: transparent;
  border-radius: 14px;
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
/* 名称：17px，业务页面不得改字号 */
.mpc-card__name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  font-size: 17px;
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
/* 规格行：15px，每个属性一行，只显示首值 */
.mpc-card__spec {
  display: flex;
  align-items: flex-start;
  margin-top: 0;
  font-size: 15px;
  line-height: var(--mpc-line-height, 20px);
  color: #999999;
  text-align: left;
  word-break: break-all;
}
.mpc-card__spec-label {
  flex: none;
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
