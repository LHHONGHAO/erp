<template>
  <!--
    手机端标准「有侧边栏页面」（唯一复用模块）

    页面只填业务数据，结构 / 留白 / 滚动全部由本组件统一：
      title        页面标题（顶栏）
      navTitle     侧边栏标题
      navItems     侧边栏菜单项 [{ key, label, ...业务字段 }]
      activeKey    选中项 key
      searchable   是否带底部悬浮搜索胶囊（默认 true）
      #actions     顶栏右侧按钮
      #nav-extra   侧边栏追加内容（如「常用规格」）
      #filter-extra / #float-extra / #overlay  搜索胶囊与浮层
      默认插槽      右侧内容卡片
  -->
  <mobile-search-page
    class="mobile-sidebar-page"
    :class="searchable ? 'is-searchable' : 'is-plain'"
    :title="title"
    :bare="!searchable"
    v-bind="$attrs"
    v-on="$listeners">
    <template #actions>
      <slot name="actions"></slot>
    </template>

    <div class="msp-body">
      <mobile-side-nav
        :title="navTitle"
        :items="navItems"
        :active-key="activeKey"
        :expanded-keys="expandedKeys"
        :empty-text="navEmptyText"
        :above-fab="searchable"
        @select="$emit('nav-select', $event)"
        @select-child="$emit('nav-select-child', $event)"
        @toggle="$emit('nav-toggle', $event)">
        <slot name="nav-extra"></slot>
      </mobile-side-nav>
      <div ref="content" class="msp-content">
        <slot></slot>
      </div>
    </div>

    <template #filter-extra>
      <slot name="filter-extra"></slot>
    </template>
    <template #float-extra>
      <slot name="float-extra"></slot>
    </template>
    <template #overlay>
      <slot name="overlay"></slot>
    </template>
  </mobile-search-page>
</template>

<script>
import MobileSearchPage from './MobileSearchPage'
import MobileSideNav from './MobileSideNav'

/**
 * 手机端标准「有侧边栏页面」
 * 顶栏 + 左侧导航 + 右侧内容卡片，内容列独立滚动；
 * 需要搜索时复用标准搜索页的悬浮胶囊与筛选面板，不需要时只保留顶栏。
 * 业务页面只传标题、侧边栏数据与内容卡片，不写页面骨架与样式。
 */
export default {
  name: 'MobileSidebarPage',
  components: { MobileSearchPage, MobileSideNav },
  inheritAttrs: false,
  props: {
    /** 页面标题 */
    title: { type: String, default: '' },
    /** 侧边栏标题 */
    navTitle: { type: String, default: '' },
    /** 侧边栏菜单项 */
    navItems: { type: Array, default: () => [] },
    /** 选中项 key */
    activeKey: { type: [String, Number], default: null },
    /** 需要展开的父级 key（父项可含 children） */
    expandedKeys: { type: Array, default: () => [] },
    /** 侧边栏无数据提示 */
    navEmptyText: { type: String, default: '' },
    /** 是否带底部悬浮搜索胶囊与筛选面板 */
    searchable: { type: Boolean, default: true }
  },
  methods: {
    /** 内容列回到顶部（切换侧边栏项后调用） */
    scrollContentTop() {
      if (this.$refs.content) this.$refs.content.scrollTop = 0
    }
  }
}
</script>

<style lang="less" scoped>
/* 内容留白由本组件统一提供，不再叠加搜索布局的内边距 */
.mobile-sidebar-page /deep/ .msearch-layout {
  padding: 0;
}
.msp-body {
  display: flex;
  gap: 8px;
  height: 0;
  flex-grow: 1;
  min-height: 0;
  /* 左右留白收窄到 8px，侧边栏与卡片更贴近屏幕边缘 */
  padding: 12px 8px 0;
  box-sizing: border-box;
}
.msp-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}
/* 无搜索胶囊：底部常规留白 */
.is-plain .msp-content {
  padding-bottom: 16px;
}
/* 有搜索胶囊：底部让出胶囊高度 */
.is-searchable .msp-content {
  padding-bottom: calc(76px + env(safe-area-inset-bottom, 0px));
}
</style>
