<template>
  <div class="retail-sale-order">
    <!-- 基础信息：单号/日期、店铺/开单员（只读），收银方式/往来对象按业务配置显示 -->
    <div class="rso-billinfo">
      <div class="rso-billinfo-grid-row">
        <div class="rso-billinfo-cell">
          <span class="rso-billinfo-label">单号</span>
          <span class="rso-billinfo-readonly">{{ billForm.number || '自动生成' }}</span>
        </div>
        <div class="rso-billinfo-cell">
          <span class="rso-billinfo-label">日期</span>
          <span class="rso-billinfo-readonly">{{ billTimeText }}</span>
        </div>
      </div>
      <div class="rso-billinfo-grid-row">
        <div class="rso-billinfo-cell">
          <span class="rso-billinfo-label">店铺</span>
          <span class="rso-billinfo-readonly">{{ shopName }}</span>
        </div>
        <div class="rso-billinfo-cell">
          <span class="rso-billinfo-label">开单员</span>
          <span class="rso-billinfo-readonly">{{ operatorName }}</span>
        </div>
      </div>
      <!-- 收银方式按业务配置显示，往来对象（会员/供应商/客户）由配置决定 -->
      <div class="rso-billinfo-grid-row">
        <div v-if="bill.showPayType" class="rso-billinfo-cell rso-billinfo-cell--pay">
          <span class="rso-billinfo-label">收银方式</span>
          <a-input :value="billForm.payType" readOnly class="rso-billinfo-field rso-pay-input"
                   @click="openPayPicker">
            <a-icon slot="suffix" type="down" class="rso-field-arrow" />
          </a-input>
          <!-- 收银方式弹层：加载在输入框下方 -->
          <div v-if="payPickerVisible" class="rso-pop-panel rso-pay-panel">
            <div v-for="p in payOptions" :key="p" class="rso-pay-option"
                 :class="{ active: billForm.payType === p }" @click="pickPayType(p)">
              <span>{{ p }}</span>
              <a-icon v-if="billForm.payType === p" type="check" />
            </div>
          </div>
        </div>
        <div class="rso-billinfo-cell rso-billinfo-cell--partner">
          <span class="rso-billinfo-label">{{ bill.partnerLabel }}</span>
          <div class="rso-member-field">
            <a-input ref="partnerInput" :value="partnerDisplay" readOnly :placeholder="bill.partnerPlaceholder"
                     class="rso-member-input" @click="openPartnerPicker">
              <a-icon slot="suffix" type="down" class="rso-field-arrow" />
            </a-input>
            <a-button v-if="bill.partnerAdd" icon="user-add" class="rso-member-add" @click="addPartner" />
          </div>
          <!-- 往来对象弹层：点击输入框时加载卡片列表 -->
          <div v-if="partnerPickerVisible" class="rso-pop-panel rso-member-panel">
            <div v-if="selectedPartner" class="rso-member-current">
              <div class="rso-member-avatar">{{ partnerAvatar }}</div>
              <div class="rso-member-current-main">
                <div class="rso-member-current-name">{{ partnerName }}</div>
                <div class="rso-member-current-sub">{{ partnerSub }}</div>
              </div>
              <a class="rso-member-clear" @click="clearPartner">不使用</a>
            </div>
            <div class="rso-member-search">
              <a-input v-model="partnerKeyword" :placeholder="bill.partnerSearchPlaceholder" allowClear @pressEnter="searchPartners" />
              <a-button type="primary" icon="search" @click="searchPartners">搜索</a-button>
            </div>
            <div class="rso-member-list">
              <div v-for="item in partnerOptions" :key="item.id" class="rso-member-item" @click="pickPartner(item)">
                <div class="rso-member-item-main">
                  <span class="rso-member-item-supplier">{{ item.supplier }}</span>
                  <span class="rso-member-item-name">{{ item.contacts || '' }}</span>
                </div>
                <div class="rso-member-item-phone">{{ item.telephone || '' }}</div>
              </div>
              <div v-if="partnerOptions.length === 0" class="rso-member-empty">{{ bill.partnerEmptyText }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 弹层遮罩：点击空白关闭收银方式/往来对象弹层 -->
    <div v-if="payPickerVisible || partnerPickerVisible" class="rso-pop-mask" @click="closePickers"></div>

    <!-- 开单商品列表 -->
    <div class="rso-cart">
      <div v-if="cartList.length === 0" class="rso-cart-empty">
        <a-icon type="shopping-cart" />
        <p>暂无商品，请选择商品</p>
      </div>
      <div v-else class="rso-cart-list">
        <div
          v-for="(item, index) in cartList"
          :key="item.id || index"
          class="rso-swipe">
          <!-- 左滑后从卡片右侧滑出的删除按钮 -->
          <div class="rso-swipe-del" @click.stop="onSwipeDelete(index)">删除</div>
          <div
            class="rso-goods-card"
            :class="{ 'is-alt': index % 2 === 1 }"
            :style="swipeTranslateStyle(index)"
            @touchstart="onSwipeStart(index, $event)"
            @touchmove="onSwipeMove($event)"
            @touchend="onSwipeEnd"
            @touchcancel="onSwipeEnd">
          <!-- 商品主体统一使用标准商品卡片，业务金额/数量操作放在信息行插槽 -->
          <mobile-product-card
            :card="item.card"
            :image-size="72"
            :spec-line-height="18"
            meta-full-width>
            <template #metaExtra>
              <span class="rso-goods-price">¥{{ cartPrice(item) }}</span>
              <span class="rso-goods-discount" @click.stop="openLineAmountInput(index)">
                <a-icon type="edit" class="rso-goods-discount-edit" />
                <span>{{ lineDiscountText(item) }}</span>
                <span class="rso-goods-discount-unit">折</span>
              </span>
              <span class="rso-goods-amount" @click.stop="openLineAmountInput(index)">
                <span class="rso-goods-amount-val">¥{{ lineSettleText(item) }}</span>
                <a-icon type="edit" class="rso-goods-amount-edit" />
              </span>
              <span class="rso-goods-stepper">
                <a-button size="small" icon="minus" :disabled="item.operNumber <= 1" @click.stop="changeQty(index, -1)" />
                <span class="rso-goods-stepper-num">{{ item.operNumber }}</span>
                <a-button size="small" icon="plus" @click.stop="changeQty(index, 1)" />
              </span>
            </template>
          </mobile-product-card>
          </div>
        </div>
      </div>
    </div>
    <!-- 底部栏（标准手机底栏）：合计数量靠左，其余三项等宽均分 -->
    <mobile-bottom-bar>
      <template #left>
        <div class="rso-bottom-metrics">
          <div class="rso-bottom-item rso-bottom-item--qty">
            <span class="rso-bottom-label">合计数量</span>
            <span class="rso-bottom-value">{{ cartCount }}</span>
          </div>
          <div class="rso-bottom-item">
            <span class="rso-bottom-label">合计金额</span>
            <span class="rso-bottom-value rso-bottom-amount">¥{{ cartTotal }}</span>
          </div>
          <div class="rso-bottom-item rso-bottom-item--editable" @click="openDiscountInput">
            <span class="rso-bottom-label">折扣</span>
            <span class="rso-bottom-value rso-bottom-discount">{{ discountDisplay }}<span class="rso-bottom-unit">折</span><a-icon type="edit" class="rso-bottom-edit" /></span>
          </div>
          <div class="rso-bottom-item rso-bottom-item--editable" @click="openSettleInput">
            <span class="rso-bottom-label">{{ bill.amountLabel }}</span>
            <span class="rso-bottom-value rso-bottom-amount">¥{{ settleDisplay }}<a-icon type="edit" class="rso-bottom-edit" /></span>
          </div>
        </div>
      </template>
    </mobile-bottom-bar>
    <!-- 标准底部操作栏：主操作（结算/采购）/ 挂单 / 添加 -->
    <mobile-bottom-actions grouped :buttons="bottomActions" @click="onBottomAction" />

    <!-- 整单金额：标准输入弹层 -->
    <mobile-input-popup
      :visible="settleInputVisible"
      :title="'整单' + bill.amountLabel"
      :value="settleDraft"
      :placeholder="'原值 ¥' + settleDisplay"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      confirm-text="确认"
      @confirm="onSettleConfirm"
      @cancel="closeSettleInput" />

    <!-- 折扣：标准输入弹层（折，0-10，一位小数） -->
    <mobile-input-popup
      :visible="discountInputVisible"
      title="折扣"
      :value="discountDraft"
      :placeholder="'原值 ' + discountDisplay + ' 折'"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      confirm-text="确认"
      @confirm="onDiscountConfirm"
      @cancel="closeDiscountInput" />

    <!-- 本行金额：标准输入弹层 -->
    <mobile-input-popup
      :visible="lineAmountVisible"
      :title="bill.amountLabel"
      :value="lineAmountDraft"
      :placeholder="'原值 ¥' + lineAmountBase"
      input-type="number"
      inputmode="decimal"
      enterkeyhint="done"
      confirm-text="确认"
      @confirm="onLineAmountConfirm"
      @cancel="closeLineAmountInput" />

    <!-- 未结算单据（挂单列表）：点顶栏「挂单」弹出，居中显示，点单据直接继续结算 -->
    <a-modal
      :visible="holdsVisible"
      :footer="null"
      :width="320"
      centered
      :bodyStyle="{ padding: '4px 16px 12px', maxHeight: '52vh', overflowY: 'auto' }"
      @cancel="holdsVisible = false">
      <div slot="title" class="rso-hold-title">
        <span>未结算单据</span>
        <span class="rso-hold-count">共 {{ holds.length }} 单</span>
      </div>
      <div v-if="holds.length === 0" class="rso-hold-empty">暂无未结算单据</div>
      <div v-for="h in holds" :key="h.id" class="rso-hold-item" @click="resumeHold(h)">
        <div class="rso-hold-main">
          <div class="rso-hold-no">{{ h.number || '未生成单号' }}</div>
          <div class="rso-hold-sub">{{ h.time }} 挂单 · {{ h.count }} 种 {{ h.qty }} 件</div>
        </div>
        <div class="rso-hold-money">¥{{ h.amount }}</div>
        <a class="rso-hold-del" @click.stop="removeHold(h)">删除</a>
      </div>
    </a-modal>

    <!-- 新增往来对象：会员/供应商/客户按业务配置切换 -->
    <member-modal v-if="bill.partnerAdd === 'member'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></member-modal>
    <vendor-modal v-else-if="bill.partnerAdd === 'vendor'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></vendor-modal>
    <customer-modal v-else-if="bill.partnerAdd === 'customer'" ref="partnerModalForm" attach-to-body full-screen :z-index="1200" @ok="onPartnerAdded"></customer-modal>

    <!-- 标准添加商品弹层：选择/数量/最近常选逻辑内聚于模块，页面只做回填同步 -->
    <mobile-product-picker-v2
      :visible="productPickerVisible"
      title="添加商品"
      :initial-keyword="pickerKeyword"
      :initial-selected="pickerSelectedGoods"
      @confirm="onPickerConfirm"
      @close="productPickerVisible = false" />

    <!-- 结算成功：标准小票打印预览（80mm 小票纸，仅销售类单据） -->
    <label-print-modal v-if="bill.printReceipt" ref="receiptPrintModal" />
  </div>
</template>

<script>
  import MemberModal from '@/views/system/modules/MemberModal'
  import VendorModal from '@/views/system/modules/VendorModal'
  import CustomerModal from '@/views/system/modules/CustomerModal'
  import MobileProductPickerV2 from '@/components/mobile/MobileProductPickerV2'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import MobileBottomActions from '@/components/mobile/MobileBottomActions'
  import { getAction, postAction } from '@/api/manage'
  import { findBySelectRetail, findBySelectSup, findBySelectCus } from '@/api/api'
  import MobileBottomBar from '@/components/mobile/MobileBottomBar'
  import MobileInputPopup from '@/components/mobile/MobileInputPopup'
  import { LabelPrintModal } from '@/views/material/labelPrint'
  import { extractRetailSaleValues, extractReceiptRows } from '@/views/material/labelPrint/utils/retailSaleFormFields'
  import { saveLabelEditSnapshot } from '@/views/material/labelPrint/utils/labelEditSnapshot'
  import { USER_INFO } from '@/store/mutation-types'
  import { setMobileHeaderActions, clearMobileHeaderActions, setMobileHeaderTitle, clearMobileHeaderTitle } from '@/utils/mobilePageHeader'
  import moment from 'moment'
  import { getGoodsAttributes } from '@/views/material/utils/goodsAttributes'
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'

  export default {
    name: 'MobileBillAddPage',
    props: {
      // 业务配置：单据类型、往来对象、按钮与金额文案、提交逻辑参数
      bill: { type: Object, required: true }
    },
    components: {
      MemberModal,
      VendorModal,
      CustomerModal,
      MobileProductPickerV2,
      MobileProductCard,
      MobileBottomActions,
      MobileBottomBar,
      MobileInputPopup,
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
          payType: this.bill.payTypeDefault || ''
        },
        // 仓库列表（默认仓库在提交时自动带出）
        depotList: [],
        // 提交订单保存中
        saving: false,
        // 往来对象选择：弹窗、搜索关键字、列表、已选对象
        partnerPickerVisible: false,
        partnerKeyword: '',
        partnerOptions: [],
        selectedPartner: null,
        // 收银方式：点击输入框弹出选择
        payPickerVisible: false,
        payOptions: this.bill.payOptions || [],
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
        lineAmountBase: '0.00',
        // 卡片左滑删除：当前滑开的行、位移、删除按钮宽度
        swipeIndex: -1,
        swipeOffset: 0,
        swipeStartX: 0,
        swipeStartY: 0,
        swipeStartOffset: 0,
        swipeActive: false,
        swipeWidth: 64
      }
    },
    computed: {
      cartTotal () {
        return this.cartList.reduce((sum, item) => {
          const price = item.unitPrice - 0 || item.commodityDecimal - 0 || 0
          return sum + price * (item.operNumber - 0 || 1)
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
        if (this.bill.showHold) actions.push({ key: 'hold', text: '挂单' })
        actions.push({ key: 'add', text: '添加' })
        return actions
      },
      // 往来对象输入框显示：供应商取名称+联系人，会员取姓名+电话
      partnerDisplay () {
        const p = this.selectedPartner
        if (!p) return ''
        if (this.bill.partner === 'supplier' || this.bill.partner === 'customer') {
          return [p.supplier, p.contacts].filter(Boolean).join(' ')
        }
        return [p.contacts, p.telephone].filter(Boolean).join(' ')
      },
      // 往来对象卡片：名称
      partnerName () {
        const p = this.selectedPartner || {}
        if (this.bill.partner === 'supplier' || this.bill.partner === 'customer') {
          return p.supplier || '未填写名称'
        }
        return p.contacts || '未填写姓名'
      },
      // 往来对象卡片：次要信息
      partnerSub () {
        const p = this.selectedPartner || {}
        if (this.bill.partner === 'supplier' || this.bill.partner === 'customer') {
          return [p.contacts, p.telephone].filter(Boolean).join(' ') || '未填写联系方式'
        }
        return [p.telephone, p.supplier].filter(Boolean).join(' ') || '未填写电话'
      },
      // 往来对象卡片：头像文字
      partnerAvatar () {
        const name = this.partnerName || ''
        return name.slice(0, 1) || '客'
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
        if (list.length === 0) return '未绑定店铺'
        const target = list.find(item => String(item.id) === String(this.billForm.depotId)) || list[0]
        return target.depotName || '未绑定店铺'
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
        return user.username || user.loginName || '未登录'
      }
    },
    created () {
      // 开单页只需要：单号/日期初始化 + 登录账号绑定的默认仓库；
      // 列表页遗留的系统配置/用户/账户/快捷按钮等初始化已删除（打开页面不再白跑无用接口）
      this.initBillForm()
      this.loadShopDepot()
    },
    mounted () {
      // 顶栏「挂单」：查看未结算单据并继续结算；「关闭」：清空本页数据并退出
      this.loadHolds()
      this.registerMobileHeader()
    },
    // keep-alive 缓存页面返回时重新注册，避免顶栏按钮丢失
    activated () {
      this.registerMobileHeader()
    },
    // 离开本页立即清空顶栏按钮，否则缓存的按钮会残留在首页等其它页面
    deactivated () {
      clearMobileHeaderActions()
      clearMobileHeaderTitle()
    },
    beforeDestroy () {
      clearMobileHeaderActions()
      clearMobileHeaderTitle()
    },
    methods: {
      registerMobileHeader () {
        setMobileHeaderTitle(this.bill.title)
        const actions = []
        if (this.bill.showHold) {
          actions.push({ key: 'hold', text: '挂单', handler: this.openHoldList })
        }
        actions.push({ key: 'close', icon: 'close', title: '关闭', handler: this.onClosePage })
        setMobileHeaderActions(actions)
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
        this.resetSwipe()
        this.initBillForm()
      },
      // 顶栏关闭：清空本页数据并退出页面
      onClosePage () {
        this.clearOrder()
        this.$router.back()
      },
      // 挂单：暂存当前单据并清空本页，可继续开新单
      onHoldOrder () {
        if (this.cartList.length === 0) {
          this.$message.warning('请先添加商品')
          return
        }
        const snapshot = JSON.parse(JSON.stringify({
          billForm: this.billForm,
          cartList: this.cartList,
          selectedPartner: this.selectedPartner,
          settleAmount: this.settleAmount,
          discount: this.discount
        }))
        this.holds.push({
          id: Date.now(),
          time: moment().format('MM-DD HH:mm'),
          number: this.billForm.number,
          count: this.cartList.length,
          qty: this.cartCount,
          amount: this.settleDisplay,
          data: snapshot
        })
        this.persistHolds()
        this.clearOrder()
        this.$message.success('已挂单，可点右上角「挂单」继续结算')
      },
      // 挂单存储：按「租户 + 账号」隔离，存本地。只按用户名会在不同账套存在同名账号时串数据
      holdStorageKey () {
        let info = null
        try {
          info = this.$ls.get(USER_INFO)
        } catch (e) {
          info = null
        }
        const user = info || {}
        const tenant = user.tenantId === undefined || user.tenantId === null ? '' : user.tenantId
        const account = user.id !== undefined && user.id !== null ? user.id : (user.username || user.loginName || '')
        return 'jsh.mobileBill.holds.' + (this.bill.key || 'bill') + '.' + (tenant || '') + '_' + (account || 'default')
      },
      loadHolds () {
        try {
          const list = JSON.parse(localStorage.getItem(this.holdStorageKey()) || '[]')
          this.holds = Array.isArray(list) ? list : []
        } catch (e) {
          this.holds = []
        }
      },
      persistHolds () {
        try {
          localStorage.setItem(this.holdStorageKey(), JSON.stringify(this.holds))
        } catch (e) {
          this.$message.warning('挂单保存失败，本地存储空间不足')
        }
      },
      openHoldList () {
        this.loadHolds()
        this.holdsVisible = true
      },
      // 继续结算：点击挂单卡片回填整单数据（商品、会员、收银方式、金额），并从列表移除
      resumeHold (hold) {
        const d = hold.data || {}
        this.cartList = Array.isArray(d.cartList) ? JSON.parse(JSON.stringify(d.cartList)).map(item => this.withCartCard(item)) : []
        const form = Object.assign({}, this.billForm, d.billForm || {})
        // 挂单时整单快照经过 JSON 序列化，日期会变成字符串，这里还原为 moment，
        // 否则 billTimeText 渲染时报错会导致整页不刷新（卡片和弹层都停在上一次状态）
        form.operTime = (d.billForm && d.billForm.operTime) ? moment(d.billForm.operTime) : moment()
        this.billForm = form
        this.selectedPartner = d.selectedPartner ? Object.assign({}, d.selectedPartner) : null
        this.settleAmount = d.settleAmount === undefined ? null : d.settleAmount
        this.discount = d.discount === undefined ? 10 : d.discount
        this.closePickers()
        this.resetSwipe()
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
          this.$message.warning('请先添加商品')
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
          this.$message.warning('请输入正确的' + this.bill.amountLabel)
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
          this.$message.warning('请先添加商品')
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
          this.$message.warning('请输入正确的折扣')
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
        if (added > 0) tips.push('添加 ' + added + ' 个')
        if (removed > 0) tips.push('移除 ' + removed + ' 个')
        this.$message.success(tips.join('，') + '商品')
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
        const spec = getGoodsAttributes(item).specText
        if (spec) return spec
        const parts = [item.standard, item.model].filter(function (v) { return v })
        return parts.join(' / ')
      },
      /** 规格展示文本 → 每个属性一行（值只取第一个），与标准商品卡片一致 */
      cartSpecLines (item) {
        const spec = this.cartSpec(item)
        const lines = []
        String(spec || '').split('\n').forEach(function (line) {
          const text = line.trim()
          if (!text) return
          let label = ''
          let value = text
          const idx = text.search(/[：:]/)
          if (idx > -1) {
            label = text.slice(0, idx).trim()
            value = text.slice(idx + 1).trim()
          }
          value = value.split('/')[0].trim()
          if (!value) return
          lines.push({ label: label, value: value })
        })
        return lines
      },
      /** 本行合计：零售价 × 数量 */
      lineTotal (item) {
        const price = (item.unitPrice - 0) || (item.commodityDecimal - 0) || 0
        const qty = item.operNumber - 0 || 1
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
        return this.lineSettle(item).toFixed(2)
      },
      /** 本行折扣：结算金额 ÷ 本行合计，按 10 折制保留一位 */
      lineDiscountText (item) {
        const total = this.lineTotal(item)
        if (!total) return '10.0'
        return (this.lineSettle(item) / total * 10).toFixed(1)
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
          this.$message.warning('请输入正确的' + this.bill.amountLabel)
          return
        }
        const item = this.cartList[this.lineAmountIndex]
        if (item) item.settlePrice = val.toFixed(2)
        // 逐行改写后结算金额按当前折扣重算
        this.syncSettleWithDiscount()
        this.lineAmountVisible = false
      },
      cartPrice (item) {
        // 销售展示零售价，其它单据展示计价单价（如进货价）
        if (this.bill.priceField === 'commodityDecimal' && item.retailPrice != null) return item.retailPrice
        return item.unitPrice != null ? item.unitPrice : '-'
      },
      // 修改数量：最小为 1，减到 0 不删除商品
      changeQty (index, delta) {
        const item = this.cartList[index]
        const newQty = (item.operNumber - 0) + delta
        if (newQty < 1) {
          item.operNumber = 1
          return
        }
        item.operNumber = newQty
        // 数量变化后本行结算金额重置回零售价×数量，避免金额与数量不一致
        item.settlePrice = null
        this.syncSettleWithDiscount()
      },
      // 删除单个商品
      removeCartItem (index) {
        this.cartList.splice(index, 1)
        this.syncSettleWithDiscount()
        this.resetSwipe()
      },
      // 左滑删除：卡片位移 = 当前滑开的行才应用位移
      swipeTranslateStyle (index) {
        const offset = this.swipeIndex === index ? this.swipeOffset : 0
        return { transform: 'translateX(' + offset + 'px)' }
      },
      onSwipeStart (index, e) {
        const t = e.touches && e.touches[0]
        if (!t) return
        this.swipeStartX = t.clientX
        this.swipeStartY = t.clientY
        if (this.swipeIndex === index) {
          this.swipeStartOffset = this.swipeOffset
        } else {
          this.swipeIndex = index
          this.swipeOffset = 0
          this.swipeStartOffset = 0
        }
        this.swipeActive = false
      },
      onSwipeMove (e) {
        if (this.swipeIndex === -1) return
        const t = e.touches && e.touches[0]
        if (!t) return
        const dx = t.clientX - this.swipeStartX
        const dy = t.clientY - this.swipeStartY
        // 未判定方向前，纵向滑动仍交给页面滚动
        if (!this.swipeActive) {
          if (Math.abs(dx) < 6 || Math.abs(dx) <= Math.abs(dy)) return
          this.swipeActive = true
        }
        const offset = Math.min(0, Math.max(-this.swipeWidth, this.swipeStartOffset + dx))
        this.swipeOffset = offset
      },
      onSwipeEnd () {
        if (this.swipeIndex === -1) return
        const open = this.swipeOffset <= -this.swipeWidth / 2
        this.swipeOffset = open ? -this.swipeWidth : 0
        if (!open) this.swipeIndex = -1
        this.swipeActive = false
      },
      onSwipeDelete (index) {
        this.removeCartItem(index)
      },
      resetSwipe () {
        this.swipeIndex = -1
        this.swipeOffset = 0
        this.swipeActive = false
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
      // 收银方式：点击输入框弹出选择面板
      openPayPicker () {
        this.partnerPickerVisible = false
        this.payPickerVisible = true
      },
      // 关闭收银方式/往来对象弹层
      closePickers () {
        this.payPickerVisible = false
        this.partnerPickerVisible = false
      },
      closePayPicker () {
        this.payPickerVisible = false
      },
      pickPayType (payType) {
        this.billForm.payType = payType
        this.closePayPicker()
      },
      // 打开往来对象选择弹窗：点击输入框时加载卡片列表
      openPartnerPicker () {
        this.payPickerVisible = false
        if (this.partnerPickerVisible) return
        this.partnerPickerVisible = true
        if (this.partnerOptions.length === 0) {
          this.loadPartners()
        }
      },
      // 关闭往来对象选择弹窗：同时让输入框失焦，避免焦点回到输入框后再次触发弹窗
      closePartnerPicker () {
        this.partnerPickerVisible = false
        const input = this.$refs.partnerInput
        if (input && input.blur) input.blur()
      },
      // 往来对象查询接口：会员/客户/供应商按业务配置切换
      partnerApi () {
        if (this.bill.partner === 'supplier') return findBySelectSup
        if (this.bill.partner === 'customer') return findBySelectCus
        return findBySelectRetail
      },
      // 加载往来对象（卡片列表），可滚动查看
      loadPartners () {
        this.partnerApi()({ key: this.partnerKeyword, limit: 1 }).then(res => {
          this.partnerOptions = Array.isArray(res) ? res : []
        })
      },
      // 按手机号/名称搜索往来对象
      searchPartners () {
        this.loadPartners()
      },
      // 选中往来对象
      pickPartner (item) {
        this.selectedPartner = item
        this.billForm.organId = item.id
        this.closePartnerPicker()
      },
      // 取消往来对象
      clearPartner () {
        this.selectedPartner = null
        this.billForm.organId = undefined
        this.closePartnerPicker()
      },
      // 打开新增往来对象页面：会员/供应商/客户由业务配置决定
      addPartner () {
        const ref = this.$refs.partnerModalForm
        if (!ref) return
        const titleMap = { member: '新增会员', vendor: '新增供应商', customer: '新增客户' }
        ref.title = titleMap[this.bill.partnerAdd] || '新增'
        ref.add()
      },
      // 新增往来对象保存后，回填到输入框并补全 id（绑定单据 organId）
      onPartnerAdded (partner) {
        this.partnerKeyword = ''
        const supplierNo = partner && partner.supplier
        if (!supplierNo) {
          this.loadPartners()
          return
        }
        this.selectedPartner = {
          supplier: supplierNo,
          contacts: partner.contacts,
          telephone: partner.telephone
        }
        if (partner.id) {
          this.selectedPartner.id = partner.id
          this.billForm.organId = partner.id
        }
        this.partnerApi()({ key: supplierNo, limit: 1 }).then(res => {
          const list = Array.isArray(res) ? res : []
          const hit = list.find(item => String(item.supplier) === String(supplierNo)) || list[0]
          if (hit) {
            this.selectedPartner = hit
            this.billForm.organId = hit.id
          }
          if (list.length > 0) {
            this.partnerOptions = list
          } else {
            this.loadPartners()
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
        if (this.cartList.length === 0) {
          this.$message.warning('请先添加商品')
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
          this.$message.warning('请选择仓库')
          return
        }
        if (!this.billForm.number) {
          this.$message.warning('请填写单据编号')
          return
        }
        const total = this.cartTotal - 0
        // 金额：默认等于各行金额累加（未改写行按单价×数量），底栏仍可整单改写
        const getAmount = this.settleDisplay - 0
        const backAmount = getAmount > total ? getAmount - total : 0
        const debt = total > getAmount ? total - getAmount : 0
        const realAmount = getAmount
        const rows = this.cartList.map(item => {
          const price = item.unitPrice - 0 || 0
          const qty = item.operNumber - 0 || 1
          return {
            barCode: item.barCode,
            skuCode: item.skuCode,
            sku: item.sku,
            unit: item.unit,
            depotId: this.billForm.depotId,
            operNumber: qty,
            unitPrice: price,
            // 本行金额写入明细金额（未改写时即单价×数量）
            allPrice: this.lineSettle(item).toFixed(2)
          }
        })
        const info = {
          type: this.bill.type,
          subType: this.bill.subType,
          number: this.billForm.number,
          operTime: moment(this.billForm.operTime).format('YYYY-MM-DD HH:mm:ss'),
          organId: this.billForm.organId,
          payType: this.bill.showPayType ? this.billForm.payType : undefined,
          totalPrice: (total * (this.bill.totalPriceSign == null ? 1 : this.bill.totalPriceSign)).toFixed(2),
          changeAmount: total.toFixed(2),
          getAmount: getAmount.toFixed(2),
          backAmount: backAmount.toFixed(2),
          debt: debt.toFixed(2),
          realAmount: realAmount.toFixed(2),
          discount: this.discount,
          discountMoney: (total - getAmount).toFixed(2),
          discountLastMoney: getAmount.toFixed(2),
          otherMoney: 0,
          remark: '',
          status: '0'
        }
        this.saving = true
        postAction('/depotHead/addDepotHeadAndDetail', {
          info: JSON.stringify(info),
          rows: JSON.stringify(rows)
        }).then(res => {
          this.saving = false
          if (res && res.code === 200) {
            this.$message.success(this.bill.saveSuccessText + info.number)
            // 销售类单据弹出小票打印预览，其它单据直接结束
            if (this.bill.printReceipt) {
              this.openReceiptPrint(info.number)
            }
            this.clearOrder()
            if (this.bill.afterSave === 'back') {
              this.$router.back()
            }
          } else {
            this.$message.warning((res && res.data && res.data.message) || '保存失败')
          }
        }).catch(err => {
          this.saving = false
          const msg = err && err.response && err.response.data && err.response.data.message
          this.$message.error(msg || '保存失败，请查看系统日志')
        })
      },
      /** 结算成功：写入小票快照并弹出标准小票打印预览（receipt 类型，80mm 纸宽） */
      openReceiptPrint (number) {
        const depot = (this.depotList || []).find(item => String(item.id) === String(this.billForm.depotId)) || {}
        const goodsAmount = this.cartTotal - 0
        const amountTotal = this.settleDisplay - 0
        // 销售开单表单数据统一由提取模块生成，编辑页「表单数据」按钮按同一字段清单加载
        const values = extractRetailSaleValues({
          number,
          date: moment().format('YYYY-MM-DD HH:mm'),
          memberName: this.selectedPartner ? (this.selectedPartner.supplier || this.selectedPartner.contacts || '') : '',
          depotName: depot.name || '',
          payType: this.billForm.payType,
          qtyTotal: this.cartCount,
          goodsAmount: goodsAmount.toFixed(2),
          discount: this.discountDisplay + '折',
          discountAmount: Math.max(0, goodsAmount - amountTotal).toFixed(2),
          amountTotal: amountTotal.toFixed(2),
          items: this.cartList
        })
        const rows = extractReceiptRows(this.cartList, {
          specLines: item => this.cartSpecLines(item),
          settle: item => this.lineSettle(item)
        })
        // 快照统一由标签编辑快照模块写入
        saveLabelEditSnapshot({
          type: 'receipt',
          number: number || '',
          values: values,
          rows: rows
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
.retail-sale-order {
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  min-height: 100vh;
  background: #f5f5f5;
  // 底部只给标准底栏留位；开单卡片底边延伸到底栏上沿
  padding-bottom: calc(58px + env(safe-area-inset-bottom));
}
// 按钮组：独立组件，不加底衬，直接浮在开单卡片之上
/deep/ .mobile-bottom-actions {
  background: transparent;
}
// 基础信息卡片：单号/日期、仓库/收款类型、会员（页面顶部，开单商品上方）
.rso-billinfo {
  flex: none;
  margin: 8px 12px 6px;
  padding: 2px 12px;
  background: #fff;
  border-radius: 12px;
  // 两列并排的单据字段：标题与组件同行并列，两条竖列等宽
  .rso-billinfo-grid-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    padding: 4px 0;
    border-bottom: 1px solid #f0f0f0;
    &:last-child {
      border-bottom: none;
    }
  }
  .rso-billinfo-cell {
    position: relative;
    flex: 1 1 0;
    min-width: 0;
    display: flex;
    flex-direction: row;
    align-items: center;
    .rso-billinfo-label {
      flex: 0 0 48px;
      width: 48px;
      margin-right: 6px;
      color: #999;
      font-size: 12px;
      line-height: 16px;
      white-space: nowrap;
      text-align: left;
    }
    .rso-billinfo-field {
      flex: 1 1 0;
      width: auto;
      min-width: 0;
    }
    // 只读字段（单号/日期/店铺）：与登录账号绑定，不可编辑
    .rso-billinfo-readonly {
      flex: 1 1 0;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
      color: #1d2129;
      font-size: 13px;
      line-height: 20px;
    }
    // 开单员/收银方式/会员：值文本左对齐
    .rso-field-arrow {
      color: #999;
      font-size: 11px;
    }
    // 收银方式：输入框固定宽度，会员信息占剩余宽度
    &.rso-billinfo-cell--pay {
      flex: 0 0 auto;
      .rso-pay-input {
        flex: 0 0 84px;
        width: 84px;
      }
    }
    &.rso-billinfo-cell--partner {
      flex: 1 1 0;
    }
    // 两列内空间有限：组件强制占满剩余宽度并允许收缩，缩小字号和内边距，保证单号、日期完整显示
    /deep/ .ant-input {
      flex: 1 1 0;
      width: auto;
      min-width: 0;
      padding-left: 2px;
      padding-right: 2px;
      font-size: 13px !important;
    }
  }
  .rso-member-field {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
  }
  .rso-member-input {
    flex: 1;
    min-width: 0;
  }
  .rso-member-add {
    flex-shrink: 0;
    margin-left: 8px;
  }
}
// 会员信息弹层：已选会员卡片
.rso-member-current {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 12px;
  border-bottom: 1px solid #f0f0f0;
  .rso-member-avatar {
    flex: none;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: rgba(24, 144, 255, 0.12);
    color: #1890ff;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 15px;
    font-weight: 600;
  }
  .rso-member-current-main {
    flex: 1;
    min-width: 0;
  }
  .rso-member-current-name {
    font-size: 15px;
    font-weight: 600;
    color: #1d2129;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
  .rso-member-current-sub {
    margin-top: 2px;
    font-size: 12px;
    color: #999;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
  .rso-member-clear {
    flex: none;
    font-size: 13px;
    color: #ff4d4f;
  }
}
// 选择弹层：直接加载在输入框下方
.rso-pop-mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 9;
}
.rso-pop-panel {
  position: absolute;
  top: calc(100% + 6px);
  z-index: 10;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.14);
  overflow: hidden;
}
.rso-pay-panel {
  left: 54px;
  width: 150px;
  padding: 6px;
  .rso-pay-option {
    margin-top: 0;
    & + .rso-pay-option {
      margin-top: 4px;
    }
  }
}
.rso-member-panel {
  right: 0;
  width: calc(100vw - 40px);
  max-width: 420px;
}
// 收银方式选项
.rso-pay-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 44px;
  margin-top: 8px;
  padding: 0 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  font-size: 14px;
  color: #1d2129;
  &.active {
    border-color: #1890ff;
    background: #e8f3ff;
    color: #1890ff;
    font-weight: 500;
  }
}
// 选择会员弹窗
.rso-member-search {
  display: flex;
  align-items: center;
  padding: 12px;
  border-bottom: 1px solid #f0f0f0;
  .ant-btn {
    margin-left: 8px;
    flex-shrink: 0;
  }
}
.rso-member-list {
  max-height: 40vh;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}
.rso-member-item {
  padding: 10px 12px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
  .rso-member-item-main {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
  .rso-member-item-supplier {
    font-size: 15px;
    font-weight: 600;
    color: rgba(0, 0, 0, 0.85);
  }
  .rso-member-item-name {
    font-size: 13px;
    color: #666;
  }
  .rso-member-item-phone {
    margin-top: 4px;
    font-size: 12px;
    color: #999;
  }
}
.rso-member-empty {
  padding: 40px 0;
  text-align: center;
  color: #999;
}
// 底栏指标：合计数量靠左，合计金额/折扣/结算金额三等分居中
.rso-bottom-metrics {
  flex: 1 1 100%;
  width: 100%;
  min-width: 0;
  display: flex;
  align-items: flex-end;
  .rso-bottom-item {
    flex: 1 1 0;
    min-width: 0;
    align-items: center;
    justify-content: flex-end;
  }
  .rso-bottom-item--qty {
    flex: 0 0 auto;
    padding-right: 4px;
  }
  .rso-bottom-label,
  .rso-bottom-value {
    width: 100%;
    text-align: center;
  }
}
// 标准手机底栏内的指标：上面标题，下面数据（底栏高度与样式统一在 MobileBottomBar 组件）
.rso-bottom-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  min-width: 0;
}
.rso-bottom-label {
  color: #999;
  font-size: 12px;
  line-height: 18px;
}
.rso-bottom-value {
  color: #333;
  font-size: 16px;
  font-weight: 600;
  line-height: 24px;
}
.rso-bottom-amount {
  color: #f5222d;
}
// 折扣列：蓝色数字，后跟「折」单位
.rso-bottom-discount {
  color: #1890ff;
}
.rso-bottom-unit {
  margin-left: 1px;
  font-size: 11px;
  font-weight: 400;
  color: #999;
}
// 结算金额列可点击改写金额
.rso-bottom-item--editable {
  cursor: pointer;
  .rso-bottom-edit {
    margin-left: 2px;
    font-size: 12px;
    color: #f5222d;
    opacity: 0.6;
  }
}
// 挂单（未结算单据）列表
.rso-hold-count {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: #8c8c8c;
}
.rso-hold-empty {
  padding: 28px 0;
  text-align: center;
  font-size: 13px;
  color: #999;
}
.rso-hold-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #fff;
  border: 1px solid #e3e7ee;
  border-radius: 10px;
  cursor: pointer;
  &:active {
    background: #f2f7fd;
  }
  .rso-hold-main {
    flex: 1 1 auto;
    min-width: 0;
  }
  .rso-hold-no {
    font-size: 13px;
    font-weight: 500;
    color: #1f2937;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .rso-hold-sub {
    margin-top: 3px;
    font-size: 11px;
    color: #8c8c8c;
  }
  .rso-hold-money {
    flex: 0 0 auto;
    font-size: 14px;
    font-weight: 600;
    color: #1f2937;
  }
  .rso-hold-del {
    flex: 0 0 auto;
    padding: 3px 6px;
    font-size: 11px;
    color: #999;
  }
}
// 开单卡片：未填满时撑满到标准底栏上沿，填满时高度随商品卡片内容
// 开单商品区：不套白色容器卡片，商品卡左右与基础信息卡对齐
.rso-cart {
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  margin: 0 12px;
  // 底部留给悬浮的按钮组，避免遮挡最后一张商品卡片
  padding-bottom: 60px;
  background: transparent;
  .rso-cart-empty {
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
    padding: 40px 0;
    color: #bbb;
    .anticon {
      font-size: 40px;
    }
    p {
      margin-top: 10px;
      font-size: 13px;
    }
  }
  .rso-cart-list {
    padding: 0;
  }
  /* 左滑容器：卡片可左右平移，右侧露出删除按钮 */
  .rso-swipe {
    position: relative;
    margin-bottom: 8px;
    border-radius: 12px;
    overflow: hidden;
  }
  .rso-swipe-del {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    font-weight: 600;
    color: #fff;
    background: #ff4d4f;
    border-radius: 0 12px 12px 0;
  }
  /* 开单商品卡片：外层保留白底/边框/左滑，内部商品主体使用标准商品卡片 */
  .rso-goods-card {
    position: relative;
    z-index: 1;
    display: block;
    padding: 8px;
    margin-bottom: 0;
    background: #fff;
    border: 1px solid #e3e7ee;
    border-radius: 12px;
    transition: transform 0.2s ease;
    &.is-alt {
      background: #eceff3;
      border-color: #e0e4ea;
    }
    /deep/ .mpc-card {
      margin-bottom: 0;
      padding-right: 0;
    }
  }
  /* 信息行：零售价 / 折扣 / 金额 / 数量加减，金额与加减器靠右 */
  .rso-goods-price {
    font-size: 12px;
    line-height: 18px;
    color: #1890ff;
    font-weight: 600;
    white-space: nowrap;
  }
  .rso-goods-discount {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: #1890ff;
    font-size: 12px;
    line-height: 18px;
    font-weight: 600;
    cursor: pointer;
    white-space: nowrap;
  }
  .rso-goods-discount-edit {
    font-size: 12px;
    opacity: 0.7;
  }
  .rso-goods-discount-unit {
    font-weight: 400;
  }
  .rso-goods-amount {
    margin-left: auto;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    cursor: pointer;
    white-space: nowrap;
  }
  .rso-goods-amount-val {
    color: #1d2129;
    font-size: 15px;
    line-height: 20px;
    font-weight: 700;
    border-bottom: 1px dashed #1890ff;
  }
  .rso-goods-amount-edit {
    font-size: 12px;
    color: #1890ff;
    opacity: 0.7;
  }
  .rso-goods-stepper {
    display: flex;
    align-items: center;
    flex: none;
    white-space: nowrap;
    /deep/ .ant-btn {
      width: 24px;
      height: 24px;
      min-width: 24px;
      padding: 0;
    }
  }
  .rso-goods-stepper-num {
    min-width: 22px;
    text-align: center;
    font-size: 14px;
    color: #1d2129;
  }
}
</style>
