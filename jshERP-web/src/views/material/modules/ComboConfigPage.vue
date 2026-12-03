<template>
  <!-- 手机端标准页面：固定顶栏 + 可滚动内容区 + 固定底栏 -->
  <mobile-modal-page
    class="cc-page"
    :visible="visible"
    :title="pageTitle"
    @close="handleCancel">
    <div class="cc-body">
      <!-- ==================== 套餐信息 ==================== -->
      <section class="cc-card">
        <div class="cc-card-title">套餐信息</div>
        <div class="cc-field">
          <span class="cc-label">套餐名称</span>
          <a-input
            v-model="form.name"
            class="cc-input"
            :maxLength="50"
            placeholder="请输入套餐名称" />
        </div>
        <div class="cc-field">
          <span class="cc-label">组合价</span>
          <a-input-number
            v-model="form.comboPrice"
            class="cc-input cc-price-input"
            :min="0"
            :precision="2"
            placeholder="0.00" />
          <span class="cc-unit">元</span>
        </div>
        <div class="cc-field">
          <span class="cc-label">状态</span>
          <div class="cc-field-control">
            <a-switch v-model="form.enabled" checked-children="启用" un-checked-children="停用" />
          </div>
        </div>
      </section>

      <!-- ==================== 商品明细 ==================== -->
      <section class="cc-card">
        <div class="cc-card-head">
          <span class="cc-card-title">商品明细</span>
          <span class="cc-count">共 {{ items.length }} 种 / {{ totalQty }} 件</span>
        </div>

        <div v-if="items.length" class="cc-items">
          <div v-for="(item, idx) in items" :key="item.key" class="cc-item">
            <div class="cc-item-main">
              <div class="cc-item-name">{{ item.name }}</div>
              <div class="cc-item-meta">
                {{ item.spec || '默认规格' }}
                <span v-if="item.barCode"> · {{ item.barCode }}</span>
              </div>
            </div>
            <div class="cc-item-right">
              <div class="cc-item-price">¥{{ money(item.price) }}</div>
              <div class="cc-stepper">
                <button type="button" class="cc-step-btn" @click="changeQty(idx, -1)">−</button>
                <input
                  class="cc-step-input"
                  type="number"
                  min="1"
                  :value="item.qty"
                  @input="onQtyInput(idx, $event)" />
                <button type="button" class="cc-step-btn" @click="changeQty(idx, 1)">+</button>
              </div>
            </div>
            <button type="button" class="cc-item-del" @click="removeItem(idx)">
              <a-icon type="delete" />
            </button>
          </div>
        </div>

        <div v-else class="cc-empty">还没有添加商品，点击下方按钮添加</div>

        <button type="button" class="cc-add" @click="handleAddProduct">
          <a-icon type="plus" /> 添加商品
        </button>
      </section>

      <!-- ==================== 价格汇总 ==================== -->
      <section class="cc-card">
        <div class="cc-sum-row">
          <span class="cc-sum-label">商品原价合计</span>
          <span class="cc-sum-value">¥{{ money(originalTotal) }}</span>
        </div>
        <div class="cc-sum-row">
          <span class="cc-sum-label">优惠金额</span>
          <span class="cc-sum-value cc-discount">{{ discountText }}</span>
        </div>
        <div class="cc-sum-row cc-sum-final">
          <span class="cc-sum-label">组合价</span>
          <span class="cc-sum-value cc-sum-price">¥{{ money(form.comboPrice) }}</span>
        </div>
      </section>
    </div>

    <template slot="footer">
      <div class="cc-footer">
        <a-button class="cc-footer-btn" @click="handleCancel">取消</a-button>
        <a-button class="cc-footer-btn" type="primary" :loading="saving" @click="handleSave">保存</a-button>
      </div>
    </template>
  </mobile-modal-page>
</template>

<script>
import MobileModalPage from '@/components/mobile/MobileModalPage'

/**
 * 手机端套餐配置页
 * 业务：设置套餐名称、添加商品、设置组合价。
 * 商品由父级通过 product picker 选择后调用 addProducts 注入，本页只负责编辑与校验。
 */
