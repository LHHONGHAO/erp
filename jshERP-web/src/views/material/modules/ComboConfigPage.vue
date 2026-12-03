<template>
  <div class="combo-page-root">
    <!-- 手机端标准页面：固定顶栏 + 可滚动内容区 + 固定底栏 -->
    <mobile-modal-page
      class="cc-page"
      :visible="visible"
      :title="pageTitle"
      @close="handleCancel">
      <div class="cc-body">
        <!-- ==================== 套餐信息 ==================== -->
        <section class="cc-card">
          <div class="cc-field">
            <span class="cc-label">套餐名称</span>
            <a-input
              v-model="form.name"
              class="cc-input"
              :maxLength="50"
              placeholder="请输入套餐名称" />
          </div>
          <div class="cc-field">
            <span class="cc-label">状态</span>
            <div class="cc-field-control">
              <a-switch v-model="form.enabled" checked-children="启用" un-checked-children="停用" />
            </div>
          </div>
        </section>

        <!-- ==================== 套餐商品卡片 ==================== -->
        <section
          v-for="group in groups"
          :key="group.key"
          class="cc-card cc-group">
          <div class="cc-group-head">
            <span class="cc-group-title">{{ group.name }}</span>
            <span class="cc-group-right">
              <span class="cc-count">{{ group.items.length }} 个商品</span>
              <button
                type="button"
                class="cc-img-toggle"
                :class="{ active: group.showImage }"
                @click="toggleGroupImage(group)">
                {{ group.showImage ? '隐藏图片' : '显示图片' }}
              </button>
            </span>
          </div>

          <div v-if="group.items.length" class="cc-products">
            <div
              v-for="(item, idx) in group.items"
              :key="item.key"
              class="cc-product">
              <div class="cc-p-media" :class="{ 'is-show': group.showImage }">
                <span v-if="group.showImage && idx === 0" class="cc-p-badge">头图</span>
                <img
                  v-if="group.showImage && item.imgUrl"
                  :src="item.imgUrl"
                  class="cc-p-img"
                  alt="" />
                <a-icon v-else type="picture" class="cc-p-icon" />
                <span v-if="group.showImage && !item.imgUrl" class="cc-p-media-label">商品图片</span>
              </div>
              <div class="cc-p-info">
                <div class="cc-p-name">{{ item.name }}</div>
                <div class="cc-p-attr"><span class="cc-p-k">规格：</span>{{ item.spec || '默认规格' }}</div>
                <div class="cc-p-attr"><span class="cc-p-k">SKU：</span>{{ item.skuCode || '-' }}</div>
                <div class="cc-p-bottom">
                  <span class="cc-p-price">¥{{ money(item.price) }}</span>
                  <span class="cc-p-stock">库存 {{ item.stock != null ? item.stock : '-' }}</span>
                </div>
              </div>
              <button type="button" class="cc-p-del" @click.stop="removeProduct(group, item)">
                <a-icon type="close" />
              </button>
            </div>
          </div>

          <div v-else class="cc-empty">还没有添加商品</div>

          <button type="button" class="cc-add-inner" @click="openPicker(group)">
            <a-icon type="plus" /> 添加商品
          </button>
        </section>

        <button type="button" class="cc-add-card" @click="addGroup">＋ 添加商品卡片</button>
        <div class="cc-flow-hint">多张商品卡片中的商品做笛卡尔积，生成套餐SKU</div>

        <!-- ==================== 套餐SKU ==================== -->
        <section class="cc-card">
          <div class="cc-group-head">
            <span class="cc-group-title">套餐SKU</span>
            <span class="cc-count">共 {{ activeSkus.length }} 个</span>
          </div>
          <div class="cc-tip">左滑可删除，价格可直接编辑</div>

          <div v-if="activeSkus.length" class="cc-sku-list">
            <div
              v-for="sku in activeSkus"
              :key="sku.key"
              class="cc-sku-row"
              :class="{ open: openSkuKey === sku.key }">
              <div class="cc-sku-delete" @click="removeSku(sku)">删除</div>
              <div
                class="cc-sku-content"
                :style="skuStyle(sku)"
                @pointerdown="onPointerDown(sku, $event)"
                @pointermove="onPointerMove(sku, $event)"
                @pointerup="onPointerUp(sku, $event)"
                @pointercancel="onPointerUp(sku, $event)">
                <div class="cc-sku-main">
                  <div class="cc-sku-name">{{ sku.name }}</div>
                  <div class="cc-sku-spec">规格：{{ sku.spec }}</div>
                  <div class="cc-sku-meta">套餐SKU：{{ sku.code }}</div>
                </div>
                <span class="cc-sku-price">
                  ¥<input
                    class="cc-sku-price-input"
                    :value="money(sku.price)"
                    inputmode="decimal"
                    @change="onPriceChange(sku, $event)" />
                </span>
              </div>
            </div>
          </div>

          <div v-else class="cc-empty">添加商品后自动生成套餐SKU</div>
        </section>
      </div>

      <template slot="footer">
        <div class="cc-footer">
          <a-button class="cc-footer-btn" @click="handleCancel">取消</a-button>
          <a-button class="cc-footer-btn" type="primary" :loading="saving" @click="handleSave">保存</a-button>
        </div>
      </template>
    </mobile-modal-page>

    <!-- 标准商品选择：一次选择一组商品，回填到当前套餐商品卡片 -->
    <mobile-product-picker-v2
      :visible="pickerVisible"
      title="添加商品"
      :initial-selected="pickerInitial"
      @confirm="onPickerConfirm"
      @close="pickerVisible = false" />
  </div>
