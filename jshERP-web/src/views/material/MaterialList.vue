<!-- by 7527189 2 0 -->
<template>
  <!-- ==================== 手机端布局（标准信息搜索页面） ==================== -->
  <mobile-search-page
    v-if="isNarrowScreen"
    bare
    title="商品信息"
    @back="$router.back()">
      <template #actions>
        <mobile-header-actions :actions="mobileHeaderActions" />
      </template>

    <!-- 商品浏览框架：与添加商品页同一个模块，搜索胶囊 / 左栏导航 / 常用规格 / 商品流全部一致 -->
    <mobile-goods-browse
      ref="mobileFeed"
      v-model="mobileSearchKeyword"
      feed-key="material_list"
      :url="url.list"
      :query="queryParam"
      :recent="mobileRecentConfig"
      :reset-key="mobileFeedResetKey"
      :auto-scan-close="false"
      :show-filter="true"
      :filter-visible.sync="filterDrawerVisible"
      :filter-groups="mobileFilterGroups"
      selectable
      show-print
      :swipe-edit="canMobileEdit"
      :selected-keys="feedPickedKeys"
      empty-text="暂无商品"
      @scan-result="onProductScanResult"
      @camera="ocrVisible = true"
      @item-click="toggleFeedPick"
      @error="$message.warning($event)"
      @filter-change="onMobileFilterChange"
      @filter-clear="resetMobileFilter"
      @print="handleFeedPrint"
      @edit="handleFeedEdit"
      @detail="handleFeedDetail"
      @select="toggleFeedPick">

      <!-- 条件筛选：商品类别（业务筛选项，统一放在框架筛选面板内） -->
      <template #filter-extra>
        <div class="msearch-filter__field">
          <span class="msearch-filter__field-label">商品类别</span>
          <a-tree-select style="width:100%" :dropdownStyle="{maxHeight:'200px',overflow:'auto'}" allow-clear
            :treeData="categoryTree" v-model="queryParam.categoryId" placeholder="请选择类别"
            @change="onMobileCategoryChange">
          </a-tree-select>
        </div>
      </template>

      <!-- 浮层：弹窗 -->
      <template #overlay>
        <material-modal ref="modalForm" @ok="modalFormOk"></material-modal>
        <import-file-modal ref="modalImportForm" @ok="modalFormOk"></import-file-modal>
        <label-print-modal ref="labelPrintModal" @edit="handleEditLabel"></label-print-modal>
        <label-edit-modal-page ref="labelEditor" />
        <ocr-recognize-modal
          :visible="ocrVisible"
          :extractOnly="true"
          @ok="onOcrOk"
          @cancel="ocrVisible = false"
        />
      </template>
    </mobile-goods-browse>
  </mobile-search-page>

  <!-- ==================== 电脑端布局（保持原样） ==================== -->
  <a-row v-else :gutter="24" class="material-list-page">
    <a-col :md="24">
      <a-card :style="cardStyle" :bordered="false">
        <!-- 查询区域 -->
        <div class="table-page-search-wrapper">
          <!-- 搜索区域 -->
          <a-form layout="inline" @keyup.enter.native="searchQuery">
            <a-row :gutter="24">
              <a-col :md="6" :sm="24">
                <a-form-item label="类别" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-tree-select style="width:100%" :dropdownStyle="{maxHeight:'200px',overflow:'auto'}" allow-clear
                   :treeData="categoryTree" v-model="queryParam.categoryId" placeholder="请选择类别">
                  </a-tree-select>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="关键词" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入条码、名称、助记码等查询" v-model="queryParam.materialParam"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="显示方式" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-radio-group v-model="displayMode" @change="onDisplayModeChange">
                    <a-radio-button value="spu">单类显示</a-radio-button>
                    <a-radio-button value="sku">单品显示</a-radio-button>
                  </a-radio-group>
                </a-form-item>
              </a-col>
              <span style="float: left;overflow: hidden;" class="table-page-search-submitButtons">
                <a-col :md="6" :sm="24">
                  <a-button type="primary" @click="searchQuery">查询</a-button>
                  <a-button style="margin-left: 8px" @click="searchReset">重置</a-button>
                  <a @click="handleToggleSearch" style="margin-left: 8px">
                    {{ toggleSearchStatus ? '收起' : '展开' }}
                    <a-icon :type="toggleSearchStatus ? 'up' : 'down'"/>
                  </a>
                </a-col>
              </span>
            </a-row>
            <template v-if="toggleSearchStatus">
              <a-row :gutter="24">
                <a-col :md="6" :sm="24">
                  <a-form-item label="品牌" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入品牌查询" v-model="queryParam.brand"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="制造商" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入制造商查询" v-model="queryParam.mfrs"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="助记码" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入助记码查询" v-model="queryParam.mnemonic"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="商品ID" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input-number style="width: 100%" placeholder="请输入商品ID查询" v-model="queryParam.id"></a-input-number>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp1" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp1 +'查询'" v-model="queryParam.otherField1"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp2" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp2 +'查询'" v-model="queryParam.otherField2"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp3" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp3 +'查询'" v-model="queryParam.otherField3"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp4" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp4 +'查询'" v-model="queryParam.otherField4"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp5" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp5 +'查询'" v-model="queryParam.otherField5"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp6" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp6 +'查询'" v-model="queryParam.otherField6"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item :label="queryTitle.mp7" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input :placeholder="'请输入'+ queryTitle.mp7 +'查询'" v-model="queryParam.otherField7"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="状态" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-select placeholder="请选择状态" v-model="queryParam.enabled">
                      <a-select-option value="1">启用</a-select-option>
                      <a-select-option value="0">禁用</a-select-option>
                    </a-select>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="序列号" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-select placeholder="有无序列号" v-model="queryParam.enableSerialNumber">
                      <a-select-option value="1">有</a-select-option>
                      <a-select-option value="0">无</a-select-option>
                    </a-select>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="批号" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-select placeholder="有无批号" v-model="queryParam.enableBatchNumber">
                      <a-select-option value="1">有</a-select-option>
                      <a-select-option value="0">无</a-select-option>
                    </a-select>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="仓库" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input style="width: 100%" placeholder="请输入仓库查询" v-model="queryParam.position"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="基础重量" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input-number style="width: 100%" placeholder="请输入基础重量查询" v-model="queryParam.weight"></a-input-number>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="备注" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入备注查询" v-model="queryParam.remark"></a-input>
                  </a-form-item>
                </a-col>
              </a-row>
            </template>
          </a-form>
        </div>
        <!-- 操作按钮区域 -->
        <div class="table-operator"  style="margin-top: 5px">
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleAdd" type="primary" icon="plus">新增</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleAddCombo" icon="appstore">新增套餐</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchDel" icon="delete">删除</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(true)" icon="check-square">启用</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(false)" icon="close-square">禁用</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleImportXls()" icon="import">导入</a-button>
          <a-button v-if="btnEnableList.indexOf(3)>-1" @click="handleExportXls('商品信息')" icon="download">导出</a-button>
        </div>
        <!-- table区域-begin -->
        <div>
          <material-table
            ref="table"
            bordered
            draggable
            row-key="skuRowKey"
            table-key="material_list"
            storage-key="columns_material"
            :dimension="displayMode"
            :actions="rowActions"
            :data-source="tableRows"
            :pagination="ipagination"
            :scroll="scroll"
            :loading="loading"
            :row-selection="{selectedRowKeys: selectedRowKeys, onChange: onSelectChange, columnWidth:'40px'}"
            @change="handleTableChange">
          </material-table>
        </div>
        <!-- table区域-end -->
        <!-- 表单区域 -->
        <material-modal ref="modalForm" @ok="modalFormOk"></material-modal>
        <import-file-modal ref="modalImportForm" @ok="modalFormOk"></import-file-modal>
        <label-print-modal ref="labelPrintModal" @edit="handleEditLabel"></label-print-modal>
      </a-card>
    </a-col>
  </a-row>