export default {
  name: 'ComboConfigPage',
  components: { MobileModalPage },
  props: {
    visible: { type: Boolean, default: false },
    /** 编辑时传入套餐对象，含 id/name/comboPrice/enabled/items */
    record: { type: Object, default: () => ({}) }
  },
  data() {
    return {
      saving: false,
      form: {
        id: null,
        name: '',
        comboPrice: null,
        enabled: true
      },
      items: [],
      itemSeed: 1
    }
  },
  computed: {
    pageTitle() {
      return this.form.id ? '编辑套餐' : '新增套餐'
    },
    totalQty() {
      return this.items.reduce((sum, item) => sum + (Number(item.qty) || 0), 0)
    },
    originalTotal() {
      return this.items.reduce((sum, item) => {
        return sum + (Number(item.price) || 0) * (Number(item.qty) || 0)
      }, 0)
    },
    discount() {
      return this.originalTotal - (Number(this.form.comboPrice) || 0)
    },
    discountText() {
      const value = this.discount
      if (!value) return '¥0.00'
      return (value > 0 ? '-¥' : '+¥') + this.money(Math.abs(value))
    }
  },
  watch: {
    visible(val) {
      if (val) this.loadRecord()
    }
  },
  methods: {
    loadRecord() {
      const record = this.record || {}
      this.form = {
        id: record.id || null,
        name: record.name || '',
        comboPrice: record.comboPrice != null ? Number(record.comboPrice) : null,
        enabled: record.enabled !== false
      }
      this.items = (record.items || []).map((item) => Object.assign({}, item, {
        key: item.key || this.nextKey(),
        qty: Number(item.qty) || 1
      }))
    },
    nextKey() {
      this.itemSeed += 1
      return 'combo-item-' + this.itemSeed
    },
    /** 父级商品选择完成后调用，支持一次添加多个商品 */
    addProducts(list) {
      (list || []).forEach((product) => {
        const skuId = product.skuId || product.meId || product.id
        const exist = this.items.find((item) => String(item.skuId) === String(skuId))
        if (exist) {
          exist.qty = (Number(exist.qty) || 0) + 1
          return
        }
        this.items.push({
          key: this.nextKey(),
          skuId: skuId,
          materialId: product.materialId || product.id,
          name: product.name || product.materialName || '',
          spec: product.spec || product.standard || '',
          barCode: product.barCode || '',
          unit: product.unit || '',
          price: Number(product.price || product.wholesaleDecimal || 0),
          qty: 1
        })
      })
    },
    handleAddProduct() {
      this.$emit('add-product')
    },
    changeQty(index, step) {
      const item = this.items[index]
      if (!item) return
      const next = (Number(item.qty) || 1) + step
      item.qty = next < 1 ? 1 : next
    },
    onQtyInput(index, event) {
      const item = this.items[index]
      if (!item) return
      let value = parseInt(event.target.value, 10)
      if (isNaN(value) || value < 1) value = 1
      item.qty = value
      event.target.value = value
    },
    removeItem(index) {
      this.items.splice(index, 1)
    },
    handleSave() {
      if (!String(this.form.name || '').trim()) {
        this.$message.warning('请输入套餐名称')
        return
      }
      if (!this.items.length) {
        this.$message.warning('请至少添加一个商品')
        return
      }
      if (!(Number(this.form.comboPrice) > 0)) {
        this.$message.warning('请输入组合价')
        return
      }
      this.saving = true
      this.$emit('ok', {
        id: this.form.id,
        name: String(this.form.name).trim(),
        comboPrice: Number(this.form.comboPrice),
        enabled: this.form.enabled,
        items: this.items.map((item) => ({
          skuId: item.skuId,
          materialId: item.materialId,
          qty: Number(item.qty) || 1
        }))
      })
      this.saving = false
    },
    handleCancel() {
      this.$emit('close')
    },
    money(value) {
      return (Number(value) || 0).toFixed(2)
    }
  }
}
</script>

<style lang="less">
.cc-page {
  .mmp-body {
    background: #f4f6fb;
  }
}

.cc-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 10px 12px;
}

.cc-card {
  padding: 12px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 12px;
}

