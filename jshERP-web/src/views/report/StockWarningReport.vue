<!-- gitee 7 5 2 7 1 8 9 2 0 -->
<template>
  <!-- ==================== 手机端：库存预警（标准信息搜索页面） ==================== -->
  <mobile-search-page
    v-if="isNarrowScreen"
    v-model="mobileKeyword"
    title="库存预警"
    placeholder="搜索商品名称 / 规格 / 条码"
    :show-filter="false"
    scroll-body
    @back="onMobileBack"
    @camera="ocrVisible = true">

    <template #actions>
      <mobile-header-actions :actions="mobileHeaderActions" />
    </template>

    <!-- 已选件数：点击商品卡片或加减组件累加 -->
    <template #float-extra>
      <div class="msearch-entry" :class="{ 'is-active': mobileSelectedCount > 0 }" @click="onMobileSelectedClick">
        <span>已选</span>
        <span class="msearch-entry__badge">{{ mobileSelectedCount }}</span>
      </div>
    </template>

    <div class="sw-mobile">
      <div class="sw-summary">
        <span>共 <b>{{ mobileList.length }}</b> 项低于预警库存</span>
        <span class="sw-summary__rule"><i></i>未设置最低库存按 3 预警</span>
      </div>

      <div class="sw-list">
        <div
          v-for="item in mobileList"
          :key="item._key"
          class="sw-swipe"
          :class="{ 'is-open': swipeOpenKey === item._key, 'is-dragging': dragKey === item._key }">
          <!-- 左滑露出的停用按钮：静止态透明，避免红色边缘透出卡片轮廓 -->
          <div class="sw-swipe__action" @click.stop="onSwipeDisable(item)">停用</div>
          <div
            class="sw-swipe__content"
            :class="{ 'is-dragging': dragKey === item._key }"
            :style="swipeStyle(item)"
            @touchstart="onSwipeStart($event, item)"
            @touchmove="onSwipeMove($event, item)"
            @touchend="onSwipeEnd(item)"
            @touchcancel="onSwipeEnd(item)">
            <div
              class="sw-card"
              :class="{
                'is-disabled': isMobileDisabled(item),
                'is-selected': mobileQtyOf(item) > 0
              }">
              <!-- 标准商品卡片：图片高度=四行文字高度，信息行替换为 库存/采购价/供货商 -->
              <mobile-product-card
                :card="item.card"
                :image-size="72"
                :spec-line-height="18"
                :line-heights="[18, 18, 18, 18]"
                meta-full-width
                @click="onCardTap(item)">
                <template #nameExtra>
                  <span v-if="isMobileDisabled(item)" class="sw-card__off">已停用</span>
                </template>
                <template #metaExtra>
                  <div class="sw-meta">
                    <span class="sw-meta__kv">
                      <span class="sw-meta__label">库存</span>
                      <span class="sw-meta__value" :class="{ 'is-risk': Number(item.currentNumber) < 0 }">{{ formatNumber(item.currentNumber) }}</span>
                    </span>
                    <span class="sw-meta__kv sw-meta__kv--grow">
                      <span class="sw-meta__label">供货商</span>
                      <span class="sw-meta__value sw-meta__value--ellipsis">—</span>
                    </span>
                  </div>
                </template>
              </mobile-product-card>
              <!-- 数字加减组件：下底边与卡片垂直中线对齐，数量大于 0 时显示 -->
              <mobile-qty-stepper
                v-if="mobileQtyOf(item) > 0"
                class="sw-stepper"
                :value="mobileQtyOf(item)"
                :min="0"
                @change="delta => changeMobileQty(item, delta)" />
            </div>
          </div>
        </div>

        <div v-if="mobileLoading" class="sw-state">加载中…</div>
        <div v-else-if="!mobileList.length" class="sw-state">没有匹配的库存预警商品</div>
      </div>
    </div>

    <template #overlay>
      <ocr-recognize-modal
        :visible="ocrVisible"
        :extractOnly="true"
        @ok="onOcrOk"
        @cancel="ocrVisible = false" />
    </template>
  </mobile-search-page>

  <!-- ==================== 电脑端布局（保持原样） ==================== -->
  <a-row v-else :gutter="24">
    <a-col :md="24">
      <a-card :style="cardStyle" :bordered="false">
        <!-- 查询区域 -->
        <div class="table-page-search-wrapper">
          <a-form layout="inline" @keyup.enter.native="searchQuery">
            <a-row :gutter="24">
              <a-col :md="6" :sm="24">
                <a-form-item label="仓库" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-select
                    optionFilterProp="children"
                    showSearch allow-clear style="width: 100%"
                    placeholder="请选择仓库"
                    v-model="queryParam.depotId">
                    <a-select-option v-for="(depot,index) in depotList" :value="depot.id" :key="index">
                      {{ depot.depotName }}
                    </a-select-option>
                  </a-select>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="商品信息" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入条码、名称、助记码、规格、型号等信息" v-model="queryParam.materialParam"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="商品类别" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-tree-select style="width:100%" :dropdownStyle="{maxHeight:'200px',overflow:'auto'}" allow-clear
                                 :treeData="categoryTree" v-model="queryParam.categoryId" placeholder="请选择商品类别">
                  </a-tree-select>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <span style="float: left;overflow: hidden;" class="table-page-search-submitButtons">
                  <a-button type="primary" @click="searchQuery">查询</a-button>
                  <a-button style="margin-left: 8px" v-print="'#reportPrint'" icon="printer">打印</a-button>
                  <a-button style="margin-left: 8px" @click="exportExcel" icon="download">导出</a-button>
                </span>
              </a-col>
            </a-row>
          </a-form>
        </div>
        <!-- table区域-begin -->
        <section ref="print" id="reportPrint">
          <a-table
            bordered
            ref="table"
            size="middle"
            rowKey="id"
            :columns="columns"
            :dataSource="dataSource"
            :components="handleDrag(columns)"
            :pagination="false"
            :scroll="scroll"
            :loading="loading"
            @change="handleTableChange">
            <span slot="customTitle">
              <a-popover trigger="click" placement="right">
                <template slot="content">
                  <a-checkbox-group @change="onColChange" v-model="settingDataIndex" :defaultValue="settingDataIndex">
                    <a-row style="width: 600px">
                      <template v-for="(item,index) in defColumns">
                        <template>
                          <a-col :span="6">
                            <a-checkbox :value="item.dataIndex" v-if="item.dataIndex==='rowIndex'" disabled></a-checkbox>
                            <a-checkbox :value="item.dataIndex" v-if="item.dataIndex!=='rowIndex'">
                              <j-ellipsis :value="item.title" :length="10"></j-ellipsis>
                            </a-checkbox>
                          </a-col>
                        </template>
                      </template>
                    </a-row>
                  </a-checkbox-group>
                  <a-row style="padding-top: 10px;">
                    <a-col>
                      <a-checkbox :checked="columnsAllChecked" @change="handleSelectAllColumns">全选</a-checkbox>
                      恢复默认列配置：<a-button @click="handleRestDefault" type="link" size="small">恢复默认</a-button>
                    </a-col>
                  </a-row>
                </template>
                <a-icon type="setting" />
              </a-popover>
            </span>
          </a-table>
          <a-row :gutter="24" style="margin-top: 8px;text-align:right;">
            <a-col :md="24" :sm="24">
              <a-pagination @change="paginationChange" @showSizeChange="paginationShowSizeChange"
                size="small"
                show-size-changer
                :showQuickJumper="true"
                :current="ipagination.current"
                :page-size="ipagination.pageSize"
                :page-size-options="ipagination.pageSizeOptions"
                :total="ipagination.total"
                :show-total="(total, range) => `共 ${total-Math.ceil(total/ipagination.pageSize)} 条`">
                <template slot="buildOptionText" slot-scope="props">
                  <span>{{ props.value-1 }}条/页</span>
                </template>
              </a-pagination>
            </a-col>
          </a-row>
        </section>
        <!-- table区域-end -->
      </a-card>
    </a-col>
  </a-row>
