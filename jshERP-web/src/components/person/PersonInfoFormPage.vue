<template>
  <!-- 独立路由页：沿用全局顶栏，自身只负责内容区 + 底部操作栏 -->
  <div v-if="mode === 'page'" ref="page" class="pif-page">
    <div class="pif-body">
      <div ref="scrollBlankFirst">
        <contact-recognize-panel
          ref="panel"
          :form="form"
          :fields="fields"
          :title="cardTitle"
          :copyable="copyable"
          :show-status="showStatus"
          :show-ocr="showOcr"
          :placeholder="ocrPlaceholder"
          :account-field="accountField"
          :platform-field="platformField"
          :platform-options="platformOptions"
          :z-index="zIndex"
          @filled="onFilled"
          @clear="onPanelClear"
          @field-blur="onFieldBlur"
          @input.native="onContentInput">
          <slot name="extra-rows"></slot>
        </contact-recognize-panel>
      </div>
      <div ref="scrollBlankLast" class="pif-last-marker"></div>
      <div ref="scrollBlankSpacer" class="pif-bottom-space"></div>
    </div>

    <div ref="scrollBlankBottomBar" class="pif-actions">
      <button
        v-for="action in actions"
        :key="action.key"
        type="button"
        class="pif-btn"
        :class="{ 'is-primary': action.primary }"
        :disabled="submitting || action.disabled"
        @click="onAction(action)">
        {{ action.text }}
      </button>
    </div>
  </div>

  <!-- 全屏弹层页：固定顶栏 + 可滚动内容 + 固定底栏 -->
  <mobile-modal-page
    v-else
    :visible="visible"
    :title="title"
    @close="$emit('close')">
    <div class="pif-modal-body">
      <contact-recognize-panel
        ref="panel"
        :form="form"
        :fields="fields"
        :title="cardTitle"
        :copyable="copyable"
        :show-status="showStatus"
        :show-ocr="showOcr"
        :placeholder="ocrPlaceholder"
        :account-field="accountField"
        :platform-field="platformField"
        :platform-options="platformOptions"
        :z-index="zIndex"
        @filled="onFilled"
        @clear="onPanelClear"
        @field-blur="onFieldBlur">
        <slot name="extra-rows"></slot>
      </contact-recognize-panel>
    </div>
    <template slot="footer">
      <div class="pif-modal-footer">
        <button
          v-for="action in actions"
          :key="action.key"
          type="button"
          class="pif-btn"
          :class="{ 'is-primary': action.primary }"
          :disabled="submitting || action.disabled"
          @click="onAction(action)">
          {{ action.text }}
        </button>
      </div>
    </template>
  </mobile-modal-page>
</template>

<script>
import { scrollBlankMixin } from '@/utils/scrollBlank'
import ContactRecognizePanel from '@/components/ocr/ContactRecognizePanel'
import MobileModalPage from '@/components/mobile/MobileModalPage'

/**
 * 标准个人信息添加页（配置驱动）
 *
 * 同一模板承载会员 / 客户 / 供货商 / 地址发货等业务：
 * 识别区 + 信息卡片 + 底部操作栏，字段由 fields 配置渲染，按钮由 actions 配置渲染。
 * mode=page 用于独立路由页（沿用全局顶栏）；mode=modal 用于全屏弹层页。
 * 页面不直接保存数据，业务提交由调用方监听 action 事件完成。
 */
