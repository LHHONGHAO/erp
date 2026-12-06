<template>
  <div class="addr-root">
    <!-- 标准个人信息添加页：同一模板 + 地址发货字段配置 -->
    <person-info-form-page
      ref="infoPage"
      mode="page"
      title="地址发货"
      card-title="识别结果"
      :fields="fields"
      :record="initialForm"
      :actions="printActions"
      copyable
      :show-ocr="true"
      reset-on-clear
      :platform-options="platformOptions"
      :z-index="2000"
      @action="onInfoAction"
      @filled="onInfoFilled"
      @clear="onInfoClear">
      <!-- 商品：仅首行显示标题；末行为「点击添加商品」触发行，已添加商品行可删除 -->
      <template #extra-rows>
        <div class="addr-row addr-goods-row" :class="{ 'is-first': idx === 0, 'is-trigger': !g.name }"
             v-for="(g, idx) in goodsRows" :key="'goods-' + idx">
          <span class="addr-row__label">{{ idx === 0 ? '商品' : '' }}</span>
          <div class="addr-goods-box" @click="openGoodsPicker(idx)">
            <span v-if="g.name" class="addr-goods-text">{{ g.name }}<template v-if="g.spec"> · {{ g.spec }}</template></span>
            <span v-else class="addr-goods-placeholder">点击添加商品</span>
          </div>
          <!-- 数量：按数量分页打印时每件一张，默认 1 -->
          <div v-if="g.name" class="addr-goods-qty" @click.stop>
            <a-icon
              class="addr-goods-qty-btn"
              :class="{ disabled: (g.qty || 1) <= 1 }"
              type="minus"
              @click.stop="changeGoodsQty(idx, -1)" />
            <span class="addr-goods-qty-num">×{{ g.qty || 1 }}</span>
            <a-icon class="addr-goods-qty-btn" type="plus" @click.stop="changeGoodsQty(idx, 1)" />
          </div>
          <a-icon v-if="g.name" class="addr-goods-del" type="delete" @click.stop="removeGoodsRow(idx)" />
        </div>
      </template>
    </person-info-form-page>

    <!-- 商品选择：新版整页弹层（左侧二级类目导航 + 点卡片加数量） -->
    <mobile-product-picker-v2
      :visible="goodsPickerVisible"
      title="添加商品"
      @confirm="handleConfirmGoods"
      @close="goodsPickerVisible = false" />

    <!-- 打印标签页：会员标签模板存在时自动按模板加载，识别结果按字段回填 -->
    <label-print-modal ref="labelPrintModal" @print-success="onPrintSuccess" />

    <!-- 会员比对：自动匹配不唯一时由用户选择更新已有会员或新建 -->
    <a-modal
      :visible="matchVisible"
      title="发现可能重复的会员"
      :footer="null"
      :maskClosable="false"
      :z-index="2100"
      @cancel="matchVisible = false">
      <div class="addr-match-tip">按{{ matchMatchedBy || '联系人/电话' }}找到以下会员，请选择要更新的会员，或直接新建。</div>
      <div class="addr-match-list">
        <div v-for="item in matchCandidates" :key="item.id" class="addr-match-item" @click="chooseExisting(item)">
          <div class="addr-match-head">
            <span class="addr-match-card">{{ item.supplier }}</span>
            <span class="addr-match-score">{{ item.score }} 分</span>
          </div>
          <div class="addr-match-line">联系人：{{ item.contacts || '-' }}</div>
          <div class="addr-match-line">电话：{{ formatMatchText(item.telephone) }}</div>
          <div class="addr-match-line">地址：{{ formatMatchText(item.address) }}</div>
        </div>
      </div>
      <a-button type="primary" block @click="createNewMember">不更新，新建会员</a-button>
      <a-button block class="addr-match-cancel" @click="matchVisible = false">暂不保存</a-button>
    </a-modal>
    <!-- 打印成功：询问是否把地址分享到微信（层级需高于整页打印弹层） -->
    <a-modal
      :visible="shareVisible"
      title="分享到微信"
      :footer="null"
      :maskClosable="false"
      :z-index="3100"
      @cancel="cancelShareToWechat">
      <div class="addr-match-tip">打印成功，是否将地址复制并打开微信发送？</div>
      <a-button block class="addr-match-cancel" @click="cancelShareToWechat">取消</a-button>
      <a-button type="primary" block class="addr-share-ok" @click="shareToWechat">分享</a-button>
    </a-modal>
  </div>
</template>