</template>
<script>
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'
  import JEllipsis from '@/components/jeecg/JEllipsis'
  import {getAction, postAction} from '@/api/manage'
  import { queryMaterialCategoryTreeList } from '@/api/api'
  import { getMpListShort } from "@/utils/util"
  import MobileSearchPage from '@/components/mobile/MobileSearchPage'
  import MobileHeaderActions from '@/components/mobile/MobileHeaderActions'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import MobileQtyStepper from '@/components/mobile/MobileQtyStepper'
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'
  import OcrRecognizeModal from '@/views/material/modules/OcrRecognizeModal'
  import { savePurchaseApplyPrefill } from '@/components/mobile/bill/utils/billPrefill'
  import Vue from 'vue'
  /** 左滑露出的停用按钮宽度（px） */
  const SWIPE_WIDTH = 64
  export default {
    name: "StockWarningReport",
    mixins:[JeecgListMixin],
    components: {
      JEllipsis,
      MobileSearchPage,
      MobileHeaderActions,
      MobileProductCard,
      MobileQtyStepper,
      OcrRecognizeModal
    },
    data () {
      return {
        labelCol: {
          span: 5
        },
        wrapperCol: {
          span: 18,
          offset: 1
        },
        // 查询条件
        queryParam: {
          materialParam:'',
          depotId: undefined,
          mpList: getMpListShort(Vue.ls.get('materialPropertyList'))  //扩展属性
        },
        // 手机端不执行列表 mixin 的自动加载，避免与 loadMobileData 重复请求
        disableMixinCreated: typeof window !== 'undefined' && window.innerWidth <= 768,
        ipagination:{
          pageSize: 11,
          pageSizeOptions: ['11', '21', '31', '101', '201']
        },
        depotList: [],
        categoryTree:[],
        tabKey: "1",
        pageName: 'stockWarningReport',
        // 默认索引
        defDataIndex:['rowIndex','depotName','barCode','mname','mstandard','mmodel','materialUnit','currentNumber',
          'lowSafeStock','highSafeStock','lowCritical','highCritical'],
        // 默认列
        defColumns: [
          {
            dataIndex: 'rowIndex', width:40, align:"center", slots: { title: 'customTitle' },
            customRender:function (t,r,index) {
              return (t !== '合计') ? (parseInt(index) + 1) : t
            }
          },
          {title: '仓库', dataIndex: 'depotName', width: 100, ellipsis:true},
          {title: '条码', dataIndex: 'barCode', sorter: (a, b) => a.barCode - b.barCode, width: 100},
          {title: '名称', dataIndex: 'mname', width: 100, ellipsis:true},
          {title: '规格', dataIndex: 'mstandard', width: 80, ellipsis:true},
          {title: '型号', dataIndex: 'mmodel', width: 80, ellipsis:true},
          {title: '颜色', dataIndex: 'mcolor', width: 50, ellipsis:true},
          {title: '品牌', dataIndex: 'brand', width: 80, ellipsis:true},
          {title: '制造商', dataIndex: 'mmfrs', width: 80, ellipsis:true},
          {title: '扩展1', dataIndex: 'motherField1', width: 80, ellipsis:true},
          {title: '扩展2', dataIndex: 'motherField2', width: 80, ellipsis:true},
          {title: '扩展3', dataIndex: 'motherField3', width: 80, ellipsis:true},
          {title: '单位', dataIndex: 'materialUnit', width: 60, ellipsis:true},
          {title: '库存', dataIndex: 'currentNumber', sorter: (a, b) => a.currentNumber - b.currentNumber, width: 80},
          {title: '最低安全库存', dataIndex: 'lowSafeStock', sorter: (a, b) => a.lowSafeStock - b.lowSafeStock, width: 100},
          {title: '最高安全库存', dataIndex: 'highSafeStock', sorter: (a, b) => a.highSafeStock - b.highSafeStock, width: 100},
          {title: '建议入库量', dataIndex: 'lowCritical', sorter: (a, b) => a.lowCritical - b.lowCritical, width: 80},
          {title: '建议出库量', dataIndex: 'highCritical', sorter: (a, b) => a.highCritical - b.highCritical, width: 80}
        ],
        url: {
          list: "/depotItem/findStockWarningCount"
        },
        // ==================== 手机端状态 ====================
        isNarrowScreen: typeof window !== 'undefined' && window.innerWidth <= 768,
        mobileKeyword: '',
        mobileLoading: false,
        mobileRows: [],
        // 手机端已选商品（点击商品卡片或加减组件累加，点击「已选」带入请购单）
        mobileSelectedItems: [],
        // 左滑停用：当前展开行、拖动行、位移与手势起点
        swipeOpenKey: '',
        dragKey: '',
        dragOffset: 0,
        touchStartX: 0,
        touchStartY: 0,
        touchAxis: '',
        touchItemKey: '',
        ocrVisible: false,
        mobileHeaderActions: [
          { key: 'refresh', icon: 'reload', title: '刷新', click: () => this.loadMobileData() }
        ]
      }
    },
    computed: {
      // 手机端已选件数：按已选商品数量合计
      mobileSelectedCount() {
        return this.mobileSelectedItems.reduce(function (sum, item) {
          return sum + (item.operNumber - 0 || 0)
        }, 0)
      },
      // 手机端列表：按搜索关键字在前端过滤已加载的预警商品
      mobileList() {
        var keyword = (this.mobileKeyword || '').trim().toLowerCase()
        if (!keyword) return this.mobileRows
        return this.mobileRows.filter(function (item) {
          var text = [item.mname, item.mstandard, item.mmodel, item.barCode, item.depotName]
            .filter(function (v) { return v !== null && v !== undefined && v !== '' })
            .join(' ')
            .toLowerCase()
          return text.indexOf(keyword) > -1
        })
      }
    },
    created () {
      this.getDepotData()
      this.loadCategoryTreeData()
      this.initColumnsSetting()
      this.handleChangeOtherField(0)
    },
    mounted () {
      this.isNarrowScreen = window.innerWidth <= 768
      this._onResize = () => {
        var mobile = window.innerWidth <= 768
        if (mobile === this.isNarrowScreen) return
        this.isNarrowScreen = mobile
        if (mobile && !this.mobileRows.length) {
          this.loadMobileData()
        } else if (!mobile && !this.dataSource.length) {
          // 从手机端切到电脑端时才由 mixin 的 loadData 拉取列表
          this.loadData()
        }
      }
      window.addEventListener('resize', this._onResize)
      if (this.isNarrowScreen) this.loadMobileData()
    },
    beforeDestroy () {
      if (this._onResize) window.removeEventListener('resize', this._onResize)
    },
    methods: {
      /** 手机端返回：没有可回退的历史时回到首页，避免点击返回无反应 */
      onMobileBack () {
        if (window.history.length > 1) {
          this.$router.back()
        } else {
          this.$router.push('/dashboard/analysis').catch(function () {})
        }
      },
      // ==================== 手机端：库存预警 ====================
      /** 加载库存预警商品（手机端一次加载，搜索在前端过滤） */
      loadMobileData () {
        var that = this
        that.mobileLoading = true
        getAction(that.url.list, {
          currentPage: 1,
          pageSize: 500,
          materialParam: '',
          mpList: getMpListShort(Vue.ls.get('materialPropertyList'))
        }).then(function (res) {
          if (res && res.code === 200) {
            var rows = (res.data && res.data.rows) || []
            that.mobileRows = rows.map(function (item, index) {
              item._key = (item.mid || item.MId || '') + '_' + (item.depotName || '') + '_' + index
              // 商品卡片数据统一由装配模块生成
              item.card = buildGoodsCardModel(item, { price: '' })
              return item
            })
          } else {
            that.$message.warning((res && res.data) || '加载库存预警失败')
          }
        }).catch(function () {
          // 请求层已统一提示错误，这里只结束加载状态
        }).finally(function () {
          that.mobileLoading = false
        })
      },
      /** 商品是否已停用（后端 enabled=false） */
      isMobileDisabled (item) {
        if (!item) return false
        return item.enabled === false || item.enabled === 0 || item.enabled === '0'
      },
      /** 库存数量展示：整数不带小数 */
      formatNumber (value) {
        if (value === null || value === undefined || value === '') return '0'
        var num = Number(value)
        if (isNaN(num)) return String(value)
        return num % 1 === 0 ? String(num) : num.toFixed(2)
      },
      /** 停用/启用：直接更新商品主数据 enabled */
      toggleMobileDisabled (item) {
        var that = this
        var targetEnabled = that.isMobileDisabled(item)
        postAction('/material/batchSetStatus', {
          ids: String(item.mid),
          status: targetEnabled
        }).then(function (res) {
          if (res && res.code === 200) {
            // 同一商品可能在多个仓库出现，统一同步停用状态
            that.mobileRows.forEach(function (row) {
              if (String(row.mid) === String(item.mid)) row.enabled = targetEnabled
            })
            that.$message.success(targetEnabled ? '商品已启用' : '商品已停用')
          } else {
            that.$message.warning((res && res.data) || '操作失败')
          }
        })
      },
      /** 商品选择唯一键：同一 SKU 在不同仓库的预警行合并为一款商品 */
      mobileGoodsKey (item) {
        return String(item.skuCode || item.skuId || item._key)
      },
      /** 库存预警行 → 请购单商品行（字段结构与添加商品弹层回传的 raw 一致） */
      buildPurchaseGoods (item) {
        return {
          _selectKey: this.mobileGoodsKey(item),
          id: item.MId != null ? item.MId : item.mid,
          meId: item.skuId,
          sku: item.skuId,
          skuCode: item.skuCode,
          name: item.MName || item.mname,
          standard: item.MStandard || item.mstandard,
          model: item.MModel || item.mmodel,
          mBarCode: item.barCode,
          unit: item.materialUnit,
          stock: item.currentNumber,
          categoryId: item.categoryId,
          imgName: item.imgName,
          specJson: item.specJson,
          specSummary: item.specSummary,
          // 请购单按进货价计价，缺失时退回接口返回的价格
          purchaseDecimal: item.purchaseDecimal != null ? item.purchaseDecimal : item.price,
          commodityDecimal: item.price,
          retailPrice: item.price,
          operNumber: 1
        }
      },
      /** 指定商品当前已选数量（同一 SKU 在不同仓库的预警行合并计数） */
      mobileQtyOf (item) {
        var key = this.mobileGoodsKey(item)
        var target = this.mobileSelectedItems.find(function (row) {
          return row._selectKey === key
        })
        return target ? (Number(target.operNumber) || 0) : 0
      },
      /** 点击卡片或数字加减组件：按 delta 调整数量，0 时移出已选 */
      changeMobileQty (item, delta) {
        if (!item) return
        if (delta > 0 && this.isMobileDisabled(item)) {
          this.$message.warning('商品已停用，无法选择')
          return
        }
        var key = this.mobileGoodsKey(item)
        var target = this.mobileSelectedItems.find(function (row) {
          return row._selectKey === key
        })
        if (!target) {
          if (delta < 0) return
          var goods = this.buildPurchaseGoods(item)
          goods.operNumber = delta
          this.mobileSelectedItems.push(goods)
          return
        }
        var next = (Number(target.operNumber) || 0) + delta
        if (next > 0) {
          target.operNumber = next
        } else {
          var index = this.mobileSelectedItems.indexOf(target)
          if (index > -1) this.mobileSelectedItems.splice(index, 1)
        }
      },
      /** 卡片位移：拖动中实时跟随，松手后停在展开/收起位置 */
      swipeStyle (item) {
        var offset = this.dragKey === item._key
          ? this.dragOffset
          : (this.swipeOpenKey === item._key ? -SWIPE_WIDTH : 0)
        return { transform: 'translateX(' + offset + 'px)' }
      },
      onSwipeStart (event, item) {
        var touch = event.touches[0]
        this.touchStartX = touch.clientX
        this.touchStartY = touch.clientY
        this.touchAxis = ''
        this.touchItemKey = item._key
        this.dragKey = ''
      },
      onSwipeMove (event, item) {
        if (this.touchItemKey !== item._key) return
        var touch = event.touches[0]
        var dx = touch.clientX - this.touchStartX
        var dy = touch.clientY - this.touchStartY
        // 首次移动判断方向：纵向交给页面滚动，横向才进入滑动
        if (!this.touchAxis) {
          if (Math.abs(dx) < 6 && Math.abs(dy) < 6) return
          this.touchAxis = Math.abs(dx) > Math.abs(dy) ? 'x' : 'y'
        }
        if (this.touchAxis !== 'x') return
        event.preventDefault()
        var base = this.swipeOpenKey === item._key ? -SWIPE_WIDTH : 0
        this.dragKey = item._key
        this.dragOffset = Math.min(0, Math.max(-SWIPE_WIDTH, base + dx))
      },
      onSwipeEnd (item) {
        if (this.touchItemKey !== item._key) return
        if (this.touchAxis === 'x') {
          this.swipeOpenKey = this.dragOffset < -SWIPE_WIDTH / 2 ? item._key : ''
        }
        this.touchAxis = ''
        this.touchItemKey = ''
        this.dragKey = ''
      },
      /** 点击卡片：有展开的停用按钮时先收起，否则数量 +1 */
      onCardTap (item) {
        if (this.swipeOpenKey) {
          this.swipeOpenKey = ''
          return
        }
        this.changeMobileQty(item, 1)
      },
      /** 左滑后的停用按钮：执行停用/启用并收起 */
      onSwipeDisable (item) {
        this.swipeOpenKey = ''
        this.toggleMobileDisabled(item)
      },
      /** 已选：携带已选商品打开请购单并回填 */
      onMobileSelectedClick () {
        if (!this.mobileSelectedItems.length) {
          this.$message.info('请先点击商品卡片选择数量')
          return
        }
        var resolved = this.$router.resolve('/bill/purchase_apply')
        if (!resolved || !resolved.route || !resolved.route.matched.length) {
          this.$message.warning('未找到请购单页面，请检查菜单权限')
          return
        }
        var list = this.mobileSelectedItems.map(function (item) {
          return Object.assign({}, item)
        })
        savePurchaseApplyPrefill(list)
        this.mobileSelectedItems = []
        this.$router.push('/bill/purchase_apply').catch(function () {})
      },
      /** 拍照识别：识别文字回填搜索关键字 */
      onOcrOk (res) {
        this.ocrVisible = false
        var text = ((res && res.rawText) || '').trim()
        if (!text) {
          this.$message.warning('未识别到有效文字')
          return
        }
        this.mobileKeyword = text
      },

      // ==================== 电脑端逻辑（保持原样） ====================
      getQueryParams() {
        let param = Object.assign({}, this.queryParam, this.isorter);
        param.field = this.getQueryField();
        param.currentPage = this.ipagination.current;
        param.pageSize = this.ipagination.pageSize-1;
        return param;
      },
      getDepotData() {
        getAction('/depot/findDepotByCurrentUser').then((res)=>{
          if(res.code === 200){
            this.depotList = res.data;
          }else{
            this.$message.info(res.data);
          }
        })
      },
      loadCategoryTreeData(){
        let that = this;
        let params = {};
        params.id='';
        queryMaterialCategoryTreeList(params).then((res)=>{
          if(res){
            that.categoryTree = [];
            for (let i = 0; i < res.length; i++) {
              let temp = res[i];
              that.categoryTree.push(temp);
            }
          }
        })
      },
      //动态替换扩展字段
      handleChangeOtherField(showQuery) {
        let mpStr = getMpListShort(Vue.ls.get('materialPropertyList'))
        if(mpStr) {
          let mpArr = mpStr.split(',')
          if(mpArr.length ===3) {
            if(showQuery) {
              this.queryTitle.mp1 = mpArr[0]
              this.queryTitle.mp2 = mpArr[1]
              this.queryTitle.mp3 = mpArr[2]
            }
            for (let i = 0; i < this.defColumns.length; i++) {
              if(this.defColumns[i].dataIndex === 'motherField1') {
                this.defColumns[i].title = mpArr[0]
              }
              if(this.defColumns[i].dataIndex === 'motherField2') {
                this.defColumns[i].title = mpArr[1]
              }
              if(this.defColumns[i].dataIndex === 'motherField3') {
                this.defColumns[i].title = mpArr[2]
              }
            }
          }
        }
      },
      exportExcel() {
        let list = []
        let mpStr = getMpListShort(Vue.ls.get('materialPropertyList'))
        let head = '仓库,条码,名称,规格,型号,颜色,品牌,制造商,' + mpStr + ',单位,库存,最低安全库存,最高安全库存,建议入库量,建议出库量'
        for (let i = 0; i < this.dataSource.length; i++) {
          let item = []
          let ds = this.dataSource[i]
          item.push(ds.depotName, ds.barCode, ds.mname, ds.mstandard, ds.mmodel, ds.mcolor, ds.brand, ds.mmfrs,
            ds.motherField1, ds.motherField2, ds.motherField3, ds.materialUnit, ds.currentNumber, ds.lowSafeStock, ds.highSafeStock, ds.lowCritical, ds.highCritical)
          list.push(item)
        }
        let tip = '库存预警查询'
        this.handleExportXlsPost('库存预警', '库存预警', head, tip, list)
      }
    }
  }