export default {
  name: 'PersonInfoFormPage',
  mixins: [scrollBlankMixin],
  components: { ContactRecognizePanel, MobileModalPage },
  props: {
    // page：独立路由页；modal：全屏弹层页
    mode: { type: String, default: 'modal' },
    visible: { type: Boolean, default: false },
    title: { type: String, default: '' },
    cardTitle: { type: String, default: '识别结果' },
    // 字段配置：[{ field, label, type, required, multiple, readonly, placeholder, platformOptions }]
    fields: { type: Array, default: function() { return [] } },
    // 初始数据
    record: { type: Object, default: function() { return {} } },
    // 底部按钮：[{ key, text, primary, disabled }]
    actions: { type: Array, default: function() { return [] } },
    // 提交中：禁用底部按钮，避免重复提交
    submitting: { type: Boolean, default: false },
    // 识别区
    showOcr: { type: Boolean, default: true },
    ocrPlaceholder: {
      type: String,
      default: '粘贴名片、快递单等文本内容，或拍照 / 选择图片自动识别'
    },
    copyable: { type: Boolean, default: false },
    showStatus: { type: Boolean, default: false },
    // 点击识别区「清除」时是否重置表单（地址发货需要清空；会员/供货商保留已填数据）
    resetOnClear: { type: Boolean, default: false },
    // 账号行平台下拉
    accountField: { type: String, default: '' },
    platformField: { type: String, default: 'platform' },
    platformOptions: { type: Array, default: function() { return [] } },
    // 识别面板内部弹层层级：弹层页本身 z-index 2900，默认需高于它
    zIndex: { type: Number, default: 3000 }
  },
  data() {
    return {
      form: {}
    }
  },
  watch: {
    visible(val) {
      if (val) this.initForm()
    }
  },
  created() {
    if (this.mode === 'page' || this.visible) {
      this.initForm()
    }
  },
  mounted() {
    if (this.mode !== 'page') return
    this.fitPageHeight()
    this._fitHandler = this.fitPageHeight.bind(this)
    window.addEventListener('resize', this._fitHandler)
  },
  activated() {
    if (this.mode !== 'page') return
    this.fitPageHeight()
    this.$nextTick(this.refreshScrollBlank)
  },
  beforeDestroy() {
    if (this._fitHandler) {
      window.removeEventListener('resize', this._fitHandler)
      this._fitHandler = null
    }
    clearTimeout(this._refreshTimer)
  },
  methods: {
    /** 按字段配置初始化表单：字段默认空值 + 调用方记录覆盖 */
    initForm() {
      var form = {}
      this.fields.forEach(function(field) {
        form[field.field] = ''
      })
      var source = this.record || {}
      Object.keys(source).forEach(function(key) {
        form[key] = source[key] == null ? '' : source[key]
      })
      this.form = form
    },
    /** 表单值（多值字段过滤空行后以 \n 合并） */
    getValues() {
      var values = {}
      var self = this
      Object.keys(this.form).forEach(function(key) {
        values[key] = self.form[key]
      })
      this.fields.forEach(function(field) {
        if (!field.multiple) return
        values[field.field] = String(self.form[field.field] || '')
          .split('\n')
          .filter(function(v) { return v.trim() })
          .join('\n')
      })
      return values
    },
    /** 外部补填值（如异步生成的会员卡号、重复会员确认） */
    setValues(partial) {
      this.form = Object.assign({}, this.form, partial || {})
    },
    /** 重置为初始记录 */
    resetForm() {
      this.initForm()
    },
    /** 获取识别面板实例（剪贴板、分享等业务逻辑使用） */
    getPanel() {
      return this.$refs.panel || null
    },
    /** 校验必填与长度，返回错误文案，空字符串表示通过 */
    validate() {
      for (var i = 0; i < this.fields.length; i++) {
        var field = this.fields[i]
        if (!field.required) continue
        var value = String(this.form[field.field] == null ? '' : this.form[field.field]).trim()
        if (!value) return '请输入' + field.label
        if (field.min && value.length < field.min) {
          return field.label + '长度不能少于 ' + field.min + ' 个字符'
        }
        if (field.max && value.length > field.max) {
          return field.label + '长度不能超过 ' + field.max + ' 个字符'
        }
      }
      return ''
    },
    onAction(action) {
      if (this.submitting || action.disabled) return
      if (action.key === 'save') {
        var error = this.validate()
        if (error) {
          this.$message.warning(error)
          return
        }
      }
      this.$emit('action', { key: action.key, values: this.getValues() })
    },
    onFilled(data) {
      this.$emit('filled', data)
      this.refreshHeight()
    },
    onPanelClear() {
      if (this.resetOnClear) this.initForm()
      this.$emit('clear')
      this.refreshHeight()
    },
    onFieldBlur(event) {
      this.$emit('field-blur', {
        key: event.field,
        value: event.value,
        values: this.getValues()
      })
    },
    onContentInput() {
      if (this.mode === 'page') this.refreshHeight()
    },
    /** 内容变化后重算底部留白（地址页商品行增删、识别回填等） */
    refreshHeight() {
      var self = this
      clearTimeout(this._refreshTimer)
      this._refreshTimer = setTimeout(function() {
        self.$nextTick(function() {
          self.refreshScrollBlank()
        })
      }, 60)
    },
    /** 电脑端页面高度：页签下剩余可视高度，内容区内部滚动 */
    fitPageHeight() {
      var page = this.$refs.page
      if (!page) return
      if (window.innerWidth <= 768) {
        page.style.height = ''
        return
      }
      var top = page.getBoundingClientRect().top +
        (window.pageYOffset || document.documentElement.scrollTop || 0)
      page.style.height = Math.max(320, window.innerHeight - top) + 'px'
    }
  }
}
</script>

<style scoped>
/* ===== 独立路由页 ===== */
.pif-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: #f4f6fb;
}
.pif-body {
  flex: 1;
  width: 100%;
  max-width: 860px;
  margin: 0 auto;
  padding: 12px;
}
/* 页面高度计算锚点：位于标准面板底部 */
.pif-last-marker {
  height: 0;
}
.pif-bottom-space {
  height: 0;
}
.pif-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}
/* ===== 底部按钮 ===== */
.pif-btn {
  appearance: none;
  flex: 1 1 0;
  height: 46px;
  border: 1px solid #e5e8ee;
  border-radius: 23px;
  background: #fff;
  color: #595f6b;
  font-family: inherit;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  outline: none;
}
.pif-btn.is-primary {
  background: #1890ff;
  border-color: #1890ff;
  color: #fff;
}
.pif-btn.is-primary:active {
  background: #096dd9;
}
.pif-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
/* ===== 弹层页 ===== */
.pif-modal-body {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 10px 12px;
  background: #f4f6fb;
}
.pif-modal-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px calc(8px + env(safe-area-inset-bottom));
}
@media (max-width: 768px) {
  .pif-page {
    height: calc(100vh - 49px);
    height: calc(var(--scroll-blank-vh, 100vh) - 49px);
    min-height: 0;
    overflow: hidden;
  }
  .pif-body {
    min-height: 0;
    overflow-y: auto;
    /* 底部预留固定操作栏高度 */
    padding-bottom: calc(70px + env(safe-area-inset-bottom));
  }
  .pif-actions {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    margin-top: 0;
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
    background: #fff;
    border-top: 1px solid #eee;
    z-index: 20;
  }
}
@media (min-width: 769px) {
  .pif-bottom-space {
    height: calc(12px + env(safe-area-inset-bottom));
  }
  .pif-page {
    min-height: 0;
    overflow: hidden;
  }
  .pif-body {
    min-height: 0;
    overflow-y: auto;
  }
  .pif-actions {
    width: 100%;
    max-width: 860px;
    margin: 16px auto 0;
    padding: 0 12px 12px;
  }
}
</style>
