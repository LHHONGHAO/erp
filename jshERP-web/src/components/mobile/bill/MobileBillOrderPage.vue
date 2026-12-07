<template>
  <mobile-bill-page :title="billText.title" :header-actions="headerActions" :theme-style="billThemeStyle">
    <!-- 单据信息：单号/日期、店铺/开单员、收银方式/往来对象 -->
    <mobile-bill-info
      ref="billInfo"
      :bill="bill"
      :number="billForm.number"
      :bill-time="billTimeText"
      :shop-name="shopName"
      :operator-name="operatorName"
      :pay-type="billForm.payType"
      :partner="selectedPartner"
      @update:pay-type="onPayTypeChange"
      @update:partner="onPartnerChange"
      @add-partner="addPartner" />

    <!-- 开单商品列表 -->
    <mobile-bill-cart
      :items="cartList"
      :amount-label="bill.amountLabel"
      :price-field="bill.priceField"
      @change-qty="changeQty"
      @remove="removeCartItem"
      @edit-line="openLineAmountInput" />

    <!-- 底部：按钮模块（结算/挂单/添加）+ 数据模块（数量/金额/折扣/结算） -->
    <mobile-bill-actions :buttons="bottomActions" @action="onBottomAction" />
    <mobile-bill-data
      :count="cartCount"
      :total-text="cartTotal"
      :discount-text="discountDisplay"
      :settle-text="settleDisplay"
      :amount-label="billText.amountLabel"
      @edit-discount="openDiscountInput"
      @edit-settle="openSettleInput" />

    <!-- 整单金额：标准输入弹层 -->
    <mobile-input-popup
      :visible="settleInputVisible"
      :title="t('wholeAmount', { n: billText.amountLabel })"
      :value="settleDraft"
      :placeholder="t('originalAmount', { value: settleDisplay })"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      :confirm-text="text.confirm"
      @confirm="onSettleConfirm"
      @cancel="closeSettleInput" />

    <!-- 折扣：标准输入弹层（折，0-10，一位小数） -->
    <mobile-input-popup
      :visible="discountInputVisible"
      :title="text.discount"
      :value="discountDraft"
      :placeholder="t('originalDiscount', { value: discountDisplay })"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      :confirm-text="text.confirm"
      @confirm="onDiscountConfirm"
      @cancel="closeDiscountInput" />

    <!-- 本行金额：标准输入弹层 -->
    <mobile-input-popup
      :visible="lineAmountVisible"
      :title="billText.amountLabel"
      :value="lineAmountDraft"
      :placeholder="t('originalAmount', { value: lineAmountBase })"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      :confirm-text="text.confirm"
      @confirm="onLineAmountConfirm"
      @cancel="closeLineAmountInput" />

    <!-- 未结算单据（挂单列表）：点顶栏「挂单」弹出，点单据直接继续结算 -->
    <mobile-hold-modal
      :visible="holdsVisible"
      :holds="holds"
      @update:visible="holdsVisible = $event"
      @resume="resumeHold"
      @remove="removeHold" />

    <!-- 新增往来对象：会员/供应商/客户按业务配置切换 -->
    <member-modal v-if="bill.partnerAdd === 'member'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></member-modal>
    <vendor-modal v-else-if="bill.partnerAdd === 'vendor'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></vendor-modal>
    <customer-modal v-else-if="bill.partnerAdd === 'customer'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></customer-modal>

    <!-- 标准添加商品弹层：选择/数量/最近常选逻辑内聚于模块，页面只做回填同步 -->
    <mobile-product-picker-v2
      :visible="productPickerVisible"
      :title="t('addGoods')"
      :initial-keyword="pickerKeyword"
      :initial-selected="pickerSelectedGoods"
      @confirm="onPickerConfirm"
      @close="productPickerVisible = false" />

    <!-- 结算成功：标准小票打印预览（80mm 小票纸，仅销售类单据） -->
    <label-print-modal v-if="bill.printReceipt" ref="receiptPrintModal" />
  </mobile-bill-page>
</template>

