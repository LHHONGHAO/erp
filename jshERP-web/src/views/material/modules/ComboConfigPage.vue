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
                <div class="cc-p-attr"><span class="cc-p-k">规格：</span>{{ allSpecValues(item.spec) || '默认规格' }}</div>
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
          <div class="cc-tip">点击卡片多选，价格在下方统一设置</div>

          <div v-if="activeSkus.length" class="cc-sku-list">
            <div
              v-for="sku in activeSkus"
              :key="sku.key"
              class="cc-sku-row"
              :class="{ open: openSkuKey === sku.key }">
              <div class="cc-sku-delete" @click="removeSku(sku)">删除</div>
              <div
                class="cc-sku-content"
                :class="{ 'is-on': selectedSkuKeys[sku.key], 'is-batch': pricedSkuKeys[sku.key] }"
                :style="skuStyle(sku)"
                @pointerdown="onPointerDown(sku, $event)"
                @pointermove="onPointerMove(sku, $event)"
                @pointerup="onPointerUp(sku, $event)"
                @pointercancel="onPointerUp(sku, $event)"
                @click="onSkuClick(sku)">
                <div class="cc-sku-main">
                  <div class="cc-sku-name">{{ sku.title }}</div>
                  <div v-for="(line, lineIndex) in sku.lines" :key="lineIndex" class="cc-sku-line">{{ line }}</div>
                </div>
                <span v-if="pricedSkuKeys[sku.key]" class="cc-sku-price">¥{{ money(sku.price) }}</span>
              </div>
            </div>
          </div>

          <div v-else class="cc-empty">添加商品后自动生成套餐SKU</div>
        </section>
      </div>

      <template slot="footer">
        <div class="cc-price-bar">
          <div class="cc-price-status">已选 {{ selectedCount }} 个 · 已设置 {{ pricedCount }}/{{ activeSkus.length }}</div>
          <div class="cc-price-row">
            <label class="cc-price-input">
              <span>¥</span>
              <input
                v-model="batchPrice"
                type="text"
                inputmode="decimal"
                placeholder="输入价格"
                @keyup.enter="applyBatchPrice" />
            </label>
            <a-button type="primary" class="cc-batch-btn" @click="applyBatchPrice">批量设置</a-button>
          </div>
        </div>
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
      // 当前选中的套餐SKU键（点击卡片多选）
      selectedSkuKeys: {},
      // 已设置过价格的套餐SKU键（卡片红色标记）
      pricedSkuKeys: {},
      // 底部批量价格输入值
      batchPrice: '',
      openSkuKey: null,
      dragMap: {},
      swipe: null,
      // 本次指针操作是否发生了左滑，用于区分点击与滑动
      swipeMoved: false,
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
        const specText = this.allSpecValues(items[0] ? items[0].spec : '') || '默认规格'
        return {
          key,
          code: 'TC-' + this.pad(index + 1),
          title: String(this.form.name || '').trim() || '套餐商品',
          // 每个组件商品一行：商品名（规格值1/规格值2...）
          lines: items.map(item => {
            const name = String(item.name || '').trim() || '商品'
            const spec = this.allSpecValues(item.spec) || '默认规格'
            return name + '（' + spec + '）'
          }),
          name: ((this.form.name || '') + ' ' + items.map(item => item.name).join('/')).trim(),
          spec: specText,
          price: saved != null ? Number(saved) : this.round2(originalTotal),
          headImage: this.headImageOf(items),
          items
        }
      })
    },
    activeSkus() {
      return this.combos.filter(sku => !this.deletedSkuKeys[sku.key])
    },
    /** 已选套餐SKU数量 */
    selectedCount() {
      return this.activeSkus.filter(sku => this.selectedSkuKeys[sku.key]).length
    },
    /** 已设置价格的套餐SKU数量 */
    pricedCount() {
      return this.activeSkus.filter(sku => this.pricedSkuKeys[sku.key]).length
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
      this.selectedSkuKeys = {}
      this.pricedSkuKeys = {}
      this.batchPrice = ''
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
          if (key) {
            this.$set(this.skuPriceMap, key, Number(sku.price) || 0)
            // 编辑已有套餐：已保存的价格直接以红色标记
            this.$set(this.pricedSkuKeys, key, true)
          }
        })
      } else {
        this.groups = []
        this.groupSeed = 0
        this.addGroup()
      }
      // 默认选中第一个套餐SKU卡片（groups 赋值后 combo computed 会在同一 tick 更新，nextTick 后才稳定）
      this.$nextTick(() => {
        const first = (this.activeSkus && this.activeSkus[0]) || (this.combos && this.combos[0])
        if (first && !this.selectedSkuKeys[first.key]) {
          this.$set(this.selectedSkuKeys, first.key, true)
        }
      })
    },
    normalizeItem(item) {
      return {
        key: String(item.key || this.goodsKey(item.materialId, item.skuId)),
        skuId: item.skuId,
        materialId: item.materialId,
        name: item.name || '',
        // 保留完整 specSummary（如 "颜色:岸芷叮蓝-云雾蓝;被套:200x230"），
        // 后续 allSpecValues 解析时按 ; 分段、取冒号后的值，再用 / 连接
        spec: (item.spec || item.specSummary || '').trim(),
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
        // 保留完整规格字符串，后续展示用 allSpecValues 解析（支持分号/换行两种分隔）
        spec: (goods.spec || raw.specSummary || raw.standard || '').trim(),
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
    /**
     * 规格只保留第一个规格值：
     * 被套/床单/枕套 → 被套；颜色:红;尺码:L → 红
     */
    firstSpecValue(text) {
      if (text == null) return ''
      let value = String(text).trim()
      if (!value) return ''
      // 多规格以 ; 分隔时取第一段
      value = value.split(';')[0] || ''
      // 去掉「规格名：规格值」中的规格名
      const colon = value.search(/[:：]/)
      if (colon > -1) value = value.slice(colon + 1)
      // 再按 / 取第一个规格值
      value = value.split('/')[0] || ''
      return value.trim()
    },
    /**
     * 规格值：每个维度只取第 1 个规格值，用 / 连接
     *   - 维度间分隔：; 或 \n（颜色:岸芷叮蓝-云雾蓝;规格:200x230cm/245x250cm）
     *   - 维度内分隔：/（该维度的多个可选规格值）
     *   例：颜色:岸芷叮蓝-云雾蓝;规格:200x230cm/245x250cm → 岸芷叮蓝-云雾蓝/200x230cm
     */
    allSpecValues(text) {
      if (text == null) return ''
      const value = String(text).trim()
      if (!value) return ''
      const parts = value.split(/[;\n]/)
      const values = []
      for (let p of parts) {
        p = p.trim()
        if (!p) continue
        const colon = p.search(/[:：]/)
        // 取冒号后的值，再按 / 只取第 1 个规格值
        let val = colon > -1 ? p.slice(colon + 1).trim() : p
        val = val.split('/')[0].trim()
        if (val) values.push(val)
      }
      return values.join('/')
    },
    specTextOf(raw) {
      if (!raw) return ''
      return this.firstSpecValue(getSpecValueMerged(raw) || raw.specSummary || raw.standard || '')
    },
    headImageOf(items) {
      const groupIndex = this.groups.findIndex(group => group.showImage)
      if (groupIndex > -1 && items[groupIndex]) return items[groupIndex].imgUrl || ''
      return items[0] ? (items[0].imgUrl || '') : ''
    },
    /** 套餐SKU左滑删除 */
    removeSku(sku) {
      this.$set(this.deletedSkuKeys, sku.key, true)
      this.$delete(this.selectedSkuKeys, sku.key)
      this.$delete(this.pricedSkuKeys, sku.key)
      this.openSkuKey = null
    },
    /** 点击卡片：切换多选（左滑或已展开删除时不触发） */
    onSkuClick(sku) {
      if (this.swipeMoved) {
        this.swipeMoved = false
        return
      }
      if (this.openSkuKey === sku.key) {
        this.openSkuKey = null
        return
      }
      this.$set(this.selectedSkuKeys, sku.key, !this.selectedSkuKeys[sku.key])
    },
    /** 批量设置：把底部输入的价格写入所有选中的套餐SKU */
    applyBatchPrice() {
      const keys = this.activeSkus
        .filter(sku => this.selectedSkuKeys[sku.key])
        .map(sku => sku.key)
      if (!keys.length) {
        this.$message.warning('请先点击卡片选择套餐SKU')
        return
      }
      const value = this.round2(parseFloat(String(this.batchPrice).replace(/[^0-9.]/g, '')))
      if (!(value > 0)) {
        this.$message.warning('请输入大于 0 的价格')
        return
      }
      keys.forEach(key => {
        this.$set(this.skuPriceMap, key, value)
        this.$set(this.pricedSkuKeys, key, true)
      })
      this.$message.success('已为 ' + keys.length + ' 个套餐SKU设置价格')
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
      this.swipeMoved = false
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
      this.swipeMoved = !!swipe.horizontal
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
      let invalidGoods = null
      this.groups.some(group => {
        invalidGoods = group.items.find(item => !item.materialId || !item.skuId)
        return !!invalidGoods
      })
      if (invalidGoods) {
        this.$message.warning('商品「' + (invalidGoods.name || '') + '」缺少SKU信息，请移除后重新选择')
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
  border: 1px solid transparent;
  border-radius: 8px;
  box-sizing: border-box;
  transition: transform 0.18s ease, border-color 0.12s ease, background-color 0.12s ease;
  touch-action: pan-y;
  user-select: none;
}
/* 已批量设置价格的卡片：红色标记 */
.cc-sku-content.is-batch {
  border-color: #e8463a;
  background: #fff1f0;
}
/* 选中态优先显示蓝色 */
.cc-sku-content.is-on {
  border-color: #1677ff;
  background: #eaf2ff;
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
.cc-sku-line {
  margin-top: 1px;
  font-size: 11px;
  color: #595959;
  line-height: 16px;
  overflow-wrap: anywhere;
}

.cc-sku-price {
  flex: none;
  color: #e8463a;
  font-size: 14px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

/* 底部批量价格栏 */
.cc-price-bar {
  padding: 8px 12px 0;
  background: #fff;
}
.cc-price-status {
  margin-bottom: 6px;
  font-size: 11px;
  line-height: 16px;
  color: #8c8c8c;
}
.cc-price-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.cc-price-input {
  flex: 1 1 auto;
  display: flex;
  align-items: center;
  gap: 4px;
  height: 40px;
  padding: 0 10px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  box-sizing: border-box;
  background: #fff;
}
.cc-price-input:focus-within {
  border-color: #1677ff;
}
.cc-price-input span {
  color: #8c8c8c;
  font-size: 14px;
}
.cc-price-input input {
  flex: 1 1 auto;
  min-width: 0;
  padding: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: #222;
  font-size: 16px;
  font-weight: 600;
}
.cc-batch-btn {
  flex: none;
  height: 40px;
  border-radius: 8px;
  font-size: 14px;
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