</template>
<script>
  import MaterialModal from './modules/MaterialModal'
  import ImportFileModal from '@/components/tools/ImportFileModal'
  import LabelEditModalPage from './modules/LabelEditModalPage'
  import { LabelPrintModal } from '@/views/material/labelPrint'
  import OcrRecognizeModal from './modules/OcrRecognizeModal'
  import { queryMaterialCategoryTreeList } from '@/api/api'
  import { postAction, deleteAction } from '@/api/manage'
  import { getMpListShort } from '@/utils/util'
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'
  import MaterialTable from '@/components/material/MaterialTable'
  import MobileGoodsBrowse from '@/components/mobile/MobileGoodsBrowse'
  import { toGoodsFeedItem } from '@/components/mobile/goodsFeedItem'
  import MobileSearchPage from '@/components/mobile/MobileSearchPage'
  import MobileHeaderActions from '@/components/mobile/MobileHeaderActions'
  import { getSpecValueMerged } from '@/views/material/utils/materialDisplay'
  import { searchContentByCode } from '@/services/search/contentSearch'
  import { buildSearchCandidates, parseProductText, classifyCode } from '@/views/material/utils/productTextScan'
  import Vue from 'vue'

  export default {
    name: "MaterialList",
    mixins:[JeecgListMixin],
    components: {
      MaterialModal,
      ImportFileModal,
      LabelEditModalPage,
      LabelPrintModal,
      OcrRecognizeModal,
      MaterialTable,
      MobileGoodsBrowse,
      MobileSearchPage,
      MobileHeaderActions
    },
    data () {
      return {
        /** 是否是窄屏（<=768px），避免与 mixin 的 isMobile() 方法重名 */
        isNarrowScreen: window.innerWidth <= 768,
        categoryTree:[],
        mPropertyListShort: '',
        selectedMaterialIds: [], // 选中行对应的商品ID（去重）
        // 显示方式：spu=单类显示（每个商品一行），sku=单品显示（每个SKU一行）
        displayMode: 'sku',
        model: {},
        labelCol: {
          span: 5
        },
        wrapperCol: {
          span: 18,
          offset: 1
        },
        queryTitle: {
          mp1: '自定义1',
          mp2: '自定义2',
          mp3: '自定义3',
          mp4: '自定义4',
          mp5: '自定义5',
          mp6: '自定义6',
          mp7: '自定义7'
        },
        // 查询条件
        queryParam: {
          categoryId: undefined,
          materialParam:'',
          standard:'',
          model:'',
          color:'',
          brand:'',
          mfrs:'',
          mnemonic:'',
          id: undefined,
          otherField1:'',
          otherField2:'',
          otherField3:'',
          otherField4:'',
          otherField5:'',
          otherField6:'',
          otherField7:'',
          weight:'',
          expiryNum:'',
          enabled: undefined,
          enableSerialNumber: undefined,
          enableBatchNumber: undefined,
          position: '',
          remark:'',
          mpList: getMpListShort(Vue.ls.get('materialPropertyList'))  //扩展属性
        },
        urlPath: '/material/material',
        ipagination:{
          pageSizeOptions: ['10', '20', '30', '50', '100', '200']
        },
        url: {
          list: "/material/listSku",
          delete: "/material/delete",
          deleteBatch: "/material/deleteBatch",
          importExcelUrl: "/material/importExcel",
          exportXlsUrl: "/material/exportExcel",
          batchSetStatusUrl: "/material/batchSetStatus",
          batchSetMaterialCurrentStockUrl: "/material/batchSetMaterialCurrentStock",
          batchSetMaterialCurrentUnitPriceUrl: "/material/batchSetMaterialCurrentUnitPrice",
        },

        // ============ 手机端专属数据 ============
        /** 条件筛选抽屉是否可见 */
        filterDrawerVisible: false,
        /** 底边栏搜索框内的关键词（手机端用，实时同步到 queryParam.materialParam） */
        mobileSearchKeyword: '',
        /** 手机端多选的商品ID数组（去重后） */
        mobileSelectedMaterialIds: [],
        /** 手机端卡片勾选项 [{ key, id }]，key 为瀑布流卡片唯一键 */
        mobileSelectedItems: [],
        /** 瀑布流重置信号：搜索/筛选/显示方式/增删改后 +1 触发重新加载 */
        mobileFeedResetKey: 0,
        /** OCR 文字提取弹层 */
        ocrVisible: false,
      }
    },
    created() {
      this.model = Object.assign({}, {});
      this.loadTreeData()
    },
    mounted() {
      this.isNarrowScreen = window.innerWidth <= 768
      this._onResize = () => {
        this.isNarrowScreen = window.innerWidth <= 768
      }
      window.addEventListener('resize', this._onResize)
    },
    // keep-alive 返回列表：若中途新增/修改过商品，重置瀑布流拉取最新数据；否则保持原位置秒开
    activated() {
      if (sessionStorage.getItem('materialListDirty') === '1') {
        sessionStorage.removeItem('materialListDirty')
        if (this.isNarrowScreen) this.bumpMobileFeed()
      }
    },
    beforeDestroy() {
      window.removeEventListener('resize', this._onResize)
      this.closeScanner()
    },
    computed: {
      importExcelUrl: function () {
        return `${window._CONFIG['domianURL']}${this.url.importExcelUrl}`;
      },
      // 操作列按钮（是否显示由按钮权限控制）
      rowActions() {
        const canEdit = this.btnEnableList.indexOf(1) > -1
        return [
          { title: '编辑', icon: 'edit', click: record => this.handleEdit(record) },
          { title: '打印标签', icon: 'printer', click: record => this.handlePrintSkuLabel(record) }
        ]
      },
      // 手机端顶栏图标按钮（与会员信息页共用 MobileHeaderActions 组件）
      mobileHeaderActions() {
        const can = this.btnEnableList
        return [
          { key: 'add', icon: 'plus', title: '新增', primary: true, visible: can.indexOf(1) > -1, click: this.handleMobileAdd },
          { key: 'combo', icon: 'appstore', title: '套餐', visible: can.indexOf(1) > -1, click: this.handleMobileCombo },
          { key: 'delete', icon: 'delete', title: '删除', visible: can.indexOf(1) > -1, click: this.mobileBatchDel },
          { key: 'enable', icon: 'check-square', title: '启用', visible: can.indexOf(1) > -1, click: () => this.mobileBatchSetStatus(true) },
          { key: 'disable', icon: 'close-square', title: '禁用', visible: can.indexOf(1) > -1, click: () => this.mobileBatchSetStatus(false) },
          { key: 'import', icon: 'import', title: '导入', visible: can.indexOf(1) > -1, click: () => this.handleImportXls() },
          { key: 'export', icon: 'download', title: '导出', visible: can.indexOf(3) > -1, click: () => this.handleExportXls('商品信息') }
        ]
      },
      // SKU维度行数据：为每个SKU行生成唯一key
      tableRows() {
        return (this.dataSource || []).map(function(row) {
          return Object.assign({}, row, {
            skuRowKey: row.id + '_' + (row.meId != null ? row.meId : 0)
          })
        })
      },
      /** 手机端卡片已勾选的唯一键 */
      feedPickedKeys() {
        return this.mobileSelectedItems.map(sel => sel.key)
      },
      /** 最近常选配置：与添加商品页一致（近一周高频商品置顶到左栏「最近常选」） */
      mobileRecentConfig() {
        return { days: 7, limit: 20, requireRaw: true }
      },
      /** 手机端是否可编辑商品（由按钮权限控制） */
      canMobileEdit() {
        return this.btnEnableList.indexOf(1) > -1
      },
      /** 手机端统一筛选面板：显示方式 + 状态（商品类别在 filter-extra 插槽） */
      mobileFilterGroups() {
        return [
          {
            key: 'display',
            label: '显示方式',
            value: this.displayMode,
            options: [
              { text: '单类', value: 'spu' },
              { text: '单品', value: 'sku' }
            ]
          },
          {
            key: 'enabled',
            label: '状态',
            value: this.queryParam.enabled,
            options: [
              { text: '全部', value: '' },
              { text: '启用', value: '1' },
              { text: '禁用', value: '0' }
            ]
          }
        ]
      }
    },
    methods: {
      // ============ 通用方法（电脑端） ============
      // 选中行：转为商品ID（同一商品多个SKU行时去重）
      onSelectChange(selectedRowKeys, selectionRows) {
        this.selectedRowKeys = selectedRowKeys
        this.selectionRows = selectionRows
        var ids = []
        for (var i = 0; i < selectionRows.length; i++) {
          if (ids.indexOf(selectionRows[i].id) === -1) {
            ids.push(selectionRows[i].id)
          }
        }
        this.selectedMaterialIds = ids
      },
      // 批量操作时使用去重后的商品ID
      runBatchWithMaterialIds(methodName, arg) {
        var originKeys = this.selectedRowKeys
        this.selectedRowKeys = this.selectedMaterialIds.slice()
        try {
          JeecgListMixin.methods[methodName].call(this, arg)
        } finally {
          this.selectedRowKeys = originKeys
        }
      },
      batchDel() {
        this.runBatchWithMaterialIds('batchDel')
      },
      batchSetStatus(status) {
        this.runBatchWithMaterialIds('batchSetStatus', status)
      },
      // 规格值合并（打印标签用），统一取自公共展示工具
      getSpecValueMerged,
      // 打印当前SKU行标签
      handlePrintSkuLabel(record) {
        var sku = {
          specValuesText: this.getSpecValueMerged(record),
          skuCode: record.skuCode,
          purchaseDecimal: record.purchaseDecimal,
          commodityDecimal: record.commodityDecimal,
          wholesaleDecimal: record.wholesaleDecimal,
          lowDecimal: record.lowDecimal,
          currentStock: record.stock
        }
        this.handlePrintLabel(record, sku)
      },
      loadTreeData(){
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
      handleAdd: function () {
        this.$refs.modalForm.action = "add";
        this.$refs.modalForm.add();
        this.$refs.modalForm.title = "新增";
        this.$refs.modalForm.disableSubmit = false;
      },
      // 手机端新增：进入「人工添加商品」子页面（不再经过新增入口页）
      handleMobileAdd: function () {
        sessionStorage.removeItem('materialEditRecord')
        sessionStorage.removeItem('materialEditFrom')
        this.$router.push('/material/material_add')
      },
      // 新增套餐：商品信息下的子页面
      handleMobileCombo: function () {
        this.$router.push('/material/combo_add')
      },
      handleAddCombo: function () {
        this.$router.push('/material/combo_add')
      },
      handleEdit: function (record) {
        // 手机端：跳转到商品编辑页，加载当前商品及其所有SKU
        sessionStorage.setItem('materialEditRecord', JSON.stringify(record))
        // 记录来源页面，编辑页返回按钮可回到商品列表
        sessionStorage.setItem('materialEditFrom', this.$route.fullPath)
        this.$router.push('/material/edit')
      },
      // 打印SKU标签：先按模板实际尺寸预览，预览内可选择「打印」或「编辑」
      handlePrintLabel(record, sku) {
        if (!sku) {
          this.$message.warning('SKU信息缺失，无法打印')
          return
        }
        this.$refs.labelPrintModal.open(record, sku)
      },
      // 预览弹层点「编辑」：统一走标准复用编辑页（电脑端与手机端一致）
      handleEditLabel({ record, sku, templateId, editorData, template }) {
        this.$refs.labelEditor.open({
          type: 'label',
          businessType: 'product',
          provider: 'product.label',
          templateId: templateId || null,
          record: record || {},
          sku: sku || {},
          editorData: editorData || null,
          template: template || null
        })
      },
      handleImportXls() {
        let importExcelUrl = this.url.importExcelUrl
        let templateUrl = '/doc/goods_template.xls'
        let templateName = '商品Excel模板[下载]'
        this.$refs.modalImportForm.initModal(importExcelUrl, templateUrl, templateName);
        this.$refs.modalImportForm.title = "商品导入";
      },
      // 显示方式切换：spu=单类显示（/material/list），sku=单品显示（/material/listSku）
      onDisplayModeChange() {
        this.url.list = this.displayMode === 'spu' ? '/material/list' : '/material/listSku'
        if (this.isNarrowScreen) { this.bumpMobileFeed() } else { this.loadData(1) }
      },
      searchReset() {
        this.queryParam = {
          mpList: getMpListShort(Vue.ls.get('materialPropertyList'))  //扩展属性
        }
        if (this.isNarrowScreen) { this.bumpMobileFeed() } else { this.loadData(1) }
      },

      // ============ 手机端专属方法 ============
      /** 卡片打印标签 */
      handleFeedPrint(item) {
        if (item && item.raw) this.handlePrintSkuLabel(item.raw)
      },
      /** 卡片左滑点详情：查看商品完整信息（打开商品页默认位置） */
      handleFeedDetail(item) {
        if (!item || !item.raw) return
        sessionStorage.removeItem('materialEditPrice')
        this.handleEdit(item.raw)
      },
      /** 卡片左滑点编辑：进入商品编辑页并直接打开价格设置页 */
      handleFeedEdit(item) {
        if (!item || !item.raw) return
        sessionStorage.setItem('materialEditPrice', '1')
        this.handleEdit(item.raw)
      },
      /** 查询条件/数据变化后重置商品流（回到顶部重新加载第 1 页） */
      bumpMobileFeed() {
        this.clearMobileSelection()
        this.mobileFeedResetKey += 1
      },
      /** 卡片勾选切换：同商品多 SKU 时按商品ID去重 */
      toggleFeedPick(item) {
        const idx = this.mobileSelectedItems.findIndex(sel => sel.key === item._key)
        if (idx > -1) {
          this.mobileSelectedItems.splice(idx, 1)
        } else {
          this.mobileSelectedItems.push({ key: item._key, id: item.raw ? item.raw.id : item.id })
        }
        const ids = []
        this.mobileSelectedItems.forEach(sel => {
          if (ids.indexOf(sel.id) === -1) ids.push(sel.id)
        })
        this.mobileSelectedMaterialIds = ids
      },
      /** 手机端错误提示：后端 data 可能是对象 message，也可能是字符串 */
      getMobileErrMsg(res, fallback) {
        var data = res && res.data
        if (data && data.message) return data.message
        if (typeof data === 'string' && data) return data
        return fallback
      },
      /** 手机端批量删除 */
      mobileBatchDel() {
        if (this.mobileSelectedMaterialIds.length <= 0) {
          this.$message.warning('请先勾选要删除的商品！')
          return
        }
        let ids = this.mobileSelectedMaterialIds.join(',')
        let that = this
        this.$confirm({
          title: "确认操作",
          content: `确定删除选中的 ${this.mobileSelectedMaterialIds.length} 个商品？`,
          onOk() {
            that.loading = true
            // 后端 /material/deleteBatch 为 DELETE + @RequestParam，需用 deleteAction
            deleteAction(that.url.deleteBatch, { ids }).then((res) => {
              if (res.code === 200) {
                that.$message.info('删除成功！')
                if (that.isNarrowScreen) { that.bumpMobileFeed() } else { that.loadData() }
                that.clearMobileSelection()
              } else {
                that.$message.warning(that.getMobileErrMsg(res, '删除失败'))
              }
            }).finally(() => { that.loading = false })
          }
        })
      },
      /** 手机端批量启/禁用 */
      mobileBatchSetStatus(status) {
        if (this.mobileSelectedMaterialIds.length <= 0) {
          this.$message.warning('请先勾选商品！')
          return
        }
        let ids = this.mobileSelectedMaterialIds.join(',')
        let that = this
        this.$confirm({
          title: "确认操作",
          content: `确定${status ? '启用' : '禁用'}选中的 ${this.mobileSelectedMaterialIds.length} 个商品？`,
          onOk() {
            that.loading = true
            postAction(that.url.batchSetStatusUrl, { ids, status }).then((res) => {
              if (res.code === 200) {
                that.$message.info((status ? '启用' : '禁用') + '成功！')
                if (that.isNarrowScreen) { that.bumpMobileFeed() } else { that.loadData() }
                that.clearMobileSelection()
              } else {
                that.$message.warning(res.data && res.data.message ? res.data.message : '操作失败')
              }
            }).finally(() => { that.loading = false })
          }
        })
      },
      /** 清空手机端选中 */
      clearMobileSelection() {
        this.mobileSelectedMaterialIds = []
        this.mobileSelectedItems = []
      },
      /** 标准扫码页识别结果：条码精确查询；文字按「条码→品名→品类」级联查询，命中回列表展示 */
      onProductScanResult(payload) {
        var text = ((payload && payload.text) || '').trim()
        if (!text) return
        var that = this
        if (payload.type === 'barcode') {
          this.searchExactCode(text).then(function(result) {
            if (!result) {
              that.stayOnScanPage('未找到对应商品，请继续扫描')
              return
            }
            that.applyExactCodeResult(text, result)
          })
          return
        }
        // 文字识别：单行按品名；多行先解析再级联
        var lines = text.split(/\r?\n/).map(function(line) { return line.trim() }).filter(Boolean)
        if (lines.length <= 1) {
          this.runCascadeCandidates(buildSearchCandidates(text, null))
          return
        }
        parseProductText(text).then(function(res) {
          var parsed = (res && res.code === 200 && res.data) || {}
          that.runCascadeCandidates(buildSearchCandidates(text, parsed))
        }).catch(function() {
          that.stayOnScanPage('文字解析失败，请重新扫描')
        })
      },
      /** 按候选字段顺序级联查询，前一个字段命中即停止 */
      runCascadeCandidates(candidates) {
        if (!candidates || candidates.length === 0) {
          this.stayOnScanPage('未识别到有效商品信息，请重新扫描')
          return
        }
        var that = this
        var index = 0
        var next = function() {
          if (index >= candidates.length) {
            that.stayOnScanPage('未找到对应商品，请继续扫描')
            return
          }
          var candidate = candidates[index++]
          if (candidate.field === 'barCode') {
            that.searchExactCode(candidate.value).then(function(result) {
              if (result) {
                that.applyExactCodeResult(candidate.value, result)
              } else {
                next()
              }
            })
          } else if (candidate.field === 'name') {
            that.searchByKeyword(candidate.value).then(function(hit) {
              if (hit) {
                that.closeScanPage()
              } else {
                next()
              }
            })
          } else if (candidate.field === 'category') {
            var node = that.findCategoryNodeByName(candidate.value)
            if (!node) {
              next()
              return
            }
            that.searchByCategory(node.value).then(function(hit) {
              if (hit) {
                that.closeScanPage()
              } else {
                next()
              }
            })
          } else {
            next()
          }
        }
        next()
      },
      /** 精确码查询：条码 / SKU码 / SPU商品码 */
      searchExactCode(content) {
        return searchContentByCode({
          content: content,
          mpList: this.queryParam.mpList
        }).then(function(result) {
          if (result && result.success && result.rows && result.rows.length > 0) {
            return result
          }
          return null
        }).catch(function() {
          return null
        })
      },
      /** 精确码命中后回到商品信息页：普通码走列表查询，SPU 商品码直接展示精确结果 */
      applyExactCodeResult(content, result) {
        var that = this
        this.mobileSearchKeyword = content
        if (classifyCode(content) === 'spu') {
          this.showExactRows(result.rows)
          this.closeScanPage()
          return
        }
        this.queryParam.materialParam = content
        this.loadData(1).then(function() {
          if (!that.dataSource || that.dataSource.length === 0) {
            that.showExactRows(result.rows)
          } else if (that.isNarrowScreen) {
            that.bumpMobileFeed()
          }
          that.closeScanPage()
        }).catch(function() {
          that.showExactRows(result.rows)
          that.closeScanPage()
        })
      },
      /** 列表接口不覆盖 m.code 时，用精确返回行直接填充列表 */
      showExactRows(rows) {
        var list = (rows || []).map(function(row) {
          return Object.assign({}, row, {
            mBarCode: row.mBarCode || row.barCode || row.mBar_code || '',
            sku: getSpecValueMerged(row) || row.sku || '',
            currentStock: row.currentStock != null ? row.currentStock : row.stock
          })
        })
        if (this.isNarrowScreen) {
          // 手机端直接替换商品流数据，接口查不到时也能展示精确结果
          if (this.$refs.mobileFeed) {
            this.$refs.mobileFeed.replaceItems(list.map(toGoodsFeedItem))
          }
          return
        }
        this.dataSource = list
        this.ipagination.total = list.length
      },
      /** 品名模糊查询（沿用底边栏搜索的查询条件） */
      searchByKeyword(keyword) {
        var that = this
        this.mobileSearchKeyword = keyword
        this.queryParam.materialParam = keyword
        return this.loadData(1).then(function() {
          var hit = (that.dataSource || []).length > 0
          if (hit && that.isNarrowScreen) that.bumpMobileFeed()
          return hit
        }).catch(function() {
          return false
        })
      },
      /** 按商品分类查询 */
      searchByCategory(categoryId) {
        var that = this
        this.mobileSearchKeyword = ''
        this.queryParam.materialParam = ''
        this.queryParam.categoryId = categoryId
        return this.loadData(1).then(function() {
          var hit = (that.dataSource || []).length > 0
          if (hit && that.isNarrowScreen) that.bumpMobileFeed()
          return hit
        }).catch(function() {
          return false
        })
      },
      /** 在分类树中按名称查找节点（优先精确，其次包含） */
      findCategoryNodeByName(keyword) {
        var target = String(keyword || '').trim().toLowerCase()
        if (!target) return null
        var exact = null
        var contains = null
        var walk = function(nodes) {
          for (var i = 0; i < nodes.length; i++) {
            var node = nodes[i]
            var title = String(node.title || node.name || '').trim().toLowerCase()
            var value = node.value != null ? node.value : node.id
            if (value != null && title === target && !exact) {
              exact = { value: value }
            }
            if (value != null && !contains && title.indexOf(target) > -1) {
              contains = { value: value }
            }
            if (node.children && node.children.length) {
              walk(node.children)
            }
            if (exact) return
          }
        }
        walk(this.categoryTree || [])
        return exact || contains
      },
      /** 未命中时停留在标准扫码页并提示 */
      stayOnScanPage(message) {
        if (this.$refs.mobileFeed && this.$refs.mobileFeed.setScanTip) {
          this.$refs.mobileFeed.setScanTip(message, true)
        }
      },
      /** 关闭标准扫码页 */
      closeScanPage() {
        if (this.$refs.mobileFeed && this.$refs.mobileFeed.closeScanPage) {
          this.$refs.mobileFeed.closeScanPage()
        }
      },
      /** OCR 文字提取完成：把识别到的文字填入搜索框并自动搜索 */
      onOcrOk(res) {
        this.ocrVisible = false
        var text = (res && res.rawText || '').trim()
        if (!text) {
          this.$message.warning('未识别到有效文字')
          return
        }
        this.mobileSearchKeyword = text
        this.queryParam.materialParam = text
        if (this.isNarrowScreen) { this.bumpMobileFeed() } else { this.loadData(1) }
      },
      /** 统一筛选面板标签点击：立即应用并刷新商品流 */
      onMobileFilterChange(key, opt) {
        if (key === 'display') {
          if (this.displayMode === opt.value) return
          this.displayMode = opt.value
          this.onDisplayModeChange()
        } else if (key === 'enabled') {
          this.queryParam.enabled = opt.value === '' ? undefined : opt.value
          this.bumpMobileFeed()
        }
      },
      /** 商品类别变化：立即刷新商品流 */
      onMobileCategoryChange() {
        this.bumpMobileFeed()
      },
      /** 全部关闭：清空筛选条件并关闭面板 */
      resetMobileFilter() {
        this.filterDrawerVisible = false
        this.displayMode = 'sku'
        this.url.list = '/material/listSku'
        this.queryParam.categoryId = undefined
        this.queryParam.enabled = undefined
        this.bumpMobileFeed()
      },
    }
  }
</script>
<style scoped>
  @import '~@assets/less/common.less'
</style>
<style>
  /* ==================== 手机端布局 ==================== */
  /* 顶栏右侧操作按钮：统一由 MobileHeaderActions 组件提供样式 */

  /* ==================== 主表 ==================== */
  .ant-table-thead > tr > th,
  .ant-table-header > table > .ant-table-thead > tr > th {
    background: #F7F9FC !important;
    color: #1D2129 !important;
    font-size: 14px !important;
    font-weight: 500 !important;
    padding: 9px 16px !important;
    border-bottom: 0 none !important;
  }
  .ant-table-tbody > tr.ant-table-expanded-row > td {
    padding: 0 !important;
    background: #FAFBFD !important;
    border-bottom: 1px solid #F0F2F5 !important;
  }
</style>
