<template>
  <div v-if="visible" class="mpp">
    <div class="mpp-mask" @click="$emit('close')"></div>
    <div class="mpp-panel">
      <!-- 已选对象卡片 -->
      <div v-if="value" class="mpp-current">
        <div class="mpp-avatar">{{ avatar }}</div>
        <div class="mpp-current-main">
          <div class="mpp-current-name">{{ name }}</div>
          <div class="mpp-current-sub">{{ sub }}</div>
        </div>
        <a class="mpp-clear" @click="clear">{{ text.clear }}</a>
      </div>
      <!-- 搜索 -->
      <div class="mpp-search">
        <a-input v-model="keyword" :placeholder="searchPlaceholder" allowClear @pressEnter="load" />
        <a-button type="primary" icon="search" @click="load">{{ text.search }}</a-button>
      </div>
      <!-- 卡片列表 -->
      <div class="mpp-list">
        <div v-for="item in options" :key="item.id" class="mpp-item" @click="pick(item)">
          <div class="mpp-item-main">
            <span class="mpp-item-name">{{ item.supplier }}</span>
            <span class="mpp-item-contact">{{ item.contacts || '' }}</span>
          </div>
          <div class="mpp-item-phone">{{ item.telephone || '' }}</div>
        </div>
        <div v-if="options.length === 0" class="mpp-empty">{{ emptyText || text.noData }}</div>
      </div>
      <div v-if="addText" class="mpp-add" @click="$emit('add')">
        <a-icon type="plus" /> {{ addText }}
      </div>
    </div>
  </div>
</template>

<script>
  import { findBySelectRetail, findBySelectSup, findBySelectCus } from '@/api/api'
  import { BILL_CONTEXT_KEY, defaultBillContext } from './context/billContext'

  /**
   * 手机端往来对象选择模块：会员 / 供应商 / 客户共用
   * 搜索、卡片列表、已选清除、快捷新增入口全部内聚，页面只接收选中结果。
   */
  export default {
    name: 'MobilePartnerPicker',
    inject: {
      billCtx: { from: BILL_CONTEXT_KEY, default: () => defaultBillContext() }
    },
    props: {
      visible: { type: Boolean, default: false },
      // 当前选中对象
      value: { type: Object, default: null },
      // member / supplier / customer
      type: { type: String, default: 'member' },
      searchPlaceholder: { type: String, default: '请输入手机号搜索' },
      emptyText: { type: String, default: '暂无数据' },
      addText: { type: String, default: '' }
    },
    data () {
      return {
        keyword: '',
        options: []
      }
    },
    computed: {
      text () {
        return this.billCtx.text || {}
      },
      name () {
        const p = this.value || {}
        if (this.isCompany) return p.supplier || this.text.unnamed
        return p.contacts || this.text.unnamed
      },
      sub () {
        const p = this.value || {}
        if (this.isCompany) {
          return [p.contacts, p.telephone].filter(Boolean).join(' ') || this.text.unnamedContact
        }
        return [p.telephone, p.supplier].filter(Boolean).join(' ') || this.text.unnamedPhone
      },
      avatar () {
        return String(this.name || '').slice(0, 1) || this.text.guest
      },
      isCompany () {
        return this.type === 'supplier' || this.type === 'customer'
      }
    },
    watch: {
      visible (val) {
        if (val && this.options.length === 0) this.load()
      }
    },
    methods: {
      // 往来对象查询接口：会员/客户/供应商按业务配置切换
      api () {
        if (this.type === 'supplier') return findBySelectSup
        if (this.type === 'customer') return findBySelectCus
        return findBySelectRetail
      },
      // 加载卡片列表
      load () {
        return this.api()({ key: this.keyword, limit: 1 }).then(res => {
          this.options = Array.isArray(res) ? res : []
          return this.options
        })
      },
      // 新增对象后按编号回查完整记录
      resolve (keyword) {
        return this.api()({ key: keyword, limit: 1 }).then(res => {
          const list = Array.isArray(res) ? res : []
          if (list.length > 0) this.options = list
          return list.find(item => String(item.supplier) === String(keyword)) || list[0] || null
        })
      },
      pick (item) {
        this.$emit('input', item)
        this.$emit('close')
      },
      clear () {
        this.$emit('input', null)
        this.$emit('close')
      }
    }
  }
</script>

<style lang="less" scoped>
  .mpp-mask {
    position: fixed;
    top: 0;
    right: 0;
    bottom: 0;
    left: 0;
    z-index: 9;
  }
  .mpp-panel {
    position: absolute;
    top: calc(100% + 6px);
    right: 0;
    z-index: 10;
    width: calc(100vw - 40px);
    max-width: 420px;
    background: var(--mb-surface, #fff);
    border-radius: 10px;
    box-shadow: 0 6px 20px rgba(0, 0, 0, 0.14);
    overflow: hidden;
  }
  .mpp-current {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 12px;
    border-bottom: 1px solid var(--mb-border, #f0f0f0);
  }
  .mpp-avatar {
    flex: none;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: rgba(24, 144, 255, 0.12);
    color: var(--mb-primary, #1890ff);
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 15px;
    font-weight: 600;
  }
  .mpp-current-main {
    flex: 1;
    min-width: 0;
  }
  .mpp-current-name {
    font-size: 15px;
    font-weight: 600;
    color: var(--mb-text, #1d2129);
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
  .mpp-current-sub {
    margin-top: 2px;
    font-size: 12px;
    color: var(--mb-text3, #999);
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
  .mpp-clear {
    flex: none;
    font-size: 13px;
    color: var(--mb-danger, #ff4d4f);
  }
  .mpp-search {
    display: flex;
    align-items: center;
    padding: 12px;
    border-bottom: 1px solid var(--mb-border, #f0f0f0);
    .ant-btn {
      margin-left: 8px;
      flex-shrink: 0;
    }
    ::v-deep .ant-btn-primary {
      background: var(--mb-primary, #1890ff);
      border-color: var(--mb-primary, #1890ff);
    }
  }
  .mpp-list {
    max-height: 40vh;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
  }
  .mpp-item {
    padding: 10px 12px;
    border-bottom: 1px solid #f5f5f5;
    cursor: pointer;
    &:active {
      background: #f2f7fd;
    }
  }
  .mpp-item-main {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
  .mpp-item-name {
    font-size: 15px;
    font-weight: 600;
    color: rgba(0, 0, 0, 0.85);
  }
  .mpp-item-contact {
    font-size: 13px;
    color: #666;
  }
  .mpp-item-phone {
    margin-top: 4px;
    font-size: 12px;
    color: var(--mb-text3, #999);
  }
  .mpp-empty {
    padding: 40px 0;
    text-align: center;
    color: var(--mb-text3, #999);
  }
  .mpp-add {
    padding: 10px 12px;
    font-size: 13px;
    color: var(--mb-primary, #1890ff);
    text-align: center;
    border-top: 1px solid #f0f0f0;
    cursor: pointer;
  }
</style>
