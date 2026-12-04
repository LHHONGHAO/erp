<template>
  <div
    v-if="items.length || emptyText"
    ref="nav"
    class="erp-side-nav"
    :class="{ 'erp-side-nav--above-fab': aboveFab }">
    <div v-if="title" class="erp-side-nav__title">{{ title }}</div>
    <div
      v-for="item in items"
      :key="item.key"
      :ref="'item_' + item.key"
      class="erp-side-nav__item"
      :class="{ 'is-on': isActive(item) }"
      @click="$emit('select', item)">{{ item.label }}</div>
    <div v-if="!items.length && emptyText" class="erp-side-nav__empty">{{ emptyText }}</div>
    <slot></slot>
  </div>
</template>

<script>
/**
 * 手机端标准侧边栏（复用模块）
 *
 * 页面只传业务数据，结构与样式由本组件统一：
 *   items       [{ key, label, ...业务字段 }]
 *   activeKey   当前选中项的 key
 *   aboveFab    页面底部有悬浮搜索胶囊时置 true，预留滚动空间
 *   emptyText   无数据时的提示文案
 *   默认插槽    追加内容（如「常用规格」卡）
 *
 * 选中项：白底加粗 + 左侧 3×18px 蓝色指示条（与美团 / 淘宝 / 京东商品分类页一致）
 */
export default {
  name: 'MobileSideNav',
  props: {
    /** 侧边栏标题（业务数据，如「角色」「类目」） */
    title: { type: String, default: '' },
    items: { type: Array, default: () => [] },
    activeKey: { type: [String, Number], default: null },
    aboveFab: { type: Boolean, default: false },
    emptyText: { type: String, default: '' }
  },
  methods: {
    isActive(item) {
      if (this.activeKey === null || this.activeKey === undefined || this.activeKey === '') return false
      return String(item.key) === String(this.activeKey)
    },
    getItemEl(key) {
      const ref = this.$refs['item_' + key]
      return (ref && (ref[0] || ref)) || null
    },
    /** 让指定项在导航内居中可见（导航自身滚动，不影响页面） */
    scrollItemIntoView(key) {
      const nav = this.$refs.nav
      const el = this.getItemEl(key)
      if (!nav || !el || !el.offsetTop) return
      const target = el.offsetTop - (nav.clientHeight - el.offsetHeight) / 2
      const max = nav.scrollHeight - nav.clientHeight
      nav.scrollTop = Math.max(0, Math.min(max, target))
    }
  }
}
</script>

<style>
/* 标准侧边栏：宽 92px，浅灰底，选中项白底加粗 + 左侧蓝色指示条 */
.erp-side-nav {
  position: relative;
  flex: none;
  width: 92px;
  background: #f7f8fa;
  border-radius: 8px;
  overflow-y: auto;
  padding: 4px 0 12px;
}

.erp-side-nav__title {
  padding: 10px 4px 6px;
  font-size: 12px;
  line-height: 1.2;
  font-weight: 500;
  color: #9aa3af;
  text-align: center;
  letter-spacing: 1px;
}

.erp-side-nav__item {
  position: relative;
  padding: 12px 6px;
  margin: 0 2px;
  font-size: 13px;
  line-height: 1.4;
  color: #52525b;
  text-align: center;
  word-break: break-all;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.12s ease, color 0.12s ease;
}

.erp-side-nav__item.is-on {
  background: #fff;
  color: #171717;
  font-weight: 600;
}

.erp-side-nav__item.is-on::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 18px;
  background: #1890ff;
  border-radius: 0 2px 2px 0;
}

.erp-side-nav__empty {
  padding: 12px 4px;
  text-align: center;
  font-size: 12px;
  color: #999;
}

/* 页面底部有悬浮搜索胶囊时使用：预留滚动空间，避免追加内容被遮挡 */
.erp-side-nav--above-fab {
  padding-bottom: 84px;
}

/* 常用规格卡：类目列表下方，虚线分隔 + 白底描边小标签 */
.erp-side-nav__fav {
  margin: 10px 8px 0;
  border-top: 1px dashed #d8dee7;
  padding-top: 10px;
}

.erp-side-nav__fav-title {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #9aa3af;
  margin-bottom: 8px;
}

.erp-side-nav__fav-title::before {
  content: '';
  width: 8px;
  height: 8px;
  border-radius: 2px;
  background: #e8f3ff;
  border: 1px solid #1890ff;
}

.erp-side-nav__tag {
  background: #fff;
  border: 1px solid #e3eaf3;
  border-radius: 6px;
  padding: 6px;
  font-size: 11px;
  color: #4b5563;
  text-align: center;
  word-break: break-all;
  cursor: pointer;
}

.erp-side-nav__tag.is-on {
  background: #e8f3ff;
  border-color: #1890ff;
  color: #1890ff;
  font-weight: 600;
}
</style>