<script>
import { saveMemberFromAddress } from '@/api/api'
import { LabelPrintModal } from '@/views/material/labelPrint'
import { ADDRESS_PANEL_FIELDS, extractAddressValues } from '@/views/material/labelPrint/utils/addressFormFields'
import { saveLabelEditSnapshot, LABEL_EDIT_SNAPSHOT_DEFAULTS } from '@/views/material/labelPrint/utils/labelEditSnapshot'
import PersonInfoFormPage from '@/components/person/PersonInfoFormPage'
import MobileProductPickerV2 from '@/components/mobile/MobileProductPickerV2'

/**
 * 地址发货（原地址打印）独立页面
 * 页面样式统一由标准个人信息添加页承载，本页只保留地址发货业务：
 * 商品选择、标签打印、打印后会员比对保存、分享到微信。
 */
export default {
  name: 'AddressRecognize',
  components: { LabelPrintModal, PersonInfoFormPage, MobileProductPickerV2 },
  data() {
    return {
      // 标准页初始值（页面内部自行维护表单数据）
      initialForm: {
        contacts: '',
        telephone: '',
        account: '',
        platform: '抖音',
        remark: '',
        address: ''
      },
      // 平台下拉框内置选项
      platformOptions: ['微信', '抖音', '淘宝'],
      fields: ADDRESS_PANEL_FIELDS.map(function(field) {
        return Object.assign({}, field, field.field === 'account' ? { type: 'account' } : {})
      }),
      // 底部操作：地址发货只需打印
      printActions: [{ key: 'print', text: '打印', primary: true }],
      // 商品行：每行一个已选商品
      goodsRows: [{ key: '', name: '', spec: '', spec1: '', spec2: '', spec3: '' }],
      goodsTargetIndex: 0,
      // 商品选择整页弹层
      goodsPickerVisible: false,
      // 会员保存：打印成功后自动比对保存，多个候选时弹层确认
      memberSaving: false,
      // 打印成功时的表单快照：页面清空后会员比对/保存仍用打印前的数据
      memberFormSnapshot: null,
      matchVisible: false,
      matchCandidates: [],
      matchMatchedBy: '',
      // 打印成功后的分享询问层
      shareVisible: false
    }
  },
  mounted() {
    // 打开地址页：询问是否填入剪贴板内容并自动识别
    this.askClipboardFill()
  },
  activated() {
    // keep-alive 缓存下再次进入页面也算打开地址页
    this.askClipboardFill()
  },
  methods: {
    /** 标准页内部识别面板实例（剪贴板读取、分享复制等业务能力） */
    getPanel() {
      return this.$refs.infoPage ? this.$refs.infoPage.getPanel() : null
    },
    /**
     * 打开地址页：询问是否将剪贴板内容填入文本框并自动识别
     * 仅当前文本框为空时询问；桌面/安卓可直接读剪贴板，有内容才弹询问；
     * iOS 不允许无手势读剪贴板，改为先询问、在「确定」点击手势里再读取
     */
    askClipboardFill() {
      // 手机端不自动询问：iOS 不允许无手势读剪贴板，自动询问必然弹确认框，
      // 会挡在进入的页面前（表现为要点两下才进页面）。手机端粘贴由识别框的
      // 「粘贴识别」按钮承担——按钮点击即用户手势，可直接读取剪贴板，无需询问层。
      if (window.innerWidth <= 768) return
      if (this._clipboardAsking) return
      var panel = this.getPanel()
      if (!panel) return
      // 文本框已有内容时不打扰
      if (String(panel.pasteText || '').trim()) return
      if (!window.isSecureContext || !navigator.clipboard || !navigator.clipboard.readText) return
      this._clipboardAsking = true
      var self = this
      var done = function() { self._clipboardAsking = false }
      navigator.clipboard.readText().then(function(text) {
        text = String(text || '').trim()
        // 剪贴板为空时不弹询问
        if (!text) {
          done()
          return
        }
        self.confirmClipboardFill(panel, text, done)
      }).catch(function() {
        // iOS 等平台要求用户手势才能读剪贴板：先询问，确定时再读取
        self.$confirm({
          title: '粘贴剪贴板内容',
          content: '是否读取剪贴板内容填入文本框并自动识别？',
          okText: '确定',
          cancelText: '取消',
          zIndex: 2200,
          onOk() {
            navigator.clipboard.readText().then(function(text) {
              text = String(text || '').trim()
              if (!text) {
                self.$message.info('剪贴板为空，请手动粘贴')
                return
              }
              panel.pasteText = text
              // 确定后立即自动识别
              panel.parsePastedText()
            }).catch(function() {
              self.$message.warning('剪贴板读取失败，请长按文本框手动粘贴')
            }).finally(done)
          },
          onCancel() { done() }
        })
      })
    },
    /** 已读到剪贴板内容时的询问：确定则填入并自动识别 */
    confirmClipboardFill(panel, text, done) {
      this.$confirm({
        title: '检测到剪贴板内容',
        content: '是否将剪贴板内容填入文本框并自动识别？',
        okText: '确定',
        cancelText: '取消',
        zIndex: 2200,
        onOk() {
          panel.pasteText = text
          // 确定后立即自动识别
          panel.parsePastedText()
          done()
        },
        onCancel() { done() }
      })
    },
    /** 识别完成：内容高度变化，重算标准页底部留白 */
    onInfoFilled() {
      this.refreshInfoHeight()
    },
    /** 清除识别结果：标准页已重置字段，这里只重置商品行 */
    onInfoClear() {
      this.goodsRows = [{ key: '', name: '', spec: '', spec1: '', spec2: '', spec3: '' }]
      this.refreshInfoHeight()
    },
    /** 标准页底部操作：打印 */
    onInfoAction(payload) {
      if (payload.key === 'print') {
        this.printResult(payload.values)
      }
    },
    refreshInfoHeight() {
      if (this.$refs.infoPage) this.$refs.infoPage.refreshHeight()
    },
    // ===== 商品选择 =====
    goodsValue() {
      var list = []
      this.goodsRows.forEach(function(g) {
        if (!g || !g.name) return
        var line = [g.name, g.spec1, g.spec2, g.spec3].filter(function(v) {
          return v != null && String(v).trim() !== ''
        }).join(' ')
        if (!line && g.spec) line = g.name + ' ' + g.spec
        list.push(line)
      })
      // 一个商品一行，打印时按行数换行排版
      return list.join('\n')
    },
    /** 商品多行数据（打印/模板编辑用）：名称 + 规格 + 规格值1/2/3 + 数量，保留原始商品记录 */
    goodsRowList() {
      return this.goodsRows.filter(function(g) {
        return g && (g.name || g.spec1 || g.spec2 || g.spec3)
      }).map(function(g) {
        return {
          name: g.name || '',
          // 品类 ID：打印时按一级类目映射规格（取原始商品记录的类目）
          categoryId: (g.raw && g.raw.categoryId) || g.categoryId || '',
          // SKU 主键：打印时按 SKU 读取规格明细
          skuId: g.skuId || (g.raw && (g.raw.meId || (g.raw.raw && g.raw.raw.meId))) || '',
          spec: g.spec || '',
          spec1: g.spec1 || '',
          spec2: g.spec2 || '',
          spec3: g.spec3 || '',
          qty: Math.min(99, Math.max(1, parseInt(g.qty, 10) || 1)),
          raw: g.raw || null
        }
      })
    },
    /** 调整商品数量：按数量分页打印时一件一张，范围 1-99 */
    changeGoodsQty(index, delta) {
      var row = this.goodsRows[index]
      if (!row) return
      var next = Math.min(99, Math.max(1, (parseInt(row.qty, 10) || 1) + delta))
      this.$set(row, 'qty', next)
    },
    /** 保证商品列表末尾始终有一行「点击添加商品」触发行 */
    ensureGoodsTailRow() {
      var last = this.goodsRows[this.goodsRows.length - 1]
      if (!last || last.name) {
        this.goodsRows.push({ key: '', name: '', spec: '', spec1: '', spec2: '', spec3: '' })
      }
    },
    removeGoodsRow(index) {
      this.goodsRows.splice(index, 1)
      this.ensureGoodsTailRow()
      // 删除行：重算底部留白
      this.refreshInfoHeight()
    },
    /** 打开标准商品选择弹层，记录当前要回填的商品行 */
    openGoodsPicker(index) {
      this.goodsTargetIndex = index
      this.goodsPickerVisible = true
    },
    /** 转为商品行数据结构：保留所选商品原始记录，供标签模板回填商品属性 */
    toGoodsRow(goods) {
      var raw = goods.raw || null
      return {
        key: goods.key || '',
        name: goods.name || '',
        spec: goods.spec || '',
        spec1: goods.spec1 || '',
        spec2: goods.spec2 || '',
        spec3: goods.spec3 || '',
        // 商品类别：标签打印按类别匹配规格映射表
        categoryId: goods.categoryId || (raw && (raw.categoryId || (raw.raw && raw.raw.categoryId))) || '',
        // SKU 主键：标签打印按 SKU 读取规格明细
        skuId: goods.skuId || (raw && (raw.meId || (raw.raw && raw.raw.meId))) || '',
        qty: Math.min(99, Math.max(1, parseInt(goods.qty, 10) || 1)),
        raw: raw
      }
    },
    /** 多选：从当前行开始依次回填，超出已有行则追加 */
    handleConfirmGoods(list) {
      if (!list || list.length === 0) return
      var self = this
      list.forEach(function(goods, i) {
        var index = self.goodsTargetIndex + i
        var row = self.toGoodsRow(goods)
        if (index < self.goodsRows.length) {
          self.$set(self.goodsRows, index, row)
        } else {
          self.goodsRows.push(row)
        }
      })
      // 多选回填后自动补一行触发行
      this.ensureGoodsTailRow()
      this.goodsPickerVisible = false
      this.refreshInfoHeight()
    },
    // ===== 打印成功后生成会员信息 =====
    /** 打印成功回调：快照表单用于会员比对保存，并询问是否把地址分享到微信 */
    onPrintSuccess() {
      var that = this
      // 打印成功：先快照表单（分享与会员保存都用打印前的数据）
      this.memberFormSnapshot = this.$refs.infoPage ? this.$refs.infoPage.getValues() : {}
      // 弹出分享询问层；页面清空改为用户点「分享」后执行
      this.shareVisible = true
      var hasInfo = String(this.memberFormSnapshot.contacts || '').trim() || String(this.memberFormSnapshot.telephone || '').trim()
        || String(this.memberFormSnapshot.account || '').trim()
      if (!hasInfo) return
      // 防止打印机回调重复触发导致重复保存
      if (this.memberSaving) return
      this.memberSaving = true
      this.saveMember().finally(function() {
        that.memberSaving = false
      })
    },
    /** 取消分享：仅关闭询问层，保留打印预览与页面数据 */
    cancelShareToWechat() {
      this.shareVisible = false
    },
    /** 分享到微信：复制地址 → 关闭分享层与打印层 → 清空页面数据 → 打开微信 */
    shareToWechat() {
      var panel = this.getPanel()
      var text = panel ? panel.buildCopyText() : ''
      if (!text) {
        this.shareVisible = false
        this.$message.warning('请先填写地址信息')
        return
      }
      this.shareVisible = false
      // 关闭整页打印弹层
      if (this.$refs.labelPrintModal) this.$refs.labelPrintModal.handleCancel()
      // 同步复制，避免跳转微信中断异步剪贴板写入
      var copied = panel.copyByTextarea(text, true)
      if (!copied) panel.copyToClipboard(text, true)
      // 清空识别文本、图片、表单字段与商品行
      panel.clearAll()
      // 微信内置浏览器无法再跳回微信，提示手动粘贴
      if (/MicroMessenger/i.test(navigator.userAgent)) {
        this.$message.info('地址已复制，长按聊天输入框粘贴即可发送')
        return
      }
      this.$message.success(copied ? '地址已复制，正在打开微信' : '正在打开微信，请到聊天框粘贴地址')
      window.location.href = 'weixin://'
      // 兜底：2 秒后仍在本页说明跳转被拦截
      var that = this
      setTimeout(function() {
        if (!document.hidden) {
          that.$message.warning('未能跳转微信，地址已复制，请手动切换到微信粘贴发送')
        }
      }, 2000)
    },
    /** 保存会员：extra 用于确认弹层选择（decision=update/create + supplierId）；打印后页面已清空，取打印前快照 */
    saveMember(extra) {
      var that = this
      var source = this.memberFormSnapshot || {}
      var payload = Object.assign({
        contacts: source.contacts,
        telephone: source.telephone,
        address: source.address,
        account: source.account,
        platform: source.platform,
        remark: source.remark
      }, extra || {})
      return saveMemberFromAddress(payload).then(function(res) {
        if (!(res && res.code === 200 && res.data)) {
          that.$message.error((res && res.data && res.data.message) || '会员信息保存失败')
          return
        }
        var data = res.data
        if (data.action === 'create') {
          that.$message.success('已新增会员 ' + (data.memberId || ''))
        } else if (data.action === 'update') {
          var changes = (data.changes || []).join('；')
          that.$message.success('已更新会员 ' + (data.memberId || '') + (changes ? '（' + changes + '）' : ''))
        } else if (data.action === 'skip') {
          that.$message.info(data.reason ? ('未保存：' + data.reason) : '会员信息未变化，已跳过')
        } else if (data.action === 'confirm') {
          that.matchCandidates = data.candidates || []
          that.matchMatchedBy = data.matchedBy || ''
          that.matchVisible = true
        }
      }).catch(function() {
        that.$message.error('会员信息保存失败')
      })
    },
    /** 确认弹层：更新选中的已有会员 */
    chooseExisting(candidate) {
      this.matchVisible = false
      this.saveMember({ decision: 'update', supplierId: candidate.id })
    },
    /** 确认弹层：不更新，直接新建会员 */
    createNewMember() {
      this.matchVisible = false
      this.saveMember({ decision: 'create' })
    },
    /** 弹层内多行信息展示 */
    formatMatchText(value) {
      return value ? String(value).replace(/\n/g, '、') : '-'
    },
    printResult(values) {
      // 表单数据由标准页回传，打印字段统一由地址打印提取模块生成
      var formValues = values || (this.$refs.infoPage ? this.$refs.infoPage.getValues() : {})
      var printValues = extractAddressValues({
        form: formValues,
        goods: this.goodsValue(),
        goodsRows: this.goodsRowList(),
        platform: formValues.platform
      })
      saveLabelEditSnapshot(Object.assign({}, LABEL_EDIT_SNAPSHOT_DEFAULTS, {
        // 快照身份：编辑页打印合并时按 type 隔离，避免带入其它单据数据
        type: 'address',
        values: printValues,
        // 商品明细行：标签编辑/打印按行数动态排版
        rows: printValues.goodsRows
      }))
      // 创建/编辑地址打印模板时带回本页输入值，不绑定会员数据源
      this.$refs.labelPrintModal.openByType('address', { title: '地址打印', record: printValues })
    }
  }
}
</script>