.cc-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.cc-card-title {
  font-size: 15px;
  font-weight: 600;
  color: #222;
}

.cc-count {
  font-size: 12px;
  color: #8c8c8c;
}

.cc-field {
  display: flex;
  align-items: center;
  min-height: 44px;
  border-bottom: 1px solid #eef1f6;
}
.cc-field:last-child {
  border-bottom: none;
}

.cc-label {
  flex: 0 0 80px;
  width: 80px;
  font-size: 15px;
  color: #64748b;
}

.cc-field-control {
  flex: 1 1 auto;
  min-width: 0;
}

.cc-input {
  flex: 1 1 auto;
  min-width: 0;
  border: none;
  background: transparent;
  box-shadow: none;
  font-size: 15px;
}
.cc-input.ant-input,
.cc-input .ant-input-number-input {
  height: 40px;
  padding: 0;
  font-size: 15px;
  background: transparent;
}
.cc-price-input {
  width: 100%;
}
.cc-price-input .ant-input-number-input {
  text-align: right;
  padding-right: 28px;
}
.cc-unit {
  flex: 0 0 auto;
  margin-left: 4px;
  font-size: 15px;
  color: #8c8c8c;
}

.cc-items {
  margin-top: 4px;
}

.cc-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 0;
  border-bottom: 1px solid #f2f4f8;
}
.cc-item:last-child {
  border-bottom: none;
}

.cc-item-main {
  flex: 1 1 auto;
  min-width: 0;
}

.cc-item-name {
  font-size: 15px;
  font-weight: 500;
  color: #222;
  line-height: 22px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cc-item-meta {
  margin-top: 2px;
  font-size: 12px;
  color: #8c8c8c;
  line-height: 18px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cc-item-right {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
}

.cc-item-price {
  font-size: 13px;
  color: #64748b;
}

.cc-stepper {
  display: flex;
  align-items: center;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  overflow: hidden;
}

.cc-step-btn {
  width: 30px;
  height: 28px;
  padding: 0;
  border: none;
  background: #f5f5f5;
  color: #333;
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
}
.cc-step-btn:active {
  background: #e8e8e8;
}

.cc-step-input {
  width: 40px;
  height: 28px;
  padding: 0;
  border: none;
  border-left: 1px solid #e8e8e8;
  border-right: 1px solid #e8e8e8;
  text-align: center;
  font-size: 14px;
  color: #333;
  outline: none;
  -moz-appearance: textfield;
}
.cc-step-input::-webkit-outer-spin-button,
.cc-step-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

.cc-item-del {
  flex: 0 0 auto;
  width: 30px;
  height: 30px;
  margin-top: 2px;
  padding: 0;
  border: none;
  background: transparent;
  color: #bfbfbf;
  font-size: 17px;
  cursor: pointer;
}
.cc-item-del:active {
  color: #ff4d4f;
}

.cc-empty {
  padding: 24px 0 12px;
  text-align: center;
  font-size: 13px;
  color: #999;
}

.cc-add {
  width: 100%;
  height: 42px;
  margin-top: 10px;
  border: 1px dashed #1890ff;
  border-radius: 10px;
  background: #f0f7ff;
  color: #1890ff;
  font-size: 15px;
  cursor: pointer;
}
.cc-add:active {
  background: #e6f2ff;
}

.cc-sum-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 7px 0;
  font-size: 14px;
}
.cc-sum-label {
  color: #64748b;
}
.cc-sum-value {
  color: #333;
}
.cc-discount {
  color: #fa8c16;
}
.cc-sum-final {
  margin-top: 4px;
  padding-top: 10px;
  border-top: 1px solid #eef1f6;
}
.cc-sum-final .cc-sum-label {
  font-size: 15px;
  font-weight: 600;
  color: #222;
}
.cc-sum-price {
  font-size: 20px;
  font-weight: 600;
  color: #1890ff;
}

.cc-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px calc(8px + env(safe-area-inset-bottom));
}
.cc-footer-btn {
  flex: 1 1 0;
  height: 44px;
  border-radius: 12px;
  font-size: 15px;
}
</style>