</script>
<style scoped>
  @import '~@assets/less/common.less'

  /* ==================== 手机端：库存预警 ==================== */
  .sw-mobile {
    min-height: 100%;
    margin: -8px -12px 0;
    padding: 8px 12px 0;
    background: #f5f5f5;
  }
  /* 汇总条：滚动时固定在顶部 */
  .sw-summary {
    position: sticky;
    top: 0;
    z-index: 2;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 6px 4px 10px;
    background: #f5f5f5;
    font-size: 12px;
    color: #8a919f;
  }
  .sw-summary b {
    color: #f5222d;
    font-size: 14px;
    margin: 0 2px;
  }
  .sw-summary__rule {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    white-space: nowrap;
  }
  .sw-summary__rule i {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #fa8c16;
    display: inline-block;
  }
  .sw-list {
    padding-bottom: 4px;
  }
  /* 左滑容器：内容白卡横向拖动，右侧露出停用按钮 */
  .sw-swipe {
    position: relative;
    overflow: hidden;
    margin-bottom: 12px;
    border-radius: 12px;
  }
  .sw-swipe__action {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #f5222d;
    color: #fff;
    font-size: 13px;
    font-weight: 500;
    opacity: 0;
    transition: opacity .15s ease;
  }
  .sw-swipe.is-open .sw-swipe__action,
  .sw-swipe.is-dragging .sw-swipe__action {
    opacity: 1;
  }
  .sw-swipe__content {
    position: relative;
    z-index: 1;
    padding: 14px;
    border-radius: 12px;
    background: #fff;
    /* 描边与销售开单卡片一致：灰底上靠边框区分卡片，不用阴影 */
    border: 1px solid #e3e7ee;
    transition: transform .2s ease;
    touch-action: pan-y;
  }
  .sw-swipe__content.is-dragging {
    transition: none;
  }
  .sw-card {
    position: relative;
  }
  .sw-card.is-disabled {
    opacity: .55;
  }
  /* 卡片固定四行：名称/规格单行省略，信息行保持整行宽度 */
  .sw-card ::v-deep .mpc-card {
    margin-bottom: 0;
    /* 外层 .sw-swipe__content 是唯一卡片：内层标准卡片重置为透明行 */
    background: transparent;
    border: 0;
    border-radius: 0;
  }
  .sw-card ::v-deep .mpc-card__name {
    flex-wrap: nowrap;
  }
  .sw-card ::v-deep .mpc-card__name-text,
  .sw-card ::v-deep .mpc-card__spec-value {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    word-break: normal;
  }
  /* 数量大于 0 时给名称与规格行右侧留出加减组件空间 */
  .sw-card.is-selected ::v-deep .mpc-card__name,
  .sw-card.is-selected ::v-deep .mpc-card__spec {
    padding-right: 62px;
  }
  /* 加减组件：下底边与卡片垂直中线对齐 */
  .sw-stepper {
    position: absolute;
    right: 12px;
    top: 50%;
    transform: translateY(-100%);
    z-index: 2;
  }
  /* 信息行：库存 / 采购价 / 供货商 */
  .sw-meta {
    display: flex;
    align-items: baseline;
    gap: 8px;
    width: 100%;
    min-width: 0;
    white-space: nowrap;
  }
  .sw-meta__kv {
    display: inline-flex;
    align-items: baseline;
    gap: 4px;
    flex: none;
  }
  .sw-meta__kv--grow {
    flex: 1;
    min-width: 0;
  }
  .sw-meta__label {
    font-size: 12px;
    color: #8a919f;
  }
  .sw-meta__value {
    font-size: 13px;
    font-weight: 600;
    color: #333;
  }
  .sw-meta__value.is-risk {
    color: #f5222d;
  }
  .sw-meta__value--ellipsis {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .sw-card__off {
    flex: none;
    font-size: 10px;
    font-weight: 500;
    color: #f5222d;
    background: #fff1f0;
    border: 1px solid #ffccc7;
    border-radius: 4px;
    padding: 1px 5px;
    white-space: nowrap;
  }
  .sw-state {
    padding: 60px 20px;
    text-align: center;
    color: #9aa1ad;
    font-size: 13px;
  }
</style>