<script>
  import MemberModal from '@/views/system/modules/MemberModal'
  import VendorModal from '@/views/system/modules/VendorModal'
  import CustomerModal from '@/views/system/modules/CustomerModal'
  import MobileProductPickerV2 from '@/components/mobile/MobileProductPickerV2'
  import { getAction, postAction } from '@/api/manage'
  import MobileInputPopup from '@/components/mobile/MobileInputPopup'
  import MobileBillInfo from '@/components/mobile/bill/MobileBillInfo'
  import MobileBillCart from '@/components/mobile/bill/MobileBillCart'
  import MobileBillActions from '@/components/mobile/bill/MobileBillActions'
  import MobileBillData from '@/components/mobile/bill/MobileBillData'
  import MobileHoldModal from '@/components/mobile/bill/MobileHoldModal'
  import MobileBillPage from '@/components/mobile/bill/MobileBillPage'
  import {
    lineSettleText as calcLineSettleText,
    cartSpec as calcCartSpec,
    cartSpecLines as calcCartSpecLines
  } from '@/components/mobile/bill/utils/billCart'
  import { LabelPrintModal } from '@/views/material/labelPrint'
  import { USER_INFO } from '@/store/mutation-types'
  import { BILL_CONTEXT_KEY } from './context/billContext'
  import { createBillText, formatText } from './locale'
  import { resolveBillTheme, themeToStyle } from './theme/billTheme'
  import { holdStorageKey, readHolds, writeHolds, buildHold, restoreHold } from './utils/billHolds'
  import { buildBillPayload } from './utils/billPayload'
  import { saveReceiptSnapshot } from './utils/billReceipt'
  import { takePurchaseApplyPrefill, takePurchaseOrderPrefill, takePurchaseInPrefill } from './utils/billPrefill'
  import moment from 'moment'
  import { getGoodsAttributes } from '@/views/material/utils/goodsAttributes'
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'

  export default {
    name: 'MobileBillOrderPage',
    props: {
      // 业务配置：单据类型、往来对象、按钮与金额文案、提交逻辑参数
      bill: { type: Object, required: true },
      // 界面语言：zh-CN / en-US
      locale: { type: String, default: '' },
      // 主题 token 覆盖，例如 { primary: '#00a870' }
      theme: { type: Object, default: () => ({}) }
    },
    provide () {
      const vm = this
      return {
        [BILL_CONTEXT_KEY]: {
          get bill () { return vm.bill },
          get text () { return vm.billText },
          get themeStyle () { return vm.billThemeStyle },
          t: vm.t
        }
      }
    },
    components: {
      MemberModal,
      VendorModal,
      CustomerModal,
      MobileProductPickerV2,
      MobileInputPopup,
      MobileBillInfo,
      MobileBillCart,
      MobileBillActions,
      MobileBillData,
      MobileHoldModal,
      MobileBillPage,
      LabelPrintModal
    },
    data () {
      return {
        // 单据编号前缀（后端序列生成用）
        prefixNo: this.bill.prefixNo,
        // 开单商品列表
        cartList: [],
        // 单据信息（与电脑端保持一致）
        billForm: {
          organId: undefined,
          operTime: null,
          number: '',
          depotId: undefined,
          payType: this.bill.payTypeDefault || '',
          // 关联请购单号（请购单转采购订单时使用）
          linkApply: ''
        },
        // 仓库列表（默认仓库在提交时自动带出）
        depotList: [],
        // 提交订单保存中
        saving: false,
        // 往来对象已选结果
        selectedPartner: null,
        // 商品选择
        productPickerVisible: false,
        pickerKeyword: '',
        // 挂单（未结算单据）：本地暂存列表与面板
        holdsVisible: false,
        holds: [],
        // 整单金额：null 表示未改写，跟随各行金额累加
        settleAmount: null,
        settleInputVisible: false,
        settleDraft: '',
        // 折扣（折，10 = 原价）：改写后由折扣驱动金额
        discount: 10,
        discountInputVisible: false,
        discountDraft: '',
        // 本行金额改写弹层
        lineAmountVisible: false,
        lineAmountIndex: -1,
        lineAmountDraft: '',
        lineAmountBase: '0.00'
      }
    },
    computed: {
      // 当前语言下的全部文案（通用字典 + 单据配置 + i18n 覆盖）
      billText () {
        return createBillText(this.bill, this.locale || this.bill.locale)
      },
      text () {
        return this.billText
      },
      // 主题 CSS 变量
      billThemeStyle () {
        return themeToStyle(resolveBillTheme(this.bill, this.theme))
      },
      cartTotal () {
        return this.cartList.reduce((sum, item) => {
          const price = item.unitPrice - 0 || item.commodityDecimal - 0 || 0
          return sum + price * (item.operNumber - 0)
        }, 0).toFixed(2)
      },
      // 底部栏数量：所有商品数量累加
      cartCount () {
        return this.cartList.reduce((sum, item) => sum + (item.operNumber - 0 || 0), 0)
      },
      // 结算金额：各行结算金额累加（未改写的行按零售价×数量计入）
      cartSettleTotal () {
        return this.cartList.reduce((sum, item) => sum + this.lineSettle(item), 0).toFixed(2)
      },
      // 整单结算显示金额：折扣改写后按折扣计算，否则等于各行结算金额累加
      settleDisplay () {
        if (this.settleAmount === null || this.settleAmount === '') {
          if (this.discount - 0 !== 10) return ((this.cartTotal - 0) * (this.discount - 0) / 10).toFixed(2)
          return this.cartSettleTotal
        }
        return (this.settleAmount - 0).toFixed(2)
      },
      // 折扣显示：一位小数
      discountDisplay () {
        const d = this.discount - 0
        return (isFinite(d) ? d : 10).toFixed(1)
      },
      // 底部操作按钮：主操作文案（结算/采购）、挂单、添加由业务配置决定
      bottomActions () {
        const actions = [{ key: 'settle', text: this.bill.primaryText }]
        if (this.bill.showHold) actions.push({ key: 'hold', text: this.text.hold })
        actions.push({ key: 'add', text: this.text.add })
        return actions
      },
      // 顶栏按钮：挂单（查看未结算单据）/ 关闭
      headerActions () {
        const actions = []
        if (this.bill.showHold) {
          actions.push({ key: 'hold', text: this.text.hold, handler: this.openHoldList })
        }
        actions.push({ key: 'close', icon: 'close', title: this.text.close, handler: this.onClosePage })
        return actions
      },
      // 已选商品 → 添加商品弹层初始已选（打开即置顶展示，取消勾选即从本单移除）
      pickerSelectedGoods () {
        return this.cartList.map(item => {
          const raw = Object.assign({}, item, { id: item.mId, meId: item.meId })
          return {
            key: String(item.mId || item.id) + '_' + (item.meId || 0),
            name: item.name,
            spec: getGoodsAttributes(item).specText,
            imgUrl: getGoodsAttributes(item).image,
            qty: item.operNumber || 1,
            raw: raw
          }
        })
      },
      // 单据日期只读文本
      billTimeText () {
        const time = this.billForm.operTime
        if (!time) return ''
        // 兼容从挂单快照恢复的字符串日期，避免渲染异常
        return (time.format ? time : moment(time)).format('YYYY-MM-DD HH:mm')
      },
      // 店铺：登录账号绑定的默认仓库（只读）
      shopName () {
        const list = this.depotList || []
        if (list.length === 0) return this.text.notBoundShop
        const target = list.find(item => String(item.id) === String(this.billForm.depotId)) || list[0]
        return target.depotName || this.text.notBoundShop
      },
      // 开单员：当前登录账号姓名
      operatorName () {
        let info = null
        try {
          info = this.$ls.get(USER_INFO)
        } catch (e) {
          info = null
        }
        const user = info || {}
        return user.username || user.loginName || this.text.notSignedIn
      }
    },
    created () {
      // 开单页只需要：单号/日期初始化 + 登录账号绑定的默认仓库；
      // 列表页遗留的系统配置/用户/账户/快捷按钮等初始化已删除（打开页面不再白跑无用接口）
      this.initBillForm()
      this.loadShopDepot()
      this.applyPrefill()
    },
    // keep-alive 缓存页面被再次激活时接收其它页面带入的预填商品（如库存预警 → 请购单）
    activated () {
      this.applyPrefill()
    },
    mounted () {
      this.loadHolds()
    },
    methods: {
      // 文案插值：t('pendingCount', { n: 2 })
      t (key, params) {
        return formatText(this.billText[key], params)
      },
      // 标准底部操作栏：主操作（结算/采购）/ 挂单 / 添加
      onBottomAction (key) {
        if (key === 'add') {
          this.openMaterialSelect('')
        } else if (key === 'hold') {
          this.onHoldOrder()
        } else if (key === 'settle') {
          this.submitOrder()
        }
      },
      // 清空当前开单数据（保留店铺/收银方式，单号重新生成）
      clearOrder () {
        this.cartList = []
        this.settleAmount = null
        this.discount = 10
        this.selectedPartner = null
        this.billForm.organId = undefined
        this.billForm.number = ''
        this.billForm.linkApply = ''
        this.initBillForm()
      },
      // 顶栏关闭：清空本页数据并退出页面；采购订单/采购入库由外层容器切回报表
      onClosePage () {
        this.clearOrder()
        if (this.bill.key === 'purchaseOrder' || this.bill.key === 'purchaseIn') {
          this.$emit('close')
          return
        }
        this.$router.back()
      },
      // 挂单：暂存当前单据并清空本页，可继续开新单
      onHoldOrder () {
        if (this.cartList.length === 0) {
          this.$message.warning(this.text.addGoodsFirst)
          return
        }
        this.holds.push(buildHold({
          billForm: this.billForm,
          cartList: this.cartList,
          selectedPartner: this.selectedPartner,
          settleAmount: this.settleAmount,
          discount: this.discount,
          cartCount: this.cartCount,
          settleDisplay: this.settleDisplay
        }))
        this.persistHolds()
        this.clearOrder()
        this.$message.success(this.text.holdSaved)
      },
      // 挂单存储：按「租户 + 账号」隔离，存本地
      holdStorageKey () {
        let info = null
        try {
          info = this.$ls.get(USER_INFO)
        } catch (e) {
          info = null
        }
        return holdStorageKey(this.bill, info)
      },
      loadHolds () {
        this.holds = readHolds(this.holdStorageKey())
      },
      persistHolds () {
        if (!writeHolds(this.holdStorageKey(), this.holds)) {
          this.$message.warning(this.text.holdSaveFailed)
        }
      },
      openHoldList () {
        this.loadHolds()
        this.holdsVisible = true
      },
      // 继续结算：点击挂单卡片回填整单数据（商品、会员、收银方式、金额），并从列表移除
      resumeHold (hold) {
        const data = restoreHold(hold, item => this.withCartCard(item))
        this.cartList = data.cartList
        this.billForm = Object.assign({}, this.billForm, data.billForm)
        this.selectedPartner = data.selectedPartner
        this.settleAmount = data.settleAmount
        this.discount = data.discount
        this.holds = this.holds.filter(item => item.id !== hold.id)
        this.persistHolds()
        this.holdsVisible = false
      },
      // 删除挂单：直接删除
      removeHold (hold) {
        this.holds = this.holds.filter(item => item.id !== hold.id)
        this.persistHolds()
        if (this.holds.length === 0) this.holdsVisible = false
      },
      // 点击底栏「结算金额」：标准输入弹层，可整单改写
      openSettleInput () {
        if (this.cartList.length === 0) {
          this.$message.warning(this.text.addGoodsFirst)
          return
        }
        // 原值只作为灰色占位提示，输入框保持为空，直接输入即覆盖
        this.settleDraft = ''
        this.settleInputVisible = true
      },
      closeSettleInput () {
        this.settleInputVisible = false
      },
      onSettleConfirm (text) {
        this.settleDraft = text
        this.confirmSettleInput()
      },
      // 确认实收金额：空或非法值不生效
      confirmSettleInput () {
        const raw = String(this.settleDraft == null ? '' : this.settleDraft).trim()
        const val = Number(raw)
        if (raw === '' || isNaN(val) || val < 0) {
          this.$message.warning(this.t('invalidAmount', { n: this.billText.amountLabel }))
          return
        }
        this.settleAmount = val.toFixed(2)
        // 改写结算金额后反推折扣（相对合计金额）
        const total = this.cartTotal - 0
        this.discount = total > 0 ? Math.round((val / total) * 100) / 10 : 10
        this.settleInputVisible = false
      },
      // 点击底栏「折扣」：标准输入弹层，0-10 折，一位小数
      openDiscountInput () {
        if (this.cartList.length === 0) {
          this.$message.warning(this.text.addGoodsFirst)
          return
        }
        this.discountDraft = ''
        this.discountInputVisible = true
      },
      closeDiscountInput () {
        this.discountInputVisible = false
      },
      onDiscountConfirm (text) {
        this.discountDraft = text
        this.confirmDiscountInput()
      },
      // 确认折扣：按折扣自动计算结算金额
      confirmDiscountInput () {
        const raw = String(this.discountDraft == null ? '' : this.discountDraft).trim()
        let val = Number(raw)
        if (raw === '' || isNaN(val) || val < 0) {
          this.$message.warning(this.text.invalidDiscount)
          return
        }
        if (val > 10) val = 10
        val = Math.round(val * 10) / 10
        this.discount = val
        this.discountInputVisible = false
        // 10 折回到跟随明细累加，其余按折扣计算结算金额
        if (val === 10) {
          this.settleAmount = null
        } else {
          this.settleAmount = ((this.cartTotal - 0) * val / 10).toFixed(2)
        }
      },
      // 明细变化后：折扣不变，结算金额按折扣重算
      syncSettleWithDiscount () {
        const d = this.discount - 0
        if (!isFinite(d) || d === 10) {
          this.settleAmount = null
          return
        }
        this.settleAmount = ((this.cartTotal - 0) * d / 10).toFixed(2)
      },
      // 读取其它页面带入的预填商品并回填本单
      // 请购单：库存预警 → 请购单；采购订单：请购单报表 → 采购订单
      applyPrefill () {
        if (!this.bill) return
        if (this.bill.key === 'purchaseOrder') {
          this.applyPurchaseOrderPrefill()
          return
        }
        if (this.bill.key === 'purchaseIn') {
          this.applyPurchaseInPrefill()
          return
        }
        if (this.bill.key !== 'purchaseApply') return
        const list = takePurchaseApplyPrefill()
        if (!list.length) return
        list.forEach(raw => {
          if (!raw) return
          const qty = Number(raw.operNumber) || 1
          const key = String(raw.skuCode || raw.meId || raw.id || '')
          const exist = key
            ? this.cartList.find(item => String(item.skuCode || item.meId || item.id || '') === key)
            : null
          if (exist) {
            // 本单已有该商品：数量累加
            exist.operNumber = (exist.operNumber - 0) + qty
            return
          }
          this.cartList.push(this.buildCartItem(raw, qty))
        })
        this.syncSettleWithDiscount()
        this.$message.success('已带入库存预警商品 ' + list.length + ' 项')
      },
      // 请购单转采购订单：带入供应商、关联请购单号与未采购明细
      applyPurchaseOrderPrefill () {
        this.applyRequisitionPrefill(takePurchaseOrderPrefill())
      },
      // 请购单直接入库：带入供应商、关联请购单号与未采购明细
      applyPurchaseInPrefill () {
        this.applyRequisitionPrefill(takePurchaseInPrefill())
      },
      // 请购单预填：供应商、关联请购单号与未采购明细
      applyRequisitionPrefill (data) {
        if (!data) return
        if (data.organId) this.billForm.organId = data.organId
        if (data.applyNumber) this.billForm.linkApply = data.applyNumber
        if (data.organId || data.organName) {
          this.selectedPartner = {
            id: data.organId,
            supplier: data.organName || ''
          }
        }
        const list = Array.isArray(data.items) ? data.items : []
        list.forEach(item => {
          if (!item) return
          const qty = Number(item.operNumber) || 1
          this.cartList.push(this.buildCartItem(this.normalizeApplyItem(item), qty))
        })
        this.syncSettleWithDiscount()
        if (list.length) {
          this.$message.success('已带入请购单商品 ' + list.length + ' 项')
        }
      },
      // 请购单明细行 → 标准商品行（字段名对齐商品选择器输出）
      normalizeApplyItem (item) {
        return Object.assign({}, item, {
          id: item.materialId || item.id,
          meId: item.skuId || item.meId,
          name: item.MName || item.name,
          skuCode: item.skuCode,
          specJson: item.sku || item.specJson
        })
      },
      // 打开标准添加商品弹层
      openMaterialSelect (barCode) {
        this.pickerKeyword = barCode || ''
        this.productPickerVisible = true
      },
      // 弹层确认：以弹层已选结果同步本单商品（已有商品保留数量与改写金额，取消勾选的移除）
      onPickerConfirm (list) {
        this.productPickerVisible = false
        if (!Array.isArray(list)) return
        const keep = {}
        let added = 0
        list.forEach(goods => {
          const raw = goods && goods.raw
          if (!raw) return
          const key = String(raw.meId)
          keep[key] = true
          if (this.cartList.some(r => String(r.meId) === key)) return
          // 新版弹层按数量回填：点击卡片累计的数量直接写入单据行
          this.cartList.push(this.buildCartItem(raw, goods.qty || 1))
          added++
        })
        const before = this.cartList.length
        this.cartList = this.cartList.filter(r => keep[String(r.meId)])
        const removed = before - this.cartList.length
        if (added === 0 && removed === 0) return
        // 明细变化后结算金额按当前折扣重算
        this.syncSettleWithDiscount()
        const tips = []
        if (added > 0) tips.push(this.t('pickerAdded', { n: added }))
        if (removed > 0) tips.push(this.t('pickerRemoved', { n: removed }))
        this.$message.success(tips.join(', ') + ' ' + this.text.pickerGoods)
      },
      // 商品单价：销售取零售价，请购取进货价，由业务配置的 priceField 决定
      goodsPrice (item) {
        const field = this.bill.priceField
        if (field && item[field] != null) return item[field] - 0
        if (item.billPrice != null) return item.billPrice - 0
        if (item.purchaseDecimal != null) return item.purchaseDecimal - 0
        return (item.commodityDecimal - 0) || 0
      },
      // 商品数据 → 购物车项（保留原始 SKU 完整字段，卡片数据统一装配）
      buildCartItem (item, qty) {
        const cartItem = {
          id: item.meId || item.id,
          meId: item.meId,
          mId: item.id,
          name: item.name,
          standard: item.standard,
          model: item.model,
          unitPrice: this.goodsPrice(item),
          commodityDecimal: item.commodityDecimal,
          purchaseDecimal: item.purchaseDecimal,
          operNumber: qty,
          settlePrice: null,
          skuCode: item.skuCode,
          sku: item.sku,
          barCode: item.mBarCode || item.barCode,
          unit: item.unit,
          stock: item.stock,
          // 商品品类：小票模板的规格块取自该品类的规格设置
          categoryId: item.categoryId,
          // 卡片展示用：图片与规格明细（与商品信息页一致）
          imgName: item.imgName,
          attribute: item.attribute,
          specValues: item.specValues,
          specJson: item.specJson,
          specSummary: item.specSummary,
          retailPrice: item.retailPrice
        }
        return this.withCartCard(cartItem, item)
      },
      /** 购物车项 → 附带统一卡片数据（价格由信息行展示，卡片本身不显示零售价） */
      withCartCard (cartItem, source) {
        return Object.assign({}, cartItem, {
          card: buildGoodsCardModel(source || cartItem, {
            name: cartItem.name,
            price: ''
          })
        })
      },
      // 开单商品卡片：规格 / 零售价，与标准商品卡片保持一致
      cartSpec (item) {
        return calcCartSpec(item)
      },
      /** 规格展示文本 → 每个属性一行（值只取第一个），与标准商品卡片一致 */
      cartSpecLines (item) {
        return calcCartSpecLines(item)
      },
      /** 本行合计：零售价 × 数量（数量为 0 时本行合计为 0） */
      lineTotal (item) {
        const price = (item.unitPrice - 0) || (item.commodityDecimal - 0) || 0
        const qty = item.operNumber - 0
        return price * qty
      },
      /** 本行结算金额：手工改写值优先，否则等于本行合计 */
      lineSettle (item) {
        if (item.settlePrice === null || item.settlePrice === undefined || item.settlePrice === '') {
          return this.lineTotal(item)
        }
        return item.settlePrice - 0
      },
      lineSettleText (item) {
        return calcLineSettleText(item)
      },
      // 点击卡片「金额」：标准输入弹层改写本行结算金额
      openLineAmountInput (index) {
        const item = this.cartList[index]
        if (!item) return
        this.lineAmountIndex = index
        this.lineAmountDraft = ''
        // 原结算金额仅作为灰色占位提示
        this.lineAmountBase = this.lineSettleText(item)
        this.lineAmountVisible = true
      },
      closeLineAmountInput () {
        this.lineAmountVisible = false
      },
      onLineAmountConfirm (text) {
        this.lineAmountDraft = text
        this.confirmLineAmountInput()
      },
      // 确认本行结算金额：改写后计入底部结算金额
      confirmLineAmountInput () {
        const raw = String(this.lineAmountDraft == null ? '' : this.lineAmountDraft).trim()
        const val = Number(raw)
        if (raw === '' || isNaN(val) || val < 0) {
          this.$message.warning(this.t('invalidAmount', { n: this.billText.amountLabel }))
          return
        }
        const item = this.cartList[this.lineAmountIndex]
        if (item) item.settlePrice = val.toFixed(2)
        // 逐行改写后结算金额按当前折扣重算
        this.syncSettleWithDiscount()
        this.lineAmountVisible = false
      },
      // 修改数量：允许减到 0，数量为 0 的行保存时忽略，不删除商品
      changeQty (index, delta) {
        const item = this.cartList[index]
        const newQty = (item.operNumber - 0) + delta
        if (newQty < 0) return
        item.operNumber = newQty
        // 数量变化后本行结算金额重置回零售价×数量，避免金额与数量不一致
        item.settlePrice = null
        this.syncSettleWithDiscount()
      },
      // 删除单个商品
      removeCartItem (index) {
        this.cartList.splice(index, 1)
        this.syncSettleWithDiscount()
      },
      // 收银方式切换（由单据信息模块抛出）
      onPayTypeChange (payType) {
        this.billForm.payType = payType
      },
      // 往来对象选择（由单据信息模块抛出）
      onPartnerChange (partner) {
        this.selectedPartner = partner
        this.billForm.organId = partner ? partner.id : undefined
      },
      // 提交订单：复用销售出库弹窗逻辑
      // 初始化单据信息：默认日期为当前时间，单据编号由后端序列生成
      initBillForm () {
        this.billForm.operTime = moment()
        getAction('/sequence/buildNumber', {prefixNo: this.prefixNo}).then(res => {
          if (res && res.code === 200) {
            this.billForm.number = res.data.defaultNumber
          }
        })
      },
      // 打开新增往来对象页面：会员/供应商/客户由业务配置决定
      addPartner () {
        const ref = this.$refs.partnerModalForm
        if (!ref) return
        const titleMap = {
          member: this.text.addMember,
          vendor: this.text.addSupplier,
          customer: this.text.addCustomer
        }
        ref.title = titleMap[this.bill.partnerAdd] || this.text.add
        ref.add()
      },
      // 新增往来对象保存后，回填到输入框并补全 id（绑定单据 organId）
      onPartnerAdded (partner) {
        const supplierNo = partner && partner.supplier
        if (!supplierNo) {
          if (this.$refs.billInfo) this.$refs.billInfo.reloadPartners()
          return
        }
        const fallback = {
          supplier: supplierNo,
          contacts: partner.contacts,
          telephone: partner.telephone
        }
        if (partner.id) fallback.id = partner.id
        this.selectedPartner = fallback
        if (partner.id) this.billForm.organId = partner.id
        // 按编号回查完整记录，拿不到时保留新增返回的基础信息
        const info = this.$refs.billInfo
        if (!info || !info.resolvePartner) return
        info.resolvePartner(supplierNo).then(hit => {
          if (hit) {
            this.selectedPartner = hit
            this.billForm.organId = hit.id
          }
        })
      },
      // 店铺（登录账号绑定仓库）：只读展示，唯一或默认仓库自动选中
      loadShopDepot () {
        getAction('/depot/findDepotByCurrentUser').then(res => {
          if (!res || res.code !== 200) return
          const list = Array.isArray(res.data) ? res.data : []
          this.depotList = list
          let target = null
          if (list.length === 1) {
            target = list[0]
          } else if (list.length > 1) {
            target = list.find(item => item.isDefault) || list[0]
          }
          if (target) {
            this.billForm.depotId = String(target.id)
            this.defaultDepotId = String(target.id)
          }
        })
      },
      // 提交订单：直接调用后端保存接口写库（等同网页版「保存」）
      submitOrder () {
        if (this.saving) return
        // 数量为 0 的商品行不保存，至少要有一条数量大于 0 的商品
        if (!this.cartList.some(item => (item.operNumber - 0) > 0)) {
          this.$message.warning(this.text.addGoodsFirst)
          return
        }
        // 采购订单：供应商必选（与电脑端一致）
        if (this.bill.key === 'purchaseOrder' && !this.billForm.organId) {
          this.$message.warning('请选择供应商')
          return
        }
        // 未选择仓库时自动带出默认仓库（原结算页逻辑）
        if (!this.billForm.depotId) {
          const depots = this.depotList || []
          if (this.defaultDepotId) {
            this.billForm.depotId = String(this.defaultDepotId)
          } else if (depots.length > 0) {
            this.billForm.depotId = String(depots[0].id)
          }
        }
        if (!this.billForm.depotId) {
          this.$message.warning(this.text.selectDepot)
          return
        }
        if (!this.billForm.number) {
          this.$message.warning(this.text.fillNumber)
          return
        }
        // 金额：默认等于各行金额累加（未改写行按单价×数量），底栏仍可整单改写
        const payload = buildBillPayload({
          bill: this.bill,
          billForm: this.billForm,
          cartList: this.cartList,
          cartTotal: this.cartTotal,
          settleDisplay: this.settleDisplay,
          discount: this.discount,
          lineSettle: item => this.lineSettle(item)
        })
        const info = payload.info
        const rows = payload.rows
        this.saving = true
        postAction('/depotHead/addDepotHeadAndDetail', {
          info: JSON.stringify(info),
          rows: JSON.stringify(rows)
        }).then(res => {
          this.saving = false
          if (res && res.code === 200) {
            this.$message.success(this.billText.saveSuccessText + info.number)
            // 销售类单据弹出小票打印预览，其它单据直接结束
            if (this.bill.printReceipt) {
              this.openReceiptPrint(info.number)
            }
            this.$emit('saved', info)
            this.clearOrder()
            if (this.bill.afterSave === 'back') {
              this.$router.back()
            }
          } else {
            this.$message.warning((res && res.data && res.data.message) || this.text.saveFailed)
          }
        }).catch(err => {
          this.saving = false
          const msg = err && err.response && err.response.data && err.response.data.message
          this.$message.error(msg || this.text.saveLogFailed)
        })
      },
      /** 结算成功：写入小票快照并弹出标准小票打印预览（receipt 类型，80mm 纸宽） */
      openReceiptPrint (number) {
        saveReceiptSnapshot({
          number: number,
          billForm: this.billForm,
          selectedPartner: this.selectedPartner,
          depotList: this.depotList,
          cartList: this.cartList,
          cartCount: this.cartCount,
          cartTotal: this.cartTotal,
          settleDisplay: this.settleDisplay,
          discountDisplay: this.discountDisplay,
          discountUnit: this.text.discountUnit,
          cartSpecLines: item => this.cartSpecLines(item),
          lineSettle: item => this.lineSettle(item)
        })
        const modal = this.$refs.receiptPrintModal
        if (modal && typeof modal.openByType === 'function') {
          this.$nextTick(() => modal.openByType('receipt'))
        }
      }
    }
  }
</script>

<style lang="less" scoped>
// 页面级样式已下沉到共享单据模块，页面只负责编排
</style>