<style scoped>
.addr-root {
  /* 卡片内边距（卡片留白规范）：商品行追加后的下方留白也取该值 */
  --addr-card-pad: 14px;
}
.addr-row {
  display: flex;
  align-items: center;
  min-height: 52px;
  padding: 6px 14px;
  border-top: 1px solid #f0f0f0;
}
.addr-row__label {
  width: 84px;
  flex-shrink: 0;
  font-size: 15px;
  color: #595959;
}
/* ===== 商品行与商品选择弹层 ===== */
.addr-goods-row {
  align-items: center;
  min-height: 52px;
  padding: 0 var(--addr-card-pad);
  border-top: none;
}
/* 首行与普通行一致：整行分割线 */
.addr-goods-row.is-first {
  border-top: 1px solid #f0f0f0;
}
.addr-goods-box {
  flex: 1;
  min-width: 0;
  padding: var(--addr-card-pad) 0;
  font-size: 16px;
  line-height: 22px;
  cursor: pointer;
}
/* 追加行：分割线只覆盖输入框区域 */
.addr-goods-row:not(.is-first) .addr-goods-box {
  border-top: 1px solid #f0f0f0;
  padding-top: 14px;
}
/* 最后一行：下方留白与卡片内边距一致，且不画底线 */
.addr-goods-row:last-child .addr-goods-box {
  padding-bottom: var(--addr-card-pad);
}
.addr-goods-text {
  color: #333;
}
/* 「点击添加商品」触发行：浅灰提示、不可编辑，点击打开商品选择 */
.addr-goods-placeholder {
  color: #bfbfbf;
}
.addr-goods-row.is-trigger .addr-goods-box {
  cursor: pointer;
}
.addr-goods-del {
  flex-shrink: 0;
  margin-left: 8px;
  font-size: 20px;
  color: #ff4d4f;
}
/* 商品数量：分页打印时按数量拆成多张 */
.addr-goods-qty {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  margin-left: 6px;
  border: 1px solid #d9d9d9;
  border-radius: 12px;
  overflow: hidden;
}
.addr-goods-qty-btn {
  padding: 2px 6px;
  font-size: 12px;
  color: #1890ff;
}
.addr-goods-qty-btn.disabled {
  color: #d9d9d9;
}
.addr-goods-qty-num {
  min-width: 28px;
  text-align: center;
  font-size: 12px;
  color: #333;
}
/* ===== 会员比对确认弹层 ===== */
.addr-match-tip {
  margin-bottom: 10px;
  font-size: 13px;
  line-height: 20px;
  color: #8c8c8c;
}
.addr-match-list {
  max-height: 46vh;
  overflow-y: auto;
  margin-bottom: 12px;
}
.addr-match-item {
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #f7f9fc;
  border: 1px solid #e8eef7;
  border-radius: 8px;
  cursor: pointer;
}
.addr-match-item:active {
  background: #eef5ff;
}
.addr-match-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.addr-match-card {
  font-size: 15px;
  font-weight: 600;
  color: #262626;
}
.addr-match-score {
  font-size: 12px;
  color: #1890ff;
}
.addr-match-line {
  font-size: 13px;
  line-height: 20px;
  color: #595959;
  word-break: break-all;
}
.addr-match-cancel {
  margin-top: 8px;
}
.addr-share-ok {
  margin-top: 8px;
}
</style>
