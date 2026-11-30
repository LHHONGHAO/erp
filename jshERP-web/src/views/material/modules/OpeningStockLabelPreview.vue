<template>
  <!-- 期初库存：标签打印预览（按所选类型加载模板，按 SKU 输出单页标签流） -->
  <mobile-modal-page :visible="visible" title="打印预览" @close="$emit('close')">
    <div class="osl-page">
      <div class="osl-type">
        <span class="osl-type-k">标签类型</span>
        <a-select
          class="osl-type-sel"
          :value="templateId"
          :options="templateOptions"
          placeholder="默认标签"
          @change="onTemplateChange" />
      </div>
      <div class="osl-stage" ref="stage">
        <div class="osl-stream" ref="stream">
          <div
            v-for="(item, index) in labelItems"
            :key="index"
            class="osl-item"
            :style="schema ? { height: (paperH * scale + 28) + 'px' } : {}">
            <label-paper
              v-if="schema"
              :schema="schema"
              :values="item.values"
              :rows="[]"
              :scale="scale"
              transform-origin="left top" />
            <div v-else class="osl-fallback">
              <div class="osl-fb-head">
                <span class="osl-fb-name">{{ item.values.name || '商品' }}</span>
                <span class="osl-fb-qty">{{ item.qty }} {{ item.unit }}</span>
              </div>
              <div class="osl-fb-spec">{{ item.spec }}</div>
              <div class="osl-fb-meta">{{ item.values.store }} · {{ item.values.depot }} · {{ item.values.date }}</div>
              <div class="osl-fb-code">{{ item.values.barCode || item.values.skuCode || '' }}</div>
            </div>
          </div>
        </div>
      </div>
      <div class="osl-count">共 {{ labelItems.length }} 张标签，按 SKU 顺序连续输出</div>
    </div>
    <template #footer>
      <a-button class="osl-btn" @click="$emit('close')">返回</a-button>
      <a-button class="osl-btn" type="primary" @click="printLabels">打印</a-button>
    </template>
  </mobile-modal-page>
