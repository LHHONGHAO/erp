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

    <!-- 已选件数：点击采购后累加 -->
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
          class="sw-card"
          :class="{ 'is-disabled': isMobileDisabled(item) }">
          <!-- 上方商品信息：标准商品卡片（图片、名称、规格均由组件统一提取） -->
          <mobile-product-card :card="item.card">
            <template #nameExtra>
              <span v-if="isMobileDisabled(item)" class="sw-card__off">已停用</span>
            </template>
          </mobile-product-card>
          <div class="sw-card__stock-row">
            <div class="sw-card__stock">
              <span class="sw-card__stock-label">当前库存</span>
              <b class="sw-card__stock-value">{{ formatNumber(item.currentNumber) }}</b>
              <small v-if="item.materialUnit">{{ item.materialUnit }}</small>
            </div>
            <div class="sw-card__actions">
              <button
                class="sw-btn sw-btn--disable"
                :class="{ 'is-active': isMobileDisabled(item) }"
                @click.stop="toggleMobileDisabled(item)">停用</button>
              <button
                class="sw-btn sw-btn--buy"
                :disabled="buyingKey === item._key"
                @click.stop="onMobileBuy(item)">{{ buyingKey === item._key ? '已加入' : '采购' }}</button>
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
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'
  import OcrRecognizeModal from '@/views/material/modules/OcrRecognizeModal'
  import { savePurchaseApplyPrefill } from '@/components/mobile/bill/utils/billPrefill'
  import Vue from 'vue'
  export default {
    name: "StockWarningReport",
    mixins:[JeecgListMixin],
    components: {
      JEllipsis,
      MobileSearchPage,
      MobileHeaderActions,
      MobileProductCard,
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
        // 手机端已选商品（点击「采购」加入，点击「已选」带入请购单）
        mobileSelectedItems: [],
        buyingKey: '',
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
      /** 采购：加入已选商品；停用商品拦截 */
      onMobileBuy (item) {
        if (this.isMobileDisabled(item)) {
          this.$message.warning('商品已停用，无法采购')
          return
        }
        var key = this.mobileGoodsKey(item)
        var target = this.mobileSelectedItems.find(function (row) {
          return row._selectKey === key
        })
        if (target) {
          // 重复点击同一商品：数量累加
          target.operNumber = (target.operNumber - 0) + 1
        } else {
          this.mobileSelectedItems.push(this.buildPurchaseGoods(item))
        }
        this.buyingKey = item._key
        var that = this
        setTimeout(function () {
          if (that.buyingKey === item._key) that.buyingKey = ''
        }, 900)
        this.$message.success('已加入请购单 1 件')
      },
      /** 已选：携带已选商品打开请购单并回填 */
      onMobileSelectedClick () {
        if (!this.mobileSelectedItems.length) {
          this.$message.info('请先点击采购加入商品')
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
    background: #f2f4f7;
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
    background: #f2f4f7;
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
  /* 商品卡片 */
  .sw-card {
    background: #fff;
    border-radius: 12px;
    padding: 14px;
    margin-bottom: 12px;
    box-shadow: 0 2px 10px rgba(31, 58, 147, .05);
    transition: opacity .15s ease;
  }
  .sw-card.is-disabled {
    opacity: .55;
  }
  .sw-card__head {
    display: flex;
    gap: 10px;
    align-items: flex-start;
  }
  .sw-card__thumb {
    flex: none;
    width: 56px;
    height: 56px;
    border-radius: 10px;
    overflow: hidden;
    background: linear-gradient(135deg, #eef3fb, #e2ebf8);
    color: #9db4d6;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .sw-card__thumb img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: center top;
  }
  .sw-card.is-disabled .sw-card__thumb {
    filter: grayscale(1);
  }
  .sw-card__thumb-icon {
    font-size: 22px;
  }
  .sw-card__main {
    flex: 1;
    min-width: 0;
  }
  .sw-card__name-row {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }
  .sw-card__name {
    font-size: 15px;
    font-weight: 600;
    color: #1f2329;
    line-height: 1.35;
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
  .sw-card__spec {
    margin-top: 4px;
    font-size: 12px;
    color: #8a919f;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .sw-card__code {
    margin-top: 4px;
    font-size: 11px;
    color: #b0b6c0;
    font-variant-numeric: tabular-nums;
  }
  .sw-card__stock-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #eef1f5;
  }
  .sw-card__stock {
    display: flex;
    align-items: baseline;
    gap: 8px;
    min-width: 0;
  }
  .sw-card__stock-label {
    font-size: 12px;
    color: #8a919f;
  }
  .sw-card__stock-value {
    font-size: 22px;
    font-weight: 700;
    color: #f5222d;
    line-height: 1;
    font-variant-numeric: tabular-nums;
  }
  .sw-card__stock small {
    font-size: 11px;
    color: #8a919f;
  }
  .sw-card__actions {
    display: flex;
    gap: 8px;
    flex: none;
  }
  .sw-btn {
    height: 30px;
    padding: 0 14px;
    border-radius: 6px;
    border: 0;
    font-size: 12px;
    font-weight: 500;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
  }
  .sw-btn--disable {
    background: #fff;
    border: 1px solid #e5e8ee;
    color: #595f6b;
  }
  .sw-btn--disable:active {
    background: #f5f7fa;
  }
  .sw-btn--disable.is-active {
    background: #fff1f0;
    border-color: #ffa39e;
    color: #f5222d;
  }
  .sw-btn--buy {
    background: #1890ff;
    color: #fff;
  }
  .sw-btn--buy:active {
    background: #096dd9;
  }
  .sw-btn--buy:disabled {
    background: #c8d6e8;
    color: #fff;
    cursor: not-allowed;
  }
  .sw-state {
    padding: 60px 20px;
    text-align: center;
    color: #9aa1ad;
    font-size: 13px;
  }
</style>