</template>

<script>
import MobileModalPage from '@/components/mobile/MobileModalPage'
import MobileProductPickerV2 from '@/components/mobile/MobileProductPickerV2'
import { getRowImgUrl, getSpecValueMerged } from '@/views/material/utils/materialDisplay'

/**
 * 手机端套餐配置页
 * 结构：套餐名称 + 多张「套餐商品」卡片（每张卡片是一组可选商品）
 *      多张卡片的商品做笛卡尔积，生成套餐SKU
 * 图片：以套餐商品卡片为单位，选中「显示图片」后该卡片内所有商品显示图片
 */
export default {
  name: 'ComboConfigPage',
  components: { MobileModalPage, MobileProductPickerV2 },
  props: {
    visible: { type: Boolean, default: false },
    /** 编辑时传入套餐对象 */
    record: { type: Object, default: () => ({}) }
  },
  data() {
    return {
      saving: false,
      form: {
        id: null,
        name: '',
        enabled: true
      },
      groups: [],
      groupSeed: 0,
      // 组合键 -> 组合价（保留用户手改价格）
      skuPriceMap: {},
      // 已删除的套餐SKU键
      deletedSkuKeys: {},
      openSkuKey: null,
      dragMap: {},
      swipe: null,
      pickerVisible: false,
      pickerGroupKey: null,
      pickerInitial: []
    }
  },
  computed: {
    pageTitle() {
      return this.form.id ? '编辑套餐' : '新增套餐'
    },
    /** 笛卡尔积生成套餐SKU */
    combos() {
      if (!this.groups.length) return []
      if (this.groups.some(group => !group.items || !group.items.length)) return []

      let combinations = [[]]
      this.groups.forEach(group => {
        const next = []
        combinations.forEach(combo => {
          group.items.forEach(item => {
            next.push(combo.concat(item))
          })
        })
        combinations = next
      })

      return combinations.map((items, index) => {
        const key = items.map((item, groupIndex) => groupIndex + ':' + item.skuId).join('|')
        const originalTotal = items.reduce((sum, item) => sum + (Number(item.price) || 0), 0)
        const saved = this.skuPriceMap[key]
        return {
          key,
          code: 'TC-' + this.pad(index + 1),
          name: ((this.form.name || '') + ' ' + items.map(item => item.name).join('/')).trim(),
          spec: items[0] ? (items[0].spec || '默认规格') : '默认规格',
          price: saved != null ? Number(saved) : this.round2(originalTotal),
          headImage: this.headImageOf(items),
          items
        }
      })
    },
    activeSkus() {
      return this.combos.filter(sku => !this.deletedSkuKeys[sku.key])
    }
  },
  watch: {
    visible(val) {
      if (val) this.loadRecord()
    },
    record: {
      deep: true,
      handler() {
        if (this.visible) this.loadRecord()
      }
    }
  },
  created() {
    if (this.visible) this.loadRecord()
  },
  methods: {
    loadRecord() {
      const record = this.record || {}
      this.form = {
        id: record.id || null,
        name: record.name || '',
        enabled: record.enabled !== false
      }
      this.skuPriceMap = {}
      this.deletedSkuKeys = {}
      this.openSkuKey = null
      this.dragMap = {}

      if (Array.isArray(record.groups) && record.groups.length) {
        this.groupSeed = record.groups.length
        this.groups = record.groups.map((group, index) => ({
          key: group.key || ('g' + (index + 1)),
          name: group.name || ('套餐商品' + (index + 1)),
          showImage: !!group.showImage,
          items: (group.items || []).map(item => this.normalizeItem(item))
        }))
        ;(record.skus || []).forEach(sku => {
          const key = sku.key || sku.comboKey
          if (key) this.$set(this.skuPriceMap, key, Number(sku.price) || 0)
        })
      } else {
        this.groups = []
        this.groupSeed = 0
        this.addGroup()
      }
    },
    normalizeItem(item) {
      return {
        key: String(item.key || this.goodsKey(item.materialId, item.skuId)),
        skuId: item.skuId,
        materialId: item.materialId,
        name: item.name || '',
        spec: item.spec || '',
        skuCode: item.skuCode || '',
        barCode: item.barCode || '',
        unit: item.unit || '',
        price: Number(item.price) || 0,
        stock: item.stock != null ? item.stock : null,
        imgUrl: item.imgUrl || '',
        qty: Number(item.qty) || 1,
        raw: item.raw || {
          meId: item.skuId,
          id: item.materialId,
          name: item.name,
          specSummary: item.spec,
          skuCode: item.skuCode,
          mBarCode: item.barCode,
          unit: item.unit,
          imgName: item.imgUrl,
          commodityDecimal: item.price,
          stock: item.stock
        }
      }
    },
    addGroup() {
      this.groupSeed += 1
      this.groups.push({
        key: 'g' + this.groupSeed,
        name: '套餐商品' + (this.groups.length + 1),
        showImage: false,
        items: []
      })
    },
    /** 图片以卡片为单位：全局只允许一张卡片显示图片 */
    toggleGroupImage(group) {
      const next = !group.showImage
      this.groups.forEach(item => {
        item.showImage = false
      })
      group.showImage = next
    },
    openPicker(group) {
      this.pickerGroupKey = group.key
      this.pickerInitial = group.items.map(item => ({
        key: item.key,
        name: item.name,
        spec: item.spec,
        imgUrl: item.imgUrl,
        qty: item.qty,
        raw: item.raw
      }))
      this.pickerVisible = true
    },
    onPickerConfirm(list) {
      this.pickerVisible = false
      const group = this.groups.find(item => item.key === this.pickerGroupKey)
      this.pickerGroupKey = null
      if (!group) return
      group.items = (list || []).map(goods => this.mapPickerGoods(goods))
    },
    mapPickerGoods(goods) {
      const raw = goods.raw || {}
      const keyParts = String(goods.key || '').split('_')
      const skuId = raw.meId || goods.skuId || (keyParts.length > 1 ? keyParts[1] : '')
      const materialId = raw.id || goods.materialId || (keyParts.length > 1 ? keyParts[0] : '')
      const price = raw.commodityDecimal != null ? Number(raw.commodityDecimal) : Number(goods.price)
      return {
        key: this.goodsKey(materialId, skuId),
        skuId,
        materialId,
        name: goods.name || raw.name || '',
        spec: this.specTextOf(raw) || goods.spec || raw.standard || '',
        skuCode: raw.skuCode || goods.skuCode || '',
        barCode: raw.mBarCode || raw.barCode || '',
        unit: raw.unit || goods.unit || '',
        price: isNaN(price) ? 0 : price,
        stock: raw.stock != null ? raw.stock : (goods.stock !== '-' ? goods.stock : null),
        imgUrl: goods.imgUrl || getRowImgUrl(raw),
        qty: Number(goods.qty) || 1,
        raw
      }
    },
    removeProduct(group, item) {
      group.items = group.items.filter(product => product.key !== item.key)
    },
    /** 商品选择器使用的唯一键：商品ID_SKU ID */
    goodsKey(materialId, skuId) {
      if (materialId) return String(materialId) + '_' + (skuId || 0)
      return String(skuId || '')
    },
    /** 规格只保留规格值，多个值用 / 连接 */
    specTextOf(raw) {
      if (!raw) return ''
      const merged = getSpecValueMerged(raw)
      if (merged) return merged
      if (raw.specSummary) {
        return String(raw.specSummary)
          .split(';')
          .map(part => {
            const index = part.indexOf(':')
            return index > -1 ? part.slice(index + 1) : part
          })
          .filter(Boolean)
          .join('/')
      }
      return raw.standard || ''
    },
    headImageOf(items) {
      const groupIndex = this.groups.findIndex(group => group.showImage)
      if (groupIndex > -1 && items[groupIndex]) return items[groupIndex].imgUrl || ''
      return items[0] ? (items[0].imgUrl || '') : ''
    },
    /** 套餐SKU左滑删除 */
    removeSku(sku) {
      this.$set(this.deletedSkuKeys, sku.key, true)
      this.openSkuKey = null
    },
    onPriceChange(sku, event) {
      let value = Number(event.target.value)
      if (isNaN(value) || value < 0) value = 0
      value = this.round2(value)
      this.$set(this.skuPriceMap, sku.key, value)
      event.target.value = this.money(value)
    },
    skuStyle(sku) {
      if (this.dragMap[sku.key] != null) {
        return {
          transform: 'translateX(' + this.dragMap[sku.key] + 'px)',
          transition: 'none'
        }
      }
      return {
        transform: this.openSkuKey === sku.key ? 'translateX(-64px)' : 'translateX(0)'
      }
    },
    onPointerDown(sku, event) {
      if (event.target && event.target.closest && event.target.closest('input')) return
      const base = this.openSkuKey === sku.key ? -64 : 0
      this.swipe = {
        key: sku.key,
        startX: event.clientX,
        startY: event.clientY,
        base,
        horizontal: false
      }
      this.$set(this.dragMap, sku.key, base)
      try {
        event.currentTarget.setPointerCapture(event.pointerId)
      } catch (e) { /* 忽略 */ }
    },
    onPointerMove(sku, event) {
      const swipe = this.swipe
      if (!swipe || swipe.key !== sku.key) return
      const dx = event.clientX - swipe.startX
      const dy = event.clientY - swipe.startY
      if (!swipe.horizontal) {
        if (Math.abs(dx) < 6) return
        if (Math.abs(dy) > Math.abs(dx)) {
          this.$set(this.dragMap, sku.key, swipe.base)
          this.swipe = null
          return
        }
        swipe.horizontal = true
      }
      const next = Math.max(-64, Math.min(0, swipe.base + dx))
      this.$set(this.dragMap, sku.key, next)
    },
    onPointerUp(sku) {
      const swipe = this.swipe
      if (!swipe || swipe.key !== sku.key) return
      const x = this.dragMap[sku.key] != null ? this.dragMap[sku.key] : swipe.base
      let open = x < -32
      if (!swipe.horizontal && swipe.base < 0) open = false
      this.openSkuKey = open ? sku.key : null
      this.$delete(this.dragMap, sku.key)
      this.swipe = null
    },
    handleSave() {
      if (!String(this.form.name || '').trim()) {
        this.$message.warning('请输入套餐名称')
        return
      }
      if (!this.groups.length) {
        this.$message.warning('请添加套餐商品卡片')
        return
      }
      const emptyGroup = this.groups.find(group => !group.items.length)
      if (emptyGroup) {
        this.$message.warning(emptyGroup.name + '还没有添加商品')
        return
      }
      if (!this.activeSkus.length) {
        this.$message.warning('请至少保留一个套餐SKU')
        return
      }
      const invalid = this.activeSkus.find(sku => !(Number(sku.price) > 0))
      if (invalid) {
        this.$message.warning('套餐SKU价格必须大于 0')
        return
      }

      this.saving = true
      this.$emit('ok', {
        id: this.form.id,
        name: String(this.form.name).trim(),
        enabled: this.form.enabled,
        groups: this.groups.map(group => ({
          name: group.name,
          showImage: group.showImage,
          items: group.items.map(item => ({
            skuId: item.skuId,
            materialId: item.materialId,
            qty: Number(item.qty) || 1,
            name: item.name,
            spec: item.spec,
            price: item.price,
            imgUrl: item.imgUrl
          }))
        })),
        skus: this.activeSkus.map(sku => ({
          key: sku.key,
          code: sku.code,
          name: sku.name,
          spec: sku.spec,
          price: Number(sku.price),
          headImage: sku.headImage,
          items: sku.items.map(item => ({
            skuId: item.skuId,
            materialId: item.materialId,
            qty: Number(item.qty) || 1
          }))
        }))
      })
      this.saving = false
    },
    handleCancel() {
      this.$emit('close')
    },
    pad(value) {
      if (value < 10) return '00' + value
      if (value < 100) return '0' + value
      return String(value)
    },
    round2(value) {
      return Math.round((Number(value) || 0) * 100) / 100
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
  padding: 0;
}
.cc-input.ant-input {
  height: 40px;
  padding: 0;
  font-size: 15px;
  background: transparent;
}

.cc-group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.cc-group-title {
  font-size: 15px;
  font-weight: 600;
  color: #222;
}

.cc-group-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cc-count {
  font-size: 12px;
  color: #8c8c8c;
}

.cc-img-toggle {
  flex: none;
  height: 24px;
  padding: 0 8px;
  border: 1px solid #d9d9d9;
  border-radius: 12px;
  background: #fff;
  color: #64748b;
  font-size: 11px;
  cursor: pointer;
}
.cc-img-toggle.active {
  border-color: #1890ff;
  background: #e6f4ff;
  color: #1890ff;
}

.cc-products {
  margin-top: 2px;
}

.cc-product {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 22px 10px 0;
  border-bottom: 1px solid #f2f4f8;
}
.cc-product:last-child {
  border-bottom: none;
}

.cc-p-media {
  position: relative;
  flex: none;
  width: 72px;
  height: 72px;
  border-radius: 8px;
  background: #f5f6f8;
  color: #bfbfbf;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.cc-p-media.is-show {
  background: #eaf4ff;
  color: #1890ff;
}
.cc-p-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 8px;
  display: block;
}
.cc-p-icon {
  font-size: 22px;
}
.cc-p-media-label {
  font-size: 10px;
}
.cc-p-badge {
  position: absolute;
  top: 4px;
  left: 4px;
  z-index: 1;
  height: 16px;
  padding: 0 5px;
  border-radius: 8px;
  background: #1890ff;
  color: #fff;
  font-size: 9px;
  line-height: 16px;
}

.cc-p-info {
  flex: 1 1 auto;
  min-width: 0;
}
.cc-p-name {
  font-size: 15px;
  font-weight: 600;
  color: #222;
  line-height: 20px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding-right: 2px;
}
.cc-p-attr {
  margin-top: 2px;
  font-size: 12px;
  line-height: 17px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cc-p-k {
  color: #8c8c8c;
}
.cc-p-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 5px;
}
.cc-p-price {
  font-size: 15px;
  font-weight: 600;
  color: #fa541c;
}
.cc-p-stock {
  font-size: 12px;
  color: #8c8c8c;
}
.cc-p-del {
  position: absolute;
  top: 8px;
  right: 0;
  width: 20px;
  height: 20px;
  padding: 0;
  border: none;
  background: transparent;
  color: #bfbfbf;
  font-size: 12px;
  cursor: pointer;
}
.cc-p-del:active {
  color: #ff4d4f;
}

.cc-empty {
  padding: 20px 0 10px;
  text-align: center;
  font-size: 13px;
  color: #999;
}

.cc-add-inner {
  width: 100%;
  height: 36px;
  margin-top: 8px;
  border: 1px dashed #1890ff;
  border-radius: 9px;
  background: #f0f7ff;
  color: #1890ff;
  font-size: 14px;
  cursor: pointer;
}
.cc-add-inner:active {
  background: #e6f2ff;
}

.cc-add-card {
  width: 100%;
  height: 42px;
  margin: 0 0 8px;
  border: 1px dashed #1890ff;
  border-radius: 10px;
  background: #fff;
  color: #1890ff;
  font-size: 15px;
  cursor: pointer;
}

.cc-flow-hint {
  margin: -2px 0 10px;
  text-align: center;
  font-size: 11px;
  line-height: 16px;
  color: #8c8c8c;
}

.cc-tip {
  margin: 2px 0 6px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #fff7e6;
  color: #ad6800;
  font-size: 11px;
  line-height: 16px;
}

.cc-sku-list {
  border-radius: 10px;
  overflow: hidden;
}

.cc-sku-row {
  position: relative;
  overflow: hidden;
  border-bottom: 1px solid #f2f4f8;
  background: #fff;
}
.cc-sku-row:last-child {
  border-bottom: none;
}

.cc-sku-delete {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  width: 64px;
  background: #ff4d4f;
  color: #fff;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.cc-sku-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  background: #fff;
  transition: transform 0.18s ease;
  touch-action: pan-y;
  user-select: none;
}

.cc-sku-main {
  flex: 1 1 auto;
  min-width: 0;
}
.cc-sku-name {
  font-size: 13px;
  font-weight: 500;
  color: #222;
  line-height: 19px;
}
.cc-sku-spec {
  margin-top: 1px;
  font-size: 11px;
  color: #595959;
  line-height: 16px;
}
.cc-sku-meta {
  margin-top: 1px;
  font-size: 11px;
  color: #8c8c8c;
}

.cc-sku-price {
  flex: none;
  display: flex;
  align-items: center;
  gap: 1px;
  color: #1890ff;
  font-size: 14px;
  font-weight: 600;
}
.cc-sku-price-input {
  width: 54px;
  padding: 0 0 1px;
  border: none;
  border-bottom: 1px dashed #91caff;
  outline: none;
  background: transparent;
  color: #1890ff;
  font-size: 14px;
  font-weight: 600;
  text-align: right;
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