</template>
<script>
  import MobileModalPage from '@/components/mobile/MobileModalPage'
  import LabelPaper from '@/views/material/labelPrint/LabelPaper'
  import { fetchLabelTemplates } from '@/views/material/labelPrint/utils/labelTemplateStore'
  import { v2ToSchemaView } from '@/views/material/labelPrint/utils/labelTemplateV2'
  import { buildFormFieldAttrs } from '@/views/material/labelPrint/config/formFields'
  import { mmToPx } from '@/views/material/labelPrint/utils/labelSchema'

  export default {
    name: 'OpeningStockLabelPreview',
    components: { MobileModalPage, LabelPaper },
    props: {
      visible: { type: Boolean, default: false },
      // 商品记录（商品基础信息）
      material: { type: Object, default: function() { return {} } },
      // 待打印标签：[{ skuRow, qty, spec, unit }]
      items: { type: Array, default: function() { return [] } },
      // 期初库存弹层填写的公共信息
      store: { type: String, default: '' },
      depot: { type: String, default: '' },
      entryUser: { type: String, default: '' },
      dateText: { type: String, default: '' }
    },
    data() {
      return {
        templates: [],
        templateId: '',
        scale: 1
      }
    },
    computed: {
      // 只取商品标签模板（排除小票/地址/发货单）
      templateOptions() {
        return this.templates.map(function(t) {
          return { value: String(t.serverId || t.id), label: t.name || '未命名标签' }
        })
      },
      template() {
        var id = String(this.templateId || '')
        for (var i = 0; i < this.templates.length; i++) {
          var t = this.templates[i]
          if (String(t.serverId || t.id) === id) return t
        }
        return null
      },
      schema() {
        return this.template ? v2ToSchemaView(this.template) : null
      },
      paperW() {
        return this.schema && this.schema.size && this.schema.size.width
          ? mmToPx(this.schema.size.width) : 0
      },
      paperH() {
        return this.schema && this.schema.size && this.schema.size.height
          ? mmToPx(this.schema.size.height) : 0
      },
      // 每个 SKU 一张标签：模板字段值 + 期初库存信息
      labelItems() {
        var self = this
        return (this.items || []).map(function(item) {
          var values = self.buildValues(item)
          return {
            qty: item.qty,
            spec: item.spec,
            unit: item.unit || '',
            values: values
          }
        })
      }
    },
    watch: {
      visible(val) {
        if (val) {
          this.loadTemplates()
          this.refreshScale()
          // 弹层动画结束/模板加载后再次校正缩放
          setTimeout(() => this.refreshScale(), 300)
        }
      }
    },
    mounted() {
      window.addEventListener('resize', this.refreshScale)
      if (this.visible) {
        this.loadTemplates()
        this.refreshScale()
      }
    },
    beforeDestroy() {
      window.removeEventListener('resize', this.refreshScale)
    },
    methods: {
      /** 按商品标签字段清单构建模板取值，并叠加期初库存信息 */
      buildValues(item) {
        var values = {}
        var attrs = buildFormFieldAttrs('label', { record: this.material || {}, sku: item.skuRow || {} })
        attrs.forEach(function(attr) {
          values[attr.key] = attr.value
        })
        values.name = (this.material && this.material.name) || values.name || ''
        values.specDisplay = item.spec || values.specDisplay || ''
        values.specValues = item.spec || values.specValues || ''
        values.unit = item.unit || values.unit || ''
        // 数量别名：模板中常见的数量字段键
        values.qty = item.qty
        values.quantity = item.qty
        values.stock = item.qty
        values.store = this.store
        values.depot = this.depot
        values.warehouse = this.depot
        values.entryUser = this.entryUser
        values.date = this.dateText
        values.billDate = this.dateText
        return values
      },
      loadTemplates() {
        var self = this
        fetchLabelTemplates().then(function(list) {
          self.templates = (list || []).filter(function(t) {
            if (t.outdated) return false
            var business = String(t.businessType || '')
            return t.objectType === 'product' || business.indexOf('product') === 0
          })
          self.templateId = self.pickTemplateId()
          self.refreshScale()
        }).catch(function() {
          self.templates = []
        })
      },
      /** 优先匹配当前商品/类目模板，其次取第一个 */
      pickTemplateId() {
        var material = this.material || {}
        var list = this.templates
        var found = list.filter(function(t) {
          return t.materialId && String(t.materialId) === String(material.id)
        })[0]
        if (!found) {
          found = list.filter(function(t) {
            return t.categoryId && String(t.categoryId) === String(material.categoryId)
          })[0]
        }
        if (!found) found = list[0]
        return found ? String(found.serverId || found.id) : ''
      },
      onTemplateChange(value) {
        this.templateId = value
        this.refreshScale()
      },
      /** 标签按容器宽度等比放大，保证标签流阅读清晰 */
      refreshScale() {
        var self = this
        this.$nextTick(function() {
          var stage = self.$refs.stage
          var width = stage ? stage.clientWidth : 0
          if (!width || !self.paperW) {
            self.scale = 1
            return
          }
          self.scale = Math.min(2.6, Math.max(1, (width - 32) / self.paperW))
        })
      },
      /** 打印：仅输出标签流（单页） */
      printLabels() {
        window.print()
      }
    }
  }
</script>
<style scoped>
.osl-page {
  padding: 12px 16px 24px;
  background: #f2f3f5;
  min-height: 100%;
}
.osl-type {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #ffffff;
  border-radius: 8px;
  padding: 8px 12px;
  margin-bottom: 12px;
}
.osl-type-k {
  font-size: 13px;
  color: #8a8f99;
  flex: none;
}
.osl-type-sel {
  flex: 1;
  min-width: 0;
}
.osl-stage {
  background: #f2f3f5;
}
.osl-stream {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.osl-item {
  position: relative;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  padding: 8px;
}
.osl-item >>> .lpp-paper {
  margin: 0;
}
.osl-fallback {
  padding: 12px 16px;
  color: #171717;
}
.osl-fb-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
}
.osl-fb-spec {
  margin-top: 4px;
  font-size: 12px;
  color: #52525b;
}
.osl-fb-meta {
  margin-top: 4px;
  font-size: 12px;
  color: #52525b;
}
.osl-fb-code {
  margin-top: 4px;
  font-size: 12px;
  text-align: center;
  font-family: ui-monospace, Menlo, Consolas, monospace;
}
.osl-count {
  margin-top: 12px;
  text-align: center;
  font-size: 12px;
  color: #8a8f99;
}
.osl-btn {
  min-width: 96px;
}
</style>
<style>
/* 打印：只输出标签流（单页） */
@media print {
  body * {
    visibility: hidden !important;
  }
  .osl-stream,
  .osl-stream * {
    visibility: visible !important;
  }
  .osl-stream {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    gap: 0;
  }
  .osl-item {
    box-shadow: none;
    border-radius: 0;
    page-break-inside: avoid;
  }
  .osl-type,
  .osl-count {
    display: none !important;
  }
}
</style>
