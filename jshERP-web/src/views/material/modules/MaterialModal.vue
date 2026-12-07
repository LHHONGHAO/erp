<template>
  <component
    :is="inline ? 'div' : 'JModal'"
    v-bind="inline ? { id: prefixNo } : modalProps"
    :class="inline ? 'mm-inline-form' : ''"
    @input.capture="markDirty"
    @change.capture="markDirty"
    @cancel="handleCancel"
    :style="inline ? '' : modalStyle">
    <template v-if="!inline" slot="footer">
      <a-button key="back" @click="handleCancel">取消</a-button>
      <a-button type="primary" v-if="showOkFlag" :loading="confirmLoading" @click="handleOk">保存（Ctrl+S）</a-button>
    </template>
    <a-spin v-show="!directPriceEdit" :spinning="confirmLoading">
      <a-form :form="form">
        <a-tabs v-model:activeKey="activeKey" size="small" :class="{ 'mm-tabs-mobile': isMobileView }">
          <a-tab-pane key="1" tab="基本信息" id="materialHeadModal" forceRender>
            <!-- 手机端：顶部三个页签动态条，按页显示标题 -->
            <div v-if="isMobileView && !isInlineMobile" class="mm-page-tabs">
              <div v-for="(t, i) in mobilePageTitles" :key="i" class="mm-page-tab" :class="{ active: mobilePageIndex === i }" @click="goMobilePage(i)">
                <span class="mm-page-tab-text">{{ t }}</span>
                <span class="mm-page-tab-bar"></span>
              </div>
            </div>
            <!-- 手机端：编辑页内联时三页纵向堆叠；新增时三页横向滑动切换 -->
            <div class="mm-pages" :class="{ 'is-mobile': isMobileView, 'is-stack': isInlineMobile }" ref="mmPages" @scroll="onPagesScroll">
            <!-- 第 1 页：基本信息 -->
            <div class="mm-page">
            <div v-if="isInlineMobile" class="mm-section-title">基础信息</div>
            <div style="margin-bottom: 8px; text-align: right;">
              <a-button size="small" icon="setting" @click="openPropertyConfig">属性设置</a-button>
            </div>
            <template v-for="(row, rowIndex) in basePropertyRows">
              <a-row class="form-row" :gutter="24" :key="'row'+rowIndex">
                <a-col :md="formColSpan" :sm="24" v-for="prop in row" :key="prop.field">
                  <!-- 名称 -->
                  <a-form-item v-if="prop.field==='name'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'name', validatorRules.name ]" @change="handleNameChange" >
                      <a-icon slot="addonAfter" type="scan" style="cursor:pointer;color:#1890ff;" @click="openOcrModal" title="图片识别" />
                    </a-input>
                  </a-form-item>
                  <!-- 单位 -->
                  <a-form-item v-else-if="prop.field==='unit'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'unit', validatorRules.unit ]" />
                  </a-form-item>
                  <!-- 品牌 -->
                  <a-form-item v-else-if="prop.field==='brand'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'brand' ]" />
                  </a-form-item>
                  <!-- 助记码 -->
                  <a-form-item v-else-if="prop.field==='mnemonic'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'自动生成'+prop.anotherName" v-decorator.trim="[ 'mnemonic' ]" :readOnly="true" />
                  </a-form-item>
                  <!-- 类别 -->
                  <a-form-item v-else-if="prop.field==='categoryId'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-tree-select style="width:100%"
                                   :dropdownStyle="{maxHeight:'200px',overflow:'auto'}"
                                   allow-clear
                                   :treeData="categoryTreeFiltered"
                                   :treeDefaultExpandAll="true"
                                   :placeholder="'请选择'+prop.anotherName+'（须选二级类目，一级类目不可选）'"
                                   v-decorator="[ 'categoryId', validatorRules.categoryId ]"
                                   @change="handleCategoryChange">
                    </a-tree-select>
                  </a-form-item>
                  <!-- 填充物重量 -->
                  <a-form-item v-else-if="prop.field==='weight'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input-number style="width: 100%" :placeholder="'请输入'+prop.anotherName+'(kg)'" v-decorator.trim="[ 'weight' ]" />
                  </a-form-item>
                  <!-- 制造商 -->
                  <a-form-item v-else-if="prop.field==='mfrs'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'mfrs' ]" />
                  </a-form-item>
                  <!-- 扩展1 -->
                  <a-form-item v-else-if="prop.field==='otherField1'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField1' ]" />
                  </a-form-item>
                  <!-- 扩展2 -->
                  <a-form-item v-else-if="prop.field==='otherField2'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField2' ]" />
                  </a-form-item>
                  <!-- 扩展3 -->
                  <a-form-item v-else-if="prop.field==='otherField3'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField3' ]" />
                  </a-form-item>
                  <!-- 扩展4 -->
                  <a-form-item v-else-if="prop.field==='otherField4'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField4' ]" />
                  </a-form-item>
                  <!-- 扩展5 -->
                  <a-form-item v-else-if="prop.field==='otherField5'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField5' ]" />
                  </a-form-item>
                  <!-- 扩展6 -->
                  <a-form-item v-else-if="prop.field==='otherField6'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField6' ]" />
                  </a-form-item>
                  <!-- 扩展7 -->
                  <a-form-item v-else-if="prop.field==='otherField7'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'otherField7' ]" />
                  </a-form-item>
                  <!-- 面料 -->
                  <a-form-item v-else-if="prop.field==='fabric'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'fabric' ]" />
                  </a-form-item>
                  <!-- 安全类别 -->
                  <a-form-item v-else-if="prop.field==='safetyCategory'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'safetyCategory' ]" />
                  </a-form-item>
                  <!-- 执行标准 -->
                  <a-form-item v-else-if="prop.field==='executiveStandard'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'executiveStandard' ]" />
                  </a-form-item>
                  <!-- 等级 -->
                  <a-form-item v-else-if="prop.field==='grade'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'grade' ]" />
                  </a-form-item>
                  <!-- 检验 -->
                  <a-form-item v-else-if="prop.field==='inspection'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'inspection' ]" />
                  </a-form-item>
                  <!-- 填充物 -->
                  <a-form-item v-else-if="prop.field==='filler'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName" v-decorator.trim="[ 'filler' ]" />
                  </a-form-item>
                  <!-- 序列号 -->
                  <a-form-item v-else-if="prop.field==='enableSerialNumber'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-tooltip title="如果选择为有，则在采购入库单需要录入该商品的序列号">
                      <a-select :placeholder="'请选择'+prop.anotherName" v-decorator="[ 'enableSerialNumber' ]">
                        <a-select-option value="1">有</a-select-option>
                        <a-select-option value="0">无</a-select-option>
                      </a-select>
                    </a-tooltip>
                  </a-form-item>
                  <!-- 条码 -->
                  <a-form-item v-else-if="prop.field==='barCode'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input :placeholder="'请输入'+prop.anotherName+'（非必填）'" v-decorator="[ 'barCode' ]" :readOnly="true" />
                  </a-form-item>
                  <!-- 商品ID -->
                  <a-form-item v-else-if="prop.field==='id'" :labelCol="labelCol" :wrapperCol="wrapperCol" :label="prop.anotherName">
                    <a-input-number style="width: 100%" :placeholder="'自动生成'+prop.anotherName" v-decorator="[ 'id' ]" :disabled="true" />
                  </a-form-item>
                </a-col>
              </a-row>
            </template>
            </div>
            <!-- 第 2 页：商品信息（规格） -->
            <div class="mm-page">
            <!-- 类别字段：基本信息中未勾选「类别」时，仍保留隐藏字段以保证校验与回显 -->
            <a-form-item v-if="!categoryFieldVisible" style="display:none;">
              <a-input v-decorator="[ 'categoryId', validatorRules.categoryId ]" />
            </a-form-item>
            <!-- 商品信息卡片：规格模块 -->
            <a-card :title="isInlineMobile ? '已添加规格' : '商品信息'" size="small" :bordered="true" style="margin-top: 12px;">
              <div v-if="!categorySelected" style="text-align: center; padding: 40px 0; color: #999;">
                <a-icon type="info-circle" style="font-size: 24px;" />
                <div style="margin-top: 8px;">请先选择种类，规格将自动加载</div>
              </div>
              <template v-else>
              <!-- 单图识别：识别一张商品图片，自动归一属性与规格值 -->
              <div class="spec-ocr-bar">
                <a-button size="small" type="link" icon="picture" @click="openSpecImageRecognize">图片识别（自动识别属性与规格）</a-button>
              </div>
              <div v-for="(module, mIndex) in specModules" :key="mIndex" class="spec-module">
                <!-- 头部：规格名称 + 图片开关 + 删除 -->
                <div class="spec-header">
                  <span class="spec-header-name">规格{{ mIndex + 1 }}</span>
                  <div class="spec-header-right">
                    <a-switch
                      size="small"
                      :checked="module.enableImage"
                      :disabled="specLocked"
                      @change="onToggleSpecImage(mIndex, $event)" />
                    <span class="spec-header-label">添加规格图片</span>
                    <a-button
                      v-if="!specLocked"
                      type="link"
                      @click="removeSpecModule(mIndex)"
                      class="spec-header-delete"
                      style="color: #1890ff; padding: 0;">
                      <a-icon type="delete" style="color: #1890ff;" />
                      <span style="font-size: 14px; color: #1890ff;">删除</span>
                    </a-button>
                  </div>
                </div>
                <!-- 分割线 -->
                <div class="spec-divide"></div>
                <!-- 主内容区：规格值列表 -->
                <div class="spec-main">
                  <div class="spec-values-list">
                    <div v-for="(val, vIndex) in module.values" :key="vIndex" class="spec-value-row">
                      <!-- 普通规格值：输入框 → 图片方块 → 删除 -->
                      <template v-if="!module.childNames || module.childNames.length === 0">
                        <!-- 类别配置的规格值：标题只读，值为可输入框 -->
                        <template v-if="module.titleValueMode">
                          <span v-if="val.lockedTitle" class="spec-value-title">{{ val.label }}</span>
                          <a-input v-else v-model="val.label" class="spec-value-label-input" placeholder="规格值名称" />
                          <a-input v-model="val.text" class="spec-value-input" placeholder="请输入" @blur="onSpecChange()" />
                        </template>
                        <a-input
                          v-else
                          v-model="val.text"
                          placeholder="请输入"
                          style="width: 220px;"
                          @blur="onSpecChange()" />
                        <!-- 图片方块（开启图片时显示）：点击直接选择图片上传 -->
                        <div v-if="module.enableImage" class="spec-value-img-upload" @click="openSpecImageExtract(mIndex, vIndex)">
                          <div v-if="val.image" class="spec-value-img-preview">
                            <img :src="getSkuImgUrl(val.image)" />
                          </div>
                          <div v-else class="spec-value-img-trigger">
                            <a-icon type="plus" style="font-size: 16px; color: #999;" />
                          </div>
                        </div>
                        <a-button
                          v-if="!val.lockedTitle"
                          type="link"
                          size="small"
                          @click="removeSpecValue(mIndex, vIndex)"
                          class="spec-value-delete-btn">
                          <a-icon type="delete" style="color: #1890ff;" />
                        </a-button>
                      </template>
                      <!-- 组合规格值：多个子项合并成一个SKU规格维度 -->
                      <div v-else class="spec-composite-value">
                        <div v-for="(childName, childIndex) in module.childNames" :key="childName" class="spec-composite-field">
                          <span>{{ childName }}</span>
                          <a-input
                            :value="val.subValues && val.subValues[childName]"
                            :placeholder="'请输入' + childName"
                            @input="onSubSpecChange(mIndex, vIndex, childName, $event.target.value)" />
                          <!-- 图片方块：紧跟在第一行子规格输入框右侧 -->
                          <div v-if="childIndex === 0 && module.enableImage" class="spec-value-img-upload" @click="openSpecImageExtract(mIndex, vIndex)">
                            <div v-if="val.image" class="spec-value-img-preview">
                              <img :src="getSkuImgUrl(val.image)" />
                            </div>
                            <div v-else class="spec-value-img-trigger">
                              <a-icon type="plus" style="font-size: 16px; color: #999;" />
                            </div>
                          </div>
                          <!-- 删除按钮：仅在第一行子规格输入框右侧显示，紧邻输入框 -->
                          <a-button
                            v-if="childIndex === 0"
                            type="link"
                            size="small"
                            @click="removeSpecValue(mIndex, vIndex)"
                            class="spec-value-delete-btn">
                            <a-icon type="delete" style="color: #1890ff;" />
                          </a-button>
                        </div>
                    </div>
                  </div>
                </div>
                <!-- 底部：添加规格值（规格名由类别锁定，规格值仍可维护） -->
                <div class="spec-bottom">
                  <a-button type="link" @click="addSpecValue(mIndex)" class="spec-add-value-btn">
                    <a-icon type="plus" />
                    <span>添加规格值组</span>
                  </a-button>
                  <div class="spec-value-suggestions" v-if="getSpecValueSuggestions(mIndex).length">
                    <span class="spec-suggestions-label">已保存：</span>
                    <span
                      v-for="suggestion in getSpecValueSuggestions(mIndex)"
                      :key="suggestion.id || suggestion.valueText"
                      class="spec-value-suggestion-card">
                      <span class="spec-value-suggestion-text" @click="addSuggestedSpecValue(mIndex, suggestion)">{{ suggestion.valueText }}</span>
                      <a-popconfirm
                        title="删除这个常用规格值卡片？不会修改已保存的商品和SKU。"
                        okText="删除"
                        cancelText="取消"
                        @confirm="removeSpecValueSuggestion(mIndex, suggestion)">
                        <a-icon type="close" class="spec-suggestion-delete" title="删除卡片" @click.stop />
                      </a-popconfirm>
                    </span>
                  </div>
                </div>
              </div>
              </div>
              <!-- 添加规格按钮 -->
              <a-button
                v-if="!specLocked"
                type="primary"
                @click="addSpecModule"
                style="width: 158px;">
                <a-icon type="plus" />
                添加规格
              </a-button>
              </template>
            </a-card>
            </div>
            <!-- 第 3 页：价格设置 -->
            <div class="mm-page">
            <div v-if="isInlineMobile" class="mm-section-title">规格具体信息</div>
            <!-- 手机端：顶部以商品卡片展示该商品已设置的全部规格信息 -->
            <div v-if="isMobileView && !isInlineMobile && skuSummaryCards.length" class="mm-set-spec-bar">
              <div class="mm-set-spec-head">
                <span class="mm-set-spec-title">已设置规格</span>
                <span class="mm-set-spec-count">共 {{ skuSummaryCards.length }} 个</span>
              </div>
              <div class="mm-set-spec-cards">
                <mobile-product-card
                  v-for="(card, cardIndex) in skuSummaryCards"
                  :key="cardIndex"
                  :card="card" />
              </div>
            </div>
            <div style="margin-top:8px;" id="materialDetailModal">
              <div class="price-setting-wrapper">
                <!-- 价格设置标题和进度 -->
                <div v-if="!isInlineMobile" class="price-setting-top-bar">
                  <div class="price-setting-top-bar-left">
                    <span class="price-setting-title"><span class="required-mark">*</span> 价格设置</span>
                    <span class="progress-label">价格填写进度</span>
                    <a-progress class="progress-bar" :percent="priceFillSnapshot.percent" :strokeWidth="6" strokeColor="#16a34a" :showInfo="false" />
                    <span class="progress-percent">{{ priceFillSnapshot.percent }}%</span>
                  </div>
                </div>
                <!-- 批量设置工具栏 -->
                <div v-if="!isInlineMobile" class="price-setting-batch-bar">
                  <div class="price-setting-batch-row">
                  <a-popover trigger="click" placement="bottomLeft" :overlayClassName="'spec-filter-popover'">
                    <template slot="content">
                      <div class="spec-filter-panel">
                        <div class="spec-filter-left">
                          <div v-for="(module, mIndex) in specModules" :key="mIndex"
                            class="spec-filter-left-item"
                            :class="{ active: selectedSpecFilter === mIndex }"
                            @click="selectedSpecFilter = mIndex">
                            <a-checkbox
                              :checked="isSpecAllSelected(mIndex)"
                              :indeterminate="isSpecIndeterminate(mIndex)"
                              @change="toggleAllSpecValues(mIndex, $event)"
                              @click.stop.native />
                            <span class="spec-filter-left-name">规格{{ mIndex + 1 }}</span>
                            <a-icon type="right" class="spec-filter-left-arrow" />
                          </div>
                          <div v-if="specModules.length === 0" style="color: #999; padding: 12px;">请先添加规格</div>
                        </div>
                        <div class="spec-filter-right" v-if="selectedSpecFilter >= 0 && specModules[selectedSpecFilter]">
                          <div class="spec-filter-right-values">
                            <a-checkbox
                              v-for="(val, vIndex) in specModules[selectedSpecFilter].values"
                              :key="vIndex"
                              :checked="isSpecValueSelected(selectedSpecFilter, val.text)"
                              @change="toggleSpecValue(selectedSpecFilter, val.text, $event)"
                              class="spec-filter-value-item">
                              {{ val.text }}
                            </a-checkbox>
                          </div>
                        </div>
                      </div>
                    </template>
                    <div class="spec-filter-trigger">
                      <div class="spec-filter-tags" v-if="selectedFilterCount > 0">
                        <span v-for="(item, idx) in selectedFilterTagList" :key="idx" class="spec-filter-tag">
                          {{ item.label }}
                          <a-icon type="close" class="spec-filter-tag-close" @click.stop="removeFilterTag(item)" />
                        </span>
                      </div>
                      <span v-else>选择范围</span>
                      <a-icon type="down" />
                    </div>
                  </a-popover>
                  <a-input v-model="batchPurchasePrice" addonBefore="进货价" addonAfter="元" placeholder="请输入" class="price-setting-input" />
                  <a-input v-model="batchCommodityPrice" addonBefore="零售价" addonAfter="元" placeholder="请输入" class="price-setting-input" />
                  <a-input v-model="batchMarketPrice" addonBefore="划线价" addonAfter="元" placeholder="请输入" class="price-setting-input" />
                  <a-input v-model="batchStock" addonBefore="期初库存" placeholder="请输入" class="price-setting-input" />
                  <a-input v-model="batchLowSafeStock" addonBefore="最低库存预警" placeholder="请输入" class="price-setting-input" />
                  <a-input v-model="batchHighSafeStock" addonBefore="最高库存预警" placeholder="请输入" class="price-setting-input" />
                  <a-select v-model="batchDepotId" placeholder="请选择仓库" class="price-setting-input" :options="depotOptions" allowClear showSearch optionFilterProp="children" :disabled="!batchStockPositive" />
                  <a-select v-model="batchStore" placeholder="请选择门店" class="price-setting-input" :options="storeOptions" allowClear showSearch optionFilterProp="children" :disabled="!batchStockPositive" />
                  <a-button type="primary" @click="batchSetColumn">批量设置</a-button>
                </div>
                </div>
                <!-- 表格 -->
                <j-editable-table
                  v-show="!isMobileView"
                  ref="editableMeTable"
                  :loading="meTable.loading"
                  :columns="meTable.columns"
                  :dataSource="meTable.dataSource"
                  :minWidth="1300"
                  :maxHeight="skuTableBodyHeight"
                  :rowNumber="false"
                  :rowSelection="false"
                  :actionButton="false"
                  @valueChange="onValueChange"
                  @added="onAdded"
                  @deleted="onDeleted">
                </j-editable-table>
                <!-- 手机端：SKU 价格按卡片单列显示 -->
                <div v-if="isMobileView" class="mm-sku-cards">
                  <div v-for="(row, rIndex) in meTable.dataSource" :key="rIndex" class="mm-sku-card">
                    <div class="mm-sku-card-head">
                      <span class="mm-sku-card-spec">{{ getSkuCardSpecText(row) }}</span>
                    </div>
                    <div v-for="col in meTable.columns" :key="col.key" class="mm-sku-card-field">
                      <span class="mm-sku-card-label">{{ col.title }}</span>
                      <div class="mm-sku-card-control">
                        <span v-if="col.readonly" class="mm-sku-card-text">{{ row[col.key] || '-' }}</span>
                        <a-input-number v-else-if="col.type === 'inputNumber'" v-model="row[col.key]"
                          :placeholder="colPlaceholder(col)" style="width:100%" />
                        <a-select v-else-if="col.type === 'sel_search' || col.type === 'select'" v-model="row[col.key]"
                          :options="col.options || []" :placeholder="colPlaceholder(col)"
                          style="width:100%" allowClear showSearch optionFilterProp="children" />
                        <a-input v-else v-model="row[col.key]" :placeholder="colPlaceholder(col)" />
                      </div>
                    </div>
                  </div>
                  <div v-if="meTable.dataSource.length === 0" class="mm-sku-card-empty">暂无规格数据，请先添加规格</div>
                </div>
              </div>
              <!-- 表单区域 -->
              <batch-set-price-modal ref="priceModalForm" @ok="batchSetPriceModalFormOk"></batch-set-price-modal>
            </div>
            <a-row class="form-row" :gutter="24">
              <a-col :lg="24" :md="24" :sm="24">
                <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="">
                  <a-textarea :rows="1" placeholder="请输入备注" v-decorator="[ 'remark' ]" style="margin-top:8px;"/>
                </a-form-item>
              </a-col>
            </a-row>
            </div>
            </div>
          </a-tab-pane>
        </a-tabs>
      </a-form>
    </a-spin>
    <a-modal :title="'基础属性设置'" :visible="propertyConfigVisible" :width="500" :zIndex="1200" @ok="savePropertyConfig" @cancel="propertyConfigVisible=false">
      <!-- 每行列数 -->
      <div style="margin-bottom: 16px;">
        <span style="margin-right: 12px;">每行列数：</span>
        <a-select v-model="propertyConfigCols" style="width: 80px;">
          <a-select-option v-for="n in 8" :key="n" :value="n">{{ n }}列</a-select-option>
        </a-select>
      </div>
      <!-- 基础属性勾选（按勾选顺序排列） -->
      <div style="margin-bottom: 16px; max-height: 280px; overflow-y: auto; padding-right: 4px;">
        <div style="margin-bottom: 8px; color: #999; font-size: 12px;">按勾选顺序排列显示（取消勾选可隐藏属性）</div>
        <a-checkbox-group v-model="propertyConfigSelected" style="width: 100%;">
          <a-row v-for="prop in propertyConfigBaseColumns" :key="prop.field" style="margin-bottom: 6px;">
            <a-checkbox :value="prop.field">{{ prop.nativeName }}</a-checkbox>
          </a-row>
        </a-checkbox-group>
      </div>
      <!-- 扩展字段别名配置（仅扩展字段可修改名称） -->
      <div style="border-top: 1px solid #f0f0f0; padding-top: 12px;">
        <div style="margin-bottom: 8px; color: #999; font-size: 12px;">扩展字段别名（仅扩展字段可修改名称）</div>
        <a-row v-for="(alias, aliasField) in propertyConfigAliasList" :key="aliasField" style="margin-bottom: 8px;">
          <a-col :span="24">
            <span style="display:inline-block;width:60px;">{{ alias.label }}：</span>
            <a-input v-model="propertyConfigAlias[aliasField]" :placeholder="alias.label" style="width: calc(100% - 70px);" />
          </a-col>
        </a-row>
      </div>
      <div style="border-top: 1px solid #f0f0f0; padding-top: 12px; text-align: left;">
        <a-button @click="handlePropertyConfigReset" type="link" size="small">恢复默认</a-button>
      </div>
    </a-modal>
    <!-- 类别新增弹窗：由类别下拉中的「+ 新增品类」打开 -->
    <!-- 图片识别弹窗 -->
    <ocr-recognize-modal :visible="ocrVisible" @ok="handleOcrResult" @cancel="ocrVisible=false" />
    <ocr-recognize-modal
      :visible="specImageOcrVisible"
      :imageFile="specImageOcrFile"
      :extractOnly="true"
      @cancel="handleSpecImageOcrClose" />
    <ocr-recognize-modal
      :visible="specRecognizeOcrVisible"
      :extractOnly="true"
      :zIndex="1100"
      @cancel="handleSpecRecognizeOcrClose" />
    <!-- 单图识别结果预览：标准弹层，顶部栏提供属性设置，底部栏负责价格填写与保存 -->
    <a-modal
      :visible="specAggregateVisible"
      :width="isMobileView ? '100%' : 760"
      :zIndex="1150"
      :maskClosable="false"
      :wrapClassName="isMobileView ? 'mm-sheet-modal agg-sheet-modal' : ''"
      @cancel="closeSpecAggregate">
      <template slot="title">
        <div v-if="isMobileView" class="mm-sheet-header">
          <div class="mm-sheet-title-block">
            <div class="mm-sheet-title">{{ aggregateModalTitle }}</div>
          </div>
          <a-icon type="setting" class="mm-sheet-close agg-sheet-setting" title="属性设置" @click="openPropertyConfig" />
          <a-icon type="close" class="mm-sheet-close" @click="closeSpecAggregate" />
        </div>
        <div v-else class="agg-head-desktop">
          <span>{{ aggregateModalTitle }}</span>
          <a-button size="small" icon="setting" @click="openPropertyConfig">属性设置</a-button>
        </div>
      </template>
      <template slot="footer">
        <div class="agg-footer-wrap">
          <div v-if="aggSaveHint" class="agg-footer-hint" :class="{ 'is-error': aggSaveHintError }">{{ aggSaveHint }}</div>
          <div class="agg-footer">
            <a-button type="primary" class="agg-footer-btn" :disabled="!specAggregateResult" :loading="confirmLoading || aggSaving" @click="saveSpecAggregate">保存</a-button>
          </div>
        </div>
      </template>
      <a-spin :spinning="specAggregateLoading">
        <!-- 识别结果吸顶卡：图片 + 识别文字标签同属一个滚动容器，三列网格整体滑动 -->
        <div class="agg-ocr-card">
          <div class="agg-ocr-head">
            <span class="agg-ocr-title">识别到的文字</span>
            <span class="agg-ocr-count">{{ aggImages.length ? ('共 ' + aggImages.length + ' 张 · 点击图片编辑') : '点击图片添加 / 拍摄' }}</span>
          </div>
          <div class="agg-ocr-grid">
            <!-- 图片框：占网格第 1 列前 3 行，随标签整体一起滑动 -->
            <div class="agg-ocr-thumb" @click="onAggThumbClick">
              <img v-if="aggThumbImage" :src="aggThumbImage" alt="" />
              <a-icon v-else type="picture" class="agg-ocr-thumb-empty" />
              <span class="agg-ocr-thumb-add" @click.stop="openAggPicker">＋</span>
            </div>
            <!-- 识别文字标签：图片右侧 2 列、下方 3 列，同一容器整体滑动，点击可填入当前聚焦输入框 -->
            <template v-if="ocrTagList.length">
              <a-tag v-for="(tag, tIndex) in ocrTagList" :key="'ocr-' + tIndex" class="agg-ocr-item"
                     :title="formatOcrCardTag(tag)" @click="fillFocusedInput(tag)">{{ formatOcrCardTag(tag) }}</a-tag>
            </template>
            <div v-else class="agg-ocr-empty-tip">{{ aggImages.length ? '点击「识别」并选择属性后，识别文字会显示在这里' : '点击左侧图片，选择或拍摄后进入图片编辑框识别' }}</div>
          </div>
        </div>
        <div v-if="specAggregateResult" class="agg-sheet-card">
          <a-divider orientation="left" style="margin:8px 0 6px;font-size:13px">商品基础属性</a-divider>
          <div class="agg-props">
            <div v-for="prop in aggVisibleProps" :key="prop.field" class="agg-prop-row">
              <span class="agg-prop-name">{{ prop.label }}：</span>
              <div class="agg-prop-field">
                <a-input :ref="'aggProp_' + prop.field" v-model="specAggregateResult.commonProps[prop.field]" size="small"
                         :class="{ 'agg-input-error': aggFieldErrors[prop.field] }"
                         @focus="handleAggPropFocus(prop.field)" @change="markAggPropEdited(prop.field, $event.target.value)" />
                <div v-if="aggFieldErrors[prop.field]" class="agg-prop-error">{{ aggFieldErrors[prop.field] }}</div>
              </div>
              <a-icon type="close" class="agg-row-close" @click="clearBaseProp(prop.field)" />
            </div>
          </div>
          <!-- AI添加商品：业务区只保留业务输入框，不显示识别文本与归一化结果行 -->
          <div v-if="aggUnmatchedProps.length && !aiMode" class="agg-unmatched">
            <div v-for="(prop, uIndex) in aggUnmatchedProps" :key="'um-' + uIndex" class="agg-unmatched-row">
              <span class="agg-unmatched-label">{{ prop.targetLabel || prop.label }}：</span>
              <a-input class="agg-unmatched-value-input" size="small" v-model="prop.value" @change="syncUnmatchedPropValue(prop)" />
              <span v-if="prop.targetLabel && prop.targetLabel !== prop.label" class="agg-unmatched-target">原识别：{{ prop.label }}</span>
              <a-icon type="close" class="agg-unmatched-close" title="删除此识别结果" @click="rejectUnmatchedProp(prop)" />
            </div>
          </div>
          <template v-for="group in specImageGroups">
            <a-divider :key="'spec-' + group.index" orientation="left" style="margin:8px 0 6px;font-size:13px">规格值</a-divider>
            <div v-for="(dim, dIndex) in group.dimensions" :key="group.index + '-' + dIndex" class="agg-dim">
              <div class="agg-dim-title">规格{{ dIndex + 1 }}</div>
              <div class="agg-values">
                <div class="agg-value">
                  <div v-if="!(dim.childNames || []).length" class="agg-value-row">
                    <span class="agg-value-label">规格值：</span>
                    <a-input v-model="dim.value" size="small" placeholder="请输入规格值"
                             @change="markAggregateSpecCorrected(dim)"
                             @focus="setAggFocus({ type: 'dim', groupIndex: group.index, dimName: dim.name })" />
                    <label v-if="dim.enableImage" class="agg-spec-img-upload">
                      <input type="file" accept="image/*" class="agg-spec-img-file" @change="onAggSpecImageChange($event, dim)" />
                      <img v-if="dim.image" :src="getSkuImgUrl(dim.image)" />
                      <a-icon v-else type="plus" />
                    </label>
                    <a-icon type="close" class="agg-row-close" @click="clearSpecValue(group, dim, null)" />
                  </div>
                  <div v-for="(child, childIndex) in (dim.childNames || [])" :key="child" class="agg-value-row">
                    <span class="agg-value-label">{{ child }}：</span>
                    <a-input v-model="dim.subValues[child]" size="small" :placeholder="child"
                             @change="markAggregateChildCorrected(dim, child)"
                             @focus="setAggFocus({ type: 'child', groupIndex: group.index, dimName: dim.name, child: child })" />
                    <label v-if="childIndex === 0 && dim.enableImage" class="agg-spec-img-upload">
                      <input type="file" accept="image/*" class="agg-spec-img-file" @change="onAggSpecImageChange($event, dim)" />
                      <img v-if="dim.image" :src="getSkuImgUrl(dim.image)" />
                      <a-icon v-else type="plus" />
                    </label>
                    <a-icon type="close" class="agg-row-close" @click="clearSpecValue(group, dim, child)" />
                  </div>
                  <div v-for="child in (dim.childNames || [])" :key="'cv-' + child" class="agg-candidate-list"
                       v-show="!(dim.subValues[child] || '').trim() && childCandidates(dim, child).length">
                    <span class="agg-candidate-tip">{{ child }}常用值：</span>
                    <a v-for="cand in childCandidates(dim, child)" :key="'cvc-' + child + cand" class="agg-candidate"
                       @click="applyChildCandidate(dim, child, cand)">{{ cand }}</a>
                  </div>
                </div>
                <!-- 该维度追加的规格值：点一次只给当前规格增加一行，各维度互不影响 -->
                <div v-for="(extra, eIndex) in (dim.extraValues || [])" :key="'agg-extra-' + group.index + '-' + dIndex + '-' + eIndex" class="agg-value">
                  <div v-if="!(dim.childNames || []).length" class="agg-value-row">
                    <span class="agg-value-label">规格值：</span>
                    <a-input v-model="extra.value" size="small" placeholder="请输入规格值" @change="onAggDimValueChanged(dim)" />
                    <label v-if="dim.enableImage" class="agg-spec-img-upload">
                      <input type="file" accept="image/*" class="agg-spec-img-file" @change="onAggSpecImageChange($event, extra)" />
                      <img v-if="extra.image" :src="getSkuImgUrl(extra.image)" />
                      <a-icon v-else type="plus" />
                    </label>
                    <a-icon type="close" class="agg-row-close" @click="removeAggDimValue(dim, eIndex)" />
                  </div>
                  <template v-else>
                    <div v-for="(child, childIndex) in (dim.childNames || [])" :key="'extra-child-' + child" class="agg-value-row">
                      <span class="agg-value-label">{{ child }}：</span>
                      <a-input v-model="extra.subValues[child]" size="small" :placeholder="child" @change="onAggDimValueChanged(dim)" />
                      <label v-if="childIndex === 0 && dim.enableImage" class="agg-spec-img-upload">
                        <input type="file" accept="image/*" class="agg-spec-img-file" @change="onAggSpecImageChange($event, extra)" />
                        <img v-if="extra.image" :src="getSkuImgUrl(extra.image)" />
                        <a-icon v-else type="plus" />
                      </label>
                      <a-icon v-if="childIndex === 0" type="close" class="agg-row-close" @click="removeAggDimValue(dim, eIndex)" />
                    </div>
                  </template>
                </div>
                <button type="button" class="agg-spec-add-btn" @click="addAggDimValue(dim)">
                  <a-icon type="plus" />
                  <span>添加规格值</span>
                </button>
              </div>
            </div>
          </template>
        </div>
        <!-- 合并页：已设置规格商品与价格信息（原「价格设置」弹层内容） -->
        <div v-if="specAggregateResult" class="agg-sheet-card agg-price-sheet" data-kb-overlay="off">
          <a-divider orientation="left" style="margin:8px 0 6px;font-size:13px">已设置规格商品</a-divider>
          <div class="sheet-combo-list">
            <div v-for="(row, rIndex) in sheetComboRows" :key="'agg-combo-' + rIndex" class="sheet-combo-row"
                 :class="{ 'is-batch': sheetBatchRows.indexOf(row) !== -1, 'is-done': isSheetPriceFilled(row), 'is-on': sheetSelectedRows.indexOf(row) !== -1 }" @click="toggleSheetSkuRow(row)">
              <div class="sheet-combo-head">
                <span class="sheet-combo-name">{{ shortSkuText(row) }}</span>
                <span class="sheet-combo-tag" :class="{ 'is-done': isSheetPriceFilled(row) }">{{ isSheetPriceFilled(row) ? '已填' : '待填' }}</span>
              </div>
              <div class="sheet-combo-detail">
                <span>进货价 {{ row.purchaseDecimal || '-' }}</span>
                <span>零售价 {{ row.commodityDecimal || '-' }}</span>
                <span>最低价 {{ row.lowDecimal || '-' }}</span>
                <span>划线价 {{ row.marketPrice || '-' }}</span>
              </div>
            </div>
          </div>
          <div v-if="!sheetComboRows.length" class="sheet-choice-empty">暂无 SKU，请先设置规格</div>
          <div class="agg-price-hint">点选商品卡片（可多选）→ 下方填写价格，写入选中 SKU</div>

          <a-divider orientation="left" style="margin:10px 0 6px;font-size:13px">
            价格信息<span v-if="sheetSelectedRow" class="agg-price-selected">（{{ shortSkuText(sheetSelectedRow) }}）</span>
          </a-divider>
          <div v-if="sheetSelectedRow" class="sheet-price-grid">
            <label class="sheet-price-field">
              <span class="sheet-price-label">进货价 <span class="sheet-price-req">*</span></span>
              <a-input :value="sheetSelectedRow.purchaseDecimal" class="sheet-price-input" placeholder="必填"
                       inputmode="decimal" @input="onSheetPriceInput('purchaseDecimal', $event)" />
            </label>
            <label class="sheet-price-field">
              <span class="sheet-price-label">零售价 <span class="sheet-price-req">*</span></span>
              <a-input :value="sheetSelectedRow.commodityDecimal" class="sheet-price-input" placeholder="必填"
                       inputmode="decimal" @input="onSheetPriceInput('commodityDecimal', $event)" />
            </label>
            <label class="sheet-price-field">
              <span class="sheet-price-label">最低价</span>
              <a-input :value="sheetSelectedRow.lowDecimal" class="sheet-price-input" placeholder="0.00"
                       inputmode="decimal" @input="onSheetPriceInput('lowDecimal', $event)" />
            </label>
            <label class="sheet-price-field">
              <span class="sheet-price-label">划线价</span>
              <a-input :value="sheetSelectedRow.marketPrice" class="sheet-price-input" placeholder="0.00"
                       inputmode="decimal" @input="onSheetPriceInput('marketPrice', $event)" />
            </label>
          </div>
          <div v-else class="sheet-choice-empty">{{ sheetComboRows.length ? '请选择商品卡片' : '暂无 SKU，请先设置规格' }}</div>

          <!-- 价格填写进度：左进度条 + 右批量设置，无卡片背景、无提示文本 -->
          <div class="agg-price-progress">
            <div class="agg-price-progress-main">
              <div class="agg-price-progress-head">
                <span class="agg-price-progress-title">价格填写进度</span>
                <span class="agg-price-progress-num"><b>{{ aggPriceFillStat.filled }}</b> / {{ aggPriceFillStat.total }}</span>
              </div>
              <div class="agg-price-progress-track">
                <div class="agg-price-progress-fill" :style="{ width: aggPriceFillStat.percent + '%' }"></div>
              </div>
            </div>
            <a-button class="agg-price-batch-btn" :disabled="!sheetSelectedRows.length" @click="batchSetSheetPrices">批量设置</a-button>
          </div>
        </div>
      </a-spin>
    </a-modal>
    <!-- 图片来源选择：相册（可多选）/ 拍照，选完进入图片编辑框 -->
    <a-modal
      :visible="aggImagePickerVisible"
      :width="isMobileView ? '100%' : 420"
      :zIndex="1600"
      :footer="null"
      :closable="false"
      wrapClassName="agg-picker-wrap"
      @cancel="closeAggPicker">
      <div class="agg-picker">
        <div class="agg-picker-head">
          <span class="agg-picker-title">添加图片</span>
          <a-icon type="close" class="agg-picker-close" @click="closeAggPicker" />
        </div>
        <div class="agg-picker-tip">支持一次选择多张，选择后进入图片编辑框</div>
        <div class="agg-picker-grid">
          <div class="agg-picker-tile" @click="triggerAggGallery">
            <a-icon type="picture" class="agg-picker-ico" />
            <span>相册</span>
            <span class="agg-picker-sub">可多选</span>
          </div>
          <div class="agg-picker-tile" @click="triggerAggCamera">
            <a-icon type="camera" class="agg-picker-ico" />
            <span>拍照</span>
            <span class="agg-picker-sub">拍完可继续添加</span>
          </div>
        </div>
        <button type="button" class="agg-picker-cancel" @click="closeAggPicker">取 消</button>
      </div>
    </a-modal>
    <!-- 图片编辑框：多图切换、裁剪框、角度刻度，识别全部图片后回填 -->
    <a-modal
      :visible="aggImagePreviewVisible"
      :width="isMobileView ? '100%' : 720"
      :zIndex="1500"
      :footer="null"
      :closable="false"
      centered
      wrapClassName="agg-lightbox-wrap"
      @cancel="closeAggImagePreview">
      <div class="agg-image-editor">
        <div class="agg-editor-head">
          <span class="agg-editor-count">{{ aggImages.length ? aggActiveImageIndex + 1 : 0 }} / {{ aggImages.length }}</span>
          <a-icon type="close" class="agg-editor-close" @click="closeAggImagePreview" />
        </div>
        <div class="agg-editor-hint">拖动图片调整裁剪区域，双指或滚轮缩放；拖动下方刻度校正角度</div>
        <div ref="aggEditorStage" class="agg-editor-stage"
             @pointerdown="onAggEditorPointerDown"
             @pointermove="onAggEditorPointerMove"
             @pointerup="onAggEditorPointerUp"
             @pointercancel="onAggEditorPointerUp"
             @wheel.prevent="onAggEditorWheel">
          <img v-if="aggActiveImage && aggActiveImage.preview" :src="aggActiveImage.preview"
               :style="aggCropImageStyle" class="agg-editor-img" alt="" />
          <span v-else class="agg-editor-loading">{{ aggImages.length ? '加载中…' : '暂无图片，点击下方「添加」' }}</span>
          <!-- 固定裁剪框：框外压暗，九宫格与四角手柄 -->
          <div class="agg-editor-crop">
            <span class="agg-editor-crop-line is-v" style="left:33.33%"></span>
            <span class="agg-editor-crop-line is-v" style="left:66.66%"></span>
            <span class="agg-editor-crop-line is-h" style="top:33.33%"></span>
            <span class="agg-editor-crop-line is-h" style="top:66.66%"></span>
            <span class="agg-editor-crop-corner is-tl"></span>
            <span class="agg-editor-crop-corner is-tr"></span>
            <span class="agg-editor-crop-corner is-bl"></span>
            <span class="agg-editor-crop-corner is-br"></span>
          </div>
          <button v-if="aggActiveImageIndex > 0" type="button" class="agg-editor-arrow is-left"
                  @pointerdown.stop @click.stop="prevAggImage">
            <a-icon type="left" />
          </button>
          <button v-if="aggActiveImageIndex < aggImages.length - 1" type="button" class="agg-editor-arrow is-right"
                  @pointerdown.stop @click.stop="nextAggImage">
            <a-icon type="right" />
          </button>
        </div>
        <!-- 角度刻度：左右拖动校正角度 -->
        <div v-if="aggActiveImage && aggActiveImage.preview"
             class="agg-image-angle"
             @pointerdown.stop.prevent="startAggAngleDrag"
             @pointermove.stop.prevent="moveAggAngleDrag"
             @pointerup.stop.prevent="endAggAngleDrag"
             @pointercancel.stop.prevent="endAggAngleDrag">
          <div class="agg-image-angle-ruler" :style="aggAngleRulerStyle">
            <span v-for="tick in aggAngleTicks" :key="tick.key" class="agg-image-angle-tick"
                  :class="{ 'is-major': tick.major }" :style="{ left: tick.left }"></span>
          </div>
          <span class="agg-image-angle-cursor"></span>
          <span class="agg-image-angle-value">{{ aggAngleText }}</span>
        </div>
        <!-- 底部缩略图条：切换图片，右上角删除，末尾＋继续添加 -->
        <div class="agg-editor-thumbs">
          <div v-for="(img, index) in aggImages" :key="'ed-' + img.key"
               class="agg-editor-thumb" :class="{ 'is-active': index === aggActiveImageIndex }"
               @click="selectAggImage(index)">
            <img v-if="img.preview" :src="img.preview" alt="" />
            <button type="button" class="agg-editor-thumb-del" title="删除图片"
                    @click.stop="removeAggImage(index)">
              <a-icon type="close" />
            </button>
          </div>
          <div class="agg-editor-add" @click="openAggPicker">
            <a-icon type="plus" />
            <span>添加</span>
          </div>
        </div>
        <div class="agg-editor-tip">识别将对全部图片逐张识别，并合并回填到识别结果页</div>
        <div class="agg-editor-actions">
          <button type="button" class="agg-editor-reset" @click="resetAggCrop">重 置</button>
          <button type="button" class="agg-editor-recognize"
                  :disabled="!aggImages.length || aggImages.some(item => item.loading) || aggImageRecognizing"
                  @click="openAggAttrSheet">{{ aggImageRecognizing ? '识别中…' : '识 别' }}</button>
        </div>
      </div>
    </a-modal>
    <!-- 属性选择：图片编辑框点「识别」后弹出，先选类别与识别属性，再执行识别并回填 -->
    <a-modal
      :visible="aggAttrSheetVisible"
      :width="isMobileView ? '100%' : 480"
      :zIndex="1600"
      :footer="null"
      :closable="false"
      :destroyOnClose="true"
      wrapClassName="agg-attr-modal-wrap"
      @cancel="closeAggAttrSheet">
      <div class="agg-attr-sheet">
        <div class="agg-attr-head">
          <span class="agg-attr-title">选择商品属性</span>
          <a-icon type="close" class="agg-attr-close" @click="closeAggAttrSheet" />
        </div>
        <div class="agg-attr-tip">类别决定规格字段，勾选属性决定识别结果页展示与回填的字段</div>

        <div class="agg-attr-block">
          <div class="agg-attr-label">商品类别<span class="agg-attr-req">*</span></div>
          <a-tree-select
            v-model="aggAttrCategoryId"
            style="width:100%"
            :dropdownStyle="{maxHeight:'220px',overflow:'auto',zIndex:1700}"
            allow-clear
            :treeData="categoryTreeFiltered"
            :treeDefaultExpandAll="true"
            placeholder="请选择商品类别" />
        </div>

        <div class="agg-attr-block">
          <div class="agg-attr-label">识别属性</div>
          <div class="agg-attr-chips">
            <span v-for="opt in aggAttrOptions" :key="'agg-attr-' + opt.field"
                  class="agg-attr-chip" :class="{ 'is-on': aggRecognizeFields.indexOf(opt.field) >= 0 }"
                  @click="toggleAggRecognizeField(opt.field)">
              <a-icon v-if="aggRecognizeFields.indexOf(opt.field) >= 0" type="check" class="agg-attr-chip-tick" />
              {{ opt.label }}
            </span>
          </div>
        </div>

        <div class="agg-attr-hint">默认勾选常用属性；未选类别时无法开始识别。</div>

        <div class="agg-attr-actions">
          <button type="button" class="agg-attr-cancel" @click="closeAggAttrSheet">取 消</button>
          <button type="button" class="agg-attr-confirm"
                  :disabled="!aggAttrCategoryId || !aggRecognizeFields.length"
                  @click="confirmAggAttrSheet">开始识别</button>
        </div>
      </div>
    </a-modal>
    <!-- 价格设置弹层：规格设置 + 价格信息，保存后写入商品 -->
    <a-modal
      :visible="priceSheetVisible"
      :width="isMobileView ? '100%' : 560"
      :zIndex="1160"
      :maskClosable="false"
      :wrapClassName="isMobileView ? 'mm-sheet-modal agg-sheet-modal price-sheet-modal' : 'price-sheet-modal'"
      @cancel="closePriceSheet">
      <template slot="title">
        <div v-if="isMobileView" class="mm-sheet-header">
          <div class="mm-sheet-title-block">
            <div class="mm-sheet-title">{{ action === 'edit' ? '编辑商品' : '价格设置' }}</div>
          </div>
          <a-icon type="close" class="mm-sheet-close" @click="closePriceSheet" />
        </div>
        <span v-else>{{ action === 'edit' ? '编辑商品' : '价格设置' }}</span>
      </template>
      <template slot="footer">
        <div class="price-sheet-footer">
          <span class="price-sheet-footer-hint">点选商品卡片（可多选）→ 填写价格，写入选中 SKU</span>
          <a-button type="primary" :loading="confirmLoading || aggSaving" @click="confirmPriceSheet">保存</a-button>
        </div>
      </template>
      <!-- 价格设置页：输入框使用原生键盘，不接管键盘输入弹层 -->
      <div class="price-sheet-body" data-kb-overlay="off">
      <!-- 编辑商品：顶部展示商品基础信息 -->
      <div v-if="action === 'edit'" class="price-block">
        <div class="price-block-title">基础信息</div>
        <div v-for="item in sheetBaseFields" :key="'ps-basic-' + item.field" class="sheet-basic-row">
          <span class="sheet-basic-label">{{ item.label }}</span>
          <a-input-number v-if="item.field === 'weight' && item.editable" :value="model.weight" size="small" :placeholder="'请输入' + item.label" @change="onSheetBaseNumber(item.field, $event)" />
          <a-input v-else-if="item.editable" :value="model[item.field]" size="small" :placeholder="'请输入' + item.label" @input="onSheetBaseInput(item.field, $event.target.value)" />
          <span v-else class="sheet-basic-value">{{ sheetBaseDisplay(item.field) }}</span>
        </div>
      </div>
      <div class="price-block">
        <div class="price-block-title">已添加规格</div>
        <div v-for="(module, mIndex) in specModules" :key="'sheet-spec-' + mIndex">
          <div class="sheet-spec-module">
            <div v-for="(val, vIndex) in module.values" :key="'sheet-spec-' + mIndex + '-' + vIndex" class="sheet-spec-value">
              <template v-if="!(module.childNames || []).length">
                <div class="agg-value-row">
                  <span class="agg-value-label">规格{{ mIndex + 1 }}：</span>
                  <a-input :value="val.text" size="small" placeholder="请输入规格值"
                           @input="onSheetSpecValueInput(mIndex, vIndex, '', $event.target.value)" />
                  <div v-if="module.enableImage" class="agg-spec-img-upload" @click="openSheetSpecImage(mIndex, vIndex)">
                    <img v-if="val.image" :src="getSkuImgUrl(val.image)" />
                    <a-icon v-else type="plus" />
                  </div>
                  <a-icon type="close" class="agg-row-close" @click="removeSpecValue(mIndex, vIndex)" />
                </div>
              </template>
              <div v-for="(child, childIndex) in (module.childNames || [])" :key="child" class="agg-value-row">
                <span class="agg-value-label">{{ child }}：</span>
                <a-input :value="val.subValues && val.subValues[child]" size="small" :placeholder="child"
                         @input="onSheetSpecValueInput(mIndex, vIndex, child, $event.target.value)" />
                <div v-if="module.enableImage" class="agg-spec-img-upload" @click="openSheetSpecImage(mIndex, vIndex)">
                  <img v-if="val.image" :src="getSkuImgUrl(val.image)" />
                  <a-icon v-else type="plus" />
                </div>
                <a-icon v-if="childIndex === 0" type="close" class="agg-row-close" @click="removeSpecValue(mIndex, vIndex)" />
              </div>
            </div>
            <a-button type="link" size="small" class="sheet-spec-add" @click="addSpecValue(mIndex)">
              <a-icon type="plus" />
              <span>添加规格值</span>
            </a-button>
            <div v-if="getSpecValueSuggestions(mIndex).length" class="sheet-common-values">
              <div class="sheet-common-head">
                <div class="sheet-common-title-block">
                  <span class="sheet-common-title">常用规格值</span>
                </div>
                <a-switch :checked="!isSheetCommonOff(mIndex)" size="small" @change="toggleSheetCommon(mIndex, $event)" />
              </div>
              <div v-if="!isSheetCommonOff(mIndex)" class="sheet-common-grid">
                <span v-for="suggestion in getSpecValueSuggestions(mIndex)"
                      :key="suggestion.id || suggestion.valueText"
                      class="sheet-common-chip"
                      @click="addSuggestedSpecValue(mIndex, suggestion)">{{ suggestion.valueText }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="price-block">
        <div class="price-block-title">已设置规格商品</div>
        <div class="sheet-combo-list">
          <div v-for="(row, rIndex) in sheetComboRows" :key="'sheet-combo-' + rIndex" class="sheet-combo-row"
               :class="{ 'is-batch': sheetBatchRows.indexOf(row) !== -1 || isSheetPriceFilled(row), 'is-on': sheetSelectedRows.indexOf(row) !== -1 }" @click="toggleSheetSkuRow(row)">
            <div class="sheet-combo-head">
              <span class="sheet-combo-name">{{ shortSkuText(row) }}</span>
              <span class="sheet-combo-tag" :class="{ 'is-done': isSheetPriceFilled(row) }">{{ isSheetPriceFilled(row) ? '已填' : '待填' }}</span>
            </div>
            <div class="sheet-combo-detail">
              <span>进货价 {{ row.purchaseDecimal || '-' }}</span>
              <span>零售价 {{ row.commodityDecimal || '-' }}</span>
              <span>最低价 {{ row.lowDecimal || '-' }}</span>
              <span>划线价 {{ row.marketPrice || '-' }}</span>
            </div>
          </div>
        </div>
        <div v-if="!sheetComboRows.length" class="sheet-choice-empty">暂无 SKU，请先设置规格</div>
      </div>
      <div class="price-block">
        <div class="price-block-title">价格填写框</div>
        <div v-if="sheetSelectedRow" class="sheet-price-grid">
          <label class="sheet-price-field">
            <span class="sheet-price-label">进货价 <span class="sheet-price-req">*</span></span>
            <a-input :value="sheetSelectedRow.purchaseDecimal" class="sheet-price-input" placeholder="必填"
                     inputmode="decimal" @input="onSheetPriceInput('purchaseDecimal', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">零售价 <span class="sheet-price-req">*</span></span>
            <a-input :value="sheetSelectedRow.commodityDecimal" class="sheet-price-input" placeholder="必填"
                     inputmode="decimal" @input="onSheetPriceInput('commodityDecimal', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">划线价</span>
            <a-input :value="sheetSelectedRow.marketPrice" class="sheet-price-input" placeholder="0.00"
                     inputmode="decimal" @input="onSheetPriceInput('marketPrice', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">最低价</span>
            <a-input :value="sheetSelectedRow.lowDecimal" class="sheet-price-input" placeholder="0.00"
                     inputmode="decimal" @input="onSheetPriceInput('lowDecimal', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">最低库存预警</span>
            <a-input :value="sheetSelectedRow.lowSafeStock" class="sheet-price-input" placeholder="0"
                     inputmode="numeric" @input="onSheetPriceInput('lowSafeStock', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">最高库存预警</span>
            <a-input :value="sheetSelectedRow.highSafeStock" class="sheet-price-input" placeholder="0"
                     inputmode="numeric" @input="onSheetPriceInput('highSafeStock', $event)" />
          </label>
          <label class="sheet-price-field">
            <span class="sheet-price-label">供应商</span>
            <a-select :value="sheetSelectedRow.supplierId" class="sheet-price-input" placeholder="请选择供应商"
                      :options="supplierOptions" allowClear showSearch optionFilterProp="children"
                      @change="setSheetPriceField('supplierId', $event)" />
          </label>
        </div>
        <div v-else class="sheet-choice-empty">{{ sheetComboRows.length ? '请选择商品卡片' : '暂无 SKU，请先设置规格' }}</div>
        <div class="price-fill-foot">
          <div class="price-fill-progress">
            <a-progress class="price-fill-bar" :percent="priceFillSnapshot.percent" :strokeWidth="6" strokeColor="#16a34a" :showInfo="false" />
            <span class="price-fill-text">已填 {{ priceFillSnapshot.filled }}/{{ priceFillSnapshot.total }}</span>
          </div>
          <a-button size="small" class="price-fill-batch-btn" :disabled="!sheetSelectedRows.length"
                    @click="batchSetSheetPrices">批量设置</a-button>
        </div>
      </div>
      </div>
    </a-modal>
    <!-- 期初库存：门店/仓库/录入人/日期自动带入，按已选 SKU 逐项填数量 -->
    <a-modal
      :visible="openingStockVisible"
      title="期初库存"
      :zIndex="1200"
      :width="isMobileView ? '92%' : 460"
      :footer="null"
      class="opening-stock-modal"
      @cancel="cancelOpeningStock">
      <div class="os-form">
        <div class="os-field">
          <span class="os-label">门店</span>
          <a-select class="os-control" mode="combobox" :value="openingStockForm.store" :options="storeOptions"
                    placeholder="请选择或输入门店" @change="openingStockForm.store = $event" />
        </div>
        <div class="os-field">
          <span class="os-label">仓库</span>
          <a-select class="os-control" :value="openingStockForm.depotId" :options="depotOptions"
                    placeholder="请选择仓库" @change="openingStockForm.depotId = $event" />
        </div>
        <div class="os-field">
          <span class="os-label">录入人</span>
          <a-input class="os-control" v-model="openingStockForm.entryUser" placeholder="请输入录入人" />
        </div>
        <div class="os-field">
          <span class="os-label">日期</span>
          <a-input class="os-control" v-model="openingStockForm.dateText" placeholder="请输入日期" />
        </div>
        <div class="os-skus">
          <div class="os-skus-head">
            <span class="os-skus-title">已选规格商品</span>
            <span class="os-skus-count">{{ openingStockItems.length }} 个 SKU</span>
          </div>
          <div v-for="(item, index) in openingStockItems" :key="'opening-stock-' + index" class="os-sku">
            <span class="os-sku-name">{{ item.spec }}</span>
            <a-input class="os-qty" :value="item.qty" inputmode="numeric" placeholder="请输入"
                     @input="onOpeningStockQtyInput(item, $event)" />
            <span class="os-unit">{{ item.unit || '件' }}</span>
          </div>
          <div v-if="!openingStockItems.length" class="os-empty">请先在已设置规格商品中点选商品卡片</div>
        </div>
        <div class="os-actions">
          <a-button @click="cancelOpeningStock">取消</a-button>
          <a-button type="primary" @click="confirmOpeningStock">确定</a-button>
        </div>
      </div>
    </a-modal>
    <!-- 期初库存：确定后进入标签打印预览（按所选类型加载模板，按 SKU 输出单页标签流） -->
    <opening-stock-label-preview
      :visible="openingStockPreviewVisible"
      :material="model"
      :items="openingStockPreviewItems"
      :store="openingStockForm.store"
      :depot="openingStockDepotName"
      :entry-user="openingStockForm.entryUser"
      :date-text="openingStockForm.dateText"
      @close="closeOpeningStockPreview" />
    <!-- 识别原图文件框：相册多选 / 拍照 -->
    <input ref="aggGalleryInput" type="file" accept="image/*" multiple class="agg-file-input" @change="onAggFilesChange" />
    <input ref="aggCameraInput" type="file" accept="image/*" capture="environment" class="agg-file-input" @change="onAggFilesChange" />
    <!-- 规格图片文件框由 createSpecImageInput() 挂在 body，避免受隐藏宿主/弹层层叠影响 -->
    <!-- 规格值图片裁剪：选图后先加载到裁剪框，确认裁剪后再上传回填 -->
    <crop-image-modal
      :visible="specCropVisible"
      :file="specCropFile"
      @confirm="onSpecCropConfirm"
      @cancel="onSpecCropCancel"
      @error="onSpecCropError" />
  </component>
</template>
<script>
  import pick from 'lodash.pick'
  import BatchSetPriceModal from './BatchSetPriceModal'
  import OcrRecognizeModal from './OcrRecognizeModal'
  import OpeningStockLabelPreview from './OpeningStockLabelPreview'
  import JEditableTable from '@/components/jeecg/JEditableTable'
  import MobileProductCard from '@/components/mobile/MobileProductCard'
  import CropImageModal from '@/components/mobile/CropImageModal'
  import { getSkuImgUrl } from '@/views/material/utils/materialDisplay'
  import { buildGoodsCardModel } from '@/views/material/utils/goodsCardModel'
  import { FormTypes, getRefPromise, VALIDATE_NO_PASSED, validateFormAndTables } from '@/utils/JEditableTableUtil'
  import { changeNameToPinYin, checkMaterial, checkMaterialCode, checkSkuBarCodes, getMaterialAttributeNameList, getMaterialCategorySpecValues, deleteMaterialCategorySpecValue, getMaxBarCode, queryMaterialCategoryTreeList, getDepotList, findBySelectSup } from '@/api/api'
  import { autoJumpNextInput, handleIntroJs, removeByVal, addBigNumbers } from '@/utils/util'
  import { getAction, httpAction, postAction } from '@/api/manage'
  import JImageUpload from '@/components/jeecg/JImageUpload'
  import JDate from '@/components/jeecg/JDate'
  import JModal from '@/components/jeecg/JModal'
  import Vue from 'vue'
  import { axios as uploadHttp } from '@/utils/request'
  import { compressImageFile } from '@/utils/imageCompress'
  import { enableKeyboardInputOverlay, disableKeyboardInputOverlay } from '@/utils/keyboardInputOverlay'
  import { recognizeTextFromImage } from '@/views/material/utils/productTextScan'

  // 识别结果页图片角度刻度：每 1° 对应的像素宽度 / 送 OCR 的长边上限
  const AGG_ANGLE_PX_PER_DEG = 4
  const AGG_MAX_OCR_EDGE = 2048
  // 图片编辑框裁剪框占舞台的比例：左右各留 15%，上下各留 11%
  const AGG_CROP_FRAME = { left: 0.15, top: 0.11, width: 0.7, height: 0.78 }

  // 识别结果页输入框：聚焦时在键盘上方弹出文本输入弹层（价格设置弹层已显式关闭接管）
  const AGG_KEYBOARD_INPUT_SELECTOR = '.agg-sheet-modal:not(.price-sheet-modal) .ant-modal-body input, .agg-sheet-modal:not(.price-sheet-modal) .ant-modal-body textarea'

  export default {
    name: "MaterialModal",
    props: {
      // 内联模式：表单直接铺在页面中，不再以弹层形式出现
      inline: { type: Boolean, default: false },
      // AI添加商品模式：页面直接展示识别结果，关闭结果页时退出表单
      aiMode: { type: Boolean, default: false },
      // 直接编辑模式：不渲染标准编辑表单，只加载“编辑商品”价格页
      directPriceEdit: { type: Boolean, default: false }
    },
    components: {
      BatchSetPriceModal,
      OcrRecognizeModal,
      OpeningStockLabelPreview,
      JImageUpload,
      JDate,
      JModal,
      JEditableTable,
      MobileProductCard,
      CropImageModal,
      VNodes: {
        functional: true,
        render: (h, ctx) => ctx.props.vnodes,
      }
    },
    data () {
      return {
        title:"操作",
        width: '1300px',
        visible: false,
        modalStyle: '',
        action: '',
        autoAddSpec: false,
        activeKey: '1',
        // 手机端：基本信息 / 商品信息 / 价格设置 三页横向滑动切换
        isMobileView: window.innerWidth <= 768,
        mobilePageIndex: 0,
        mobilePageTitles: ['基本信息', '商品信息', '价格设置'],
        categoryTree: [],
        fileList:[],
        switchDisabled: false, //开关的启用状态
        barCodeSwitch: false, //生成条码开关
        categorySelected: false, // 是否已选择类别
        specLocked: false, // 规格是否锁定（从类别配置加载后禁止修改规格名称及增删）
        categoryImageStatePending: false, // 编辑时待按类别配置同步“添加规格图片”开关状态
        presetCategoryId: null, // 页面级类别选择后待应用到表单的类别
        presetCategoryUnit: '', // 页面级类别选择时解析出的默认单位（兜底回填）

        maxBarCodeInfo: '', //最大条码
        meDeleteIdList: [], //删除条码信息的id数组
        prefixNo: 'material',
        materialAttributeList: [],
        specModules: [],
        specValueSuggestionCache: {},
        specImageOcrVisible: false,
        specImageOcrFile: null,
        pendingSpecImage: null,
        // 单图识别与结果预览
        specRecognizeOcrVisible: false,
        specAggregateVisible: false,
        // 价格填写弹层（识别结果页之上）
        priceSheetVisible: false,
        // 识别结果页正在添加图片的规格维度（复用规格图片识别弹层）
        pendingAggImageDim: null,
        // 价格弹层规格设置中正在添加图片的规格值
        pendingSheetSpecImage: null,
        // 规格图片裁剪弹层：选图后先裁剪，确认后上传回填
        specCropVisible: false,
        specCropFile: null,
        specCropTarget: null,
        // 规格图片回填中：图片变化只刷新行图片，不重建 SKU 组合
        specImageSyncing: false,
        // 识别结果是否已写入规格，避免价格弹层里的改写被识别原值覆盖
        aggSpecApplied: false,
        specAggregateLoading: false,
        specAggregateResult: null,
        // 识别结果页内必填项校验提示（字段 -> 提示文案），校验失败时定位并聚焦对应输入框
        aggFieldErrors: {},
        aggManuallyEditedFields: {},
        // 识别结果页保存状态与提示，保证点击保存后始终有可见反馈
        aggSaving: false,
        aggSaveHint: '',
        aggSaveHintError: false,
        // 识别原图大图预览（识别结果页图片框点击图片打开）
        aggImagePreviewVisible: false,
        // 图片来源选择弹层：相册（可多选）/ 拍照
        aggImagePickerVisible: false,
        // 识别结果页图片框：可添加/拍摄多张图片
        aggImages: [],
        aggImageSeq: 0,
        aggActiveImageIndex: 0,
        aggImageRecognizing: false,
        // 属性选择弹层：识别前选择商品类别与需要展示/回填的基础属性
        aggAttrSheetVisible: false,
        aggAttrCategoryId: undefined,
        aggRecognizeFields: [],
        // 图片编辑框裁剪：舞台尺寸与拖拽/缩放状态
        aggStageW: 0,
        aggStageH: 0,
        aggCropDragging: false,
        aggCropPointers: {},
        aggCropPanStart: null,
        aggCropStartDist: 0,
        aggCropStartScale: 1,
        // 大图角度刻度尺与拖动调整状态
        aggAngleTicks: [],
        aggAngleDragging: false,
        aggAngleStartX: 0,
        aggAngleStartAngle: 0,
        aggAngleDragValue: 0,
        aggRotateTimer: null,
        // 规格图片识别原文，键为 mIndex_vIndex，保存商品时用于纠错学习
        specOcrRawMap: {},
        specJudgements: [],
        // 识别到的基础属性原始值：属性字段 -> 识别原文，保存时用于归一化学习
        baseOcrRawMap: {},
        // 识别完成时的自动回填基线：保存时用于区分「沿用回填」与「手动修改」
        baseAutoFillMap: {},
        // 识别到的属性名别名（如 检测员 -> inspection），保存在本机并同步样本库
        aggLabelAliases: {},
        // 识别到的规格子项别名（如 铭套 -> 枕套）
        aggChildAliases: {},
        // 当前聚焦的识别输入框：基础属性/规格值/子规格
        aggFocus: null,
        // 属性名常见别名（含 OCR 易错写法），用于自动归一化
        propertyNameSynonyms: {
          '检验': ['质检', '检测', '质检员', '检测员', '检验员', '质鹼', '检鹼'],
          '安全类别': ['安全别', '安全级别', '安全等级', '安全类'],
          '执行标准': ['执行标', '执行标准号', '执行标谁'],
          '制造商': ['造商', '生产商', '生产厂家', '制造商'],
          '名称': ['品名', '产品名称', '商品名称'],
          '面料': ['材质', '面料成分']
        },
        // 规格子项常见别名（含 OCR 易错写法）
        specChildSynonyms: {
          '枕套': ['铭套', '忱套', '枕头套', '枕袋'],
          '被套': ['被罩', '被袋'],
          '床单': ['床布', '床垫单']
        },
        meOldDataSource: [],
        batchColumn: undefined,
        batchColumnValue: '',
        batchPurchasePrice: '',
        batchCommodityPrice: '',
        batchStock: '',
        batchLowSafeStock: '',
        batchHighSafeStock: '',
        batchMarketPrice: '',
        batchDepotId: undefined,
        batchStore: undefined,
        // 价格弹层已设置规格商品：当前选中的 SKU 行（可多选），价格填写框写入选中行
        sheetActiveRows: [],
        // 批量设置过的 SKU 行：卡片以浅红标记，点击卡片取消选中时同步移除
        sheetBatchRows: [],
        // 价格弹层常用规格值：按规格类记录是否关闭展示（默认开启）
        sheetCommonOff: {},
        // 是否有未保存的改动（用于关闭/刷新前提示）
        formDirty: false,
        // 打开表单时的数据快照，用于对比是否有未保存的内容
        initialSnapshot: null,
        // 草稿自动保存（防止 iOS 刷新/下拉重新加载导致数据丢失）
        draftTimer: null,
        draftWatchTimer: null,
        draftRestored: false,
        // 门店下拉选项：门店主数据暂未接入，先保留空选项（允许为空）
        storeOptions: [],
        // 供应商下拉选项（价格填写框使用）
        supplierOptions: [],
        // 期初库存弹层：门店/仓库/录入人/日期自动带入，已选规格商品逐项填数量
        openingStockVisible: false,
        openingStockPreviewVisible: false,
        openingStockItems: [],
        openingStockPreviewItems: [],
        openingStockForm: { store: '', depotId: undefined, entryUser: '', dateText: '' },
        // 价格填写进度快照：只有打开价格页、点击批量设置后才重新统计
        priceFillSnapshot: { filled: 0, total: 0, percent: 0 },
        // 保存后先展示标签预览，关闭预览再关闭商品弹层
        openingStockPreviewPending: false,
        // 保存商品数据之后待弹出期初库存（两步保存）
        openingStockAfterSave: false,
        // 价格页未填全时选择「退出」：保存商品与 SKU 后直接关闭返回 AI 添加页
        aggExitAfterSave: false,
        depotList: [],
        selectedSpecFilter: -1,
        batchSpecFilters: {},
        model: {},
        showOkFlag: true,
        setTimeFlag: null,
        basePropertyList: [
          { nativeName: '名称', field: 'name', visible: true, sort: 0, anotherName: '名称', fixed: true },
          { nativeName: '单位', field: 'unit', visible: true, sort: 1, anotherName: '单位', fixed: true },
          { nativeName: '品牌', field: 'brand', visible: true, sort: 2, anotherName: '品牌', fixed: true },
          { nativeName: '助记码', field: 'mnemonic', visible: true, sort: 3, anotherName: '助记码', fixed: true },
          { nativeName: '类别', field: 'categoryId', visible: true, sort: 4, anotherName: '类别', fixed: true },
          { nativeName: '填充物重量', field: 'weight', visible: true, sort: 5, anotherName: '填充物重量', fixed: true },
          { nativeName: '制造商', field: 'mfrs', visible: true, sort: 6, anotherName: '制造商', fixed: true },
          { nativeName: '序列号', field: 'enableSerialNumber', visible: false, sort: 7, anotherName: '序列号', fixed: true },
          { nativeName: '条码', field: 'barCode', visible: true, sort: 8, anotherName: '条码', fixed: true },
          { nativeName: '商品ID', field: 'id', visible: false, sort: 9, anotherName: '商品ID', fixed: true },
          { nativeName: '面料', field: 'fabric', visible: true, sort: 10, anotherName: '面料', fixed: true },
          { nativeName: '安全类别', field: 'safetyCategory', visible: true, sort: 11, anotherName: '安全类别', fixed: true },
          { nativeName: '执行标准', field: 'executiveStandard', visible: true, sort: 12, anotherName: '执行标准', fixed: true },
          { nativeName: '等级', field: 'grade', visible: true, sort: 13, anotherName: '等级', fixed: true },
          { nativeName: '检验', field: 'inspection', visible: true, sort: 14, anotherName: '检验', fixed: true },
          { nativeName: '填充物', field: 'filler', visible: true, sort: 15, anotherName: '填充物', fixed: true },
          { nativeName: '扩展1', field: 'otherField1', visible: true, sort: 16, anotherName: '扩展1', fixed: false },
          { nativeName: '扩展2', field: 'otherField2', visible: true, sort: 17, anotherName: '扩展2', fixed: false },
          { nativeName: '扩展3', field: 'otherField3', visible: true, sort: 18, anotherName: '扩展3', fixed: false },
          { nativeName: '扩展4', field: 'otherField4', visible: true, sort: 19, anotherName: '扩展4', fixed: false },
          { nativeName: '扩展5', field: 'otherField5', visible: true, sort: 20, anotherName: '扩展5', fixed: false },
          { nativeName: '扩展6', field: 'otherField6', visible: true, sort: 21, anotherName: '扩展6', fixed: false },
          { nativeName: '扩展7', field: 'otherField7', visible: true, sort: 22, anotherName: '扩展7', fixed: false }
        ],
        propertyConfigVisible: false,
        // 商品基础信息属性的 field 列表（用于属性设置弹窗，仅这些可勾选/排序）
        basePropertyFields: ['name','unit','brand','mnemonic','categoryId','weight','mfrs','barCode','id',
          'fabric','safetyCategory','executiveStandard','grade','inspection','filler',
          'otherField1','otherField2','otherField3','otherField4','otherField5','otherField6','otherField7'],
        // 属性设置：每行列数（默认4列）
        propertyConfigCols: 4,
        // 属性设置：勾选的基础属性字段数组（按勾选顺序）
        propertyConfigSelected: [],
        // 扩展字段别名配置项（按扩展1~7 顺序）
        propertyConfigAliasList: {
          otherField1: { label: '扩展1' },
          otherField2: { label: '扩展2' },
          otherField3: { label: '扩展3' },
          otherField4: { label: '扩展4' },
          otherField5: { label: '扩展5' },
          otherField6: { label: '扩展6' },
          otherField7: { label: '扩展7' }
        },
        // 属性设置：扩展字段别名
        propertyConfigAlias: { otherField1: '扩展1', otherField2: '扩展2', otherField3: '扩展3', otherField4: '扩展4', otherField5: '扩展5', otherField6: '扩展6', otherField7: '扩展7' },
        meTable: {
          loading: false,
          dataSource: [],
          columns: [
            {
              title: '进货价', key: 'purchaseDecimal', width: '15%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '请输入${title}'
            },
            {
              title: '零售价', key: 'commodityDecimal', width: '15%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '请输入${title}'
            },
            {
              title: '划线价', key: 'marketPrice', width: '15%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '请输入${title}'
            },
            {
              title: '期初库存', key: 'stock', width: '15%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '请输入${title}'
            },
            {
              title: '最低库存预警', key: 'lowSafeStock', width: '12%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '低于该值预警'
            },
            {
              title: '最高库存预警', key: 'highSafeStock', width: '12%', type: FormTypes.inputNumber, defaultValue: '', placeholder: '高于该值预警'
            },
            {
              title: '仓库', key: 'depotId', width: '20%', type: FormTypes.sel_search, defaultValue: '', placeholder: '请选择${title}',
              options: []
            },
            {
              title: '门店', key: 'store', width: '20%', type: FormTypes.input, defaultValue: '', placeholder: '请输入${title}'
            }
          ]
        },
        confirmLoading: false,
        ocrVisible: false,
        // SKU 规格列结构签名，用于避免输入规格值时反复重建列（null 表示需强制重建）
        skuColumnSignature: null,
        // 编辑回显规格时暂停规格变化监听
        suppressSpecSync: false,
        form: this.$form.createForm(this),
        validatorRules:{
          name:{
            rules: [
              { required: true, message: '请输入名称!' },
              { max: 100, message: '长度请小于100个字符', trigger: 'blur' }
            ]
          },
          unit:{
            rules: [
              { required: true, message: '请输入单位!' }
            ]
          },
          categoryId:{
            rules: [
              { required: true, message: '请选择类别（须选二级类目）!' }
            ]
          }
        },
        url: {
          add: '/material/add',
          edit: '/material/update',
          materialsExtendList: '/materialsExtend/getDetailList'
        }
      }
    },
    computed: {
      // 编辑页内联表单：手机端三页改为纵向堆叠展示（基础信息 → 已添加规格 → 规格具体信息）
      isInlineMobile() {
        return this.isMobileView && !!this.inline
      },
      labelCol() {
        return this.isMobileView
          ? { xs: { span: 7 }, sm: { span: 6 } }
          : { xs: { span: 24 }, sm: { span: 6 } }
      },
      wrapperCol() {
        return this.isMobileView
          ? { xs: { span: 17 }, sm: { span: 18 } }
          : { xs: { span: 24 }, sm: { span: 18 } }
      },
      // 弹窗模式下透传给 JModal 的属性集合
      modalProps() {
        return {
          title: this.title,
          width: this.width,
          visible: this.visible,
          confirmLoading: this.confirmLoading,
          prefixNo: this.prefixNo,
          switchHelp: true,
          switchFullscreen: true,
          id: this.prefixNo
        }
      },
      // 属性设置弹窗中可选的列：仅商品基础信息属性
      propertyConfigBaseColumns() {
        return this.basePropertyList.filter(p => this.basePropertyFields.includes(p.field))
      },
      // 基本信息中是否展示了「类别」字段（未展示时用隐藏字段承载）
      categoryFieldVisible() {
        return this.basePropertyRows.some(row => row.some(p => p.field === 'categoryId'))
      },
      // 类别树：一级节点禁用，仅可选二级类目
      categoryTreeFiltered() {
        return this.disableLevelOneNodes(this.categoryTree || [])
      },
      // 表单每列的 span（24 / 每行列数）
      formColSpan() {
        const cols = this.propertyConfigCols || 4
        return Math.floor(24 / cols)
      },
      basePropertyRows() {
        // 按 propertyConfigSelected 顺序构建可见属性列表
        let visible = []
        if (this.propertyConfigSelected && this.propertyConfigSelected.length > 0) {
          for (let i = 0; i < this.propertyConfigSelected.length; i++) {
            const prop = this.basePropertyList.find(p => p.field === this.propertyConfigSelected[i])
            if (prop && prop.visible) {
              visible.push(prop)
            }
          }
        } else {
          // 兜底：按 sort 顺序
          visible = this.basePropertyList.filter(p => p.visible && this.basePropertyFields.includes(p.field))
          visible.sort((a, b) => a.sort - b.sort)
        }
        const cols = this.propertyConfigCols || 4
        const rows = []
        for (let i = 0; i < visible.length; i += cols) {
          rows.push(visible.slice(i, i + cols))
        }
        return rows
      },
      skuTableBodyHeight() {
        // JEditableTable 的行高约为54px，按SKU数量展开表格。
        return Math.max((this.meTable.dataSource || []).length * 54, 54)
      },
      // 识别结果确认：单图单商品，按类别规格维度展示（规格值1 一组）
      specImageGroups() {
        let result = this.specAggregateResult
        if (!result) return []
        let dims = (result.dimensions || []).filter(dim => dim.name)
        if (!dims.length) return []
        return [{ index: 1, imagePath: result.imagePath || '', rawText: result.rawText || '', dimensions: dims }]
      },
      // 识别到但未对应现有基础属性的标签（含已自动归一化的，供核对/撤销）
      aggUnmatchedProps() {
        let result = this.specAggregateResult
        if (!result) return []
        return (result.unmatchedProps || []).filter(prop => !prop.rejected && (prop.autoFilled || (prop.value || '').trim()))
      },
      // 所有基础属性（按属性设置中的别名显示，名称右对齐输出）
      aggBindableProps() {
        let skip = ['categoryId', 'id', 'mnemonic', 'enableSerialNumber']
        return (this.basePropertyList || [])
          .filter(p => this.basePropertyFields.includes(p.field) && skip.indexOf(p.field) < 0 && p.visible !== false)
          .map(p => ({ field: p.field, label: p.anotherName || p.nativeName, nativeName: p.nativeName || '' }))
      },
      // 属性选择弹层中的可选识别属性：与基础属性保持一致
      aggAttrOptions() {
        return this.aggBindableProps
      },
      // 识别结果页实际展示的基础属性：仅展示本次勾选的属性；未勾选时兼容旧流程展示全部
      aggVisibleProps() {
        let fields = this.aggRecognizeFields || []
        // AI添加商品：兜底默认属性，避免未经过属性选择时把全部属性都铺出来
        if (!fields.length && this.aiMode) {
          fields = ['name', 'unit', 'brand', 'fabric', 'grade', 'safetyCategory', 'barCode']
        }
        if (!fields.length) return this.aggBindableProps
        return this.aggBindableProps.filter(prop => fields.indexOf(prop.field) >= 0)
      },
      // 识别结果页标题
      aggregateModalTitle() {
        return this.aiMode ? 'AI添加商品' : '识别结果确认'
      },
      // 当前查看的识别原图
      aggActiveImage() {
        return this.aggImages[this.aggActiveImageIndex] || null
      },
      // 当前角度：拖动中取实时值，松手后取图片已落地的角度
      aggAngleValue() {
        if (this.aggAngleDragging) return this.aggAngleDragValue
        return (this.aggActiveImage && this.aggActiveImage.angle) || 0
      },
      aggAngleText() {
        return this.aggAngleValue + '°'
      },
      // 刻度按绝对角度铺开，整体平移到当前角度，中心游标固定不动
      aggAngleRulerStyle() {
        return { transform: 'translateX(' + (-this.aggAngleValue * AGG_ANGLE_PX_PER_DEG) + 'px)' }
      },
      // 识别结果卡片左侧显示的当前图片
      aggThumbImage() {
        return (this.aggActiveImage && this.aggActiveImage.preview) || ''
      },
      // 编辑框图片变换：平移 + 缩放，拖动角度刻度时叠加旋转预览
      aggCropImageStyle() {
        const item = this.aggActiveImage
        if (!item) return null
        const view = item.view || { scale: 1, x: 0, y: 0 }
        let transform = 'translate3d(' + (view.x || 0) + 'px,' + (view.y || 0) + 'px,0) scale(' + (view.scale || 1) + ')'
        if (this.aggAngleDragging) {
          transform += ' rotate(' + (this.aggAngleDragValue - this.aggAngleStartAngle) + 'deg)'
        }
        return { transform }
      },
      // 识别到的全部内容标签（如 200*230），点击可填入当前聚焦的输入框
      allOcrTags() {
        let tags = []
        let seen = {}
        ;(this.specImageGroups || []).forEach(group => {
          let texts = [group && group.rawText]
          ;((group && group.dimensions) || []).forEach(dim => texts.push(dim.rawText))
          texts.forEach(text => {
            ;((text || '')).split(/[\r\n]+/).forEach(line => {
              line = (line || '').trim()
              if (!line || line.length > 40 || seen[line]) return
              seen[line] = true
              tags.push(line)
            })
          })
        })
        return tags.slice(0, 60)
      },
      // 识别文字标签展示顺序：按卡片实际宽度排列，优先把能放下的下一条标签凑到同一行
      ocrTagList() {
        let tags = this.allOcrTags || []
        if (tags.length < 2) return tags
        let viewportWidth = typeof window !== 'undefined' ? window.innerWidth : 375
        // 内容区宽度：手机端为视口宽度减去内容区与卡片内边距，桌面端为弹窗 760 减去两侧留白
        let containerWidth = this.isMobileView ? Math.max(viewportWidth - 32, 160) : 688
        let gap = 8
        let items = tags.map((text, index) => {
          let width = 22 // 左右内边距 + 边框
          for (let i = 0; i < text.length; i++) {
            width += text.charCodeAt(i) > 255 ? 13 : 7
          }
          return { text, index, width: Math.min(width, containerWidth / 2) }
        })
        let remaining = items.slice()
        let ordered = []
        while (remaining.length) {
          let first = remaining.shift()
          ordered.push(first)
          let free = containerWidth - first.width - gap
          if (free <= 0) continue
          // 从剩余标签中就近找一条能放进当前行空白的标签
          let fitIndex = remaining.findIndex(item => item.width <= free)
          if (fitIndex >= 0) ordered.push(remaining.splice(fitIndex, 1)[0])
        }
        return ordered.map(item => item.text)
      },
      /** 合并页价格填写进度：按全部待填 SKU 实时统计 */
      aggPriceFillStat() {
        return this.computePriceFillStat()
      },
      selectedFilterCount() {
        let total = 0
        let keys = Object.keys(this.batchSpecFilters)
        for (let i = 0; i < keys.length; i++) {
          total += (this.batchSpecFilters[keys[i]] || []).length
        }
        return total
      },
      selectedFilterTagList() {
        let tags = []
        let that = this
        let keys = Object.keys(this.batchSpecFilters)
        for (let i = 0; i < keys.length; i++) {
          let mIndex = keys[i]
          let values = this.batchSpecFilters[mIndex] || []
          for (let j = 0; j < values.length; j++) {
            tags.push({ mIndex: mIndex, value: values[j], label: values[j] })
          }
        }
        return tags
      },
      depotOptions() {
        let opts = []
        for (let i = 0; i < this.depotList.length; i++) {
          let d = this.depotList[i]
          opts.push({ value: String(d.id), label: d.name })
        }
        return opts
      },
      // 期初库存：仓库显示名（打印标签用）
      openingStockDepotName() {
        let id = String(this.openingStockForm.depotId || '')
        let option = this.depotOptions.find(item => String(item.value) === id)
        return option ? option.label : ''
      },
      // 批量设置行：期初库存大于 0 时，仓库/门店才可选择
      batchStockPositive() {
        if (this.batchStock === '' || this.batchStock === null || this.batchStock === undefined) return false
        let num = Number(this.batchStock)
        return !isNaN(num) && num > 0
      },
      // 编辑商品价格页：基础信息全部字段（商品编码、条码、助记码只读）
      sheetBaseFields() {
        if (this.action !== 'edit') return []
        const readonlyFields = ['id', 'barCode', 'mnemonic', 'categoryId', 'enableSerialNumber']
        return (this.basePropertyList || []).map(p => ({
          field: p.field,
          label: p.field === 'id' ? '商品编码' : (p.anotherName || p.nativeName),
          editable: readonlyFields.indexOf(p.field) === -1
        }))
      },
      // 价格弹层已设置规格商品：选中行集合，价格填写框作用于全部选中行
      sheetSelectedRows() {
        let rows = this.meTable.dataSource || []
        if (!this.sheetActiveRows.length) return []
        return rows.filter(row => this.sheetActiveRows.indexOf(row) !== -1)
      },
      // 价格填写框回显第一个选中行
      sheetSelectedRow() {
        return this.sheetSelectedRows[0] || null
      },
      // 已设置规格商品：展示该商品全部 SKU 卡片
      // 排序按规格（尺寸）归类：同一尺寸的规格值聚在一起，组内保持原有顺序
      sheetComboRows() {
        let rows = this.meTable.dataSource || []
        if (rows.length < 2) return rows
        // 规格名已移除：优先取带子规格（如 被套/床单/枕套）的复合模块，否则取最后一个
        let sizeIndex = -1
        this.specModules.forEach((module, index) => {
          if ((module.childNames || []).length) sizeIndex = index
        })
        if (sizeIndex === -1) sizeIndex = this.specModules.length - 1
        if (sizeIndex < 0) return rows
        let groupRank = {}
        let groupCount = 0
        let keyed = rows.map((row, index) => {
          let text = String(row['skuField' + (sizeIndex + 1)] || '')
          // 复合规格值形如 200x230cm/260x270cm/48x74cm，取首段作为尺寸归组依据
          let key = text.split('/')[0].trim()
          if (groupRank[key] === undefined) groupRank[key] = groupCount++
          return { row: row, index: index, rank: groupRank[key] }
        })
        keyed.sort(function(a, b) {
          if (a.rank !== b.rank) return a.rank - b.rank
          return a.index - b.index
        })
        return keyed.map(function(item) { return item.row })
      },
      // 手机端价格页顶部：以商品卡片展示该商品已设置的全部规格信息
      skuSummaryCards() {
        const modules = this.specModules || []
        if (!modules.length) return []
        const rows = this.meTable.dataSource || []
        const materialName = (this.model && this.model.name) || ''
        const defaultImg = this.fileList || ''
        return rows.map(row => {
          const specs = []
          let imgUrl = ''
          for (let i = 0; i < modules.length; i++) {
            const module = modules[i] || {}
            const text = row['skuField' + (i + 1)]
            if (!text) continue
            const moduleName = (module.childNames && module.childNames.length)
              ? module.childNames.join('/')
              : ('规格' + (i + 1))
            const values = Array.isArray(module.values) ? module.values : []
            for (let j = 0; j < values.length; j++) {
              const value = values[j] || {}
              if (value.text === text && value.image && !imgUrl) {
                imgUrl = value.image
              }
            }
            specs.push({ label: moduleName, value: text })
          }
          return {
            name: materialName,
            imgUrl: imgUrl || defaultImg,
            specs: specs,
            price: row.commodityDecimal,
            card: buildGoodsCardModel(row, {
              name: materialName,
              image: imgUrl || defaultImg,
              specLines: specs,
              price: row.commodityDecimal
            })
          }
        })
      }
    },
    watch: {
      // 监听 specModules 深度变化（规格名称、规格值文本、图片、启用状态）
      // 不依赖 a-input 的 @blur 事件（在某些场景下不触发），保证表格实时刷新
      specModules: {
        deep: true,
        handler: function () {
          // 编辑回显阶段由 restoreSpecModulesFromSkuRows 自行同步列，避免重复重建行
          if (this.suppressSpecSync) return
          // 图片回填只刷新行图片，不能触发 SKU 组合重建（否则大规格会假死）
          if (this.specImageSyncing) return
          this.onSpecChange()
        }
      },
      // 识别结果弹层打开时冻结高度，键盘弹起不再重排页面
      specAggregateVisible (val) {
        if (!val) return
        this.$nextTick(() => this.freezeSheetHeight())
        // 键盘收起动画结束后再校正一次，避免按键盘弹起时的可视高度冻结成半屏
        setTimeout(() => this.freezeSheetHeight(), 350)
      }
    },
    created () {
      this.loadBasePropertyConfig()
      this.loadDepotOptions()
      this.loadSupplierOptions()
      let realScreenWidth = window.screen.width
      this.width = realScreenWidth<1500?'1200px':'1400px'
    },
    mounted() {
      // 容器可能尚未挂载，需判空，否则键盘事件注册会报错
      const hostEl = document.getElementById(this.prefixNo)
      if (hostEl) hostEl.addEventListener('keydown', this.handleOkKey)
      // 识别页属性/规格输入框：键盘弹起时在键盘上方弹出文本输入弹层
      enableKeyboardInputOverlay(AGG_KEYBOARD_INPUT_SELECTOR)
      window.addEventListener('resize', this.onWindowResize)
      window.addEventListener('resize', this.onSheetViewportResize)
      window.addEventListener('orientationchange', this.onSheetViewportResize)
      window.addEventListener('beforeunload', this.handleBeforeUnload)
      this.aggLabelAliases = Vue.ls.get('material_ocr_label_alias') || {}
      this.aggChildAliases = Vue.ls.get('material_ocr_child_alias') || {}
      // 规格图片文件框挂到 body：隐藏宿主内选图在移动端会失效
      this.createSpecImageInput()
      // iOS 无法拦截系统级刷新，定期自动保存草稿，刷新后可恢复
      this.draftWatchTimer = setInterval(() => {
        if (this.visible && this.hasUnsavedData()) this.saveDraft()
      }, 2000)
    },
    beforeDestroy() {
      const hostEl = document.getElementById(this.prefixNo)
      if (hostEl) hostEl.removeEventListener('keydown', this.handleOkKey)
      disableKeyboardInputOverlay(AGG_KEYBOARD_INPUT_SELECTOR)
      window.removeEventListener('resize', this.onWindowResize)
      window.removeEventListener('resize', this.onSheetViewportResize)
      window.removeEventListener('orientationchange', this.onSheetViewportResize)
      window.removeEventListener('beforeunload', this.handleBeforeUnload)
      if (this.draftWatchTimer) clearInterval(this.draftWatchTimer)
      if (this.draftTimer) clearTimeout(this.draftTimer)
      if (this.aggRotateTimer) clearTimeout(this.aggRotateTimer)
      this.destroySpecImageInput()
    },
    methods: {
      // 模板里直接调用，必须挂到实例上（import 的函数不会自动出现在模板作用域）
      getSkuImgUrl,
      // 识别结果弹层：按打开瞬间的可视高度固定高度，软键盘弹起时页面不再重排、底栏不被顶起
      freezeSheetHeight() {
        if (!this.isMobileView) return
        // 优先用可视视口高度：iOS 的 innerHeight 含被浏览器底栏遮住的区域
        const vv = window.visualViewport
        const inner = window.innerHeight || 0
        const vvHeight = vv && vv.height ? vv.height : 0
        // 软键盘弹起（或收起动画未结束）时可视高度会明显变小，此时按窗口高度冻结，避免弹层只占半屏
        const height = Math.round(vvHeight && inner - vvHeight <= 120 ? vvHeight : inner)
        document.querySelectorAll('.agg-sheet-modal').forEach(wrap => {
          if (wrap.style.display === 'none') return
          const content = wrap.querySelector('.ant-modal-content')
          if (content) content.style.setProperty('height', height + 'px', 'important')
        })
      },
      // 视口尺寸变化（旋转、地址栏收放、键盘收起）时重算弹层高度；键盘弹起中不重算
      onSheetViewportResize() {
        if (!this.isMobileView || (!this.specAggregateVisible && !this.priceSheetVisible)) return
        const vv = window.visualViewport
        const inner = window.innerHeight || 0
        if (vv && inner - vv.height > 120) return
        this.$nextTick(() => this.freezeSheetHeight())
      },
      // 手机端适配：窗口宽度变化时切换分页模式并回到首页
      onWindowResize() {
        const isMobile = window.innerWidth <= 768
        if (isMobile === this.isMobileView) return
        this.isMobileView = isMobile
        this.mobilePageIndex = 0
        this.$nextTick(() => {
          if (this.$refs.mmPages) this.$refs.mmPages.scrollLeft = 0
        })
      },
      // 横向滑动后同步当前页码
      onPagesScroll() {
        const el = this.$refs.mmPages
        if (!el || !this.isMobileView) return
        const width = el.clientWidth || 1
        const index = Math.round(el.scrollLeft / width)
        if (index !== this.mobilePageIndex) this.mobilePageIndex = index
      },
      // 手机端：点击顶部标题切换到对应页
      goMobilePage(index) {
        const el = this.$refs.mmPages
        if (!el) return
        const left = (el.clientWidth || 1) * index
        if (el.scrollTo) {
          el.scrollTo({ left: left, behavior: 'smooth' })
        } else {
          el.scrollLeft = left
        }
        this.mobilePageIndex = index
      },
      // 手机端编辑：进入编辑页后直接定位到第 3 页（价格设置）
      jumpToMobilePricePage() {
        const apply = () => {
          const el = this.$refs.mmPages
          if (!el) return
          el.scrollLeft = (el.clientWidth || 1) * 2
          this.mobilePageIndex = 2
        }
        this.$nextTick(apply)
        // 内联表单首次渲染时宽度可能尚未稳定，布局完成后再校正一次
        setTimeout(apply, 60)
      },
      // 手机端卡片：规格值组合文本
      getSkuCardSpecText(row) {
        const arr = []
        for (let i = 0; i < this.specModules.length; i++) {
          const text = row['skuField' + (i + 1)]
          if (text) arr.push(text)
        }
        return arr.join(' / ')
      },
      // 手机端卡片：输入提示
      colPlaceholder(col) {
        return (col.placeholder || '').replace('${title}', col.title || '')
      },
      // 快捷键
      handleOkKey(e) {
        const key = window.event.keyCode ? window.event.keyCode : window.event.which
        if (key === 83 && e.ctrlKey) {
          //保存 CTRL+S
          this.handleOk()
          e.preventDefault()
        }
      },
      // 获取所有的editableTable实例
      getAllTable() {
        return Promise.all([
          getRefPromise(this, 'editableMeTable')
        ])
      },
      add () {
        // 默认新增一条数据
        this.getAllTable().then(editableTables => {
          editableTables[0].add()
        })
        this.edit({})
        this.categorySelected = false
        this.suppressSpecSync = true
        this.specModules = []
        // 新增时清空上一次编辑残留的规格列
        this.updateSkuColumns()
        this.suppressSpecSync = false
        this.$nextTick(() => {
          handleIntroJs('material', 11)
        })
      },
      edit (record) {
        let that = this
        this.form.resetFields();
        this.formDirty = false;
        this.model = Object.assign({}, record);
        // 初始化 specModules
        this.specModules = []
        this.specValueSuggestionCache = {}
        this.specOcrRawMap = {}
        let attribute = record.attribute
        if(attribute) {
          let attrObj = JSON.parse(attribute)
          if(attrObj.specModules && Array.isArray(attrObj.specModules)) {
            // 新格式：specModules
            this.specModules = attrObj.specModules.map(function(m, index) {
              return {
                // 规格唯一标识：只认 specKey / 规格名，不再按数组下标生成
                specKey: m.specKey || m.name || '',
                name: m.name || m.specKey || '',
                enableImage: !!m.enableImage,
                childNames: Array.isArray(m.childNames) ? m.childNames.slice() : [],
                titleValueMode: !!m.titleValueMode,
                values: (m.values || []).map(function(v) {
                  return {
                    label: v.label || '',
                    lockedTitle: !!v.lockedTitle,
                    text: v.text || '',
                    image: v.image || '',
                    subValues: Object.assign({}, v.subValues || {})
                  }
                })
              }
            })
          } else if(attrObj.manySku) {
            // 旧格式：manySku/skuOne/skuTwo/skuThree（兼容转换）
            this.migrateOldAttributeToSpecModules(attrObj)
          }
        }
        // 编辑时：有类别则标记已选择类别；规格锁定状态由类别配置加载后决定
        this.categorySelected = !!(record.categoryId)
        this.specLocked = false
        this.activeKey = '1'
        this.barCodeSwitch = false
        this.maxBarCodeInfo = ''
        this.visible = true
        this.meDeleteIdList = []
        this.modalStyle = 'top: 24px;'
        // 手机端编辑：直接定位到第 3 页（价格设置）；新增则回到第 1 页
        if (this.isMobileView) {
          if (this.action === 'edit') {
            this.jumpToMobilePricePage()
          } else {
            this.$nextTick(() => {
              const el = this.$refs.mmPages
              if (el) el.scrollLeft = 0
              this.mobilePageIndex = 0
            })
          }
        }
        if(JSON.stringify(record) === '{}') {
          this.fileList = []
        } else {
          if(this.action === 'edit') {
            setTimeout(() => {
              // 图片从 SKU 表的 imgUrl 加载，不再从商品信息表读取
              this.fileList = this.meOldDataSource && this.meOldDataSource.length > 0 ? (this.meOldDataSource[0].imgUrl || this.meOldDataSource[0].image || '') : ''
            }, 5)
          }
        }
        this.$nextTick(() => {
          this.applyEditFormValuesWhenReady()
          autoJumpNextInput('materialHeadModal')
          autoJumpNextInput('materialDetailModal')
          // 从列表页"添加规格"按钮触发：自动添加一个规格模块
          if (this.autoAddSpec) {
            this.autoAddSpec = false
            this.addSpecModule()
          }
        });
        this.initMaterialAttribute()
        // 编辑商品：类别树加载完成后，按商品所属类别的规格配置同步图片按钮状态
        this.categoryImageStatePending = !!this.model.id && !!this.model.categoryId
        this.loadTreeData()
        // 加载子表数据
        if (this.model.id) {
          this.switchDisabled = true
          let params = { materialId: this.model.id }
          this.requestMeTableData(this.url.materialsExtendList, params, this.meTable)
          // 编辑时如果有 specModules，延迟设置表格列
          if(this.specModules.length > 0) {
            setTimeout(function() {
              that.updateSkuColumns()
            }, 1200)
          }
        } else {
          this.switchDisabled = false
        }
        // 兜底：等规格/属性初始化完成后再记录一次初始快照
        setTimeout(() => this.captureInitialSnapshot(), 300)
      },
      /**
       * 等待基础属性配置加载完成后再回填表单值。
       * 移动端编辑页是新打开的页面，loadBasePropertyConfig 异步加载属性配置，
       * 若配置未就绪时调用 setFieldsValue，由于 v-decorator 字段尚未注册，值会丢失。
       */
      applyEditFormValuesWhenReady(retryCount) {
        const count = retryCount || 0
        const maxRetry = 100 // 最多等待约 5 秒（50ms * 100）
        if (this.basePropertyRows && this.basePropertyRows.length > 0) {
          this.$nextTick(() => {
            this.form.setFieldsValue(pick(this.model, 'name', 'unit', 'brand', 'mnemonic',
              'categoryId','enableSerialNumber','barCode','weight','remark','mfrs',
              'otherField1','otherField2','otherField3','otherField4','otherField5','otherField6','otherField7',
              'fabric','safetyCategory','executiveStandard','grade','inspection','filler'))
            // 单位为空时按类目默认单位补全
            this.applyCategoryUnitFromTree()
            // 回填完成后记录初始数据快照
            this.captureInitialSnapshot()
            // 若存在本地草稿（例如刷新前自动保存的），恢复它
            this.tryRestoreDraft()
          })
        } else if (count < maxRetry) {
          setTimeout(() => this.applyEditFormValuesWhenReady(count + 1), 50)
        }
      },
      /** 查询条码tab的数据 */
      requestMeTableData(url, params, tab) {
        tab.loading = true
        getAction(url, params).then(res => {
          for (let i = 0; i < res.data.rows.length; i++) {
            let row = res.data.rows[i]
            // 规格列与规格输入框绑定：按 specKey/specName 映射，不按数组下标
            let specArr = this.parseSpecValuesJson(row.specValues)
            for (let k = 0; k < specArr.length; k++) {
              let key = specArr[k].specKey || specArr[k].specName || ''
              let mIndex = -1
              if (key) {
                for (let m = 0; m < this.specModules.length; m++) {
                  if (String(this.specModuleKey(this.specModules[m], m)) === String(key)) { mIndex = m; break }
                }
              }
              if (mIndex >= 0) row['skuField' + (mIndex + 1)] = specArr[k].valueText || ''
            }
            row.sku = specArr.length > 0 ? specArr.map(function(v) { return v.valueText }).join('/') : ''
          }
          tab.dataSource = res.data.rows || []
          this.meOldDataSource = res.data.rows || []
          // 编辑时按已有 SKU 还原规格模块；已按类别补全但还没有规格值时同样以 SKU 数据为准
          if (tab === this.meTable) {
            const hasSpecValues = this.specModules.some(m => (m.values || []).some(v => v.text))
            if (!hasSpecValues) {
              this.restoreSpecModulesFromSkuRows(res.data.rows)
            }
          }
          // 将后端 imgUrl 映射到前端 image 字段
          for (let i = 0; i < this.meOldDataSource.length; i++) {
            if (this.meOldDataSource[i].imgUrl && !this.meOldDataSource[i].image) {
              this.meOldDataSource[i].image = this.meOldDataSource[i].imgUrl
            }
          }
          // 如果任一规格模块启用了图片，从规格值填充组合行图片
          if(this.specModules.some(module => module.enableImage)) {
            this.updateRowImagesBySpec()
          }
          //复制新增商品-清除子表ID，保留规格和价格数据
          if(this.action === 'copyAdd') {
            let meTableData = []
            for (let i = 0; i < tab.dataSource.length; i++) {
              let meInfo = tab.dataSource[i]
              meInfo.id = ''  // 清除ID，作为新增
              meTableData.push(meInfo)
            }
            tab.dataSource = meTableData
          }
        }).finally(() => {
          tab.loading = false
          // 子表（规格/SKU）加载完成后刷新初始快照
          this.$nextTick(() => this.captureInitialSnapshot())
        })
      },
      batchSetColumn() {
        let allRows = this.meTable.dataSource
        if (!allRows || allRows.length === 0) {
          this.$message.warning('暂无数据可设置')
          return
        }
        let rows = this.filterRowsBySpec(allRows)
        let hasValue = false
        for (let i = 0; i < rows.length; i++) {
          if (this.batchPurchasePrice !== '') {
            rows[i].purchaseDecimal = this.batchPurchasePrice
            hasValue = true
          }
          if (this.batchCommodityPrice !== '') {
            rows[i].commodityDecimal = this.batchCommodityPrice
            hasValue = true
          }
          if (this.batchMarketPrice !== '') {
            rows[i].marketPrice = this.batchMarketPrice
            hasValue = true
          }
          if (this.batchStock !== '') {
            rows[i].stock = this.batchStock
            hasValue = true
          }
          if (this.batchLowSafeStock !== '') {
            rows[i].lowSafeStock = this.batchLowSafeStock
            hasValue = true
          }
          if (this.batchHighSafeStock !== '') {
            rows[i].highSafeStock = this.batchHighSafeStock
            hasValue = true
          }
          if (this.batchDepotId !== undefined && this.batchDepotId !== null && this.batchDepotId !== '') {
            rows[i].depotId = this.batchDepotId
            hasValue = true
          }
          if (this.batchStore !== undefined && this.batchStore !== null && this.batchStore !== '') {
            rows[i].store = this.batchStore
            hasValue = true
          }
        }
        for (let i = 0; i < rows.length; i++) {
          if (this.batchColumn) {
            rows[i][this.batchColumn] = this.batchColumnValue || ''
            hasValue = true
          }
        }
        if (!hasValue) {
          this.$message.warning('请输入要批量设置的值')
          return
        }
        this.meTable.dataSource = [...allRows]
        if (hasValue) this.$message.success('批量设置成功，共设置 ' + rows.length + ' 行')
      },
      filterRowsBySpec(rows) {
        let filters = this.batchSpecFilters
        let hasFilter = false
        let keys = Object.keys(filters)
        for (let i = 0; i < keys.length; i++) {
          if (filters[keys[i]] && filters[keys[i]].length > 0) {
            hasFilter = true
            break
          }
        }
        if (!hasFilter) return rows
        let that = this
        return rows.filter(function(row) {
          for (let i = 0; i < that.specModules.length; i++) {
            let selectedValues = filters[String(i)]
            if (selectedValues && selectedValues.length > 0) {
              let rowValue = row['skuField' + (i + 1)]
              if (!selectedValues.includes(rowValue)) {
                return false
              }
            }
          }
          return true
        })
      },
      isSpecValueSelected(mIndex, value) {
        let arr = this.batchSpecFilters[String(mIndex)]
        return arr && arr.includes(value)
      },
      removeFilterTag(item) {
        let key = String(item.mIndex)
        let arr = this.batchSpecFilters[key] ? this.batchSpecFilters[key].slice() : []
        arr = arr.filter(function(v) { return v !== item.value })
        this.$set(this.batchSpecFilters, key, arr)
      },
      isSpecAllSelected(mIndex) {
        let module = this.specModules[mIndex]
        if (!module || !module.values || module.values.length === 0) return false
        let arr = this.batchSpecFilters[String(mIndex)] || []
        return arr.length === module.values.length
      },
      isSpecIndeterminate(mIndex) {
        let module = this.specModules[mIndex]
        if (!module || !module.values || module.values.length === 0) return false
        let arr = this.batchSpecFilters[String(mIndex)] || []
        return arr.length > 0 && arr.length < module.values.length
      },
      toggleSpecValue(mIndex, value, e) {
        let key = String(mIndex)
        let checked = e.target.checked
        let arr = this.batchSpecFilters[key] ? this.batchSpecFilters[key].slice() : []
        if (checked) {
          if (!arr.includes(value)) arr.push(value)
        } else {
          arr = arr.filter(function(v) { return v !== value })
        }
        this.$set(this.batchSpecFilters, key, arr)
      },
      toggleAllSpecValues(mIndex, e) {
        let module = this.specModules[mIndex]
        if (!module) return
        let checked = e.target.checked
        if (checked) {
          let allValues = module.values.map(function(v) { return v.text }).filter(function(t) { return t })
          this.$set(this.batchSpecFilters, String(mIndex), allValues)
        } else {
          this.$set(this.batchSpecFilters, String(mIndex), [])
        }
      },
      close () {
        this.$emit('close')
        this.visible = false
        this.modalStyle = ''
        this.priceSheetVisible = false
        this.specModules = []
        this.skuColumnSignature = null
        this.specValueSuggestionCache = {}
        this.getAllTable().then(editableTables => {
          editableTables[0].initialize()
        })
      },
      handleOk () {
        this.validateFields()
      },
      handleCancel () {
        this.confirmIfDirty(() => this.close())
      },
      /** 页面数据会丢失时弹窗确认，确认后执行 onConfirm，取消则执行 onCancel */
      confirmIfDirty (onConfirm, onCancel) {
        if (!this.hasUnsavedData()) {
          if (onConfirm) onConfirm()
          return
        }
        const that = this
        this.$confirm({
          title: '提示',
          content: '当前有未提交的数据，离开后数据将丢失，确定离开？',
          // 识别结果页 zIndex 1150、价格设置页 1160，确认框须更高否则会被遮挡
          zIndex: 1200,
          okText: '确定',
          cancelText: '继续编辑',
          onOk () {
            that.formDirty = false
            that.initialSnapshot = null
            that.clearDraft()
            if (onConfirm) onConfirm()
          },
          onCancel () {
            if (onCancel) onCancel()
          }
        })
      },
      /** 表单有任何输入/变更时标记为脏，并防抖保存草稿 */
      markDirty () {
        this.formDirty = true
        if (this.draftTimer) clearTimeout(this.draftTimer)
        this.draftTimer = setTimeout(() => this.saveDraft(), 800)
      },
      /**
       * 记录打开表单时的数据快照，用于后续对比是否有未保存的内容。
       * 若用户已经开始输入（formDirty 已为 true），则不再覆盖快照。
       */
      captureInitialSnapshot () {
        if (this.formDirty) return
        this.initialSnapshot = this.collectSnapshot()
      },
      /**
       * 采集当前表单数据用于对比。只取有值的字段，避免空串/undefined 造成误判。
       */
      collectSnapshot () {
        let fields = {}
        try {
          fields = (this.form && this.form.getFieldsValue && this.form.getFieldsValue()) || {}
        } catch (e) {
          fields = {}
        }
        const cleaned = {}
        Object.keys(fields).sort().forEach(key => {
          const val = fields[key]
          if (val !== undefined && val !== null && val !== '') {
            cleaned[key] = val
          }
        })
        let specs = []
        try {
          specs = JSON.parse(JSON.stringify(this.specModules || []))
        } catch (e) {
          specs = []
        }
        try {
          return JSON.stringify({ fields: cleaned, specs: specs })
        } catch (e) {
          return ''
        }
      },
      /**
       * 判断页面是否存在会丢失的未保存数据。
       * 优先用输入事件标记（响应快），再用数据快照兜底（覆盖下拉、规格表格等不触发原生事件的组件）。
       */
      hasUnsavedData () {
        if (this.formDirty) return true
        if (!this.initialSnapshot) return false
        return this.collectSnapshot() !== this.initialSnapshot
      },
      /** 浏览器刷新/关闭页面时，只要页面数据会丢失就提示 */
      handleBeforeUnload (e) {
        if (this.visible && this.hasUnsavedData()) {
          this.saveDraft()
          e.preventDefault()
          e.returnValue = '页面有未保存的数据，确定离开？'
          return e.returnValue
        }
      },
      /** 草稿存储键：新增和编辑分开，避免互相覆盖 */
      draftStorageKey () {
        const id = this.model && this.model.id ? this.model.id : 'new'
        return 'jsh_material_draft_' + id
      },
      /** 把当前未保存数据写入本地草稿，供刷新后恢复 */
      saveDraft () {
        if (!this.form) return
        let payload = null
        try {
          let fields = {}
          try {
            fields = this.form.getFieldsValue() || {}
          } catch (e) {
            fields = {}
          }
          payload = JSON.stringify({
            fields: fields,
            specs: this.specModules || [],
            action: this.action,
            materialId: (this.model && this.model.id) || null,
            time: Date.now()
          })
          localStorage.setItem(this.draftStorageKey(), payload)
        } catch (e) {
          // 本地存储不可用时忽略，不影响正常录入
        }
      },
      /** 清除本地草稿 */
      clearDraft () {
        try {
          localStorage.removeItem(this.draftStorageKey())
        } catch (e) {}
        this.draftRestored = false
      },
      /** 读取并应用本地草稿（刷新/重新加载后自动恢复） */
      tryRestoreDraft () {
        if (this.draftRestored) return
        let draft = null
        try {
          const raw = localStorage.getItem(this.draftStorageKey())
          if (!raw) return
          draft = JSON.parse(raw)
        } catch (e) {
          return
        }
        if (!draft || !draft.fields) return
        this.draftRestored = true
        this.$nextTick(() => {
          try {
            this.form.setFieldsValue(draft.fields)
          } catch (e) {}
          if (Array.isArray(draft.specs) && draft.specs.length > 0) {
            // 草稿可能来自旧结构：补上规格唯一标识，避免回填时按位置错配
            this.specModules = draft.specs.map(function(m, index) {
              if (m && !m.specKey) m.specKey = m.name || ('spec' + index)
              if (m && !m.name) m.name = m.specKey
              return m
            })
            this.updateSkuColumns()
          }
          // 恢复的数据属于"未保存"，必须置脏
          this.formDirty = true
          this.$message.info('已恢复上次未保存的数据')
        })
      },
      /** 触发表单验证；options.skipSave 为真时只校验不保存（供价格填写前检查必填项） */
      validateFields (options) {
        const skipSave = !!(options && options.skipSave)
        return this.getAllTable().then(tables => {
          /** 一次性验证主表和所有的次表 */
          return validateFormAndTables(this.form, tables)
        }).then(allValues => {
          const hasIncompleteSpecGroup = this.specModules.some(function(module) {
            const childNames = module.childNames || []
            if (childNames.length === 0) return false
            return (module.values || []).some(function(value) {
              const parts = childNames.map(function(name) {
                return String((value.subValues || {})[name] || '').trim()
              })
              return parts.some(Boolean) && !parts.every(Boolean)
            })
          })
          if (hasIncompleteSpecGroup) {
            this.activeKey = '2'
            this.$message.warning('请补全每组规格值，或清空未完成的组')
            this.showAggSaveHint('请补全每组规格值，或清空未完成的组', true)
            return false
          }
          // 仅校验：必填项齐全即可，不写入商品
          if (skipSave) return true
          let formData = this.classifyIntoFormData(allValues)
          formData.sortList = [];
          if(formData.unit === undefined) {formData.unit = ''}
          // 发起请求
          return Promise.resolve(this.requestAddOrEdit(formData)).then(() => true)
        }).catch(e => {
          if (e && e.error === VALIDATE_NO_PASSED) {
            // 如果有未通过表单验证的子表，就自动跳转到它所在的tab
            this.activeKey = e.index == null ? this.activeKey : (e.index + 1).toString()
            this.$message.warning('请完善必填信息后再保存！')
            this.showAggSaveHint('请完善必填信息后再保存！', true)
          } else if (e && e.error === 'NO_SPEC') {
            this.showAggSaveHint('请先添加商品规格信息后再保存', true)
          } else {
            console.error(e)
            this.$message.error('保存失败：' + ((e && (e.message || e.msg || e.data)) || '请稍后重试'))
            this.showAggSaveHint('保存失败，请稍后重试', true)
          }
          return false
        })
      },
      /** 整理成formData */
      classifyIntoFormData(allValues) {
        let materialMain = Object.assign(this.model, allValues.formValue)
        // 顶层 stock 仅用于按仓库批量录入期初库存（数组），当前流程库存按 SKU 存在 meList 中。
        // 列表记录带入的 stock 是汇总数值，会导致后端 getJSONArray("stock") 抛类型转换异常，需移除。
        delete materialMain.stock
        // 规格结构只提交 specModules，不再写入已废弃的 attribute 字段
        let cleanSpecModules = this.specModules.map(function(m) {
          return {
            specKey: m.specKey,
            name: m.name || m.specKey,
            enableImage: m.enableImage,
            childNames: (m.childNames || []).slice(),
            titleValueMode: !!m.titleValueMode,
            values: m.values.map(function(v) {
              return {
                label: v.label || '',
                lockedTitle: !!v.lockedTitle,
                text: v.text,
                image: v.image || '',
                subValues: Object.assign({}, v.subValues || {})
              }
            })
          }
        })
        // 规格唯一标识不允许重复，否则回填与读取会互相覆盖
        let specKeySet = {}
        for (let k = 0; k < cleanSpecModules.length; k++) {
          let key = cleanSpecModules[k].specKey
          if (!key) throw new Error('规格标识缺失，请删除规格后重新添加')
          if (specKeySet[key]) throw new Error('规格标识重复：' + (cleanSpecModules[k].name || key))
          specKeySet[key] = true
        }
        materialMain.specModules = cleanSpecModules
        // 发送 manySku 标志触发 saveDetials 旧条码清理逻辑（仅作为多规格标识，不再携带规格名）
        if (cleanSpecModules.length > 0) {
          materialMain.manySku = cleanSpecModules.map(function(m, index) { return String(index + 1) })
        }
        let meList = allValues.tablesValue[0].values || []
        // 隐藏列已去掉，按规格列内容重建 specValues 与 sku 组合文本，确保提交的规格数据与表格一致
        for (let i = 0; i < meList.length; i++) {
          let specArr = this.buildSpecValuesFromRow(meList[i], this.meTable.dataSource[i])
          if (specArr.length > 0) {
            meList[i].specValues = JSON.stringify(specArr)
            meList[i].sku = specArr.map(function(v) { return v.valueText }).join('/')
          }
          // 兜底：规格列缺失时从 dataSource 取
          let dsRow = this.meTable.dataSource[i]
          if (dsRow) {
            if (!meList[i].specValues && dsRow.specValues) {
              meList[i].specValues = dsRow.specValues
            }
            if (!meList[i].sku && dsRow.sku) {
              meList[i].sku = dsRow.sku
            }
            if (dsRow.image && !meList[i].image) {
              meList[i].image = dsRow.image
            }
            // 兜底：barCode/skuCode 不是可编辑列，JEditableTable 不会采集，需从 dataSource 补齐，否则保存时 SKU 条码核对会漏判
            if ((meList[i].barCode === undefined || meList[i].barCode === null || meList[i].barCode === '') && dsRow.barCode !== undefined && dsRow.barCode !== null) {
              meList[i].barCode = dsRow.barCode
            }
            if ((meList[i].skuCode === undefined || meList[i].skuCode === null || meList[i].skuCode === '') && dsRow.skuCode !== undefined && dsRow.skuCode !== null) {
              meList[i].skuCode = dsRow.skuCode
            }
            // 兜底：预警阈值/仓库等字段若表格值丢失则从 dataSource 补齐
            if ((meList[i].lowSafeStock === undefined || meList[i].lowSafeStock === null || meList[i].lowSafeStock === '') && dsRow.lowSafeStock !== undefined) {
              meList[i].lowSafeStock = dsRow.lowSafeStock
            }
            if ((meList[i].highSafeStock === undefined || meList[i].highSafeStock === null || meList[i].highSafeStock === '') && dsRow.highSafeStock !== undefined) {
              meList[i].highSafeStock = dsRow.highSafeStock
            }
            if ((meList[i].depotId === undefined || meList[i].depotId === null || meList[i].depotId === '') && dsRow.depotId !== undefined) {
              meList[i].depotId = dsRow.depotId
            }
            // 兜底：最低价不是表格列，价格填写框写入的值需从 dataSource 补齐
            if ((meList[i].lowDecimal === undefined || meList[i].lowDecimal === null || meList[i].lowDecimal === '') && dsRow.lowDecimal !== undefined) {
              meList[i].lowDecimal = dsRow.lowDecimal
            }
          }
        }
        // 库存和仓库保留在各自 SKU 明细中，由后端按 SKU 码写入库存表，避免不同 SKU 汇总丢失关联。
        return {
          ...materialMain,
          meList: meList
        }
      },
      /** 发起新增或修改的请求 */
      requestAddOrEdit(formData) {
        //复制新增商品-初始化id和租户id
        if(this.action === 'copyAdd') {
          this.model.id = ''
          this.tenantId = ''
          formData.id = ''
          formData.tenantId = ''
        }
        if(formData.meList.length === 0) {
          this.$message.warning('抱歉，请添加商品规格信息！');
          return Promise.reject({ error: 'NO_SPEC' });
        }
        const that = this
        const materialId = this.model.id || null
        const materialCode = formData.code || this.model.code
        // 收集所有 SKU 条码
        const barCodes = []
        for (let i = 0; i < formData.meList.length; i++) {
          const bc = formData.meList[i].barCode
          if (bc && String(bc).trim()) {
            barCodes.push(String(bc).trim())
          }
        }
        // 并发校验：商品码 + SKU条码
        // 编辑时商品码核对排除自身：直接覆盖更新原商品，不再弹“更新商品/添加商品”
        // 新增时仍核对全部商品码，撞库时由用户选择更新或新增
        // SKU条码核对排除当前商品自身，避免自己的条码与自己冲突
        const checks = []
        if (materialCode) {
          const codeParams = { code: materialCode }
          if (materialId) {
            codeParams.id = materialId
          }
          checks.push(checkMaterialCode(codeParams).then(res => ({
            type: 'material',
            res: res
          })).catch(() => ({ type: 'material', res: null })))
        }
        if (barCodes.length > 0) {
          checks.push(checkSkuBarCodes({ barCodes: barCodes, materialId: materialId }).then(res => ({
            type: 'sku',
            res: res
          })).catch(() => ({ type: 'sku', res: null })))
        }
        // 无校验项，直接保存
        if (checks.length === 0) {
          this.doSaveMaterial(formData)
          return
        }
        Promise.all(checks).then(results => {
          let materialExist = false
          let materialExistId = null
          let skuConflictCodes = []
          for (const r of results) {
            if (r.type === 'material' && r.res && r.res.code === 200 && r.res.data) {
              if (r.res.data.exist) {
                materialExist = true
                materialExistId = r.res.data.id
              }
            } else if (r.type === 'sku' && r.res && r.res.code === 200 && r.res.data) {
              if (r.res.data.exist && Array.isArray(r.res.data.barCodes)) {
                skuConflictCodes = r.res.data.barCodes
              }
            }
          }
          // SKU 条码冲突：仅提示，由用户决定是否继续
          if (skuConflictCodes.length > 0) {
            that.$confirm({
              title: 'SKU条码已存在',
              content: `以下条码已被其他商品使用：\n${skuConflictCodes.join('、')}\n是否仍要保存？`,
              // 识别结果页 zIndex 1150、价格设置页 1160，确认框须更高否则会被遮挡
              zIndex: 1200,
              okText: '继续保存',
              cancelText: '取消',
              onOk: () => {
                that.handleMaterialCodeCheck(formData, materialExist, materialExistId)
              }
            })
          } else {
            that.handleMaterialCodeCheck(formData, materialExist, materialExistId)
          }
        }).catch(() => {
          this.doSaveMaterial(formData)
        })
      },
      /** 商品码冲突处理 */
      handleMaterialCodeCheck(formData, materialExist, materialExistId) {
        // 编辑已有商品：命中的就是自身商品码，直接覆盖更新原商品
        if (materialExist && this.model.id && String(materialExistId) === String(this.model.id)) {
          formData.id = this.model.id
          this.doSaveMaterial(formData)
          return
        }
        if (materialExist) {
          const materialCode = formData.code || this.model.code
          this.$confirm({
            title: '商品已存在',
            content: `商品码「${materialCode}」已存在，是否更新现有商品信息？`,
            // 识别结果页 zIndex 1150、价格设置页 1160，确认框须更高否则会被遮挡
            zIndex: 1200,
            okText: '更新商品',
            cancelText: '添加商品',
            onOk: () => {
              formData.id = materialExistId
              this.model.id = materialExistId
              this.doSaveMaterial(formData)
            },
            onCancel: () => {
              formData.id = ''
              this.model.id = ''
              formData.code = ''
              this.model.code = ''
              this.doSaveMaterial(formData)
            }
          })
        } else {
          this.doSaveMaterial(formData)
        }
      },
      /** 执行商品保存（校验名称重复 + 调用接口） */
      doSaveMaterial(formData) {
        this.doSaveMaterialByCheck(formData)
      },
      doSaveMaterialByCheck(formData) {
        //校验商品是否存在，通过校验商品的名称、型号、规格、颜色、单位、制造商等
        let param = {
          id: this.model.id?this.model.id:0,
          name: this.model.name,
          model: this.parseParam(this.model.model),
          color: this.parseParam(this.model.color),
          standard: this.parseParam(this.model.standard),
          mfrs: this.parseParam(this.model.mfrs),
          otherField1: this.parseParam(this.model.otherField1),
          otherField2: this.parseParam(this.model.otherField2),
          otherField3: this.parseParam(this.model.otherField3),
          otherField4: this.parseParam(this.model.otherField4),
          otherField5: this.parseParam(this.model.otherField5),
          otherField6: this.parseParam(this.model.otherField6),
          otherField7: this.parseParam(this.model.otherField7),
          unit: this.parseParam(this.model.unit)
        }
        // 编辑时带上单位ID，新增时单位是名称文本，不传 unitId（后端已改为可选）
        if (this.model.unitId) {
          param.unitId = this.model.unitId
        }
        checkMaterial(param).then((res)=>{
          if(res && res.code===200) {
            if(res.data.status){
              this.$message.warning('抱歉，该商品已存在！');
              this.aggSaving = false
              this.showAggSaveHint('抱歉，该商品已存在！', true)
              return;
            } else {
              //进一步校验
              if(!formData.unit) {
                let tempMsg = []
                if(formData.meList.length >=2){
                  tempMsg.push('单单位的商品条码行数不能超过一行！')
                }
                if(tempMsg.length>0){
                  this.$message.warning(tempMsg.join('<br>'));
                  this.aggSaving = false
                  this.showAggSaveHint(tempMsg.join('；'), true)
                  return;
                }
              }
              let skuCount = 0
              for(let i=0; i<formData.meList.length; i++) {
                if(formData.meList[i].sku) {
                  skuCount++
                }
              }
              //图片校验
              if(this.fileList && this.fileList.length > 0) {
                let fileArr = this.fileList.split(',')
                if(fileArr.length > 4) {
                  this.$message.warning('抱歉，商品图片不能超过4张！');
                  this.aggSaving = false
                  this.showAggSaveHint('抱歉，商品图片不能超过4张！', true)
                  return
                }
              }
              formData.meDeleteIdList = this.meDeleteIdList
              //接口调用
              let url = this.url.add, method = 'post'
              if (this.model.id) {
                url = this.url.edit
                method = 'put'
              }
              const that = this;
              this.confirmLoading = true
              httpAction(url, formData, method).then((res) => {
                if(res.code === 200){
                  that.learnAggregateLabelAliases()
                  let learnResults = [that.learnRecognizedSpecValues()]
                  learnResults.push(that.learnRecognizedBaseProps())
                  Promise.all(learnResults).then(list => {
                    let learned = 0
                    let failedCount = 0
                    let firstMessage = ''
                    list.forEach(item => {
                      if (!item) return
                      learned += item.count || 0
                      let failed = item.failed || []
                      failedCount += failed.length
                      if (!firstMessage && failed.length) firstMessage = failed[0].message || ''
                    })
                    if (learned > 0) that.$message.success('已学习 ' + learned + ' 条识别对应关系')
                    if (failedCount > 0) that.$message.warning('有 ' + failedCount + ' 条学习未生效' + (firstMessage ? '：' + firstMessage : ''))
                  })
                  that.$message.success('保存成功');
                  that.formDirty = false;
                  that.initialSnapshot = null;
                  that.clearDraft();
                  that.confirmLoading = false
                  that.aggSaving = false
                  that.priceSheetVisible = false
                  that.specAggregateVisible = false
                  that.$emit('ok');
                  if (that.aggExitAfterSave) {
                    // 价格未填全时选择退出：商品与 SKU 已保存，清空识别数据并直接返回 AI 添加页
                    that.aggExitAfterSave = false
                    that.openingStockAfterSave = false
                    that.priceSheetVisible = false
                    that.specAggregateVisible = false
                    that.close()
                  } else if (that.openingStockAfterSave) {
                    // 第一步：商品数据已保存，取回新商品id后弹出期初库存设置
                    that.openingStockAfterSave = false
                    if (res.data && res.data.materialId) that.model.id = res.data.materialId
                    that.openOpeningStockForSave()
                  } else if (that.openingStockPreviewItems.length) {
                    // 保存成功后展示标签打印预览，关闭预览再退出商品弹层
                    that.openingStockPreviewPending = true
                    that.openingStockPreviewVisible = true
                  } else {
                    that.close();
                  }
                }else{
                  // res.data 可能是字符串或对象，兼容多种后端错误返回结构
                  let errMsg = '保存失败'
                  if (typeof res.data === 'string') {
                    errMsg = res.data
                  } else if (res.data && res.data.message) {
                    errMsg = res.data.message
                  } else if (res.msg) {
                    errMsg = res.msg
                  } else if (res.message) {
                    errMsg = res.message
                  }
                  that.$message.warning(errMsg);
                  that.confirmLoading = false
                  that.aggSaving = false
                  that.openingStockAfterSave = false
                  that.aggExitAfterSave = false
                  that.showAggSaveHint(errMsg, true)
                }
              }).catch((err) => {
                // 网络错误、会话过期等（axios 拦截器已弹提示）
                that.confirmLoading = false
                that.aggSaving = false
                that.openingStockAfterSave = false
                that.aggExitAfterSave = false
                that.showAggSaveHint('保存失败，请检查网络后重试', true)
                console.error('保存商品失败:', err)
              }).finally(() => {
                // 兜底重置，避免 confirmLoading 卡住
                that.confirmLoading = false
              })
            }
          } else {
            // 商品重复校验接口返回异常时给出明确提示，避免点击保存无任何反应
            let msg = '商品校验失败'
            if (typeof res.data === 'string') {
              msg = res.data
            } else if (res.data && res.data.message) {
              msg = res.data.message
            } else if (res.msg) {
              msg = res.msg
            }
            this.$message.error(msg + '，请重试')
            this.aggSaving = false
            this.openingStockAfterSave = false
            this.aggExitAfterSave = false
            this.showAggSaveHint(msg + '，请重试', true)
          }
        }).catch((err) => {
          console.error('商品重复校验请求失败:', err)
          this.$message.error('商品校验失败，请检查网络或重新登录后重试')
          this.aggSaving = false
          this.openingStockAfterSave = false
          this.aggExitAfterSave = false
          this.showAggSaveHint('商品校验失败，请检查网络或重新登录后重试', true)
        })
      },
      parseParam(param) {
        return param ? param: ""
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
            that.applyCategoryImageStateFromCategory();
            that.tryApplyPresetCategory();
            that.applyCategoryUnitFromTree();
            that.applyCategoryUnitToAggregate();
          }
        })
      },
      /**
       * 页面级先选类别后进入表单：记录待应用的类别。
       * 类别树是异步加载的，加载完成后由 tryApplyPresetCategory 统一写入表单。
       */
      applyPresetCategory(categoryId, unit) {
        if (!categoryId) return
        this.presetCategoryId = categoryId
        // 同步写入 model：表单字段后续被重置时仍可用它兜底恢复类别
        this.model.categoryId = categoryId
        if (unit !== undefined && unit !== null) {
          this.presetCategoryUnit = String(unit).trim()
        }
        this.tryApplyPresetCategory()
      },
      /** 类别兜底：表单 > model > 待应用类别，避免 AI 添加流程偶发「类别未设置」 */
      resolveAggCategoryId() {
        return this.form.getFieldValue('categoryId') || this.model.categoryId || this.presetCategoryId || ''
      },
      tryApplyPresetCategory() {
        if (!this.presetCategoryId) return
        if (!this.categoryTree || this.categoryTree.length === 0) return
        const categoryId = this.presetCategoryId
        this.presetCategoryId = null
        this.$nextTick(() => {
          this.form.setFieldsValue({ categoryId: categoryId })
          this.model.categoryId = categoryId
          this.handleCategoryChange(categoryId)
          this.applyPresetUnitFallback()
        })
      },
      /**
       * 编辑商品时，按商品所属类别的规格配置同步「添加规格图片」按钮状态，
       * 保证以编辑方式打开时开关状态与点击进入时的类别配置一致。
       */
      applyCategoryImageStateFromCategory() {
        if (!this.categoryImageStatePending) return
        this.categoryImageStatePending = false
        if (!this.model || !this.model.categoryId) return
        const node = this.findNodeById(this.categoryTree, this.model.categoryId)
        if (!node || !node.specConfig) return
        let specs = []
        try {
          specs = JSON.parse(node.specConfig)
        } catch (e) {
          return
        }
        if (!Array.isArray(specs) || specs.length === 0) return
        // 类别已配置规格：锁定规格名称与图片开关，规格值仍由商品信息页维护
        this.specLocked = true
        // 商品尚未加载规格模块时，直接按类别配置补全
        if (!this.specModules || this.specModules.length === 0) {
          this.specModules = this.buildSpecModulesFromCategory(specs)
        }
        this.specModules.forEach((m, index) => {
          const item = specs[index]
          let key = ''
          if (item && typeof item === 'object') {
            m.enableImage = !!item.enableImage
            key = item.specKey || item.name || ''
          } else if (typeof item === 'string') {
            key = item
          }
          if (!m.specKey) this.$set(m, 'specKey', key || ('spec' + index))
          if (!m.name) this.$set(m, 'name', (item && typeof item === 'object' && (item.name || item.specName)) || m.specKey)
        })
      },
      // 按类别规格配置构建规格模块：childNames 是一组规格字段，每条 values 记录代表一个规格值组
      buildSpecModulesFromCategory(categorySpecs) {
        return categorySpecs.map(function(item, index) {
          let rawValues = []
          let specKey = ''
          let specName = ''
          if (typeof item === 'string') {
            specName = item
            rawValues = [item]
          } else if (item && typeof item === 'object') {
            specKey = item.specKey || ''
            specName = item.name || item.specName || ''
            rawValues = Array.isArray(item.childNames) ? item.childNames : []
          }
          // 类别配置的 childNames 组成一个规格值组；每组分别填写被套、床单、枕套等子规格值
          let childNames = rawValues
            .map(function(v) {
              if (typeof v === 'string') return v
              return (v && (v.name || v.value || v.text)) || ''
            })
            .filter(function(v) { return !!v })
          let subValues = {}
          childNames.forEach(function(name) { subValues[name] = '' })
          // 规格唯一标识：类别配置必须带 specKey；旧配置退回规格名，不再按下标生成
          if (!specKey) specKey = specName || childNames[0] || ''
          if (!specName) specName = specKey
          return {
            specKey: specKey,
            name: specName,
            enableImage: !!(item && item.enableImage),
            childNames: childNames,
            values: [{ text: '', image: '', subValues: subValues }]
          }
        })
      },
      /** 手动新增规格的默认结构（带唯一标识） */
      buildManualSpecModule() {
        const key = 'manual_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7)
        return { specKey: key, name: '', enableImage: false, childNames: [], values: [{ text: '', image: '', subValues: {} }] }
      },
      /** 取规格唯一标识：只认 specKey，不再用数组下标兜底 */
      specModuleKey(module, index) {
        return (module && module.specKey) || ''
      },
      /** 按唯一标识查找规格模块，不做下标兜底 */
      findSpecModuleByKey(key) {
        if (key === null || key === undefined || key === '') return null
        for (let i = 0; i < this.specModules.length; i++) {
          if (String(this.specModuleKey(this.specModules[i], i)) === String(key)) return this.specModules[i]
        }
        return null
      },
      // 类别变更：自动加载父级类目规格配置
      handleCategoryChange(value) {
        if (!value) {
          // 清除类别，重置规格
          this.categorySelected = false
          this.specLocked = false
          this.specModules = []
          this.specValueSuggestionCache = {}
          return
        }
        // 在 categoryTree 中查找选中节点
        const selectedNode = this.findNodeById(this.categoryTree, value)
        if (!selectedNode) return
        this.applyCategoryUnit(selectedNode)
        if (selectedNode.specConfig) {
          let categorySpecs = []
          try {
            categorySpecs = JSON.parse(selectedNode.specConfig)
          } catch (e) {
            categorySpecs = []
          }
          if (categorySpecs.length > 0) {
            // 类目已配置规格：规格名与规格值均直接取自类目配置，只读展示，不再提供选择/编辑
            this.specModules = this.buildSpecModulesFromCategory(categorySpecs)
            this.categorySelected = true
            this.specLocked = true
            this.onSpecChange()
            this.$nextTick(() => this.loadAllCategorySpecSuggestions())
            return
          }
        }
        // 类别未配置规格时保留手动添加规格的方式。
        this.specModules = [this.buildManualSpecModule()]
        this.categorySelected = true
        this.specLocked = false
        this.onSpecChange()
        this.$nextTick(() => this.loadAllCategorySpecSuggestions())
      },
      /** 取类目默认单位（单位只维护在子类目上） */
      resolveCategoryUnit(node) {
        if (!node) return ''
        return (node.unit || '').trim()
      },
      /** 查找类别单位：当前节点为空时回溯最近上级类目 */
      findCategoryUnit(id) {
        if (!id) return ''
        const path = this.findCategoryPath(this.categoryTree || [], id)
        for (let i = path.length - 1; i >= 0; i--) {
          const unit = (path[i].unit || '').trim()
          if (unit) return unit
        }
        return ''
      },
      findCategoryPath(nodes, id) {
        const target = String(id)
        const list = nodes || []
        for (let i = 0; i < list.length; i++) {
          const node = list[i]
          if (String(node.id) === target || String(node.key) === target || String(node.value) === target) {
            return [node]
          }
          if (node.children && node.children.length > 0) {
            const childPath = this.findCategoryPath(node.children, id)
            if (childPath.length > 0) return [node].concat(childPath)
          }
        }
        return []
      },
      /** 页面级类别单位兜底：表单单位为空时填充 */
      applyPresetUnitFallback() {
        const current = this.form.getFieldValue('unit')
        if (current !== undefined && current !== null && String(current).trim() !== '') return
        const categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        const unit = this.findCategoryUnit(categoryId) || (this.presetCategoryUnit || '').trim()
        if (unit) this.form.setFieldsValue({ unit: unit })
      },
      /** 选择类别时带出类目默认单位，已填写则不覆盖 */
      applyCategoryUnit(node) {
        let unit = this.resolveCategoryUnit(node)
        if (!unit && node) {
          unit = this.findCategoryUnit(node.id || node.key || node.value)
        }
        if (!unit) {
          unit = (this.presetCategoryUnit || '').trim()
        }
        if (!unit) return
        const current = this.form.getFieldValue('unit')
        if (current === undefined || current === null || String(current).trim() === '') {
          this.form.setFieldsValue({ unit: unit })
        }
      },
      /** 编辑已有商品时，单位为空则按类目默认单位补全 */
      applyCategoryUnitFromTree() {
        const categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        if (!categoryId) return
        const node = this.findNodeById(this.categoryTree, categoryId)
        if (node) this.applyCategoryUnit(node)
      },
      /** 识别结果页：单位为空时按所选类目默认单位填充 */
      applyCategoryUnitToAggregate() {
        const result = this.specAggregateResult
        if (!result || !result.commonProps) return
        const current = result.commonProps.unit
        if (current !== undefined && current !== null && String(current).trim() !== '') return
        const categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        let unit = this.findCategoryUnit(categoryId)
        if (!unit) unit = (this.presetCategoryUnit || '').trim()
        if (!unit) return
        this.$set(result.commonProps, 'unit', unit)
      },
      // 递归禁用一级类目节点
      disableLevelOneNodes(nodes) {
        const result = []
        for (let i = 0; i < nodes.length; i++) {
          const node = Object.assign({}, nodes[i])
          if (node.categoryLevel === 1) {
            node.disabled = true
          }
          if (node.children && node.children.length > 0) {
            node.children = this.disableLevelOneNodes(node.children)
          }
          result.push(node)
        }
        return result
      },
      // 递归查找节点
      findNodeById(nodes, id) {
        if (id === null || id === undefined) return null
        const target = String(id)
        for (let i = 0; i < nodes.length; i++) {
          if (String(nodes[i].id) === target || String(nodes[i].key) === target || String(nodes[i].value) === target) {
            return nodes[i]
          }
          if (nodes[i].children && nodes[i].children.length > 0) {
            const found = this.findNodeById(nodes[i].children, id)
            if (found) return found
          }
        }
        return null
      },
      // ====== 规格模块方法 ======
      addSpecModule() {
        this.specModules.push(this.buildManualSpecModule())
      },
      removeSpecModule(index) {
        this.specModules.splice(index, 1)
        this.onSpecChange()
      },
      addSpecValue(mIndex) {
        let module = this.specModules[mIndex]
        if (module.values.length >= 50) {
          this.$message.warning('单个规格最多50个值')
          return
        }
        let subValues = {}
        ;(module.childNames || []).forEach(function(name) { subValues[name] = '' })
        module.values.push({ text: '', image: '', subValues: subValues })
      },
      onSubSpecChange(mIndex, vIndex, childName, value) {
        const item = this.specModules[mIndex].values[vIndex]
        if (!item.subValues) this.$set(item, 'subValues', {})
        this.$set(item.subValues, childName, value)
        const names = this.specModules[mIndex].childNames || []
        const parts = names.map(name => (item.subValues[name] || '').trim())
        item.text = parts.length > 0 && parts.every(Boolean) ? parts.join('/') : ''
        this.onSpecChange()
      },
      removeSpecValue(mIndex, vIndex) {
        this.specModules[mIndex].values.splice(vIndex, 1)
        this.onSpecChange()
      },
      onToggleSpecImage(mIndex, checked) {
        // 一个商品只允许一个规格维度配图：开启时互斥关闭其它维度
        let self = this
        this.specModules.forEach(function(m, i) {
          m.enableImage = !!checked && i === mIndex
          if (!m.enableImage) {
            m.values.forEach(function(v) { v.image = '' })
          }
        })
        self.onSpecChange()
      },
      /** 打开单图识别：一张商品图片，识别后归一属性与规格值 */
      openSpecImageRecognize() {
        if (!this.specModules || this.specModules.length === 0) {
          this.$message.warning('请先选择类别并加载规格后再使用图片识别')
          return
        }
        this.specRecognizeOcrVisible = true
      },
      handleSpecRecognizeOcrClose(payload) {
        this.specRecognizeOcrVisible = false
        let image = {
          rawText: (payload && payload.rawText) || '',
          imagePath: (payload && payload.imagePath) || ''
        }
        this.openSpecRecognize(image)
      },
      /** 用已上传/已识别的图片识别，展示识别结果页（AI添加页也有调用） */
      /**
       * AI添加商品：直接展示识别结果页，初始只显示识别卡片；
       * 基础属性、规格与价格在识别完成后再渲染。
       */
      openAggregateEmptyResult() {
        this.specAggregateResult = null
        this.baseAutoFillMap = {}
        this.baseOcrRawMap = {}
        this.aggSpecApplied = false
        this.aggFieldErrors = {}
        this.aggManuallyEditedFields = {}
        this.aggSaving = false
        this.aggSaveHint = ''
        this.aggSaveHintError = false
        this.aggImagePreviewVisible = false
        this.aggImagePickerVisible = false
        this.aggAttrSheetVisible = false
        this.aggAttrCategoryId = undefined
        this.aggAngleDragging = false
        this.aggImages = []
        this.aggActiveImageIndex = 0
        this.aggImageRecognizing = false
        // 识别属性默认在打开属性选择弹层时按已加载的属性生成
        this.aggRecognizeFields = []
        this.specAggregateLoading = false
        this.specAggregateVisible = true
      },
      /** 默认勾选的识别属性：名称、单位、品牌、面料、等级、安全类别、条码 */
      defaultAggRecognizeFields() {
        const defaults = ['name', 'unit', 'brand', 'fabric', 'grade', 'safetyCategory', 'barCode']
        let fields = this.aggAttrOptions
          .filter(opt => defaults.indexOf(opt.field) >= 0)
          .map(opt => opt.field)
        if (!fields.length) fields = this.aggAttrOptions.slice(0, 5).map(opt => opt.field)
        return fields
      },
      openSpecRecognize(image, keepImages) {
        if (!image || (!image.rawText && !image.imagePath)) {
          this.$message.warning('未识别到图片文字，请重新拍照或选择图片')
          return
        }
        // 识别结果页图片框：首次进入时带入本次识别图片，之后可在结果页继续添加/拍摄
        if (!keepImages) {
          const preview = image.preview || (image.imagePath ? getSkuImgUrl(image.imagePath) : '')
          this.aggImages = preview
            ? [{ key: 'agg_' + Date.now(), preview, origin: image.preview || '', angle: 0, imagePath: image.imagePath || '', loading: false, view: { scale: 1, x: 0, y: 0 } }]
            : []
          this.aggActiveImageIndex = 0
          this.aggImagePreviewVisible = false
          this.aggAngleDragging = false
        }
        let categoryId = this.resolveAggCategoryId()
        // 维度配置来自类别规格：名称、属性ID、子规格名、类别已配置的规格值
        let dimensions = this.specModules.map((module, mIndex) => {
          // 规格名已移除：name 仅作为识别结果内部的临时位置键，不参与保存
          // 标准值连同子规格标定一起下发：200*230 已标定为「被套」时，识别端可直接判定归属
          let standards = []
          let standardKeys = {}
          let pushStandard = (value, subValues) => {
            let text = (value || '').trim()
            if (!text) return
            let key = this.normalizeSpecValueKey(text)
            if (standardKeys[key]) return
            standardKeys[key] = true
            standards.push({ value: text, subValues: subValues || {} })
          }
          module.values.forEach(v => {
            pushStandard(v.text, Object.assign({}, v.subValues || {}))
          })
          this.getSpecValueSuggestions(mIndex).forEach(s => {
            if (!s) return
            let subValues = {}
            if (s.valueDetail) {
              try { subValues = JSON.parse(s.valueDetail) || {} } catch (e) { subValues = {} }
            }
            pushStandard(s.valueText, subValues)
          })
          return {
            // 规格唯一标识：识别结果原样带回 specKey/name，回填时严格按标识匹配
            name: module.name || module.specKey,
            specKey: module.specKey,
            specName: module.name || module.specKey,
            attributeId: null,
            childNames: (module.childNames || []).slice(),
            standards: standards
          }
        })
        this.specAggregateResult = null
        this.baseAutoFillMap = {}
        this.aggSpecApplied = false
        this.aggFieldErrors = {}
        this.aggManuallyEditedFields = {}
        this.aggSaving = false
        this.aggSaveHint = ''
        this.aggSaveHintError = false
        this.aggImagePreviewVisible = false
        this.specAggregateVisible = true
        this.specAggregateLoading = true
        // 属性名别名：现有基础属性名/别名 + 已学习的识别别名
        let labelAliases = {}
        ;(this.basePropertyList || []).forEach(p => {
          if (this.basePropertyFields.indexOf(p.field) < 0) return
          if (p.nativeName) labelAliases[this.normOcrLabel(p.nativeName)] = p.field
          if (p.anotherName) labelAliases[this.normOcrLabel(p.anotherName)] = p.field
        })
        Object.assign(labelAliases, this.aggLabelAliases || {})
        // 识别页图片可能带 base64 预览，仅回传文字与图片地址，避免请求体过大
        let aggregateImage = { rawText: image.rawText || '', imagePath: image.imagePath || '' }
        postAction('/spec/sample/recognizeProduct', {
          image: aggregateImage,
          categoryId: categoryId || null,
          dimensions: dimensions,
          labelAliases: labelAliases
        }).then(res => {
          this.specAggregateLoading = false
          if (!res || res.code !== 200) {
            // AI添加商品：识别失败时保留识别结果页，便于调整图片后重试
            if (!this.aiMode) this.specAggregateVisible = false
            this.$message.error((res && (res.msg || res.message)) || '商品识别失败')
            return
          }
          this.specAggregateResult = res.data
          // AI添加商品：未经过属性选择时按默认属性展示，避免渲染全部基础属性
          if (this.aiMode && !this.aggRecognizeFields.length) {
            this.aggRecognizeFields = this.defaultAggRecognizeFields()
          }
          this.baseOcrRawMap = Object.assign({}, res.data.commonPropsRaw || {})
          this.prepareAggregateSpecGroups()
          this.prepareAggregateProps()
          this.applyCategoryUnitToAggregate()
          this.autoNormalizeUnmatchedProps()
          // 记录自动回填结果：归一化后的值只要用户不改，也算一次正确确认
          this.baseAutoFillMap = Object.assign({}, res.data.commonProps || {})
          this.aggFocus = null
          // 合并页：识别结果先同步为 SKU，价格信息区可直接查看/填写
          this.$nextTick(() => {
            this.syncAggregateSpecsToModules()
            // 等规格同步触发的 SKU 行生成完成后再默认选中第一个商品
            setTimeout(() => {
              if (this.specAggregateVisible) this.initSheetSkuSelection()
            }, 0)
          })
        }).catch(() => {
          this.specAggregateLoading = false
          if (!this.aiMode) this.specAggregateVisible = false
          this.$message.error('商品识别失败，请稍后重试')
        })
      },
      /** 属性名归一化：去掉空格与分隔符，便于「检测员：」「检测员」比对 */
      normOcrLabel(label) {
        return (label || '').replace(/[\s:：=＝|｜\-—–、，,.;；。]/g, '').toLowerCase()
      },
      /** 两个属性名的相似度（公共子序列占比），用于识别错字的模糊归一化 */
      labelSimilarity(a, b) {
        if (!a || !b) return 0
        let prev = new Array(b.length + 1).fill(0)
        for (let i = 1; i <= a.length; i++) {
          let cur = [0]
          for (let j = 1; j <= b.length; j++) {
            cur[j] = a[i - 1] === b[j - 1] ? prev[j - 1] + 1 : Math.max(prev[j], cur[j - 1])
          }
          prev = cur
        }
        return prev[b.length] * 2 / (a.length + b.length)
      },
      /** 模糊匹配到某个基础属性（如 质鹼/质检 -> 检验，安全别 -> 安全类别） */
      matchBaseProperty(label) {
        let target = this.normOcrLabel(label)
        if (!target) return null
        let scores = {}
        this.aggBindableProps.forEach(bp => {
          let names = [bp.label, bp.nativeName]
            .concat(this.propertyNameSynonyms[bp.label] || [])
            .concat(this.propertyNameSynonyms[bp.nativeName] || [])
          names.forEach(name => {
            let text = this.normOcrLabel(name)
            if (!text) return
            let score = text === target ? 1
              : (target.indexOf(text) >= 0 || text.indexOf(target) >= 0 ? 0.85 : this.labelSimilarity(target, text))
            scores[bp.field] = Math.max(scores[bp.field] || 0, score)
          })
        })
        // OCR 短标签的相似度不可靠，模糊命中必须达到高阈值；短标签只接受精确别名。
        let ranked = Object.keys(scores).map(field => ({
          property: this.aggBindableProps.find(item => item.field === field),
          score: scores[field]
        })).filter(item => item.property).sort((a, b) => b.score - a.score)
        if (!ranked.length || ranked[0].score < (target.length <= 3 ? 1 : 0.78)) return null
        if (ranked.length > 1 && ranked[0].score - ranked[1].score < 0.05) return null
        return ranked[0].property
      },
      /** 模糊匹配到规格子项（如 铭套 -> 枕套） */
      matchSpecChild(prop) {
        let groups = this.specImageGroups || []
        if (!groups.length) return null
        let group = groups.find(g => g.imagePath && prop.imagePath && g.imagePath === prop.imagePath)
          || (groups.length === 1 ? groups[0] : null)
        if (!group) return null
        let target = this.normOcrLabel(prop.label)
        if (!target) return null
        let scores = {}
        ;(group.dimensions || []).forEach(dim => {
          ;(dim.childNames || []).forEach(child => {
            let learned = (this.aggChildAliases || {})[target]
            let names = [child].concat(this.specChildSynonyms[child] || [])
            names.forEach(name => {
              let text = this.normOcrLabel(name)
              if (!text) return
              let score = learned === child ? 1
                : (text === target ? 1 : (target.indexOf(text) >= 0 || text.indexOf(target) >= 0 ? 0.85 : this.labelSimilarity(target, text)))
              let key = JSON.stringify([group.index, dim.name, child])
              scores[key] = Math.max(scores[key] || 0, score)
            })
          })
        })
        let ranked = Object.keys(scores).map(key => {
          let parts = JSON.parse(key)
          return { groupIndex: Number(parts[0]), dimName: parts[1], child: parts[2], score: scores[key] }
        }).sort((a, b) => b.score - a.score)
        if (!ranked.length || ranked[0].score < (target.length <= 3 ? 1 : 0.78)) return null
        if (ranked.length > 1 && ranked[0].score - ranked[1].score < 0.05) return null
        return { groupIndex: ranked[0].groupIndex, dimName: ranked[0].dimName, child: ranked[0].child }
      },
      /** 识别项自动归一化：能对应基础属性/规格子项的，直接回填到对应输入框 */
      autoNormalizeUnmatchedProps() {
        let result = this.specAggregateResult
        if (!result) return
        ;(result.unmatchedProps || []).forEach(prop => {
          if (prop.targetLabel || prop.rejected) return
          let base = this.matchBaseProperty(prop.label)
          let spec = this.matchSpecChild(prop)
          // 尺寸文本属于已配置的尺寸/规格维度；即使标签别名误命中颜色，也留在识别卡片待人工确认。
          let hasSizeDimension = (this.specImageGroups || []).some(group => (group.dimensions || []).some(dim => {
            let name = this.normOcrLabel(dim.name || '')
            return name.indexOf('规格') >= 0 || name.indexOf('尺寸') >= 0 || name.indexOf('尺码') >= 0 ||
              (dim.childNames || []).length > 0
          }))
          let looksLikeSize = /\d+(?:\.\d+)?\s*[xX×*]\s*\d+(?:\.\d+)?/.test(String(prop.value || ''))
          if (base && base.field === 'color' && hasSizeDimension && looksLikeSize) return
          // 优先采用规格子项的精确名称/别名，避免尺寸被误归到颜色等基础字段。
          if (spec && (!base || this.normOcrLabel(prop.label).length <= 3)) {
            prop.specTarget = spec
            prop.targetLabel = spec.child
            let group = this.findAggGroup(spec.groupIndex)
            let dim = group && (group.dimensions || []).find(d => d.name === spec.dimName)
            if (dim) {
              if (!dim.subValues) this.$set(dim, 'subValues', {})
              this.$set(dim.subValues, spec.child, prop.value)
              prop.autoFilled = true
            }
            return
          }
          if (base) {
            let current = result.commonProps[base.field]
            let anotherMatch = (result.unmatchedProps || []).some(item =>
              item !== prop && item.field === base.field && !item.rejected
            )
            // Preserve an existing value and leave competing OCR labels for manual review.
            if ((current !== undefined && current !== null && String(current).trim() !== '') || anotherMatch) return
            prop.field = base.field
            prop.targetLabel = base.label
            this.$set(result.commonProps, base.field, prop.value)
            if (!result.commonPropsRaw) this.$set(result, 'commonPropsRaw', {})
            this.$set(result.commonPropsRaw, base.field, prop.value)
            this.$set(this.baseOcrRawMap, base.field, prop.value)
            prop.autoFilled = true
            return
          }
          if (spec) {
            prop.specTarget = spec
            prop.targetLabel = spec.child
            let group = this.findAggGroup(spec.groupIndex)
            let dim = group && (group.dimensions || []).find(d => d.name === spec.dimName)
            if (dim) {
              if (!dim.subValues) this.$set(dim, 'subValues', {})
              this.$set(dim.subValues, spec.child, prop.value)
              prop.autoFilled = true
            }
          }
        })
      },
      /** 撤销自动归一化：清空对应输入框内容，表示归一化错误（不学习） */
      rejectUnmatchedProp(prop) {
        if (!prop) return
        let result = this.specAggregateResult
        if (result && prop.autoFilled) {
          if (prop.field) {
            this.$set(result.commonProps, prop.field, '')
            this.form.setFieldsValue({ [prop.field]: '' })
            if (result.commonPropsRaw) this.$set(result.commonPropsRaw, prop.field, '')
            if (this.baseOcrRawMap) this.$set(this.baseOcrRawMap, prop.field, '')
          } else if (prop.specTarget) {
            let group = this.findAggGroup(prop.specTarget.groupIndex)
            let dim = group && (group.dimensions || []).find(d => d.name === prop.specTarget.dimName)
            if (dim && dim.subValues) this.$set(dim.subValues, prop.specTarget.child, '')
          }
        }
        this.$set(prop, 'rejected', true)
      },
      /** 编辑识别卡片时同步到实际保存目标，原始 OCR 文本保持不变。 */
      syncUnmatchedPropValue(prop) {
        if (!prop || prop.rejected) return
        let result = this.specAggregateResult
        if (prop.field && result && result.commonProps) {
          this.$set(result.commonProps, prop.field, prop.value)
          this.markAggPropEdited(prop.field)
        } else if (prop.specTarget) {
          let group = this.findAggGroup(prop.specTarget.groupIndex)
          let dim = group && (group.dimensions || []).find(d => d.name === prop.specTarget.dimName)
          if (dim) {
            if (!dim.subValues) this.$set(dim, 'subValues', {})
            this.$set(dim.subValues, prop.specTarget.child, prop.value)
          }
        }
      },
      /** 点击属性后的 ×：清空该输入框并标记对应归一化为错误 */
      clearBaseProp(field) {
        let result = this.specAggregateResult
        if (!result || !field) return
        if (!result.commonProps) this.$set(result, 'commonProps', {})
        this.$set(result.commonProps, field, '')
        this.markAggPropEdited(field)
        this.form.setFieldsValue({ [field]: '' })
        if (result.commonPropsRaw) this.$set(result.commonPropsRaw, field, '')
        if (this.baseOcrRawMap) this.$set(this.baseOcrRawMap, field, '')
        ;(result.unmatchedProps || []).forEach(prop => {
          if (prop.field === field && !prop.rejected) this.$set(prop, 'rejected', true)
        })
      },
      /** 点击规格值后的 ×：清空该输入框并标记对应归一化为错误 */
      clearSpecValue(group, dim, child) {
        if (!dim) return
        if (child) {
          if (!dim.subValues) this.$set(dim, 'subValues', {})
          this.$set(dim.subValues, child, '')
        } else {
          this.$set(dim, 'value', '')
        }
        let result = this.specAggregateResult
        ;((result && result.unmatchedProps) || []).forEach(prop => {
          if (prop.rejected || !prop.specTarget) return
          let target = prop.specTarget
          if (target.groupIndex === (group && group.index) && target.dimName === dim.name && target.child === child) {
            this.$set(prop, 'rejected', true)
          }
        })
        this.syncAggregateSpecsToModules()
      },
      /** 为所有基础属性补上可编辑的空值，保证 v-model 响应式 */
      prepareAggregateProps() {
        let result = this.specAggregateResult
        if (!result) return
        if (!result.commonProps) this.$set(result, 'commonProps', {})
        this.aggBindableProps.forEach(prop => {
          if (result.commonProps[prop.field] === undefined) this.$set(result.commonProps, prop.field, '')
        })
      },
      findAggGroup(index) {
        return (this.specImageGroups || []).find(g => g.index === index)
      },
      setAggFocus(focus) {
        this.aggFocus = focus
      },
      /** 图片识别内容标签：点击后只把属性值填入当前聚焦的输入框。 */
      fillFocusedInput(tag) {
        let result = this.specAggregateResult
        let focus = this.aggFocus
        if (!result || !focus || !tag) return
        // 兼容卡片展示“标准属性名：值”，填充时只取值部分。
        let value = String(tag).trim()
        let separator = value.search(/[:：,，]/)
        if (separator >= 0) value = value.slice(separator + 1).trim()
        if (!value) return
        if (focus.type === 'base') {
          this.$set(result.commonProps, focus.field, value)
          this.markAggPropEdited(focus.field)
        } else {
          let group = this.findAggGroup(focus.groupIndex)
          let dim = group && (group.dimensions || []).find(d => d.name === focus.dimName)
          if (!dim) return
          if (focus.type === 'child') {
            if (!dim.subValues) this.$set(dim, 'subValues', {})
            this.$set(dim.subValues, focus.child, value)
          } else {
            this.$set(dim, 'value', value)
          }
          this.syncAggregateSpecsToModules()
        }
      },
      /** 确认时学习自动归一化的属性名与子规格名 */
      learnAggregateLabelAliases() {
        let result = this.specAggregateResult
        if (!result) return
        let items = []
        let childAliases = Object.assign({}, this.aggChildAliases || {})
        let childChanged = false
        ;(result.unmatchedProps || []).forEach(prop => {
          if (prop.rejected || !prop.targetLabel) return
          if (prop.field) {
            items.push({ rawText: prop.label, correctedValue: prop.field, attributeId: -2 })
          } else if (prop.specTarget) {
            let key = this.normOcrLabel(prop.label)
            if (key && childAliases[key] !== prop.specTarget.child) {
              childAliases[key] = prop.specTarget.child
              childChanged = true
            }
          }
        })
        if (childChanged) {
          this.aggChildAliases = childAliases
          Vue.ls.set('material_ocr_child_alias', childAliases, 365 * 24 * 60 * 60 * 1000)
        }
        if (!items.length) return
        let categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        postAction('/spec/sample/learnBatch', {
          items: items,
          categoryId: categoryId || null,
          materialId: this.model.id || null
        }).catch(() => {})
      },
      /** 把接口返回的维度值展开为可编辑字段，保证 Vue2 下 v-model 可响应 */
      prepareAggregateSpecGroups() {
        let result = this.specAggregateResult
        if (!result) return
        ;(result.dimensions || []).forEach(dim => {
          let hit = (dim.values && dim.values[0]) || {}
          if (dim.value === undefined || dim.value === null) this.$set(dim, 'value', hit.value || '')
          if (!dim.rawValue) this.$set(dim, 'rawValue', hit.rawValue || '')
          if (dim.needConfirm === undefined) this.$set(dim, 'needConfirm', !!hit.needConfirm)
          if (!dim.reviewCandidates) this.$set(dim, 'reviewCandidates', (hit.reviewCandidates || []).slice())
          if (!dim.subReviewCandidates) this.$set(dim, 'subReviewCandidates', Object.assign({}, hit.subReviewCandidates || {}))
          if (dim.reviewAccepted === undefined) this.$set(dim, 'reviewAccepted', false)
          if (!dim.reviewAcceptedChildren) this.$set(dim, 'reviewAcceptedChildren', {})
          if (!dim.subValues) this.$set(dim, 'subValues', {})
          if (!dim.childNames) this.$set(dim, 'childNames', [])
          if (!dim.childValues) this.$set(dim, 'childValues', {})
          if (!dim.rawSubValues) this.$set(dim, 'rawSubValues', Object.assign({}, (hit && hit.subRawValues) || {}))
          ;(dim.childNames || []).forEach(name => {
            if (dim.subValues[name] === undefined) {
              this.$set(dim.subValues, name, (hit.subValues && hit.subValues[name]) || '')
            }
          })
          if (!dim.imagePath) this.$set(dim, 'imagePath', hit.imagePath || result.imagePath || '')
          if (!dim.rawText) this.$set(dim, 'rawText', hit.rawText || result.rawText || '')
          // 类别规格开启了「添加规格图片」时，规格值后展示图片添加框
          // 严格按唯一标识找规格模块，不做下标兜底
          let specModule = this.findSpecModuleByKey(dim.specKey)
          this.$set(dim, 'enableImage', !!(specModule && specModule.enableImage))
          if (dim.image === undefined || dim.image === null) this.$set(dim, 'image', '')
          // 一个规格维度支持追加多个规格值（“＋ 添加规格值”逐行追加）
          if (!Array.isArray(dim.extraValues)) this.$set(dim, 'extraValues', [])
        })
      },
      /** 判断已填写的规格值是否与聚合结果中的维度值相同 */
      isSameSpecValue(module, item, val) {
        let text = (item.text || '').trim()
        let target = (val.value || '').trim()
        if (text && target && this.normalizeSpecValueKey(text) === this.normalizeSpecValueKey(target)) {
          return true
        }
        if (module.childNames && module.childNames.length) {
          let hasSubValue = module.childNames.some(name => ((item.subValues && item.subValues[name]) || '').trim())
          if (!hasSubValue) return false
          return module.childNames.every(name =>
            ((item.subValues && item.subValues[name]) || '').trim() ===
            ((val.subValues && val.subValues[name]) || '').trim()
          )
        }
        return false
      },
      /** 关闭识别结果弹层（仅关闭，不写回表单） */
      closeSpecAggregate() {
        this.specAggregateLoading = false
        this.specAggregateVisible = false
        this.priceSheetVisible = false
        this.aggFieldErrors = {}
        this.aggSaving = false
        this.aggSaveHint = ''
        this.aggSaveHintError = false
        this.aggImagePreviewVisible = false
        this.aggImagePickerVisible = false
        this.aggAttrSheetVisible = false
        this.aggAngleDragging = false
        this.clearAggCropGesture()
        this.aggImages = []
        this.aggActiveImageIndex = 0
        this.aggImageRecognizing = false
        // AI添加商品：关闭结果页即结束本次添加，由外层页面返回列表
        if (this.aiMode) this.close()
      },
      /** 识别结果页底部保存提示（弹层内可见，避免提示被弹层遮挡） */
      showAggSaveHint(text, isError) {
        this.aggSaveHint = text || ''
        this.aggSaveHintError = !!isError
      },
      aggPropLabel(field) {
        let target = (this.aggBindableProps || []).find(item => item.field === field)
        return target ? target.label : ''
      },
      formatOcrCardTag(tag) {
        let text = String(tag || '').trim()
        let separator = text.search(/[:：,，]/)
        if (separator < 0) return text
        let label = text.slice(0, separator).trim()
        let value = text.slice(separator + 1).trim()
        let prop = (this.specAggregateResult && this.specAggregateResult.unmatchedProps || [])
          .find(item => this.normOcrLabel(item.label) === this.normOcrLabel(label))
        let standardLabel = prop && prop.targetLabel
        if (!standardLabel) {
          let base = this.matchBaseProperty(label)
          standardLabel = base && base.label
        }
        return (standardLabel || label) + '：' + value
      },
      /** 该子规格在本品类下已配置的标准值，作为子规格值的补全建议 */
      childCandidates(dim, child) {
        let values = (dim && dim.childValues && dim.childValues[child]) || []
        return values.filter(item => item).slice(0, 3)
      },
      applyChildCandidate(dim, child, value) {
        if (!dim.subValues) this.$set(dim, 'subValues', {})
        this.$set(dim.subValues, child, value)
        this.syncAggregateSpecsToModules()
      },
      markAggregateSpecCorrected(dim) {
        if (dim && dim.needConfirm && String(dim.value || '').trim() !== String(dim.rawValue || '').trim()) {
          this.$set(dim, 'reviewAccepted', true)
          this.$set(dim, 'needConfirm', false)
        }
        // 规格值改动后实时同步到 SKU 与价格行
        this.syncAggregateSpecsToModules()
      },
      markAggregateChildCorrected(dim, child) {
        if (dim && child && dim.needConfirm) {
          const raw = dim.rawSubValues && dim.rawSubValues[child]
          const current = dim.subValues && dim.subValues[child]
          if (String(current || '').trim() !== String(raw || '').trim()) {
            const accepted = Object.assign({}, dim.reviewAcceptedChildren || {}, { [child]: true })
            this.$set(dim, 'reviewAcceptedChildren', accepted)
            if (Object.keys(dim.rawSubValues || {}).every(name => accepted[name])) this.$set(dim, 'needConfirm', false)
          }
        }
        this.syncAggregateSpecsToModules()
      },
      clearAggFieldError(field) {
        if (!this.aggFieldErrors[field]) return
        let next = Object.assign({}, this.aggFieldErrors)
        delete next[field]
        this.aggFieldErrors = next
      },
      markAggPropEdited(field, value) {
        if (!field) return
        this.$set(this.aggManuallyEditedFields, field, true)
        // 识别弹层的属性值绑定在识别结果上，编辑时同步进表单，避免必填校验读到旧值
        let props = this.specAggregateResult && this.specAggregateResult.commonProps
        if (props && this.basePropertyFields.indexOf(field) >= 0) {
          let current = value === undefined ? props[field] : value
          this.form.setFieldsValue({ [field]: current === undefined ? '' : current })
        }
        this.clearAggFieldError(field)
      },
      handleAggPropFocus(field) {
        this.setAggFocus({ type: 'base', field: field })
        this.clearAggFieldError(field)
      },
      /** 校验未通过：留在 AI 识别页，并把焦点定位到识别页里缺失的必填项 */
      focusAggregateRequiredField() {
        let required = [
          { field: 'name', message: '请输入名称!' },
          { field: 'unit', message: '请输入单位!' }
        ]
        let errors = {}
        let firstField = ''
        required.forEach(item => {
          let value = this.form.getFieldValue(item.field)
          if (value === undefined || value === null || String(value).trim() === '') {
            errors[item.field] = item.message
            if (!firstField) firstField = item.field
          }
        })
        this.aggFieldErrors = errors
        let categoryId = this.resolveAggCategoryId()
        if (categoryId === undefined || categoryId === null || categoryId === '') {
          this.showAggSaveHint('请先选择商品类别', true)
          return
        }
        if (!firstField) {
          // 必填项已齐全，仍失败的多为规格/SKU 表格校验，保持弹层并提示
          if (!this.aggSaveHintError) this.showAggSaveHint('请完善必填信息后再保存！', true)
          return
        }
        this.showAggSaveHint('请填写' + (this.aggPropLabel(firstField) || '必填项') + '后再保存', true)
        this.$nextTick(() => {
          let ref = this.$refs['aggProp_' + firstField]
          let comp = Array.isArray(ref) ? ref[0] : ref
          if (!comp) return
          let el = comp.$el || comp
          if (el && typeof el.scrollIntoView === 'function') {
            el.scrollIntoView({ block: 'center', behavior: 'smooth' })
          }
          if (typeof comp.focus === 'function') comp.focus()
        })
      },
      /** 把识别结果写回表单：公共属性、规格值与 SKU 行 */
      applySpecAggregate() {
        let result = this.specAggregateResult
        if (!result) return Promise.resolve(false)
        // 1. 公共属性：只填空白字段，避免覆盖用户已输入内容
        let props = result.commonProps || {}
        let formPatch = {}
        Object.keys(props).forEach(field => {
          if (!props[field]) {
            if (this.aggManuallyEditedFields[field]) this.form.setFieldsValue({ [field]: '' })
            return
          }
          if (this.basePropertyFields.indexOf(field) < 0) return
          let current = this.form.getFieldValue(field)
          if (current === undefined || current === null || current === '' || this.aggManuallyEditedFields[field]) {
            if (field === 'weight' && !isNaN(parseFloat(props[field]))) {
              formPatch[field] = parseFloat(props[field])
            } else {
              formPatch[field] = props[field]
            }
          }
        })
        if (Object.keys(formPatch).length) {
          this.form.setFieldsValue(formPatch)
        }
        // 识别回填商品名称后同步生成助记码（简拼），保证AI添加保存后可被简拼搜索
        if (formPatch.name) {
          changeNameToPinYin({ name: formPatch.name }).then(res => {
            if (res && res.code === 200) {
              this.form.setFieldsValue({ mnemonic: res.data })
            }
          })
        }
        // 2. 规格值：以识别结果页当前编辑内容为准同步到规格模块（支持一个维度多个规格值）
        //    同值不重复，并记录识别原文供保存后学习；识别结果页修改时已实时同步，这里再兜底一次
        this.syncAggregateSpecsToModules()
        this.onSpecChange()
        // 3. 规格值生成 SKU 行后，把单图识别到的条码、图片与价格回填到第一行
        return new Promise(resolve => {
          this.$nextTick(() => {
            let rows = this.meTable.dataSource || []
            let skuRow = result.skuRow || {}
            let row = rows[0]
            if (row) {
              if (skuRow.barCode) row.barCode = skuRow.barCode
              if (skuRow.commodityDecimal) row.commodityDecimal = skuRow.commodityDecimal
              if (skuRow.marketPrice) row.marketPrice = skuRow.marketPrice
              if (skuRow.purchaseDecimal) row.purchaseDecimal = skuRow.purchaseDecimal
              if (skuRow.wholesaleDecimal) row.wholesaleDecimal = skuRow.wholesaleDecimal
            }
            this.meTable.dataSource = rows.slice()
            resolve(true)
          })
        })
      },
      /** 识别结果页规格值 → 规格模块：一个维度支持多个规格值，实时生成 SKU 与价格行 */
      syncAggregateSpecsToModules() {
        let result = this.specAggregateResult
        if (!result) return false
        let mapped = false
        ;(result.dimensions || []).forEach(dim => {
          let module = this.findSpecModuleByKey(dim.specKey)
          if (!module) {
            this.showAggSaveHint('规格「' + (dim.specName || dim.name || '') + '」已不存在，未回填', true)
            return
          }
          let mIndex = this.specModules.indexOf(module)
          let names = (module.childNames || []).slice()
          let oldValues = (module.values || []).slice()
          let nextValues = []
          let pushValue = (source, rawValue, rawSubValues) => {
            if (!source) return
            let subValues = {}
            names.forEach(name => {
              subValues[name] = String((source.subValues && source.subValues[name]) || '').trim()
            })
            let allSub = names.every(name => subValues[name])
            // 子规格未补全时先不进入 SKU，避免生成带空段的组合
            if (names.length && !allSub) return
            let text = names.length ? names.map(name => subValues[name]).join('/') : String(source.value || '').trim()
            if (!names.length && !text) return
            let candidate = { value: text, subValues: subValues }
            if (nextValues.some(item => this.isSameSpecValue(module, item, candidate))) return
            let matched = oldValues.find(item => this.isSameSpecValue(module, item, candidate))
            let value = {
              text: text,
              // 仅使用识别结果页为规格值添加的图片，识别原图不作为规格/商品图片
              image: source.image || (matched && matched.image) || '',
              subValues: subValues
            }
            if (matched) {
              if (matched.valueCode) value.valueCode = matched.valueCode
              if (matched.label) value.label = matched.label
              if (matched.lockedTitle) value.lockedTitle = matched.lockedTitle
            }
            nextValues.push(value)
            // 记录识别原文，保存后用于纠错学习
            let vIndex = nextValues.length - 1
            let rawSubMap = rawSubValues || {}
            let hasChildRaw = false
            names.forEach(name => {
              let childRaw = String(rawSubMap[name] || '').trim()
              if (childRaw && subValues[name]) {
                hasChildRaw = true
                this.$set(this.specOcrRawMap, mIndex + '_' + vIndex + '_child_' + name, childRaw)
              }
            })
            let raw = String(rawValue || '').trim()
            if (!hasChildRaw && raw) {
              this.$set(this.specOcrRawMap, mIndex + '_' + vIndex, raw)
            }
          }
          pushValue(dim, dim.rawValue || dim.rawText, dim.rawSubValues)
          ;(dim.extraValues || []).forEach(extra => pushValue(extra, '', null))
          let blankSubs = {}
          names.forEach(name => { blankSubs[name] = '' })
          module.values = nextValues.length ? nextValues : [{ text: '', image: '', subValues: blankSubs }]
          mapped = true
        })
        return mapped
      },
      /** 识别结果页：为某个规格维度追加一行规格值，只影响当前维度 */
      addAggDimValue(dim) {
        if (!dim) return
        if (!Array.isArray(dim.extraValues)) this.$set(dim, 'extraValues', [])
        if (dim.extraValues.length >= 49) {
          this.$message.warning('单个规格最多50个值')
          return
        }
        let subValues = {}
        ;(dim.childNames || []).forEach(name => { subValues[name] = '' })
        dim.extraValues.push({ value: '', subValues: subValues, image: '' })
      },
      removeAggDimValue(dim, index) {
        if (!dim || !Array.isArray(dim.extraValues)) return
        dim.extraValues.splice(index, 1)
        this.syncAggregateSpecsToModules()
      },
      /** 识别结果页追加的规格值输入变化：实时同步到 SKU 与价格行 */
      onAggDimValueChanged(dim) {
        if (!dim) return
        this.syncAggregateSpecsToModules()
      },
      /** SKU 行重建后，按组合文本恢复价格卡片的选中状态 */
      remapSheetSelection() {
        if (!this.sheetActiveRows || !this.sheetActiveRows.length) return
        let keys = this.sheetActiveRows.map(row => row && row.sku).filter(key => !!key)
        if (!keys.length) return
        let rows = this.meTable.dataSource || []
        this.sheetActiveRows = rows.filter(row => keys.indexOf(row.sku) !== -1)
      },
      openAggImagePreview(index) {
        if (this.aggImages.length && (index < 0 || index >= this.aggImages.length)) return
        this.ensureAggAngleTicks()
        this.aggActiveImageIndex = this.aggImages.length ? index : 0
        this.aggAngleDragging = false
        this.clearAggCropGesture()
        this.aggImagePreviewVisible = true
        // 裁剪换算依赖舞台实际宽高，弹层打开后再测量
        this.$nextTick(() => this.measureAggStage())
      },
      closeAggImagePreview() {
        this.aggAngleDragging = false
        this.aggImagePreviewVisible = false
        this.clearAggCropGesture()
      },
      selectAggImage(index) {
        if (index < 0 || index >= this.aggImages.length) return
        this.aggActiveImageIndex = index
        this.aggAngleDragging = false
        this.clearAggCropGesture()
      },
      prevAggImage() {
        this.selectAggImage(this.aggActiveImageIndex - 1)
      },
      nextAggImage() {
        this.selectAggImage(this.aggActiveImageIndex + 1)
      },
      /** 图片编辑框尺寸：裁剪换算依赖舞台实际宽高 */
      measureAggStage() {
        const stage = this.$refs.aggEditorStage
        if (!stage) return
        this.aggStageW = stage.clientWidth
        this.aggStageH = stage.clientHeight
      },
      // 每张图片独立保存缩放与平移，切换图片后保留各自的裁剪位置
      ensureAggView(item) {
        if (!item.view) this.$set(item, 'view', { scale: 1, x: 0, y: 0 })
        return item.view
      },
      clampAggScale(scale) {
        return Math.max(1, Math.min(4, Math.round((scale || 1) * 100) / 100))
      },
      clearAggCropGesture() {
        this.aggCropDragging = false
        this.aggCropPointers = {}
        this.aggCropPanStart = null
        this.aggCropStartDist = 0
      },
      aggPointerDistance() {
        const points = Object.keys(this.aggCropPointers).map(id => this.aggCropPointers[id])
        if (points.length < 2) return 0
        const dx = points[0].x - points[1].x
        const dy = points[0].y - points[1].y
        return Math.sqrt(dx * dx + dy * dy)
      },
      resetAggCrop() {
        const item = this.aggActiveImage
        if (!item) return
        this.$set(item, 'view', { scale: 1, x: 0, y: 0 })
        this.clearAggCropGesture()
      },
      onAggEditorPointerDown(e) {
        const item = this.aggActiveImage
        if (!item || !item.preview || item.loading) return
        if (e.pointerType === 'mouse' && e.button !== 0) return
        const view = this.ensureAggView(item)
        this.aggCropPointers[e.pointerId] = { x: e.clientX, y: e.clientY }
        const ids = Object.keys(this.aggCropPointers)
        if (ids.length === 1) {
          this.aggCropPanStart = { x: view.x || 0, y: view.y || 0, clientX: e.clientX, clientY: e.clientY }
          this.aggCropStartDist = 0
        } else if (ids.length === 2) {
          // 双指开始缩放：记录初始间距与缩放值
          this.aggCropPanStart = null
          this.aggCropStartDist = this.aggPointerDistance()
          this.aggCropStartScale = view.scale || 1
        }
        this.aggCropDragging = true
        const stage = e.currentTarget
        if (stage && stage.setPointerCapture) {
          try { stage.setPointerCapture(e.pointerId) } catch (err) { /* 部分环境不支持指针捕获 */ }
        }
      },
      onAggEditorPointerMove(e) {
        if (!this.aggCropDragging) return
        if (this.aggCropPointers[e.pointerId]) {
          this.aggCropPointers[e.pointerId] = { x: e.clientX, y: e.clientY }
        }
        const item = this.aggActiveImage
        if (!item) return
        const view = this.ensureAggView(item)
        const ids = Object.keys(this.aggCropPointers)
        if (ids.length >= 2) {
          const dist = this.aggPointerDistance()
          if (this.aggCropStartDist > 0 && dist > 0) {
            view.scale = this.clampAggScale(this.aggCropStartScale * dist / this.aggCropStartDist)
          }
          return
        }
        if (this.aggCropPanStart) {
          view.x = this.aggCropPanStart.x + (e.clientX - this.aggCropPanStart.clientX)
          view.y = this.aggCropPanStart.y + (e.clientY - this.aggCropPanStart.clientY)
        }
      },
      onAggEditorPointerUp(e) {
        if (this.aggCropPointers[e.pointerId]) delete this.aggCropPointers[e.pointerId]
        const ids = Object.keys(this.aggCropPointers)
        if (!ids.length) {
          this.aggCropDragging = false
          this.aggCropPanStart = null
          this.aggCropStartDist = 0
          return
        }
        if (ids.length === 1) {
          // 双指变单指：以剩余手指重新作为拖动起点
          const rest = this.aggCropPointers[ids[0]]
          const item = this.aggActiveImage
          const view = item ? this.ensureAggView(item) : null
          this.aggCropPanStart = view ? { x: view.x || 0, y: view.y || 0, clientX: rest.x, clientY: rest.y } : null
          this.aggCropStartDist = 0
        }
      },
      onAggEditorWheel(e) {
        const item = this.aggActiveImage
        if (!item || !item.preview) return
        const view = this.ensureAggView(item)
        const factor = e.deltaY > 0 ? 0.92 : 1.08
        view.scale = this.clampAggScale((view.scale || 1) * factor)
      },
      ensureAggAngleTicks() {
        if (this.aggAngleTicks.length) return
        const ticks = []
        for (let deg = -230; deg <= 230; deg++) {
          ticks.push({
            key: deg,
            left: 'calc(50% + ' + deg * AGG_ANGLE_PX_PER_DEG + 'px)',
            major: Math.abs(deg % 5) === 0
          })
        }
        this.aggAngleTicks = ticks
      },
      startAggAngleDrag(e) {
        const item = this.aggActiveImage
        if (!item || item.loading) return
        if (e.pointerType === 'mouse' && e.button !== 0) return
        this.aggAngleDragging = true
        this.aggAngleStartX = e.clientX
        this.aggAngleStartAngle = item.angle || 0
        this.aggAngleDragValue = this.aggAngleStartAngle
        const track = e.currentTarget
        if (track && track.setPointerCapture) {
          try { track.setPointerCapture(e.pointerId) } catch (err) { /* 部分环境不支持指针捕获 */ }
        }
      },
      moveAggAngleDrag(e) {
        if (!this.aggAngleDragging) return
        const delta = (e.clientX - this.aggAngleStartX) / AGG_ANGLE_PX_PER_DEG
        this.aggAngleDragValue = Math.max(-180, Math.min(180, Math.round(this.aggAngleStartAngle + delta)))
      },
      endAggAngleDrag() {
        if (!this.aggAngleDragging) return
        this.aggAngleDragging = false
        const target = this.aggAngleDragValue
        const item = this.aggActiveImage
        if (!item || target === this.aggAngleStartAngle) return
        const source = item.origin || getSkuImgUrl(item.imagePath)
        if (!source) return
        this.loadImage(source).then(img => {
          const base64 = this.rotateBase64(img, target)
          if (!base64 || this.aggImages.indexOf(item) === -1) return
          item.origin = source
          item.preview = base64
          item.angle = target
          // 旋转后图片尺寸变化，裁剪位置回到居中
          this.$set(item, 'view', { scale: 1, x: 0, y: 0 })
          this.scheduleAggRotateUpload(base64, item)
        }).catch(() => {
          this.$message.error('图片旋转失败，请重试')
        })
      },
      // 角度调整后同步图片地址，识别仍由「识别」按钮触发
      scheduleAggRotateUpload(base64, item) {
        if (this.aggRotateTimer) clearTimeout(this.aggRotateTimer)
        this.aggRotateTimer = setTimeout(() => {
          this.aggRotateTimer = null
          if (!item || this.aggImages.indexOf(item) === -1 || item.preview !== base64) return
          this.uploadBase64(base64).then(path => {
            if (!path || this.aggImages.indexOf(item) === -1 || item.preview !== base64) return
            item.imagePath = path
          }).catch(() => {})
        }, 400)
      },
      openAggPicker() {
        this.aggImagePickerVisible = true
      },
      closeAggPicker() {
        this.aggImagePickerVisible = false
      },
      // 点击识别结果卡片左侧图片：直接进入图片编辑框，来源选择在编辑框内「添加」
      onAggThumbClick() {
        this.openAggImagePreview(this.aggImages.length ? this.aggActiveImageIndex : 0)
      },
      triggerAggGallery() {
        this.aggImagePickerVisible = false
        if (this.$refs.aggGalleryInput) this.$refs.aggGalleryInput.click()
      },
      triggerAggCamera() {
        this.aggImagePickerVisible = false
        if (this.$refs.aggCameraInput) this.$refs.aggCameraInput.click()
      },
      onAggFilesChange(e) {
        const files = Array.from((e.target && e.target.files) || [])
        e.target.value = ''
        if (!files.length) return
        files.forEach(file => this.addAggImage(file))
        // 选完图片进入编辑框，可继续裁剪、调角度或追加图片
        this.$nextTick(() => this.openAggImagePreview(this.aggImages.length - 1))
      },
      addAggImage(file) {
        // 识别结果页图片仅供识别参考：读取后直接上传，裁剪在编辑框内完成
        const item = { key: 'agg_' + Date.now() + '_' + (this.aggImageSeq++), preview: '', origin: '', angle: 0, imagePath: '', loading: true, view: { scale: 1, x: 0, y: 0 } }
        this.aggImages.push(item)
        this.aggActiveImageIndex = this.aggImages.length - 1
        this.fileToBase64(file).then(base64 => this.normalizeImage(base64)).then(base64 => {
          if (this.aggImages.indexOf(item) === -1) return
          item.preview = base64
          item.origin = base64
          item.loading = false
          const formData = new FormData()
          formData.append('file', file)
          formData.append('biz', 'material')
          uploadHttp.post('/systemConfig/upload', formData).then(res => {
            if (this.aggImages.indexOf(item) === -1) return
            if (res && res.code === 200 && res.data) item.imagePath = res.data
          }).catch(() => {})
        }).catch(() => {
          const index = this.aggImages.indexOf(item)
          if (index > -1) this.removeAggImage(index)
          this.$message.error('图片读取失败，请重试')
        })
      },
      removeAggImage(index) {
        if (this.aggRotateTimer) {
          clearTimeout(this.aggRotateTimer)
          this.aggRotateTimer = null
        }
        this.aggImages.splice(index, 1)
        this.aggAngleDragging = false
        this.clearAggCropGesture()
        if (!this.aggImages.length) {
          this.aggActiveImageIndex = 0
          this.aggImagePreviewVisible = false
          return
        }
        if (this.aggActiveImageIndex > index) {
          this.aggActiveImageIndex--
        } else if (this.aggActiveImageIndex >= this.aggImages.length) {
          this.aggActiveImageIndex = this.aggImages.length - 1
        }
      },
      /** 图片编辑框点「识别」：先弹出属性选择，确认后再识别 */
      openAggAttrSheet() {
        if (this.aggImageRecognizing || !this.aggImages.length) return
        if (this.aggImages.some(item => item.loading)) return
        this.aggAttrCategoryId = this.resolveAggCategoryId() || undefined
        if (!this.aggRecognizeFields.length) this.aggRecognizeFields = this.defaultAggRecognizeFields()
        this.aggAngleDragging = false
        this.aggAttrSheetVisible = true
      },
      closeAggAttrSheet() {
        this.aggAttrSheetVisible = false
      },
      /** 勾选/取消识别属性，至少保留一项 */
      toggleAggRecognizeField(field) {
        const index = this.aggRecognizeFields.indexOf(field)
        if (index >= 0) {
          if (this.aggRecognizeFields.length <= 1) {
            this.$message.warning('至少保留一个识别属性')
            return
          }
          this.aggRecognizeFields.splice(index, 1)
        } else {
          this.aggRecognizeFields.push(field)
        }
      },
      /** 确认属性选择：写入类别并等待规格加载，再逐张识别 */
      confirmAggAttrSheet() {
        if (!this.aggAttrCategoryId) {
          this.$message.warning('请先选择商品类别')
          return
        }
        if (!this.aggRecognizeFields.length) {
          this.$message.warning('请至少选择一个识别属性')
          return
        }
        this.aggAttrSheetVisible = false
        // 切换类别时先清空旧规格，待新类别规格加载完成后再识别
        if (String(this.resolveAggCategoryId() || '') !== String(this.aggAttrCategoryId)) {
          this.specModules = []
        }
        // 类别写入表单，触发规格配置加载，识别结果页按类别渲染规格框
        this.applyPresetCategory(this.aggAttrCategoryId, this.findCategoryUnit(this.aggAttrCategoryId))
        this.waitAggSpecReady(0)
      },
      /** 等待类别规格加载完成后再识别，避免规格维度为空 */
      waitAggSpecReady(tries) {
        if (this.specModules && this.specModules.length) {
          this.recognizeAggImages()
          return
        }
        if (tries >= 20) {
          this.$message.warning('该类别未配置规格，无法使用AI识别')
          return
        }
        setTimeout(() => this.waitAggSpecReady(tries + 1), 150)
      },
      recognizeAggImages() {
        if (this.aggImageRecognizing || !this.aggImages.length) return
        const items = this.aggImages.slice()
        const texts = []
        this.aggImageRecognizing = true
        const recognizeNext = index => {
          if (index >= items.length) return Promise.resolve()
          return this.getAggCropBase64(items[index]).then(base64 => {
            if (!base64) throw new Error('图片读取失败，请重试')
            return recognizeTextFromImage(base64)
          }).then(res => {
            if (!res || res.code !== 200) {
              const message = res && res.data && res.data.message ? res.data.message : '图片识别失败，请重试'
              throw new Error(message)
            }
            const rawText = res.data && typeof res.data.rawText === 'string' ? res.data.rawText : ''
            if (rawText) texts.push(rawText)
            return recognizeNext(index + 1)
          })
        }
        recognizeNext(0).then(() => {
          this.aggImageRecognizing = false
          if (!texts.length) {
            this.$message.warning('未识别到图片文字，可调整角度或更换图片')
            return
          }
          const first = this.aggImages.find(item => item.imagePath) || this.aggImages[0] || {}
          // 识别完成：关闭编辑框，回到识别结果页合并回填
          this.aggImagePreviewVisible = false
          this.clearAggCropGesture()
          this.openSpecRecognize({
            rawText: texts.join('\n\n'),
            imagePath: first.imagePath || '',
            preview: first.preview || ''
          }, true)
        }).catch(err => {
          this.aggImageRecognizing = false
          this.$message.error(err && err.message ? err.message : '图片识别失败，请重试')
        })
      },
      // 按编辑框裁剪框裁切图片后再送 OCR；编辑框未打开或裁剪范围无效时按整图识别
      getAggCropBase64(item) {
        if (!item) return Promise.resolve('')
        const preview = item.preview || ''
        const source = preview || getSkuImgUrl(item.imagePath)
        if (!source) return Promise.resolve('')
        return this.loadImage(source).then(img => {
          const width = img.naturalWidth || img.width
          const height = img.naturalHeight || img.height
          if (!width || !height) return ''
          const stageW = this.aggStageW || 0
          const stageH = this.aggStageH || 0
          if (!stageW || !stageH) return this.cropAggCanvas(img, 0, 0, width, height)
          const view = item.view || { scale: 1, x: 0, y: 0 }
          // 未调整裁剪位置时按整图识别，避免默认裁剪框截掉边缘文字
          if ((view.scale || 1) === 1 && !view.x && !view.y) {
            return this.cropAggCanvas(img, 0, 0, width, height)
          }
          const base = Math.min(stageW / width, stageH / height)
          const scale = base * (view.scale || 1)
          if (!scale) return this.cropAggCanvas(img, 0, 0, width, height)
          // 图片在舞台中的实际位置：居中后再叠加平移
          const left = (stageW - width * scale) / 2 + (view.x || 0)
          const top = (stageH - height * scale) / 2 + (view.y || 0)
          const frameX = stageW * AGG_CROP_FRAME.left
          const frameY = stageH * AGG_CROP_FRAME.top
          const frameW = stageW * AGG_CROP_FRAME.width
          const frameH = stageH * AGG_CROP_FRAME.height
          // 裁剪范围与图片边界取交集，超出部分不参与识别
          const sx = Math.max(0, (frameX - left) / scale)
          const sy = Math.max(0, (frameY - top) / scale)
          const ex = Math.min(width, (frameX - left + frameW) / scale)
          const ey = Math.min(height, (frameY - top + frameH) / scale)
          if (ex - sx < 8 || ey - sy < 8) return this.cropAggCanvas(img, 0, 0, width, height)
          return this.cropAggCanvas(img, sx, sy, ex - sx, ey - sy)
        }).catch(() => '')
      },
      // 裁切结果统一限制长边并转 JPEG，白底避免透明区域影响 OCR
      cropAggCanvas(img, sx, sy, sw, sh) {
        const scale = Math.min(1, AGG_MAX_OCR_EDGE / Math.max(sw, sh))
        const canvas = document.createElement('canvas')
        canvas.width = Math.max(1, Math.round(sw * scale))
        canvas.height = Math.max(1, Math.round(sh * scale))
        const ctx = canvas.getContext('2d')
        if (!ctx) return ''
        ctx.fillStyle = '#fff'
        ctx.fillRect(0, 0, canvas.width, canvas.height)
        ctx.drawImage(img, sx, sy, sw, sh, 0, 0, canvas.width, canvas.height)
        return canvas.toDataURL('image/jpeg', 0.9)
      },
      loadImage(src) {
        return new Promise((resolve, reject) => {
          const img = new Image()
          img.onload = () => resolve(img)
          img.onerror = reject
          img.src = src
        })
      },
      // 识别前统一压缩：长边限制在 2048px 内并转 JPEG
      normalizeImage(src) {
        return this.loadImage(src).then(img => {
          const width = img.naturalWidth || img.width
          const height = img.naturalHeight || img.height
          if (!width || !height) return src
          const scale = Math.min(1, AGG_MAX_OCR_EDGE / Math.max(width, height))
          const canvas = document.createElement('canvas')
          canvas.width = Math.max(1, Math.round(width * scale))
          canvas.height = Math.max(1, Math.round(height * scale))
          const ctx = canvas.getContext('2d')
          if (!ctx) return src
          ctx.fillStyle = '#fff'
          ctx.fillRect(0, 0, canvas.width, canvas.height)
          ctx.drawImage(img, 0, 0, canvas.width, canvas.height)
          return canvas.toDataURL('image/jpeg', 0.9)
        })
      },
      // 任意角度旋转：画布按外接矩形扩大并限制长边，白底避免黑角影响 OCR
      rotateBase64(img, deg) {
        const width = img.naturalWidth || img.width
        const height = img.naturalHeight || img.height
        if (!width || !height) return ''
        const rad = deg * Math.PI / 180
        const cos = Math.abs(Math.cos(rad))
        const sin = Math.abs(Math.sin(rad))
        const boundWidth = width * cos + height * sin
        const boundHeight = width * sin + height * cos
        const scale = Math.min(1, AGG_MAX_OCR_EDGE / Math.max(boundWidth, boundHeight))
        const canvas = document.createElement('canvas')
        canvas.width = Math.max(1, Math.round(boundWidth * scale))
        canvas.height = Math.max(1, Math.round(boundHeight * scale))
        const ctx = canvas.getContext('2d')
        if (!ctx) return ''
        ctx.fillStyle = '#fff'
        ctx.fillRect(0, 0, canvas.width, canvas.height)
        ctx.translate(canvas.width / 2, canvas.height / 2)
        ctx.rotate(rad)
        ctx.drawImage(img, -width * scale / 2, -height * scale / 2, width * scale, height * scale)
        return canvas.toDataURL('image/jpeg', 0.9)
      },
      // 旋转后的图片同样要上传，识别结果页保存的是最新图片地址
      uploadBase64(base64) {
        const parts = String(base64 || '').split(',')
        const mime = (parts[0].match(/:(.*?);/) || [])[1] || 'image/jpeg'
        const binary = window.atob(parts[1] || '')
        const bytes = new Uint8Array(binary.length)
        for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i)
        const formData = new FormData()
        formData.append('file', new Blob([bytes], { type: mime }), 'product.jpg')
        formData.append('biz', 'material')
        return uploadHttp.post('/systemConfig/upload', formData).then(res => {
          return res && res.code === 200 && res.data ? res.data : ''
        })
      },
      fileToBase64(file) {
        return new Promise((resolve, reject) => {
          const reader = new FileReader()
          reader.onload = e => resolve(e.target.result)
          reader.onerror = reject
          reader.readAsDataURL(file)
        })
      },
      /** 保存时价格未填全：选中第一个未填 SKU 并滚动到价格区 */
      focusMergedPriceRow(row) {
        if (row) this.sheetActiveRows = [row]
        this.$nextTick(() => {
          let el = document.querySelector('.agg-price-sheet')
          if (el && typeof el.scrollIntoView === 'function') {
            el.scrollIntoView({ block: 'start', behavior: 'smooth' })
          }
        })
      },
      /** 底栏「保存」：把识别结果写入规格并生成 SKU，校验必填项与价格后直接保存商品 */
      saveSpecAggregate() {
        if (this.confirmLoading || this.aggSaving) return
        // 类别兜底：AI 添加页已选类别，这里确保表单字段有值，避免误报「类别未设置」
        const presetCategoryId = this.resolveAggCategoryId()
        if (presetCategoryId && !this.form.getFieldValue('categoryId')) {
          this.model.categoryId = presetCategoryId
          this.form.setFieldsValue({ categoryId: presetCategoryId })
        }
        if (this.specAggregateLoading) {
          this.showAggSaveHint('识别结果加载中，请稍候…', false)
          return
        }
        // 每次保存都按最新编辑结果同步一次，避免识别结果页改完后仍校验旧数据；
        // 已在价格弹层填过的价格按 SKU 快照恢复，不被重建的 SKU 行覆盖
        let priceSnapshot = {}
        ;(this.meTable.dataSource || []).forEach(row => {
          if (row && row.sku) priceSnapshot[row.sku] = this.pickRowPriceFields(row)
        })
        this.applySpecAggregate().then(ok => {
          if (!ok) {
            this.showAggSaveHint('识别结果为空，请重新识别', true)
            return
          }
          this.aggSpecApplied = true
          this.restoreRowPriceFields(priceSnapshot)
          this.validateFields({ skipSave: true }).then(passed => {
            if (!passed) {
              this.focusAggregateRequiredField()
              return
            }
            this.aggFieldErrors = {}
            this.showAggSaveHint('', false)
            // 合并页：进货价、零售价为必填，未填全时定位到价格区，不进入保存
            let rows = this.meTable.dataSource || []
            let missing = rows.filter(row => !this.isSheetPriceFilled(row))
            if (missing.length) {
              this.focusMergedPriceRow(missing[0])
              this.showAggSaveHint('进货价、零售价为必填：还有 ' + missing.length + ' 个 SKU 未填写', true)
              return
            }
            this.openingStockAfterSave = true
            this.aggExitAfterSave = false
            this.$nextTick(() => this.persistSpecAggregate())
          })
        })
      },
      /** 从商品卡片「编辑」直接进入价格页：等该商品的 SKU 行加载完成后再打开 */
      openPriceSheetForEdit() {
        let tries = 0
        const open = () => {
          if (this.action !== 'edit') return
          // 等待 SKU 行加载；超时也打开，避免直接编辑模式停留在空白页
          if (!(this.meTable.dataSource || []).length && tries++ < 40) {
            setTimeout(open, 100)
            return
          }
          this.loadAllCategorySpecSuggestions()
          this.initSheetSkuSelection()
          this.priceSheetVisible = true
          this.$emit('price-sheet-open')
        }
        this.$nextTick(open)
      },
      closePriceSheet() {
        // 直接编辑模式没有编辑表单可回退，关闭价格页即离开编辑页返回商品列表
        if (this.directPriceEdit) {
          this.confirmIfDirty(() => this.close())
          return
        }
        this.priceSheetVisible = false
      },
      /** 价格弹层「保存」：进货价、零售价必填，未填时提示并定位到第一个未填 SKU */
      confirmPriceSheet() {
        if (this.confirmLoading || this.aggSaving) return
        let rows = this.meTable.dataSource || []
        let missing = rows.filter(row => !this.isSheetPriceFilled(row))
        if (missing.length) {
          // 未 100% 填写：弹出「填写未完成」，返回留在填写页，退出关闭填写页
          if (this.sheetActiveRows.indexOf(missing[0]) === -1) {
            this.sheetActiveRows = [missing[0]]
          }
          let names = missing.slice(0, 2).map(row => this.shortSkuText(row)).join('、')
          this.$confirm({
            title: '填写未完成',
            content: '进货价、零售价为必填：' + names + (missing.length > 2 ? ' 等' : '') + ' 共 ' + missing.length + ' 个 SKU 未填写，是否退出填写页面？',
            okText: '退出',
            cancelText: '返回',
            // 价格弹层 zIndex 为 1160，确认框须高于弹层否则会被遮挡（表现为点保存没反应）
            zIndex: 1200,
            onOk: () => {
              // 手机端 AI 添加：选择退出时先保存商品与 SKU，再清空识别数据返回 AI 添加页
              if (this.isInlineMobile) {
                this.aggExitAfterSave = true
                this.openingStockAfterSave = false
                this.priceSheetVisible = false
                this.$nextTick(() => this.persistSpecAggregate())
                return
              }
              this.closePriceSheet()
            }
          })
          return
        }
        // 先收起价格填写页并保存商品数据，保存成功后再弹出期初库存设置
        if (!this.directPriceEdit) this.priceSheetVisible = false
        this.openingStockAfterSave = true
        this.aggExitAfterSave = false
        this.$nextTick(() => this.persistSpecAggregate())
      },
      persistSpecAggregate() {
        if (this.confirmLoading || this.aggSaving) return
        this.showAggSaveHint('正在保存，请稍候…', false)
        this.aggSaving = true
        this.syncSheetSkuRows()
        this.$nextTick(() => {
          this.validateFields().then(passed => {
            if (passed) {
              this.aggFieldErrors = {}
              return
            }
            // 校验未通过时收起价格弹层，在识别结果页定位并聚焦缺失的必填项
            this.aggSaving = false
            this.openingStockAfterSave = false
            this.aggExitAfterSave = false
            // 直接编辑模式没有编辑表单可回退，保持在价格页，仅提示
            if (this.directPriceEdit) return
            this.priceSheetVisible = false
            this.focusAggregateRequiredField()
          })
        })
      },
      /** 价格弹层基础信息编辑：写回 model 与主表单，保存时一并提交 */
      onSheetBaseInput(field, value) {
        this.$set(this.model, field, value)
        if (this.form && this.form.setFieldsValue) {
          const patch = {}
          patch[field] = value
          this.form.setFieldsValue(patch)
        }
        if (field === 'name') this.handleNameChange()
      },
      onSheetBaseNumber(field, value) {
        this.$set(this.model, field, value)
        if (this.form && this.form.setFieldsValue) {
          const patch = {}
          patch[field] = value
          this.form.setFieldsValue(patch)
        }
      },
      /** 基础信息只读字段展示值：类别显示名称，序列号显示是/否 */
      sheetBaseDisplay(field) {
        if (field === 'categoryId') {
          const node = this.categoryTree && this.model.categoryId ? this.findNodeById(this.categoryTree, this.model.categoryId) : null
          return node ? node.title : (this.model.categoryId || '')
        }
        if (field === 'enableSerialNumber') return Number(this.model.enableSerialNumber) === 1 ? '是' : '否'
        return this.model[field]
      },
      // 价格弹层已设置规格商品：打开时默认选中第一个 SKU
      initSheetSkuSelection() {
        this.sheetCommonOff = {}
        this.sheetBatchRows = []
        let rows = this.meTable.dataSource || []
        this.sheetActiveRows = rows.length ? [rows[0]] : []
        this.refreshPriceFillStat()
      },
      /** 统计价格填写进度：进货价与零售价都填写才算完成 */
      computePriceFillStat() {
        let rows = this.meTable.dataSource || []
        let filled = 0
        for (let i = 0; i < rows.length; i++) {
          if (rows[i] && this.isSheetPriceFilled(rows[i])) filled++
        }
        let total = rows.length
        return {
          filled: filled,
          total: total,
          percent: total ? Math.round(filled / total * 100) : 0
        }
      },
      /** 重新统计价格填写进度（打开价格页、点击批量设置时调用） */
      refreshPriceFillStat() {
        this.priceFillSnapshot = this.computePriceFillStat()
      },
      /** 常用规格值默认关闭，仅显式开启后展示卡片 */
      isSheetCommonOff(mIndex) {
        return this.sheetCommonOff[mIndex] !== false
      },
      /** 常用规格值开关：关闭后隐藏卡片内容，仅本次弹层内生效 */
      toggleSheetCommon(mIndex, checked) {
        this.$set(this.sheetCommonOff, mIndex, !checked)
      },
      /** 价格设置页数字输入：价格允许两位小数，库存/库存预警只允许整数 */
      onSheetPriceInput(field, event) {
        const target = event && event.target
        const raw = target ? String(target.value || '') : ''
        let value
        if (field === 'stock' || field === 'lowSafeStock' || field === 'highSafeStock') {
          value = raw.replace(/\D/g, '')
        } else {
          value = raw.replace(/[^\d.]/g, '')
          const dot = value.indexOf('.')
          if (dot !== -1) {
            value = value.slice(0, dot + 1) + value.slice(dot + 1).replace(/\./g, '')
            value = value.slice(0, dot + 3)
          }
        }
        if (target && target.value !== value) target.value = value
        this.setSheetPriceField(field, value)
      },
      /** 价格字段写入所有选中组合的 SKU 行 */
      setSheetPriceField(field, value) {
        let rows = this.sheetSelectedRows
        if (!rows.length) return
        rows.forEach(row => this.$set(row, field, value))
        this.syncSheetSkuRows()
      },
      /** 已填写组合展示：每个规格值只显示 / 前首段 */
      shortSkuText(row) {
        if (!row) return ''
        let parts = []
        this.specModules.forEach((module, mIndex) => {
          let text = row['skuField' + (mIndex + 1)]
          if (text) parts.push(String(text).split('/')[0])
        })
        return parts.length ? parts.join('/') : (row.sku || '默认规格')
      },
      /** 点选已设置规格商品卡片：选中加入，再点取消 */
      toggleSheetSkuRow(row) {
        if (!row) return
        let next = this.sheetActiveRows.slice()
        let index = next.indexOf(row)
        if (index === -1) {
          next.push(row)
        } else {
          next.splice(index, 1)
          this.sheetBatchRows = this.sheetBatchRows.filter(item => item !== row)
        }
        this.sheetActiveRows = next
      },
      /** 进货价、零售价是否都已填写（0 视为已填） */
      isSheetPriceFilled(row) {
        if (!row) return false
        let filled = value => value !== undefined && value !== null && String(value).trim() !== ''
        return filled(row.purchaseDecimal) && filled(row.commodityDecimal)
      },
      /** 批量设置：把价格填写框内容写入全部选中 SKU，并给这些卡片加浅红标记 */
      batchSetSheetPrices() {
        let rows = this.sheetSelectedRows
        if (!rows.length) {
          this.$message.warning('请先选择商品卡片')
          return
        }
        let source = rows[0]
        let fields = ['purchaseDecimal', 'commodityDecimal', 'marketPrice', 'lowDecimal', 'stock', 'lowSafeStock', 'highSafeStock', 'supplierId']
        let hasValue = false
        for (let i = 0; i < fields.length; i++) {
          let value = source[fields[i]]
          if (value === undefined || value === null || value === '') continue
          hasValue = true
          rows.forEach(row => this.$set(row, fields[i], value))
        }
        if (!hasValue) {
          this.$message.warning('请先在价格填写框填写内容')
          return
        }
        this.sheetBatchRows = rows.slice()
        // 批量写入完成后解除选中，卡片保留浅红标记，进度条按新填写情况刷新
        this.sheetActiveRows = []
        this.syncSheetSkuRows()
        // 批量设置后按最新填写情况刷新进度条
        this.refreshPriceFillStat()
        this.$message.success('已批量设置 ' + rows.length + ' 个 SKU')
      },
      /** 打开期初库存弹层：门店/仓库/录入人/日期按登录信息与现有主数据带入 */
      openOpeningStockForSave() {
        let rows = this.meTable.dataSource || []
        if (!rows.length) {
          this.$message.warning('暂无 SKU，请先设置规格')
          return
        }
        let userInfo = this.$store.getters.userInfo || {}
        let now = new Date()
        let pad = n => (n < 10 ? '0' + n : '' + n)
        // 优先沿用识别页/填写页已写入的门店、仓库
        let rowStore = ''
        let rowDepotId
        for (let i = 0; i < rows.length; i++) {
          if (!rowStore && rows[i].store) rowStore = rows[i].store
          if (!rowDepotId && rows[i].depotId) rowDepotId = rows[i].depotId
        }
        this.openingStockForm = {
          store: rowStore || (this.storeOptions.length ? this.storeOptions[0].value : ''),
          depotId: rowDepotId || (this.depotOptions.length ? this.depotOptions[0].value : undefined),
          entryUser: userInfo.realname || userInfo.username || '',
          dateText: now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate()) + ' ' + pad(now.getHours()) + ':' + pad(now.getMinutes())
        }
        this.openingStockItems = rows.map(row => ({
          row: row,
          spec: this.shortSkuText(row),
          unit: row.commodityUnit || row.unit || '件',
          qty: row.stock === undefined || row.stock === null ? '' : String(row.stock)
        }))
        this.openingStockVisible = true
      },
      /** 期初库存数量：只允许整数 */
      onOpeningStockQtyInput(item, event) {
        let target = event && event.target
        let value = target ? String(target.value || '').replace(/\D/g, '') : ''
        item.qty = value
        if (target && target.value !== value) target.value = value
      },
      /** 确定：写入期初库存后按更新接口保存，成功后展示标签打印预览 */
      confirmOpeningStock() {
        if (!this.openingStockForm.depotId) {
          this.$message.warning('请选择仓库')
          return
        }
        let filled = this.openingStockItems.filter(item => item.qty !== '' && Number(item.qty) > 0)
        if (!filled.length) {
          this.$message.warning('请至少填写一个规格的数量')
          return
        }
        // 商品数据已在弹层前保存；未定位到商品 id 时无法再更新库存，避免重复新增
        if (!this.model.id) {
          this.$message.warning('未定位到刚保存的商品，请重新打开编辑后再设置期初库存')
          this.openingStockVisible = false
          this.close()
          return
        }
        filled.forEach(item => {
          this.$set(item.row, 'stock', item.qty)
          // 期初库存按仓库写入，保存时后端按 SKU 行上的仓库落库存
          this.$set(item.row, 'depotId', this.openingStockForm.depotId)
          this.$set(item.row, 'store', this.openingStockForm.store)
        })
        this.syncSheetSkuRows()
        this.openingStockPreviewItems = filled.map(item => ({
          skuRow: item.row,
          qty: Number(item.qty),
          spec: item.spec,
          unit: item.unit
        }))
        this.openingStockVisible = false
        // 确定后立即弹出标签打印预览，保存继续执行，关闭预览即退出商品弹层
        this.openingStockPreviewVisible = true
        this.openingStockPreviewPending = true
        this.persistSpecAggregate()
      },
      /** 取消期初库存：商品数据已保存，不设置期初库存，直接关闭页面 */
      cancelOpeningStock() {
        this.openingStockVisible = false
        this.openingStockItems = []
        this.openingStockPreviewItems = []
        this.openingStockPreviewVisible = false
        this.openingStockPreviewPending = false
        this.close()
      },
      /** 关闭标签预览：若是保存后弹出的预览，一并关闭商品弹层 */
      closeOpeningStockPreview() {
        this.openingStockPreviewVisible = false
        if (this.openingStockPreviewPending) {
          this.openingStockPreviewPending = false
          this.openingStockPreviewItems = []
          this.close()
        }
      },
      /** SKU 行价格类字段快照，用于重新同步规格后恢复已填写内容 */
      pickRowPriceFields(row) {
        let snapshot = {}
        ;['purchaseDecimal', 'commodityDecimal', 'wholesaleDecimal', 'marketPrice', 'lowDecimal', 'lowSafeStock', 'highSafeStock', 'supplierId', 'barCode', 'skuCode'].forEach(field => {
          if (row[field] !== undefined) snapshot[field] = row[field]
        })
        return snapshot
      },
      restoreRowPriceFields(snapshot) {
        if (!snapshot || !Object.keys(snapshot).length) return
        ;(this.meTable.dataSource || []).forEach(row => {
          let saved = row && row.sku ? snapshot[row.sku] : null
          if (!saved) return
          Object.keys(saved).forEach(field => {
            if (saved[field] !== undefined && saved[field] !== '') {
              this.$set(row, field, saved[field])
            }
          })
        })
        this.meTable.dataSource = (this.meTable.dataSource || []).slice()
      },
      /** 价格/库存/仓库都直接写在当前组合的 SKU 行上，保存前推给表格 */
      syncSheetSkuRows() {
        this.meTable.dataSource = (this.meTable.dataSource || []).slice()
      },
      /** 价格弹层规格设置：改写规格值，SKU 行原地跟随组合文本以保留已填价格 */
      onSheetSpecValueInput(mIndex, vIndex, childName, value) {
        let module = this.specModules[mIndex]
        let item = module && module.values && module.values[vIndex]
        if (!item) return
        let oldText = item.text || ''
        if (childName) {
          if (!item.subValues) this.$set(item, 'subValues', {})
          this.$set(item.subValues, childName, value)
          let parts = (module.childNames || []).map(name => ((item.subValues[name] || '') + '').trim())
          item.text = parts.every(Boolean) ? parts.join('/') : ''
        } else {
          item.text = value
        }
        this.renameSkuRowsSpecText(mIndex, oldText, item.text)
      },
      /** 规格值文本改写时同步 SKU 行的组合文本，已填价格按新组合继续匹配 */
      renameSkuRowsSpecText(mIndex, oldText, newText) {
        if (!oldText || oldText === newText) return
        let field = 'skuField' + (mIndex + 1)
        let rows = this.meTable.dataSource || []
        rows.forEach(row => {
          if (row[field] !== oldText) return
          row[field] = newText
          let parts = []
          for (let i = 0; i < this.specModules.length; i++) {
            let text = row['skuField' + (i + 1)]
            if (text) parts.push(text)
          }
          row.sku = parts.join('/')
        })
      },
      // 规格图片文件框统一挂在 body：AI 添加页表单在隐藏宿主内，移动端会吞掉文件选择事件
      createSpecImageInput() {
        if (this._specImageInput) return this._specImageInput
        const input = document.createElement('input')
        input.type = 'file'
        input.accept = 'image/*'
        input.style.position = 'fixed'
        input.style.left = '-9999px'
        input.style.top = '0'
        input.style.width = '1px'
        input.style.height = '1px'
        input.style.opacity = '0'
        input.setAttribute('aria-hidden', 'true')
        input.addEventListener('change', this.onAggSpecImageChange)
        document.body.appendChild(input)
        this._specImageInput = input
        return input
      },
      destroySpecImageInput() {
        const input = this._specImageInput
        if (!input) return
        input.removeEventListener('change', this.onAggSpecImageChange)
        if (input.parentNode) input.parentNode.removeChild(input)
        this._specImageInput = null
      },
      /** 价格弹层规格设置：为规格值添加图片 */
      openSheetSpecImage(mIndex, vIndex) {
        this.pendingSheetSpecImage = { mIndex: mIndex, vIndex: vIndex }
        this.pendingAggImageDim = null
        // 必须同步触发 click，iOS 在异步回调里会判定为非用户手势
        this.createSpecImageInput().click()
      },
      openSpecImageExtract(mIndex, vIndex) {
        // 规格值添加图片：打开相册选择，选图后进入裁剪框
        this.pendingSheetSpecImage = { mIndex: mIndex, vIndex: vIndex }
        this.pendingAggImageDim = null
        this.createSpecImageInput().click()
      },
      /** 选图后先打开裁剪框，确认裁剪后再上传回填 */
      onAggSpecImageChange(e, dimArg) {
        const input = e && e.target
        const file = (input && input.files && input.files[0]) || null
        // 允许重复选择同一张图，并让系统文件会话尽快结束
        if (input) input.value = ''
        const dim = dimArg || this.pendingAggImageDim
        const sheetTarget = dimArg ? null : this.pendingSheetSpecImage
        this.pendingAggImageDim = null
        this.pendingSheetSpecImage = null
        if (!file) {
          this.$message.warning('未选择到图片，请重试')
          return
        }
        if (!dim && !sheetTarget) return
        this.specCropTarget = sheetTarget ? { sheetTarget: sheetTarget } : { dim: dim }
        this.specCropFile = file
        this.specCropVisible = true
      },
      onSpecCropConfirm(file) {
        const target = this.specCropTarget
        this.specCropVisible = false
        this.specCropFile = null
        this.specCropTarget = null
        if (!file || !target) return
        this.uploadSpecImage(file, target)
      },
      onSpecCropCancel() {
        this.specCropVisible = false
        this.specCropFile = null
        this.specCropTarget = null
      },
      onSpecCropError() {
        this.specCropVisible = false
        this.specCropFile = null
        this.specCropTarget = null
        this.$message.error('图片裁剪失败，请重试')
      },
      /** 上传规格图片并回填 */
      uploadSpecImage(file, target) {
        const dim = target.dim
        const sheetTarget = target.sheetTarget
        // 上传前统一压缩到 500KB 以下
        compressImageFile(file).then(compressed => {
          const formData = new FormData()
          formData.append('file', compressed)
          formData.append('biz', 'material')
          return uploadHttp.post('/systemConfig/upload', formData)
        }).then(res => {
          if (!(res && res.code === 200 && res.data)) {
            this.$message.error('图片上传失败，请重试')
            return
          }
          if (sheetTarget) {
            const module = this.specModules[sheetTarget.mIndex]
            const value = module && module.values && module.values[sheetTarget.vIndex]
            if (!value) return
            // 图片回填只刷新行图片，不触发 SKU 组合重建
            this.specImageSyncing = true
            this.$set(value, 'image', res.data)
            this.updateRowImagesBySpec()
            this.$nextTick(() => { this.specImageSyncing = false })
            this.$message.success('图片已添加')
            return
          }
          this.$set(dim, 'image', res.data)
          // 规格值图片同步到 SKU 行图片
          this.syncAggregateSpecsToModules()
          this.$message.success('图片已添加')
        }).catch(() => {
          this.$message.error('图片上传失败，请重试')
        })
      },
      handleSpecImageOcrClose(payload) {
        this.specImageOcrVisible = false
        if (this.pendingSpecImage) {
          let pending = this.pendingSpecImage
          let imagePath = typeof payload === 'string' ? payload : ((payload && payload.imagePath) || '')
          let rawText = (payload && typeof payload === 'object') ? (payload.rawText || '') : ''
          let path = imagePath || pending.path
          let module = this.specModules[pending.mIndex]
          let value = module && module.values && module.values[pending.vIndex]
          if (value) {
            if (path) {
              this.$set(value, 'image', path)
              this.updateRowImagesBySpec()
            }
            if (rawText) {
              this.applyRecognizedSpecValue(module, value, rawText, pending.mIndex, pending.vIndex)
            }
          }
        }
        this.pendingSpecImage = null
        this.specImageOcrFile = null
      },
      /** 把图片识别出的文字按类别配置的规格值归一化后回填 */
      applyRecognizedSpecValue(module, value, rawText, mIndex, vIndex) {
        let categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        let attributeId = ''
        // 标准写法来源：类别配置值 + 已保存的规格值建议
        let standards = []
        module.values.forEach(v => {
          let text = (v.text || v.label || '').trim()
          if (text) standards.push(text)
        })
        this.getSpecValueSuggestions(mIndex).forEach(s => {
          if (s && s.valueText) standards.push(s.valueText)
        })
        let that = this
        let key = mIndex + '_' + vIndex
        that.$set(that.specOcrRawMap, key, rawText)
        postAction('/spec/sample/judge', {
          text: rawText,
          categoryId: categoryId || null,
          attributeId: attributeId || null,
          standards: standards
        }).then(res => {
          if (!res || res.code !== 200) {
            that.$message.warning('规格值识别失败，已保留原文供手动修改')
            return
          }
          let status = res.status || 'CUSTOM'
          let finalValue = res.value || rawText
          if (status === 'SUGGEST') {
            let candidates = (res.candidates || []).join(' / ')
            that.$message.warning('识别为「' + rawText + '」，可能是：' + candidates + '，请确认')
          } else if (status === 'NEAR') {
            that.$message.info('已按标准值归一：' + rawText + ' → ' + finalValue)
          }
          that.recordSpecJudgement(module, rawText, finalValue, status, res)
          if (module.childNames && module.childNames.length) {
            let parts = finalValue.split('/')
            module.childNames.forEach((name, index) => {
              that.$set(value.subValues, name, parts[index] || finalValue)
            })
          } else {
            that.$set(value, 'text', finalValue)
          }
          that.onSpecChange()
        }).catch(() => {
          that.$message.warning('规格值识别失败，请手动填写')
        })
      },
      /** 记录判定结果，随商品属性一起保存，供后续统计与调参 */
      recordSpecJudgement(module, rawText, finalValue, status, res) {
        if (!module) return
        let mIndex = this.specModules.indexOf(module)
        if (mIndex < 0) return
        if (!Array.isArray(this.specJudgements)) this.$set(this, 'specJudgements', [])
        let list = this.specJudgements.filter(item => !(item.module === mIndex && item.rawText === rawText))
        list.push({
          module: mIndex,
          rawText: rawText,
          value: finalValue,
          status: status,
          score: (res && res.score) || 0,
          matchType: (res && res.matchType) || 'none',
          sampleId: (res && res.sampleId) || null
        })
        this.specJudgements = list
      },
      /** 保存成功后把「识别原文 -> 最终值」沉淀为学习样本 */
      learnRecognizedSpecValues() {
        let items = []
        let categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        let that = this
        Object.keys(this.specOcrRawMap).forEach(key => {
          let rawText = this.specOcrRawMap[key]
          // 子规格样本按「规格名 + 子项」隔离，如 被套 的样本不会被 床单 命中
          let childParts = key.split('_child_')
          let childName = childParts.length > 1 ? childParts.slice(1).join('_child_') : ''
          let parts = childParts[0].split('_')
          let module = this.specModules[parseInt(parts[0])]
          let value = module && module.values && module.values[parseInt(parts[1])]
          if (!module || !value || !rawText) return
          let attributeId = null
          if (childName) {
            let childValue = ((value.subValues && value.subValues[childName]) || '').trim()
            if (!childValue) return
            items.push({
              rawText: rawText,
              correctedValue: childValue,
              attributeId: attributeId,
              childName: childName
            })
            return
          }
          let finalValue = (value.text || '').trim()
          if (!finalValue && module.childNames && module.childNames.length) {
            finalValue = module.childNames.map(name => value.subValues && value.subValues[name] || '').join('/')
          }
          if (!finalValue) return
          items.push({
            rawText: rawText,
            correctedValue: finalValue,
            attributeId: attributeId
          })
        })
        this.specOcrRawMap = {}
        if (!items.length) return Promise.resolve({ count: 0, failed: [] })
        return postAction('/spec/sample/learnBatch', {
          items: items,
          categoryId: categoryId || null,
          materialId: this.model.id || null
        }).then(res => {
          let data = (res && res.data) ? res.data : (res || {})
          return { count: data.count || 0, failed: data.failed || [] }
        }).catch(() => ({ count: 0, failed: [{ message: '学习请求失败' }] }))
      },
      /** 保存成功后把基础属性的「识别原文 -> 最终值」沉淀为学习样本 */
      learnRecognizedBaseProps() {
        let rawMap = this.baseOcrRawMap || {}
        let autoMap = this.baseAutoFillMap || {}
        let commonProps = (this.specAggregateResult && this.specAggregateResult.commonProps) || {}
        let items = []
        let categoryId = this.form.getFieldValue('categoryId') || this.model.categoryId
        Object.keys(rawMap).forEach(field => {
          let rawText = (rawMap[field] || '').trim()
          let finalValue = commonProps[field]
          if (finalValue === undefined || finalValue === null) {
            finalValue = this.form.getFieldValue(field)
          }
          if (!rawText || finalValue === undefined || finalValue === null) return
          finalValue = String(finalValue).trim()
          // 清空的项视为放弃识别，不参与学习统计
          if (!finalValue) return
          let autoValue = autoMap[field] === undefined || autoMap[field] === null ? '' : String(autoMap[field]).trim()
          items.push({
            rawText: rawText,
            finalValue: finalValue,
            autoValue: autoValue,
            // 手动修改过才是纠错；未修改则为一次确认
            modified: !!this.aggManuallyEditedFields[field],
            attributeId: this.baseFieldSampleId(field)
          })
        })
        this.baseOcrRawMap = {}
        this.baseAutoFillMap = {}
        if (!items.length) return Promise.resolve({ count: 0, failed: [] })
        return postAction('/spec/sample/learnBatch', {
          items: items,
          categoryId: categoryId || null,
          materialId: this.model.id || null
        }).then(res => {
          let data = (res && res.data) ? res.data : (res || {})
          return { count: data.count || 0, failed: data.failed || [] }
        }).catch(() => ({ count: 0, failed: [{ message: '学习请求失败' }] }))
      },
      onSpecChange() {
        this.updateSkuColumns()
        // 使用 $nextTick 确保 columns 更新导致的重新渲染完成后再生成 SKU
        this.$nextTick(() => {
          this.autoSkuList()
          // 合并页：SKU 行重建后按组合文本恢复价格卡片的选中状态
          if (this.specAggregateVisible) this.remapSheetSelection()
        })
      },
      // 规格名已移除，不再按属性字典拉取常用値建议
      getSpecSuggestionCacheKey() {
        return ''
      },
      loadSpecValueSuggestions() {
      },
      loadAllCategorySpecSuggestions() {
        for (let i = 0; i < this.specModules.length; i++) this.loadSpecValueSuggestions(i)
      },
      getSpecValueSuggestions(mIndex) {
        let key = this.getSpecSuggestionCacheKey(mIndex)
        return key ? (this.specValueSuggestionCache[key] || []) : []
      },
      addSuggestedSpecValue(mIndex, suggestion) {
        let module = this.specModules[mIndex]
        if (!module || !suggestion || !suggestion.valueText) return
        if (module.values.some(value => value.text === suggestion.valueText)) {
          this.$message.info('该规格值已添加')
          return
        }
        let value = { text: suggestion.valueText, image: '', subValues: {} }
        if (suggestion.valueDetail) {
          try { value.subValues = JSON.parse(suggestion.valueDetail) || {} } catch (e) { value.subValues = {} }
        } else if (module.childNames && module.childNames.length) {
          let parts = suggestion.valueText.split('/')
          module.childNames.forEach((name, index) => { value.subValues[name] = parts[index] || '' })
        }
        let blankValue = module.values.find(item => !item.text)
        if (blankValue) Object.assign(blankValue, value)
        else module.values.push(value)
        this.onSpecChange()
      },
      removeSpecValueSuggestion(mIndex, suggestion) {
        if (!suggestion || !suggestion.id) return
        const key = this.getSpecSuggestionCacheKey(mIndex)
        deleteMaterialCategorySpecValue({ id: suggestion.id }).then(res => {
          if (res && res.code === 200) {
            const current = this.specValueSuggestionCache[key] || []
            const canonical = this.normalizeSpecValueKey(suggestion.valueText)
            this.$set(this.specValueSuggestionCache, key, current.filter(item =>
              this.normalizeSpecValueKey(item.valueText) !== canonical
            ))
            this.$message.success('已删除常用规格值卡片')
          } else {
            this.$message.error((res && (res.msg || res.message)) || '删除卡片失败')
          }
        }).catch(() => {
          this.$message.error('删除卡片失败，请稍后重试')
        })
      },
      normalizeSpecValueKey(value) {
        const text = String(value || '').normalize('NFKC').trim()
        const compact = text.replace(/\s+/g, '')
        const numericParts = compact.split(/[xX×*]/)
        if (!numericParts.length || numericParts.some(part => !/^\d+(?:\.\d+)?$/.test(part))) return text
        return numericParts.map(part => {
          const pieces = part.split('.')
          const integer = pieces[0].replace(/^0+(?=\d)/, '') || '0'
          const fraction = (pieces[1] || '').replace(/0+$/, '')
          return fraction ? integer + '.' + fraction : integer
        }).join('x')
      },
      baseFieldSampleId(field) {
        const ids = {
          name: -101, brand: -102, unit: -103, mfrs: -104, fabric: -105,
          safetyCategory: -106, executiveStandard: -107, grade: -108, inspection: -109,
          filler: -110, weight: -111, color: -112, standard: -113, model: -114,
          otherField1: -115, otherField2: -116, otherField3: -117, otherField4: -118,
          otherField5: -119, otherField6: -120, otherField7: -121
        }
        return ids[field] || -1
      },
      // 笛卡尔积工具方法
      cartesianProduct(arrays) {
        if (!arrays || arrays.length === 0) return [[]]
        let result = [[]]
        for (let i = 0; i < arrays.length; i++) {
          let current = arrays[i]
          let temp = []
          for (let j = 0; j < result.length; j++) {
            for (let k = 0; k < current.length; k++) {
              temp.push(result[j].concat([current[k]]))
            }
          }
          result = temp
        }
        return result
      },
      // 按启用图片的规格值更新组合行图片，优先采用靠前规格的图片
      updateRowImagesBySpec() {
        let rows = this.meTable.dataSource
        for (let i = 0; i < rows.length; i++) {
          for (let m = 0; m < this.specModules.length; m++) {
            let module = this.specModules[m]
            if (!module.enableImage) continue
            let rowValue = rows[i]['skuField' + (m + 1)]
            let matched = module.values.find(function(v) { return v.text === rowValue && v.image })
            if (matched) {
              rows[i].image = matched.image
              break
            }
          }
        }
        this.meTable.dataSource = [...rows]
      },
      // 根据规格模块动态添加/移除表格列：列名与规格输入框的规格名称一一绑定
      updateSkuColumns() {
        // 固定列的宽度权重，用于按规格列数量等比例压缩
        const fixedWeights = {
          purchaseDecimal: 15, commodityDecimal: 15, marketPrice: 15,
          stock: 15, lowSafeStock: 12, highSafeStock: 12, depotId: 20, store: 20
        }
        const specCount = this.specModules.length
        // 每个规格列占 10%，剩余宽度按权重分给固定列（固定列至少保留 60%，超出则横向滚动）
        const fixedTotal = Math.max(100 - 10 * specCount, 60)
        let cols = this.meTable.columns.filter(function(col) {
          return col.key.indexOf('skuField') !== 0
        })
        let weightSum = 0
        cols.forEach(function(col) {
          weightSum += (fixedWeights[col.key] || 0)
        })
        // 固定列宽度按权重重新分配，保证表头与数据列总宽度一致
        cols = cols.map(function(col) {
          let weight = fixedWeights[col.key]
          if (!weight || !weightSum) return col
          return Object.assign({}, col, { width: (fixedTotal * weight / weightSum).toFixed(2) + '%' })
        })
        let newSkuCols = []
        for (let i = 0; i < this.specModules.length; i++) {
          let module = this.specModules[i]
          // 只要存在规格输入框就生成对应列，列内容由规格值回填
          newSkuCols.push({
            title: (module.childNames && module.childNames.length) ? module.childNames.join('/') : ('规格' + (i + 1)),
            key: 'skuField' + (i + 1),
            width: '10%',
            type: FormTypes.input,
            defaultValue: '',
            placeholder: '请输入${title}',
            readonly: true
          })
        }
        // 仅在规格结构（数量/名称）或列宽变化时重建列，避免输入规格值过程中反复重置表格
        let signature = newSkuCols.map(function(col) { return col.key + ':' + col.title }).join('|')
          + '#' + cols.map(function(col) { return col.key + ':' + col.width }).join('|')
        if (this.skuColumnSignature === signature) return
        this.skuColumnSignature = signature
        // 规格列在最前，其后为固定列，表头与数据列使用同一份列定义
        this.meTable.columns = newSkuCols.concat(cols)
      },
      // 按表格规格列内容重建规格值数组（规格列 key 为 skuField1..N）
      // fallbackRow：表格采集值缺失时（列被隐藏/未采集）从 dataSource 的原始 specValues 回退，避免丢属性
      buildSpecValuesFromRow(row, fallbackRow) {
        let arr = []
        let fallbackSpecs = this.parseSpecValuesJson(fallbackRow && fallbackRow.specValues)
        for (let i = 0; i < this.specModules.length; i++) {
          let module = this.specModules[i]
          let specKey = this.specModuleKey(module, i)
          // 回退数据按规格标识/名称匹配，不按数组下标
          let fallback = fallbackSpecs.find(function(s) {
            return String(s.specKey || s.specName || '') === String(specKey)
          }) || null
          let text = row['skuField' + (i + 1)]
          if (!text && fallback) {
            text = fallback.valueText || ''
          }
          if (!text) continue
          let matched = null
          for (let j = 0; j < (module.values || []).length; j++) {
            if (module.values[j].text === text) { matched = module.values[j]; break }
          }
          arr.push({
            specKey: specKey,
            specName: module.name || specKey,
            valueText: text,
            valueCode: (matched && matched.valueCode) || (fallback && fallback.valueCode) || '',
            // 同一规格值在本商品内共用一张图：图片随规格值写入，不随 SKU 行变化
            image: (module.enableImage && ((matched && matched.image) || (fallback && fallback.image))) || '',
            childNames: (module.childNames && module.childNames.length
              ? module.childNames
              : ((fallback && fallback.childNames) || [])).slice(),
            subValues: matched && matched.subValues
              ? Object.assign({}, matched.subValues)
              : Object.assign({}, (fallback && fallback.subValues) || {})
          })
        }
        return arr
      },
      // 生成 SKU 组合（笛卡尔积）：把规格输入框的内容回填到与规格同名的表格列
      autoSkuList() {
        let activeModules = []
        for (let i = 0; i < this.specModules.length; i++) {
          let m = this.specModules[i]
          if (m.values && m.values.length > 0) {
            // 过滤掉空文本的规格值，只保留有内容的值
            let nonEmptyValues = m.values.filter(function(v) { return v.text && v.text.trim() })
            if (nonEmptyValues.length > 0) {
              // index 记录规格模块的原始顺序，保证列与规格输入框一一对应
              activeModules.push({ index: i, module: m, values: nonEmptyValues })
            }
          }
        }
        if (activeModules.length === 0) {
          // 尚未填写规格值时保留一行空行，固定列仍可录入
          this.resetSkuRowsToSingleBlank()
          return
        }
        let combinations = this.cartesianProduct(activeModules.map(function(a) { return a.values }))
        // 规格值过多时组合数会爆炸，直接截断并提示，避免页面假死
        if (combinations.length > 2000) {
          combinations = combinations.slice(0, 2000)
          this.$message.warning('规格组合超过 2000 行，已截断，请减少规格值数量')
        }
        let meTableData = []
        let that = this
        // 按 SKU 组合缓存当前表格已填写的值，重建表格时保留用户输入（价格、库存、仓库等）
        let currentRowMap = {}
        let existingRows = this.meTable.dataSource || []
        for (let r = 0; r < existingRows.length; r++) {
          if (existingRows[r].sku) {
            currentRowMap[existingRows[r].sku] = existingRows[r]
          }
        }
        for (let i = 0; i < combinations.length; i++) {
          let combo = combinations[i]
          let parts = combo.map(function(v) { return v.text })
          let codes = combo.map(function(v) { return v.valueCode || '' })
          let combined = parts.join('/')
          let rowImage = ''
          for (let m = 0; m < activeModules.length; m++) {
            if (activeModules[m].module.enableImage && combo[m].image) {
              rowImage = combo[m].image
              break
            }
          }
          // 构建规格值JSON（供后端存储到 spec_values 字段）：必须带唯一标识，保存后可按 specKey 还原
          let specValueArr = []
          for (let j = 0; j < activeModules.length; j++) {
            let module = activeModules[j].module
            let specKey = this.specModuleKey(module, activeModules[j].index)
            specValueArr.push({
              specKey: specKey,
              specName: module.name || specKey,
              valueText: combo[j].text,
              valueCode: combo[j].valueCode || '',
              childNames: (module.childNames || []).slice(),
              subValues: Object.assign({}, combo[j].subValues || {})
            })
          }
          let specValues = JSON.stringify(specValueArr)
          // 编辑模式：尝试从旧数据匹配已有行（按 sku 组合文本匹配）
          let currentId = ''
          let purchaseDecimal = ''
          let commodityDecimal = ''
          let wholesaleDecimal = ''
          let lowDecimal = ''
          let marketPrice = ''
          let currentImage = rowImage
          for (let j = 0; j < that.meOldDataSource.length; j++) {
            if (combined === that.meOldDataSource[j].sku) {
              currentId = that.meOldDataSource[j].id
              purchaseDecimal = that.meOldDataSource[j].purchaseDecimal
              commodityDecimal = that.meOldDataSource[j].commodityDecimal
              wholesaleDecimal = that.meOldDataSource[j].wholesaleDecimal
              lowDecimal = that.meOldDataSource[j].lowDecimal
              marketPrice = that.meOldDataSource[j].marketPrice
              if (!currentImage && that.meOldDataSource[j].image) {
                currentImage = that.meOldDataSource[j].image
              }
              break
            }
          }
          // 优先保留当前表格中已填写的值（新增场景下用户先填价格再改规格时不丢失）
          let existRow = currentRowMap[combined]
          if (existRow) {
            if (existRow.id) currentId = existRow.id
            if (existRow.purchaseDecimal !== undefined && existRow.purchaseDecimal !== '') purchaseDecimal = existRow.purchaseDecimal
            if (existRow.commodityDecimal !== undefined && existRow.commodityDecimal !== '') commodityDecimal = existRow.commodityDecimal
            if (existRow.wholesaleDecimal !== undefined && existRow.wholesaleDecimal !== '') wholesaleDecimal = existRow.wholesaleDecimal
            if (existRow.lowDecimal !== undefined && existRow.lowDecimal !== '') lowDecimal = existRow.lowDecimal
            if (existRow.marketPrice !== undefined && existRow.marketPrice !== '') marketPrice = existRow.marketPrice
            if (!currentImage && existRow.image) currentImage = existRow.image
          }
          let row = {
            sku: combined, image: currentImage, specValues: specValues,
            purchaseDecimal: purchaseDecimal, commodityDecimal: commodityDecimal,
            wholesaleDecimal: wholesaleDecimal, lowDecimal: lowDecimal, marketPrice: marketPrice
          }
          // 先清空所有规格列，再按规格模块的原始顺序回填，保证列与规格输入框一一对应
          for (let j = 0; j < this.specModules.length; j++) {
            row['skuField' + (j + 1)] = ''
          }
          for (let j = 0; j < activeModules.length; j++) {
            row['skuField' + (activeModules[j].index + 1)] = parts[j] || ''
          }
          // 保留库存、仓库、门店、条码等用户已填写字段
          if (existRow) {
            if (existRow.stock !== undefined) row.stock = existRow.stock
            if (existRow.depotId !== undefined) row.depotId = existRow.depotId
            if (existRow.store !== undefined) row.store = existRow.store
            if (existRow.lowSafeStock !== undefined) row.lowSafeStock = existRow.lowSafeStock
            if (existRow.highSafeStock !== undefined) row.highSafeStock = existRow.highSafeStock
            if (existRow.barCode !== undefined) row.barCode = existRow.barCode
            if (existRow.skuCode !== undefined) row.skuCode = existRow.skuCode
          }
          if (currentId) { row.id = currentId }
          meTableData.push(row)
        }
        that.meTable.dataSource = meTableData
        // 主动同步到 JEditableTable 内部状态，避免 dataSource watcher 异步执行时机问题导致表格不刷新
        that.$nextTick(() => {
          const table = that.$refs.editableMeTable
          if (table && table._pushByDataSource) {
            table.initialize()
            table._pushByDataSource(meTableData)
            table.forceUpdateFormValues()
          }
        })
      },
      // 安全解析 SKU 的规格值 JSON（兼容后端 spec_json 的 value 与录入时的 valueText）
      parseSpecValuesJson(specValues) {
        if (!specValues) return []
        try {
          let arr = JSON.parse(specValues)
          if (!Array.isArray(arr)) return []
          return arr.map(function(v) {
            return Object.assign({}, v, {
              valueText: v.valueText || v.value || '',
              image: v.image || ''
            })
          })
        } catch (e) {
          return []
        }
      },
      // 尚未填写规格值时保留一行空行，固定列仍可录入
      resetSkuRowsToSingleBlank() {
        let rows = this.meTable.dataSource || []
        let keep = rows.length > 0 ? rows[0] : {}
        let row = {
          sku: '', specValues: '', image: keep.image || '',
          purchaseDecimal: keep.purchaseDecimal !== undefined ? keep.purchaseDecimal : '',
          commodityDecimal: keep.commodityDecimal !== undefined ? keep.commodityDecimal : '',
          wholesaleDecimal: keep.wholesaleDecimal !== undefined ? keep.wholesaleDecimal : '',
          lowDecimal: keep.lowDecimal !== undefined ? keep.lowDecimal : '',
          stock: keep.stock !== undefined ? keep.stock : '',
          depotId: keep.depotId !== undefined ? keep.depotId : '',
          store: keep.store !== undefined ? keep.store : ''
        }
        for (let i = 0; i < this.specModules.length; i++) {
          row['skuField' + (i + 1)] = ''
        }
        this.meTable.dataSource = [row]
        this.$nextTick(() => {
          const table = this.$refs.editableMeTable
          if (table && table._pushByDataSource) {
            table.initialize()
            table._pushByDataSource([row])
            table.forceUpdateFormValues()
          }
        })
      },
      // 编辑时按已有 SKU 的 specValues 还原规格模块（attribute 列已废弃，不再依赖它）
      restoreSpecModulesFromSkuRows(rows) {
        if (!rows || rows.length === 0) return
        let modules = []
        let moduleMap = {}
        for (let i = 0; i < rows.length; i++) {
          let specArr = this.parseSpecValuesJson(rows[i].specValues)
          for (let j = 0; j < specArr.length; j++) {
            let text = specArr[j].valueText || ''
            // 规格归组只认唯一标识：specKey（保存时落库到 sku_spec.spec_name）或 specName
            let specKey = specArr[j].specKey || specArr[j].specName || ''
            let module = moduleMap[specKey]
            if (!module) {
              module = {
                specKey: specKey,
                name: specArr[j].specName || specKey,
                enableImage: false,
                childNames: Array.isArray(specArr[j].childNames) ? specArr[j].childNames.slice() : [],
                values: []
              }
              moduleMap[specKey] = module
              modules.push(module)
            }
            if (text && !module.values.some(function(v) { return v.text === text })) {
              module.values.push({ text: text, image: specArr[j].image || '', subValues: Object.assign({}, specArr[j].subValues || {}) })
            }
            // 历史数据里该规格值带过图片，则本维度恢复为“允许配图”
            if (specArr[j].image) {
              module.enableImage = true
            }
          }
        }
        if (modules.length === 0) return
        // 每个规格至少保留一个空输入位，方便继续录入新规格值
        for (let i = 0; i < modules.length; i++) {
          if (modules[i].values.length === 0) {
            modules[i].values.push({ text: '', image: '', subValues: {} })
          }
        }
        this.suppressSpecSync = true
        this.specModules = modules
        this.categorySelected = true
        this.specLocked = true
        this.$nextTick(() => {
          this.updateSkuColumns()
          // 列已按规格还原，重新按规格值生成行并回填，保证列内容与规格输入框一致
          this.autoSkuList()
          this.suppressSpecSync = false
        })
      },
      // 旧格式 manySku 转 specModules（兼容编辑旧商品）
      migrateOldAttributeToSpecModules(attrObj) {
        let manySkuIds = attrObj.manySku || []
        let skuValuesArr = [attrObj.skuOne, attrObj.skuTwo, attrObj.skuThree]
        for (let i = 0; i < manySkuIds.length; i++) {
          let values = (skuValuesArr[i] || []).map(function(v) { return { text: v, image: '' } })
          let specKey = typeof manySkuIds[i] === 'string' ? manySkuIds[i] : ('spec' + i)
          this.specModules.push({
            specKey: specKey,
            name: specKey,
            enableImage: false,
            values: values
          })
        }
      },
      onAdded(event) {
        // 新行添加时无需自动生成条码（条码在基础信息表单统一填写）
      },
      onDeleted(value) {
        this.meDeleteIdList = (value)
      },
      //单元值改变一个字符就触发一次
      onValueChange(event) {
        const { type, row, column, value, target } = event
        switch(column.key) {
          case "purchaseDecimal":
          case "commodityDecimal":
          case "wholesaleDecimal":
          case "lowDecimal":
            this.changeDecimalByValue(row)
            break;
        }
      },
      //修改商品明细中的价格触发计算（已移除多单位价格联动）
      changeDecimalByValue(row) {
      },
      batchSetPriceModalFormOk(price, batchType) {
        let arr = this.meTable.dataSource
        if(arr.length === 0) {
          this.$message.warning('请先添加规格信息！');
        } else {
          let meTableData = []
          for (let i = 0; i < arr.length; i++) {
            let meInfo = {sku: arr[i].sku,
              image: arr[i].image || '',
              specValues: arr[i].specValues || '',
              purchaseDecimal: arr[i].purchaseDecimal, commodityDecimal: arr[i].commodityDecimal,
              marketPrice: arr[i].marketPrice,
              wholesaleDecimal: arr[i].wholesaleDecimal, lowDecimal: arr[i].lowDecimal}
            // 保留所有规格列（skuField1、skuField2...），避免批量设置后规格值丢失
            for (let key in arr[i]) {
              if (key.indexOf('skuField') === 0) {
                meInfo[key] = arr[i][key]
              }
            }
            if (meInfo.skuField1 === undefined) meInfo.skuField1 = ''
            if (meInfo.skuField2 === undefined) meInfo.skuField2 = ''
            if (meInfo.skuField3 === undefined) meInfo.skuField3 = ''
            if(batchType === 'purchase') {
              meInfo.purchaseDecimal = price-0
            } else if(batchType === 'commodity') {
              meInfo.commodityDecimal = price-0
            } else if(batchType === 'wholesale') {
              meInfo.wholesaleDecimal = price-0
            } else if(batchType === 'low') {
              meInfo.lowDecimal = price-0
            }
            if(arr[i].id) {
              meInfo.id = arr[i].id
            }
            meTableData.push(meInfo)
          }
          this.meTable.dataSource = meTableData
        }
      },
      openOcrModal() {
        this.ocrVisible = true
      },
      handleOcrResult(result) {
        // 表单字段映射：所有属性填充到基础信息表单（含条码）
        var formFields = ['name', 'unit', 'brand', 'mnemonic', 'weight', 'mfrs', 'otherField1', 'otherField2', 'otherField3', 'barCode', 'otherField4', 'otherField5', 'otherField6', 'otherField7', 'fabric', 'safetyCategory', 'executiveStandard', 'grade', 'inspection', 'filler']
        var formValues = {}
        for (var i = 0; i < formFields.length; i++) {
          var field = formFields[i]
          if (result[field] !== undefined && result[field] !== '') {
            formValues[field] = result[field]
          }
        }
        if (Object.keys(formValues).length > 0) {
          this.form.setFieldsValue(formValues)
        }
        // 识别到名称后自动生成助记码
        if (result.name) {
          var that = this
          changeNameToPinYin({name: result.name}).then(function(res) {
            if (res && res.code === 200) {
              that.form.setFieldsValue({mnemonic: res.data})
            }
          })
        }
        this.ocrVisible = false
        this.$message.success('识别结果已应用')
      },
      initMaterialAttribute() {
        getMaterialAttributeNameList().then((res)=>{
          if(res) {
            this.materialAttributeList = res
            this.loadAllCategorySpecSuggestions()
          }
        })
      },
      loadDepotOptions() {
        let that = this
        getDepotList().then(function(res) {
          if (res && res.code === 200 && res.data) {
            that.depotList = res.data
            // 同步选项到 meTable 仓库列
            let opts = []
            for (let i = 0; i < res.data.length; i++) {
              let d = res.data[i]
              opts.push({ value: String(d.id), label: d.name })
            }
            for (let j = 0; j < that.meTable.columns.length; j++) {
              if (that.meTable.columns[j].key === 'depotId') {
                that.meTable.columns[j].options = opts
                break
              }
            }
          }
        })
      },
      /** 价格填写框供应商选项：接口直接返回 { id, supplier } 数组 */
      loadSupplierOptions() {
        let that = this
        findBySelectSup({ limit: 1 }).then(function(res) {
          if (!Array.isArray(res)) return
          that.supplierOptions = res.map(item => ({ value: String(item.id), label: item.supplier }))
        })
      },
      loadBasePropertyConfig() {
        const self = this
        // 优先读取后端共享配置（所有设备共用一套），无配置或接口异常时回退本地缓存
        getAction('/platformConfig/getUiConfig', { key: 'material_base_property_setting' }).then(res => {
          let parsed = null
          if (res && res.code === 200 && res.data) {
            try { parsed = JSON.parse(res.data) } catch (e) { parsed = null }
          }
          if (parsed && parsed.config) {
            self.applyBasePropertyConfig(parsed.config, parsed.cols, parsed.order)
          } else {
            self.loadBasePropertyConfigFromLocal()
          }
        }).catch(() => {
          self.loadBasePropertyConfigFromLocal()
        })
      },
      // 本地缓存兜底（旧版本仅保存在浏览器 localStorage）
      loadBasePropertyConfigFromLocal() {
        const saved = Vue.ls.get('material_base_property_config')
        const colsSaved = Vue.ls.get('material_base_property_cols')
        const orderSaved = Vue.ls.get('material_base_property_order')
        this.applyBasePropertyConfig(saved, colsSaved, orderSaved)
      },
      // 应用属性配置：config 为字段配置数组，cols 为每行列数，order 为勾选顺序
      applyBasePropertyConfig(saved, colsSaved, orderSaved) {
        if (saved && saved.length) {
          // 合并保存的配置：所有字段都恢复 visible/sort，仅非fixed字段恢复 anotherName
          for (let i = 0; i < saved.length; i++) {
            const item = this.basePropertyList.find(p => p.field === saved[i].field)
            if (item) {
              item.visible = saved[i].visible !== false
              item.sort = saved[i].sort != null ? saved[i].sort : item.sort
              // 只有可改名的扩展字段（扩展1~7）才恢复保存的别名
              if (!item.fixed && ['otherField1','otherField2','otherField3','otherField4','otherField5','otherField6','otherField7'].indexOf(item.field) > -1) {
                // 旧版本曾把扩展字段别名映射成专属业务字段名，加载时统一清理为「扩展N」
                const dupNames = ['面料','安全类别','执行标准','等级','检验','填充物']
                const savedName = saved[i].anotherName
                item.anotherName = savedName && dupNames.indexOf(savedName) === -1
                  ? savedName : ('扩展' + item.field.replace('otherField', ''))
              }
            }
          }
        }
        // 加载每行列数配置
        if (colsSaved) {
          this.propertyConfigCols = colsSaved
        }
        // 加载勾选顺序配置（按保存的顺序构建 propertyConfigSelected）
        if (orderSaved && orderSaved.length) {
          const ordered = orderSaved.filter(f => this.basePropertyFields.includes(f))
          // 历史配置中不存在的新增字段（默认可见）追加到末尾，避免升级后字段消失
          const missing = this.basePropertyList
            .filter(p => p.visible && this.basePropertyFields.includes(p.field) && ordered.indexOf(p.field) === -1)
            .sort((a, b) => a.sort - b.sort)
            .map(p => p.field)
          this.propertyConfigSelected = ordered.concat(missing)
        } else {
          // 兜底：按 basePropertyList 中可见的基础属性 + sort 顺序
          const visible = this.basePropertyList.filter(p => p.visible && this.basePropertyFields.includes(p.field))
          visible.sort((a, b) => a.sort - b.sort)
          this.propertyConfigSelected = visible.map(p => p.field)
        }
      },
      openPropertyConfig() {
        // 初始化弹窗数据（深拷贝，避免取消时影响原数据）
        this.propertyConfigCols = this.propertyConfigCols || 4
        this.propertyConfigSelected = (this.propertyConfigSelected || []).slice()
        const alias = {}
        for (let i = 1; i <= 7; i++) {
          const field = 'otherField' + i
          const item = this.basePropertyList.find(p => p.field === field)
          alias[field] = item ? item.anotherName : '扩展' + i
        }
        this.propertyConfigAlias = alias
        this.propertyConfigVisible = true
      },
      savePropertyConfig() {
        const selected = this.propertyConfigSelected || []
        // 1. 更新 basePropertyList 的 visible 和 sort
        // 属性设置中可勾选的字段：根据勾选状态设置 visible，按勾选顺序设置 sort
        this.basePropertyList.forEach(item => {
          if (this.basePropertyFields.includes(item.field)) {
            const idx = selected.indexOf(item.field)
            if (idx > -1) {
              item.visible = true
              item.sort = idx
            } else {
              item.visible = false
            }
          }
        })
        // 名称(name)必须始终可见
        const nameItem = this.basePropertyList.find(p => p.field === 'name')
        if (nameItem) {
          nameItem.visible = true
          if (selected.indexOf('name') === -1) {
            this.propertyConfigSelected.unshift('name')
          }
        }
        // 2. 更新扩展1~7别名
        for (let i = 1; i <= 7; i++) {
          const field = 'otherField' + i
          const item = this.basePropertyList.find(p => p.field === field)
          if (item) {
            item.anotherName = this.propertyConfigAlias[field] || ('扩展' + i)
          }
        }
        // 3. 保存到本地存储（缓存）+ 后端（所有设备共用一套设置）
        const configSnapshot = this.basePropertyList.map(p => ({
          field: p.field, visible: p.visible, sort: p.sort, anotherName: p.anotherName
        }))
        Vue.ls.set('material_base_property_config', configSnapshot, 365 * 24 * 60 * 60 * 1000)
        Vue.ls.set('material_base_property_cols', this.propertyConfigCols, 365 * 24 * 60 * 60 * 1000)
        Vue.ls.set('material_base_property_order', this.propertyConfigSelected, 365 * 24 * 60 * 60 * 1000)
        const self = this
        postAction('/platformConfig/saveUiConfig', {
          key: 'material_base_property_setting',
          value: JSON.stringify({
            config: configSnapshot,
            cols: this.propertyConfigCols,
            order: this.propertyConfigSelected
          })
        }).then(res => {
          if (res && res.code === 200) {
            self.$message.success('属性设置已同步到服务器')
          } else {
            self.$message.warning('属性设置仅保存在本机，同步服务器失败：' + ((res && res.data) || '未知原因'))
          }
        }).catch(() => {
          self.$message.warning('属性设置仅保存在本机，同步服务器失败，请检查网络')
        })
        this.propertyConfigVisible = false
      },
      handlePropertyConfigReset() {
        // 恢复默认：每行4列，全部基础属性按默认顺序勾选
        this.propertyConfigCols = 4
        const defaultVisible = this.basePropertyList.filter(p =>
          p.visible && this.basePropertyFields.includes(p.field)
        )
        defaultVisible.sort((a, b) => a.sort - b.sort)
        this.propertyConfigSelected = defaultVisible.map(p => p.field)
        this.propertyConfigAlias = { otherField1: '扩展1', otherField2: '扩展2', otherField3: '扩展3', otherField4: '扩展4', otherField5: '扩展5', otherField6: '扩展6', otherField7: '扩展7' }
      },
      handleNameChange(e) {
        let that = this
        if(e.target.value) {
          if(this.setTimeFlag != null){
            clearTimeout(this.setTimeFlag)
          }
          this.setTimeFlag = setTimeout(()=>{
            changeNameToPinYin({name: e.target.value}).then((res) => {
              if (res && res.code === 200) {
                that.form.setFieldsValue({'mnemonic':res.data})
              } else {
                that.$message.warning(res.data)
              }
            })
          },500)
        } else {
          that.form.setFieldsValue({'mnemonic':''})
        }
      }
    }
  }
</script>
<style scoped>
  /* 非全屏弹窗时，内容区域超出视口可滚动 */
  /deep/ .ant-modal-body {
    max-height: calc(100vh - 180px);
    overflow-y: auto;
  }
  .input-table {
    max-width: 100%;
    min-width: 1200px;
  }
  .spec-ocr-bar {
    display: flex;
    justify-content: flex-end;
    margin-bottom: 8px;
  }
  .spec-module {
    border: 1px solid #e8e8e8;
    border-radius: 4px;
    padding: 16px;
    margin-bottom: 12px;
    background: #fff;
  }
  .agg-props {
    display: flex;
    flex-wrap: wrap;
    gap: 6px 20px;
    font-size: 13px;
    color: #262626;
  }
  .agg-row-close {
    margin-left: 4px;
    padding: 2px;
    color: #bfbfbf;
    cursor: pointer;
  }
  .agg-dim-title {
    margin-bottom: 4px;
    font-size: 12px;
    font-weight: 500;
    color: #8c8c8c;
  }
  .agg-prop-row {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
  }
  .agg-prop-field {
    flex: 1 1 auto;
    min-width: 0;
  }
  .agg-prop-error {
    margin-top: 2px;
    font-size: 12px;
    line-height: 16px;
    color: #f5222d;
  }
  .agg-input-error {
    border-color: #f5222d;
  }
  .agg-prop-name {
    flex: 0 0 84px;
    text-align: right;
    font-size: 13px;
    color: #595959;
  }
  .agg-candidate-list {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px;
    padding: 2px 0;
    font-size: 11px;
    line-height: 16px;
  }
  .agg-unmatched {
    margin-top: 8px;
  }
  .agg-unmatched-row {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 0;
    font-size: 13px;
    color: #262626;
    border-bottom: 1px dashed #f0f0f0;
  }
  .agg-unmatched-label {
    flex: 0 0 auto;
    font-weight: 500;
  }
  .agg-unmatched-value-input {
    flex: 1 1 120px;
    min-width: 80px;
  }
  .agg-unmatched-target {
    color: #1890ff;
    font-size: 12px;
  }
  .agg-unmatched-close {
    margin-left: auto;
    padding: 0 2px;
    color: #8c8c8c;
    cursor: pointer;
  }
  .agg-candidate-tip {
    color: #8c8c8c;
  }
  .agg-candidate {
    padding: 1px 6px;
    color: #1890ff;
    background: #e6f7ff;
    border: 1px solid #91d5ff;
    border-radius: 10px;
  }
  .agg-file-input {
    display: none;
  }
  /* 识别结果吸顶卡：左侧当前图片 + 右侧识别文字标签
     吸顶悬浮：始终四角圆角，下方属性卡片从卡片下方滚过 */
  .agg-ocr-card {
    position: -webkit-sticky;
    position: sticky;
    top: 8px;
    z-index: 20;
    margin-bottom: 8px;
    padding: 8px 10px 10px;
    background: #fff;
    border-radius: 12px;
    box-shadow: 0 4px 14px rgba(0, 0, 0, 0.08);
  }
  .agg-ocr-head {
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .agg-ocr-title {
    display: flex;
    align-items: center;
    font-size: 13px;
    font-weight: 600;
    color: #1f2023;
  }
  .agg-ocr-title::before {
    content: '';
    display: block;
    width: 3px;
    height: 13px;
    margin-right: 6px;
    border-radius: 2px;
    background: #1890ff;
  }
  .agg-ocr-count {
    font-size: 12px;
    color: #98a2b3;
  }
  /* 图片 + 标签共用一个滚动容器：三列网格，整体滑动
     图片占第 1 列前 3 行，右侧 2 列显示标签，图片下方按 3 列排列 */
  .agg-ocr-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    grid-auto-rows: 26px;
    gap: 6px;
    max-height: 154px;
    margin-top: 8px;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    scrollbar-width: none;
  }
  .agg-ocr-grid::-webkit-scrollbar {
    width: 0;
    height: 0;
  }
  /* 图片框：网格第 1 列前 3 行（26×3 + 6×2 = 90px），随标签整体一起滑动 */
  .agg-ocr-thumb {
    grid-column: 1;
    grid-row: span 3;
    position: relative;
    width: 100%;
    height: 90px;
    border: 1px solid #e3e6eb;
    border-radius: 10px;
    background: #f7f9fc;
    overflow: hidden;
    cursor: pointer;
  }
  .agg-ocr-thumb img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
  .agg-ocr-thumb-empty {
    position: absolute;
    left: 50%;
    top: 50%;
    transform: translate(-50%, -50%);
    font-size: 24px;
    color: #c7d2e3;
  }
  .agg-ocr-thumb-add {
    position: absolute;
    right: 3px;
    bottom: 3px;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 22px;
    height: 22px;
    border-radius: 6px;
    background: rgba(24, 144, 255, 0.92);
    color: #fff;
    font-size: 15px;
    font-weight: 600;
    line-height: 1;
    box-shadow: 0 2px 6px rgba(24, 144, 255, 0.35);
  }
  /* 无标签提示：图片右侧跨 2 列显示 */
  .agg-ocr-empty-tip {
    grid-column: 2 / span 2;
    align-self: center;
    font-size: 12px;
    line-height: 18px;
    color: #98a2b3;
  }
  .agg-ocr-item {
    display: flex;
    align-items: center;
    min-width: 0;
    height: 26px;
    margin: 0;
    padding: 0 8px;
    font-size: 11.5px;
    line-height: 1.2;
    color: #262626;
    text-align: left;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    background: #f7f9fc;
    border: 1px solid #e6ebf2;
    border-radius: 6px;
    cursor: pointer;
  }
  .agg-ocr-item:hover {
    color: #1890ff;
    background: #e6f7ff;
    border-color: #91d5ff;
  }
  .agg-dim {
    margin-bottom: 8px;
  }
  .agg-values {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    width: 100%;
  }
  .agg-value {
    display: flex;
    flex-direction: column;
    gap: 6px;
    width: 100%;
    padding: 8px 10px;
    font-size: 13px;
    color: #262626;
    background: #fafafa;
    border: 1px solid #e8e8e8;
    border-radius: 6px;
  }
  .agg-value-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .agg-value-row > .ant-input,
  .agg-prop-row > .ant-input {
    flex: 1;
    min-width: 0;
  }
  .agg-value-label {
    flex: 0 0 56px;
    min-width: 56px;
    font-size: 12px;
    color: #8c8c8c;
    text-align: right;
  }
  /* 头部 */
  .spec-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 12px;
  }
  /* 添加图片按钮：位于卡片右侧，与标题上下居中对齐 */
  .spec-header-right {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: none;
  }
  .spec-header-name {
    display: inline-block;
    width: 220px;
    color: #333;
    font-weight: 500;
  }
  .spec-header-label {
    font-size: 14px;
    color: #333;
    white-space: nowrap;
  }
  .spec-header-delete {
    margin-left: 8px;
    padding: 0;
    display: flex;
    align-items: center;
    border: none;
    box-shadow: none;
    background: transparent;
  }
  /* 分割线 */
  .spec-divide {
    border-bottom: 1px solid #f0f0f0;
    margin: 0 -16px 12px -16px;
  }
  /* 主内容区 */
  .spec-main {
    display: flex;
    align-items: flex-start;
  }
  .spec-values-list {
    flex: 1;
    display: flex;
    flex-wrap: wrap;
  }
  .spec-value-row {
    display: flex;
    align-items: center;
    margin-bottom: 8px;
    width: 50%;
    padding-right: 8px;
    padding-bottom: 8px;
    border-bottom: 1px dashed #f0f0f0;
    box-sizing: border-box;
  }
  /* 类别配置的规格值：标题只读，右侧为值输入框 */
  .spec-value-title {
    flex: 0 0 auto;
    min-width: 56px;
    margin-right: 8px;
    font-size: 16px;
    font-weight: 500;
    color: #333;
    white-space: nowrap;
  }
  .spec-value-label-input {
    flex: 0 0 110px;
    width: 110px;
    margin-right: 8px;
  }
  .spec-value-input {
    flex: 1;
    min-width: 0;
  }
  .spec-composite-value {
    flex: 1;
    min-width: 0;
  }
  .spec-composite-field {
    display: flex;
    align-items: center;
    margin-bottom: 4px;
  }
  .spec-composite-field > span {
    width: 56px;
    margin-right: 6px;
    color: #666;
    white-space: nowrap;
  }
  .spec-composite-value ::v-deep .ant-input {
    width: 220px;
    flex: 0 0 220px;
  }
  /* 图片上传方块 */
  .spec-value-img-upload {
    margin-left: 8px;
    cursor: pointer;
    flex: 0 0 auto;
  }
  .spec-value-img-trigger {
    width: 40px;
    height: 40px;
    border: 1px dashed #d9d9d9;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    background: #fafafa;
  }
  .spec-value-img-trigger:hover {
    border-color: #1890ff;
  }
  .spec-value-img-preview {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    overflow: hidden;
    cursor: pointer;
  }
  .spec-value-img-preview img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
  /* 删除按钮 */
  .spec-value-delete-btn {
    margin-left: 8px;
    padding: 0;
    border: none;
    box-shadow: none;
    background: transparent;
  }
  /* 底部 */
  .spec-bottom {
    margin-top: 4px;
    padding-left: 0;
  }
  .spec-value-suggestions {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    margin-left: 10px;
    vertical-align: middle;
  }
  .spec-suggestions-label {
    color: #999;
    font-size: 12px;
  }
  .spec-value-suggestion-card {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    max-width: 220px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    padding: 2px 8px;
    border: 1px solid #d6e4ff;
    border-radius: 3px;
    background: #f5f8ff;
    color: #2f54eb;
    font-size: 12px;
  }
  .spec-value-suggestion-text {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    cursor: pointer;
  }
  .spec-suggestion-delete {
    flex: 0 0 auto;
    color: #999;
    cursor: pointer;
  }
  .spec-suggestion-delete:hover {
    color: #ff4d4f;
  }
  .spec-value-suggestion-card:hover {
    border-color: #1890ff;
    background: #e6f7ff;
  }
  .spec-add-value-btn {
    padding: 0;
    border: none;
    box-shadow: none;
    background: transparent;
    font-size: 10px;
    color: #1890ff;
    line-height: 1;
    height: auto;
  }
  .spec-add-value-btn,
  .spec-add-value-btn span,
  .spec-add-value-btn i {
    color: #1890ff;
    font-size: 10px;
  }
  /* 价格设置区域 */
  .price-setting-wrapper {
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    padding: 12px;
    background: #fff;
  }
  .price-setting-top-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
    min-height: 28px;
  }
  .price-setting-top-bar-left {
    display: flex;
    align-items: center;
    flex-wrap: nowrap;
    gap: 8px;
    min-width: 0;
  }
  .progress-bar {
    width: 130px;
    flex: 0 1 auto;
    min-width: 56px;
    margin: 0;
  }
  .price-setting-title {
    color: #333;
    font-size: 14px;
    margin-right: 8px;
    white-space: nowrap;
  }
  .required-mark {
    color: #f5222d;
  }
  .progress-label {
    font-size: 14px;
    color: #333;
    white-space: nowrap;
  }
  .progress-percent {
    color: #16a34a;
    font-weight: 600;
    white-space: nowrap;
  }
  .price-setting-batch-bar {
    margin-bottom: 8px;
    padding: 7px 0 4px;
    background: #fff;
    border-radius: 4px;
    border-top: 1px solid #e8e8e8;
  }
  .price-setting-batch-row {
    display: flex;
    align-items: center;
    flex-wrap: nowrap;
    gap: 6px;
    overflow-x: auto;
    /* 横向滚动容器会裁切溢出内容，上下留出空间避免边框被裁掉 */
    padding: 2px 0;
  }
  .price-setting-batch-row:last-child {
    margin-bottom: 0;
  }
  .price-setting-input {
    width: 190px;
    min-width: 190px;
    flex: 0 0 190px;
  }
  .spec-filter-trigger {
    display: inline-flex;
    align-items: center;
    justify-content: space-between;
    min-width: 180px;
    max-width: 360px;
    height: 32px;
    min-height: 32px;
    padding: 0 8px;
    box-sizing: border-box;
    border: 1px solid #d9d9d9;
    border-radius: 4px;
    background: #fff;
    cursor: pointer;
    font-size: 12px;
    color: #333;
  }
  .spec-filter-trigger:hover {
    border-color: #1890ff;
  }
  .spec-filter-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    flex: 1;
  }
  .spec-filter-tag {
    display: inline-flex;
    align-items: center;
    background: #f0f5ff;
    border: 1px solid #adc6ff;
    border-radius: 2px;
    padding: 0 4px;
    font-size: 12px;
    color: #1890ff;
    line-height: 22px;
  }
  .spec-filter-tag-close {
    margin-left: 2px;
    font-size: 10px;
    cursor: pointer;
    color: #999;
  }
  .spec-filter-tag-close:hover {
    color: #ff4d4f;
  }
  .spec-filter-panel {
    display: flex;
    flex-wrap: wrap;
    width: 380px;
    max-height: 360px;
  }
  .spec-filter-left {
    width: 150px;
    border-right: 1px solid #f0f0f0;
    overflow-y: auto;
    max-height: 320px;
  }
  .spec-filter-left-item {
    display: flex;
    align-items: center;
    padding: 8px 12px;
    cursor: pointer;
    font-size: 14px;
  }
  .spec-filter-left-item:hover {
    background: #f5f5f5;
  }
  .spec-filter-left-item.active {
    background: #e6f7ff;
    color: #1890ff;
  }
  .spec-filter-left-name {
    margin-left: 4px;
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .spec-filter-left-arrow {
    font-size: 10px;
    color: #ccc;
  }
  .spec-filter-right {
    width: 230px;
    padding: 8px 12px;
    overflow-y: auto;
    max-height: 320px;
  }
  .spec-filter-right-values {
    display: flex;
    flex-direction: column;
  }
  .spec-filter-value-item {
    margin-bottom: 6px;
  }
  /* 缩小表格内输入框文字大小 */
  .price-setting-wrapper ::v-deep .input-table input {
    font-size: 12px;
  }
  .price-setting-wrapper ::v-deep .input-table .ant-select {
    font-size: 12px;
  }
  .price-setting-wrapper ::v-deep .input-table .ant-select-selection__rendered {
    font-size: 12px;
  }
  .price-setting-wrapper ::v-deep .input-table .td > span {
    font-size: 12px;
  }
  /* 批量设置工具栏：强制所有控件（含输入组内各层容器）统一为 32px 高，
     与「选择范围」框完全一致 */
  .spec-filter-trigger,
  .price-setting-batch-bar ::v-deep .ant-input-group-wrapper,
  .price-setting-batch-bar ::v-deep .ant-input-group,
  .price-setting-batch-bar ::v-deep .ant-input-group-addon,
  .price-setting-batch-bar ::v-deep .ant-input,
  .price-setting-batch-bar ::v-deep .ant-select,
  .price-setting-batch-bar ::v-deep .ant-select-selection,
  .price-setting-batch-row > .ant-btn {
    height: 32px;
    min-height: 32px;
    box-sizing: border-box;
  }
  /* 文字类控件统一字号与行高，保证垂直居中一致 */
  .price-setting-batch-bar ::v-deep .ant-input-group-addon,
  .price-setting-batch-bar ::v-deep .ant-input,
  .price-setting-batch-bar ::v-deep .ant-select-selection__rendered,
  .price-setting-batch-bar ::v-deep .ant-select-selection-selected-value,
  .price-setting-batch-row > .ant-btn {
    font-size: 12px;
    line-height: 30px;
  }
  /* 输入组合框标题（addon 文字）边框色与输入框保持一致 */
  .price-setting-batch-bar ::v-deep .ant-input-group-addon {
    padding: 0 8px;
    border-color: #d9d9d9;
    color: #333;
  }
  .price-setting-batch-bar ::v-deep .ant-input {
    padding: 0 8px;
    color: #333;
  }
  .price-setting-batch-bar ::v-deep .ant-select-selection {
    border-color: #d9d9d9;
  }
  .price-setting-batch-row > .ant-btn {
    padding: 0 12px;
  }
  @media (max-width: 768px) {
    .price-setting-top-bar {
      align-items: center;
      flex-direction: row;
      gap: 0;
    }
    .price-setting-title {
      font-size: 13px;
      margin-right: 4px;
    }
    .progress-label {
      font-size: 13px;
    }
    .progress-bar {
      width: 72px;
      min-width: 44px;
    }
    .progress-percent {
      font-size: 13px;
    }
    .price-setting-input {
      width: 100%;
      max-width: 360px;
    }
  }

  /* 手机端：基本信息 / 商品信息 / 价格设置 三页横向滑动切换 */
  .mm-pages.is-mobile {
    display: flex;
    width: 100%;
    max-width: 100vw;
    height: calc(100vh - 232px);
    overflow-x: auto;
    overflow-y: hidden;
    scroll-snap-type: x mandatory;
    -webkit-overflow-scrolling: touch;
    scrollbar-width: none;
  }
  .mm-pages.is-mobile::-webkit-scrollbar {
    display: none;
  }
  /* 内联（编辑页）：表单直接铺在页面中，按手机端页面高度铺满 */
  .mm-inline-form {
    width: 100%;
  }
  .mm-inline-form .mm-pages.is-mobile {
    height: calc(100vh - 95px - env(safe-area-inset-bottom, 0px));
  }
  /* 编辑页内联：三页改为纵向堆叠，按 基础信息 → 已添加规格 → 规格具体信息 顺序浏览 */
  .mm-pages.is-mobile.is-stack {
    display: block;
    height: auto;
    overflow: visible;
    scroll-snap-type: none;
  }
  .mm-pages.is-mobile.is-stack > .mm-page {
    flex: none;
    width: 100%;
    max-width: 100%;
    height: auto;
    overflow: visible;
    scroll-snap-align: none;
    padding: 16px 14px;
    margin-bottom: 12px;
    background: #fff;
    border: 1px solid #ededf0;
    border-radius: 14px;
    box-sizing: border-box;
  }
  .mm-section-title {
    margin-bottom: 8px;
    font-size: 17px;
    font-weight: 600;
    line-height: 24px;
    color: #1f2023;
  }
  .mm-pages.is-mobile > .mm-page {
    flex: 0 0 100%;
    flex-shrink: 0;
    width: 100%;
    min-width: 0;
    max-width: 100vw;
    height: 100%;
    box-sizing: border-box;
    padding: 0 4px 8px;
    overflow-x: hidden;
    overflow-y: auto;
    scroll-snap-align: start;
  }
  /* 手机端：收紧弹窗内容区留白，避免三页左侧留白过多 */
  @media (max-width: 768px) {
    ::v-deep .ant-modal-body {
      padding: 6px 4px 0;
    }
    ::v-deep .ant-modal-footer {
      padding: 8px;
    }
  }
  /* 手机端隐藏原有单页签，改用顶部三页动态条 */
  .mm-tabs-mobile ::v-deep .ant-tabs-bar {
    display: none;
  }
  .mm-page-tabs {
    display: flex;
    align-items: stretch;
    height: 38px;
    background: #fff;
    border-bottom: 1px solid #eee;
    margin-bottom: 8px;
  }
  .mm-page-tab {
    flex: 1;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #888;
  }
  .mm-page-tab.active {
    color: #1890ff;
    font-weight: 600;
  }
  .mm-page-tab-bar {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 3px;
    background: transparent;
    transition: background .2s;
  }
  .mm-page-tab.active .mm-page-tab-bar {
    background: #1890ff;
  }
  /* 手机端价格页顶部：已设置规格（商品卡片样式） */
  .mm-set-spec-bar {
    padding: 12px 12px 4px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 12px;
  }
  .mm-set-spec-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
  }
  .mm-set-spec-title {
    font-size: 15px;
    font-weight: 600;
    color: #1d2129;
  }
  .mm-set-spec-count {
    font-size: 12px;
    color: #86909c;
  }
  .mm-set-spec-cards {
    max-height: 300px;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
  }
  /* 手机端：属性标题与输入框同行显示，标题与内容底边对齐，输入框高度压缩 */
  .mm-pages.is-mobile ::v-deep .ant-form-item {
    display: flex;
    align-items: flex-end;
    margin-bottom: 0;
    padding: 6px 0;
    border-bottom: 1px solid #e8e8e8;
  }
  .mm-pages.is-mobile ::v-deep .ant-form-item-label {
    flex: 0 0 88px;
    width: 88px !important;
    max-width: 88px;
    padding-right: 8px;
    text-align: right;
    white-space: nowrap;
  }
  .mm-pages.is-mobile ::v-deep .ant-form-item-label > label {
    white-space: nowrap;
    font-size: 16px;
    line-height: 28px;
    padding-bottom: 0;
  }
  .mm-pages.is-mobile ::v-deep .ant-input:not(textarea) {
    height: 28px;
    line-height: 28px;
    padding-top: 0;
    padding-bottom: 0;
  }
  .mm-pages.is-mobile ::v-deep .ant-input-affix-wrapper {
    height: 28px;
    padding-top: 0;
    padding-bottom: 0;
  }
  .mm-pages.is-mobile ::v-deep .ant-input-affix-wrapper .ant-input {
    height: 26px;
    line-height: 26px;
  }
  .mm-pages.is-mobile ::v-deep .ant-select-selection {
    height: 28px;
  }
  .mm-pages.is-mobile ::v-deep .ant-select-selection__rendered,
  .mm-pages.is-mobile ::v-deep .ant-select-selection-selected-value,
  .mm-pages.is-mobile ::v-deep .ant-select-selection__placeholder {
    line-height: 28px;
  }
  .mm-pages.is-mobile ::v-deep .ant-input-group-addon {
    white-space: nowrap;
    text-align: right;
    border: none;
    background: transparent;
  }
  .mm-pages.is-mobile ::v-deep .ant-form-item-control-wrapper {
    flex: 1 1 auto;
    width: auto !important;
    min-width: 0;
  }
  /* 手机端：规格大类不换行，添加图片按钮居右并与标题垂直居中 */
  .mm-pages.is-mobile .spec-header {
    flex-wrap: nowrap;
  }
  .mm-pages.is-mobile .spec-header-name {
    width: auto;
    flex: 1 1 auto;
    min-width: 0;
    margin-bottom: 0;
  }
  .mm-pages.is-mobile .spec-header ::v-deep .ant-select {
    flex: 1 1 auto;
    min-width: 0;
    width: auto !important;
    margin-bottom: 0;
  }
  .mm-pages.is-mobile .spec-header-right {
    flex: none;
    gap: 6px;
  }
  .mm-pages.is-mobile .spec-header-label {
    margin-right: 0;
    white-space: nowrap;
  }
  .mm-pages.is-mobile .spec-value-row {
    width: 100%;
    padding-right: 0;
  }
  /* 手机端：顶部页签可点击切换 */
  .mm-page-tab {
    cursor: pointer;
  }
  /* 手机端：批量设置项单列显示 */
  .mm-pages.is-mobile .price-setting-batch-row {
    display: flex;
    flex-direction: column;
    align-items: stretch;
  }
  .mm-pages.is-mobile .price-setting-batch-row > * {
    width: 100% !important;
    margin: 0 0 6px 0;
  }
  .mm-pages.is-mobile .spec-filter-trigger {
    width: 100%;
  }
  /* 手机端：SKU 价格卡片单列显示 */
  .mm-sku-cards {
    padding-top: 8px;
  }
  .mm-sku-card {
    border: 1px solid #e8e8e8;
    border-radius: 6px;
    padding: 8px 10px;
    margin-bottom: 8px;
    background: #fff;
  }
  .mm-sku-card-head {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    padding-bottom: 6px;
    margin-bottom: 6px;
    border-bottom: 1px dashed #eee;
  }
  /* 规格组合：从卡片左起一行显示，不换行 */
  .mm-sku-card-spec {
    flex: 1 1 auto;
    min-width: 0;
    font-size: 13px;
    color: #1890ff;
    text-align: left;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .mm-sku-card-field {
    display: flex;
    align-items: center;
    margin-bottom: 2px;
  }
  .mm-sku-card-label {
    flex: 0 0 104px;
    width: 104px;
    color: #666;
    font-size: 16px;
    line-height: 24px;
    text-align: right;
    white-space: nowrap;
    padding-right: 8px;
  }
  .mm-sku-card-control {
    flex: 1 1 auto;
    min-width: 0;
  }
  /* 手机端：SKU 卡片输入框无边框，输入内容左对齐（光标左起） */
  .mm-sku-card-control ::v-deep .ant-input,
  .mm-sku-card-control ::v-deep .ant-input-number,
  .mm-sku-card-control ::v-deep .ant-input-number-input,
  .mm-sku-card-control ::v-deep .ant-select-selection {
    border: none !important;
    background: transparent !important;
    box-shadow: none !important;
    text-align: left !important;
  }
  .mm-sku-card-control ::v-deep .ant-input::placeholder,
  .mm-sku-card-control ::v-deep .ant-input-number-input::placeholder {
    text-align: left;
    color: #bfbfbf;
  }
  .mm-sku-card-control ::v-deep .ant-select-selection-selected-value,
  .mm-sku-card-control ::v-deep .ant-select-selection__placeholder,
  .mm-sku-card-control ::v-deep .ant-select-selection-placeholder {
    text-align: left !important;
  }
  .mm-sku-card-text {
    color: #333;
  }
  .mm-sku-card-empty {
    text-align: center;
    color: #999;
    padding: 20px 0;
  }
  /* 手机端：输入框字号不小于 16px，避免聚焦时页面被放大 */
  .mm-pages.is-mobile ::v-deep input,
  .mm-pages.is-mobile ::v-deep textarea {
    font-size: 16px !important;
  }
  /* 手机端：规格值行统一预留「图片+删除」宽度，所有输入框宽度保持一致 */
  .mm-pages.is-mobile .spec-value-row {
    position: relative;
    padding-right: 78px;
  }
  .mm-pages.is-mobile .spec-value-row ::v-deep .ant-input {
    flex: 1 1 auto;
    width: auto !important;
    min-width: 0;
  }
  .mm-pages.is-mobile .spec-value-row .spec-value-img-upload {
    position: absolute;
    right: 32px;
    top: 50%;
    transform: translateY(-50%);
    margin: 0;
  }
  .mm-pages.is-mobile .spec-value-row .spec-value-delete-btn {
    position: absolute;
    right: 0;
    top: 50%;
    transform: translateY(-50%);
    margin: 0;
    padding: 0 2px;
  }
  /* 手机端：组合规格第 0 行的图片与删除按钮，对齐到行右侧预留区 */
  .mm-pages.is-mobile .spec-composite-field {
    position: relative;
  }
  .mm-pages.is-mobile .spec-composite-field > .spec-value-img-upload {
    position: absolute;
    right: -46px;
    top: 50%;
    transform: translateY(-50%);
    margin: 0;
  }
  .mm-pages.is-mobile .spec-composite-field > .spec-value-delete-btn {
    position: absolute;
    right: -78px;
    top: 50%;
    transform: translateY(-50%);
    margin: 0;
    padding: 0 2px;
  }
  /* 手机端：子规格输入框显示为可见的输入框，占满剩余宽度 */
  .mm-pages.is-mobile .spec-composite-field ::v-deep .ant-input {
    flex: 1 1 auto !important;
    width: auto !important;
    min-width: 0;
    border: 1px solid #d9d9d9 !important;
    background: #fff !important;
    border-radius: 4px;
    padding: 4px 8px;
    height: 32px;
  }
  .mm-pages.is-mobile .spec-composite-field ::v-deep .ant-input:focus {
    border-color: #1890ff !important;
    box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2) !important;
  }
  /* 手机端：规格区宽度收敛，避免卡片被内容撑破 */
  .mm-pages.is-mobile .spec-module {
    max-width: 100%;
    box-sizing: border-box;
    padding: 10px;
  }
  .mm-pages.is-mobile .spec-main {
    display: block;
  }
  .mm-pages.is-mobile .spec-values-list {
    width: 100%;
    max-width: 100%;
    min-width: 0;
  }
  .mm-pages.is-mobile .spec-value-suggestions {
    flex-wrap: wrap;
    max-width: 100%;
  }
  /* 手机端：价格批量设置项纵向排列且高度固定，避免上下间距过大 */
  .mm-pages.is-mobile .price-setting-batch-bar {
    padding: 4px 0;
    margin-bottom: 6px;
  }
  .mm-pages.is-mobile .price-setting-batch-row {
    display: flex;
    flex-direction: column;
    align-items: stretch;
    flex-wrap: wrap;
    gap: 6px;
    height: auto;
    overflow: visible;
    justify-content: flex-start;
  }
  .mm-pages.is-mobile .price-setting-batch-row > * {
    width: 100% !important;
    max-width: 100% !important;
    height: 32px !important;
    min-height: 32px;
    flex: 0 0 auto;
    margin: 0;
    position: relative;
  }
  /* 行间分割线：用伪元素实现，避免被 ant-input-group-wrapper 的 border:none 覆盖 */
  .mm-pages.is-mobile .price-setting-batch-row > *:not(:last-child)::after {
    content: '';
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 1px;
    background: #d9d9d9;
  }
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-input,
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-select-selection {
    height: 32px;
    line-height: 30px;
    border: none !important;
    background: transparent !important;
    box-shadow: none !important;
    text-align: left !important;
  }
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-input::placeholder,
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-input-number-input::placeholder {
    text-align: left;
    color: #bfbfbf;
  }
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-select-selection-selected-value,
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-select-selection__placeholder,
  .mm-pages.is-mobile .price-setting-batch-row ::v-deep .ant-select-selection-placeholder {
    text-align: left !important;
  }
  /* 左侧标题（addonBefore）右对齐且不换行 */
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-input-group-addon:first-child {
    text-align: right !important;
    white-space: nowrap;
    width: 96px;
    min-width: 96px;
  }
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-input-group-addon:last-child {
    white-space: nowrap;
  }
  /* 去除输入框外框，仅靠伪元素分割线区分行 */
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-input-group-wrapper,
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-input-group,
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-input-group-addon,
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-select,
  .mm-pages.is-mobile .price-setting-batch-bar ::v-deep .ant-select-selection {
    border: none !important;
    background: transparent !important;
    box-shadow: none !important;
  }</style>

<style>
/* 识别结果弹层：手机端沿用标准弹层（.mm-sheet-modal）顶栏与底栏，内容区为白色圆角卡片 */
.agg-sheet-card {
  padding: 8px;
  background: #fff;
  border-radius: 12px;
}
/* 收紧内容区与卡片之间的纵向间距；底部留出悬浮保存按钮的高度 */
.mm-sheet-modal.agg-sheet-modal .ant-modal-body {
  padding: 8px 8px 84px;
}
/* 禁止弹层外层滚动：iOS 聚焦输入框时不会把顶栏/底栏滚出可视区 */
.mm-sheet-modal.agg-sheet-modal {
  overflow: hidden !important;
}
/* 手机端：识别弹层输入框字号不小于 16px，避免 iOS 聚焦自动放大页面，
   导致键盘上方输入弹层与键盘顶边出现较大间距 */
.mm-sheet-modal.agg-sheet-modal .ant-modal-body input,
.mm-sheet-modal.agg-sheet-modal .ant-modal-body textarea {
  font-size: 16px !important;
}
/* 手机端：识别内容卡片上沿圆角，底部与弹层底部齐平 */
.mm-sheet-modal.agg-sheet-modal .agg-sheet-card {
  border-radius: 16px 16px 0 0;
}
/* 底边栏：保存反馈提示 + 属性设置图标 + 保存主按钮 */
.agg-footer-wrap {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.agg-footer-hint {
  font-size: 12px;
  line-height: 16px;
  color: #595959;
  text-align: left;
}
.agg-footer-hint.is-error {
  color: #f5222d;
}
/* 手机端底栏悬浮：提示文字用浅色胶囊保证在内容之上可读 */
.mm-sheet-modal .agg-footer-hint {
  align-self: flex-start;
  padding: 4px 10px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
}
.agg-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}
.agg-footer .agg-footer-btn {
  flex: 1 1 0;
  min-width: 0;
  height: 40px;
  padding: 0 12px;
}
/* 识别结果弹层顶部：属性设置按钮（绝对定位于关闭按钮左侧，避免重叠） */
.agg-sheet-setting {
  right: 44px;
  width: 44px;
  height: 49px;
  min-height: 49px;
  justify-content: center;
  margin-right: 0;
  font-size: 20px;
  color: #595959;
}
.agg-head-desktop {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: 28px;
}
/* 手机端：标准底栏只显示主按钮，这里放行两个等宽按钮 */
.mm-sheet-modal .ant-modal-footer .agg-footer .agg-footer-btn {
  display: inline-flex !important;
  align-items: center;
  justify-content: center;
  flex: 1 1 0;
  width: auto !important;
  height: 48px;
  padding: 0 12px;
  font-size: 16px;
  font-weight: 500;
  border-radius: 24px;
}
/* 价格填写弹层：分组卡片（白底圆角卡片浮在浅灰页面上） */
.price-block {
  margin-bottom: 12px;
  padding: 16px 14px;
  background: #fff;
  border: 1px solid #ececec;
  border-radius: 12px;
}
.price-block-title {
  margin-bottom: 12px;
  font-size: 17px;
  font-weight: 600;
  line-height: 24px;
  color: #1f2023;
}
/* 期初库存弹层 */
.opening-stock-modal .ant-modal-body {
  padding: 8px 4px 0;
}
.os-field {
  display: flex;
  align-items: center;
  min-height: 44px;
  border-bottom: 1px solid #f0f0f0;
  gap: 8px;
}
.os-label {
  width: 56px;
  flex: none;
  font-size: 12px;
  color: #8a8f99;
}
.os-control {
  flex: 1;
  min-width: 0;
}
.os-skus {
  padding-top: 12px;
}
.os-skus-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.os-skus-title {
  font-size: 12px;
  color: #8a8f99;
}
.os-skus-count {
  font-size: 12px;
  font-weight: 500;
  color: #1f2023;
}
.os-sku {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid #eef0f3;
  border-radius: 8px;
}
.os-sku + .os-sku {
  margin-top: 8px;
}
.os-sku-name {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  color: #1f2023;
  word-break: break-all;
}
.os-qty {
  width: 76px;
  flex: none;
  text-align: right;
}
.os-unit {
  flex: none;
  font-size: 12px;
  color: #8a8f99;
}
.os-empty {
  padding: 12px 0;
  text-align: center;
  font-size: 12px;
  color: #8a8f99;
}
.os-actions {
  display: flex;
  gap: 12px;
  padding: 16px 0 8px;
}
.os-actions .ant-btn {
  flex: 1;
}
/* 价格填写框底部：左侧进度条，右侧批量设置按钮 */
.price-fill-foot {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
}
.price-fill-progress {
  display: flex;
  flex: 1;
  min-width: 0;
  align-items: center;
  gap: 8px;
}
.price-fill-batch-btn {
  flex: 0 0 auto;
  height: 30px;
  padding: 0 12px;
  border-radius: 8px;
  font-size: 13px;
}
.price-fill-bar {
  flex: 1;
  min-width: 0;
  margin-bottom: 0;
}
.price-fill-text {
  flex: 0 0 auto;
  font-size: 12px;
  color: #8c8c8c;
}
/* 价格弹层底部：提示 + 保存 */
.price-sheet-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-top: 12px;
  border-top: 1px solid #ececec;
}
.price-sheet-footer-hint {
  flex: 1;
  font-size: 12px;
  line-height: 18px;
  color: #8c8c8c;
  text-align: left;
}
/* 手机端：提示居中在上，保存按钮整行 */
.mm-sheet-modal .price-sheet-footer {
  flex-direction: column;
  align-items: stretch;
  gap: 8px;
  padding-top: 8px;
  border-top: none;
}
.mm-sheet-modal .price-sheet-footer-hint {
  text-align: center;
}
/* 价格填写框：一行两列，标题与输入框并列 */
.sheet-price-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.sheet-price-field {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
  min-width: 0;
  margin-bottom: 0;
}
.sheet-price-label {
  flex: none;
  margin-bottom: 0;
  font-size: 13px;
  line-height: 20px;
  color: #8a8a8a;
  white-space: nowrap;
}
.sheet-price-req {
  color: #8a8a8a;
}
.sheet-price-input {
  flex: 1;
  min-width: 0;
  width: auto;
}
.sheet-price-input.ant-input {
  height: 36px;
  padding: 0 10px;
  background: #f6f8fa;
  border: 1px solid #e6e6e6;
  border-radius: 8px;
  font-size: 14px;
  color: #1a1a1a;
  font-family: Menlo, Consolas, monospace;
}
.sheet-price-input.ant-input::placeholder {
  color: #b8b8b8;
}
.sheet-price-input.ant-input:hover,
.sheet-price-input.ant-input:focus {
  border-color: #37c871;
  box-shadow: none;
}
.sheet-price-input.ant-select .ant-select-selection {
  height: 36px;
  background: #f6f8fa;
  border: 1px solid #e6e6e6;
  border-radius: 8px;
  font-size: 14px;
  color: #1a1a1a;
}
.sheet-price-input.ant-select .ant-select-selection__rendered {
  height: 34px;
  line-height: 34px;
}
.sheet-price-input.ant-select .ant-select-selection-selected-value {
  line-height: 34px;
}
.sheet-price-input.ant-select .ant-select-arrow {
  margin-top: -7px;
}
.sheet-price-input.ant-select-focused .ant-select-selection,
.sheet-price-input.ant-select-open .ant-select-selection {
  border-color: #37c871;
  box-shadow: none;
}
/* 价格填写弹层：规格设置（规格类与子规格名只读，规格值可维护） */
.sheet-spec-module {
  margin-bottom: 6px;
}
.sheet-spec-module-name {
  margin-bottom: 4px;
  font-size: 14px;
  font-weight: 600;
  color: #8a8a8a;
}
.sheet-spec-value {
  padding: 4px 0;
}
.sheet-spec-value + .sheet-spec-value {
  border-top: 1px dashed #f0f0f0;
}
.sheet-spec-add {
  padding-left: 0;
}
/* 价格弹层：规格设置-常用规格值卡片（子值下方，一行三列） */
.sheet-common-values {
  margin-top: 8px;
  padding: 12px;
  background: #f6f8fa;
  border: 1px solid #ececec;
  border-radius: 8px;
}
.sheet-common-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.sheet-common-title-block {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.sheet-common-title {
  font-size: 14px;
  font-weight: 500;
  line-height: 20px;
  color: #1a1a1a;
}
.sheet-common-hint {
  font-size: 12px;
  line-height: 18px;
  color: #8a8a8a;
}
.sheet-common-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 12px;
}
.sheet-common-chip {
  box-sizing: border-box;
  min-width: 0;
  padding: 4px 8px;
  background: #e6f4ff;
  border: 1px solid #bae0ff;
  border-radius: 8px;
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 18px;
  color: #0958d9;
  text-align: center;
  word-break: break-all;
  cursor: pointer;
}
.sheet-common-chip:hover,
.sheet-common-chip:active {
  background: #d6e9ff;
  border-color: #91caff;
}
.sheet-common-off {
  margin-top: 8px;
  font-size: 12px;
  line-height: 18px;
  color: #8a8a8a;
}
/* 价格弹层：已设置规格商品为空 */
.sheet-choice-empty {
  padding: 4px 0;
  font-size: 14px;
  color: #8a8a8a;
}
/* 价格弹层：已填写组合 */
.sheet-combo-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.sheet-combo-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px;
  border: 1px solid #e6e6e6;
  border-radius: 10px;
  background: #fff;
  font-size: 14px;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.sheet-combo-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.sheet-combo-detail {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px 12px;
  font-size: 12px;
  line-height: 18px;
  color: #8a8a8a;
}
/* 编辑商品：基础信息只读行 */
.sheet-basic-row {
  display: flex;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
  font-size: 14px;
  line-height: 20px;
}
.sheet-basic-row:last-child {
  border-bottom: none;
}
.sheet-basic-label {
  flex: none;
  width: 76px;
  font-size: 13px;
  color: #8c8c8c;
}
.sheet-basic-value {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: 500;
  color: #1f2023;
  word-break: break-all;
}
/* 基础信息行内输入框：与只读值同样式，去掉边框 */
.sheet-basic-row .ant-input {
  flex: 1;
  height: 21px;
  padding: 0;
  border: none;
  box-shadow: none;
  background: transparent;
  font-size: 15px;
  font-weight: 500;
  line-height: 21px;
  color: #1f2023;
}
.sheet-basic-row .ant-input-number {
  flex: 1;
  width: auto;
  border: none;
  box-shadow: none;
  background: transparent;
}
.sheet-basic-row .ant-input-number-input {
  height: 21px;
  padding: 0;
  font-size: 15px;
  font-weight: 500;
  color: #1f2023;
}
/* 已填写/批量设置过的商品卡片：始终浅红标记；选中态绿色优先 */
.sheet-combo-row.is-batch {
  border-color: #ffa39e;
  background: #fff1f0;
}
/* 合并页：价格已填的卡片标记为绿色 */
.sheet-combo-row.is-done {
  border-color: #b7e0c0;
  background: #f6fcf7;
}
.sheet-combo-row.is-on {
  border-color: #37c871;
  background: #f2fdf7;
}
.sheet-combo-name {
  flex: 1;
  min-width: 0;
  line-height: 20px;
  color: #1a1a1a;
}
.sheet-combo-tag {
  flex: none;
  padding: 2px 10px;
  border: 1px solid #dcdcdc;
  border-radius: 999px;
  background: #fff;
  font-size: 12px;
  line-height: 18px;
  color: #8a8a8a;
  white-space: nowrap;
}
.sheet-combo-tag.is-done {
  border-color: #b7ecc9;
  background: #eefdf4;
  color: #0d6b3c;
}
/* 桌面端：弹层内容区浅灰底 + 固定高度内滚动 */
@media (min-width: 768px) {
  .price-sheet-modal .ant-modal-body {
    max-height: calc(100vh - 220px);
    overflow-y: auto;
    padding: 16px;
    background: #f2f4f7;
  }
}
/* 手机端：内容区页边距（浅灰底露出卡片）；底部留出悬浮保存按钮的高度 */
.mm-sheet-modal.price-sheet-modal .ant-modal-body {
  padding: 12px 12px 84px;
}
/* 识别结果页：规格值图片选择输入（隐藏） */
.agg-spec-image-input {
  display: none;
}
/* 识别结果页：规格值图片添加框 */
.agg-spec-img-upload {
  position: relative;
  flex: none;
  width: 26px;
  height: 26px;
  border: 1px dashed #9dc4f5;
  border-radius: 5px;
  background: #f2f8ff;
  color: #1890ff;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  cursor: pointer;
  i {
    font-size: 13px;
  }
  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }
  /* 原生文件框铺满方块：点方块等于点 input，移动端不依赖 JS 触发 */
  .agg-spec-img-file {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    opacity: 0;
    font-size: 0;
    cursor: pointer;
    z-index: 2;
  }
}
/* ===== 识别结果与价格合并页 ===== */
/* 图片编辑框：顶部计数/关闭，中部裁剪框，底部角度、缩略图与识别按钮 */
.agg-image-editor {
  display: flex;
  flex-direction: column;
  background: #0d0f12;
  color: #fff;
  border-radius: 12px;
  overflow: hidden;
}
.agg-editor-head {
  flex: none;
  height: 44px;
  display: flex;
  align-items: center;
  padding: 0 12px 0 16px;
}
.agg-editor-count {
  font-size: 13px;
  letter-spacing: 1.5px;
  color: rgba(255, 255, 255, 0.9);
}
.agg-editor-close {
  margin-left: auto;
  padding: 6px;
  font-size: 18px;
  color: #fff;
}
.agg-editor-hint {
  flex: none;
  padding: 0 16px 6px;
  font-size: 11px;
  line-height: 16px;
  color: rgba(255, 255, 255, 0.5);
}
.agg-editor-stage {
  position: relative;
  height: 52vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #000;
  touch-action: none;
  user-select: none;
}
.agg-editor-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
  transform-origin: center center;
  will-change: transform;
}
.agg-editor-loading {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}
/* 固定裁剪框：框外压暗，九宫格 + 四角手柄 */
.agg-editor-crop {
  position: absolute;
  left: 15%;
  right: 15%;
  top: 11%;
  bottom: 11%;
  border: 1.5px solid #4da3ff;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.52);
  pointer-events: none;
}
.agg-editor-crop-line {
  position: absolute;
  background: rgba(255, 255, 255, 0.3);
}
.agg-editor-crop-line.is-v {
  top: 0;
  bottom: 0;
  width: 1px;
}
.agg-editor-crop-line.is-h {
  left: 0;
  right: 0;
  height: 1px;
}
.agg-editor-crop-corner {
  position: absolute;
  width: 15px;
  height: 15px;
  border: 0 solid #4da3ff;
}
.agg-editor-crop-corner.is-tl {
  left: -2px;
  top: -2px;
  border-left-width: 3px;
  border-top-width: 3px;
}
.agg-editor-crop-corner.is-tr {
  right: -2px;
  top: -2px;
  border-right-width: 3px;
  border-top-width: 3px;
}
.agg-editor-crop-corner.is-bl {
  left: -2px;
  bottom: -2px;
  border-left-width: 3px;
  border-bottom-width: 3px;
}
.agg-editor-crop-corner.is-br {
  right: -2px;
  bottom: -2px;
  border-right-width: 3px;
  border-bottom-width: 3px;
}
.agg-editor-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  z-index: 2;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.agg-editor-arrow.is-left {
  left: 10px;
}
.agg-editor-arrow.is-right {
  right: 10px;
}
/* 底部缩略图条：多图切换，末尾＋继续添加 */
.agg-editor-thumbs {
  flex: none;
  display: flex;
  gap: 8px;
  padding: 8px 12px 6px;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}
.agg-editor-thumbs::-webkit-scrollbar {
  display: none;
}
.agg-editor-thumb {
  position: relative;
  flex: none;
  width: 54px;
  height: 54px;
  border: 2px solid transparent;
  border-radius: 7px;
  overflow: hidden;
  opacity: 0.68;
  cursor: pointer;
}
.agg-editor-thumb.is-active {
  border-color: #1890ff;
  opacity: 1;
}
.agg-editor-thumb img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
/* 缩略图右上角删除按钮：点击直接删除该图片，不触发选中 */
.agg-editor-thumb-del {
  position: absolute;
  top: 2px;
  right: 2px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  padding: 0;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
  font-size: 10px;
  line-height: 1;
  cursor: pointer;
}
.agg-editor-thumb-del:hover {
  background: #ff4d4f;
  border-color: #ff4d4f;
}
.agg-editor-thumb-del .anticon {
  font-size: 9px;
}
.agg-editor-add {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  width: 54px;
  height: 54px;
  border: 1px dashed rgba(255, 255, 255, 0.35);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.85);
  font-size: 10px;
  cursor: pointer;
}
.agg-editor-add .anticon {
  font-size: 16px;
  color: #4da3ff;
}
.agg-editor-tip {
  flex: none;
  padding: 0 16px 2px;
  font-size: 11px;
  line-height: 16px;
  color: rgba(255, 255, 255, 0.45);
}
.agg-editor-actions {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px 14px;
}
.agg-editor-reset {
  width: 76px;
  height: 44px;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 22px;
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  cursor: pointer;
}
.agg-editor-recognize {
  flex: 1;
  height: 44px;
  border: 0;
  border-radius: 22px;
  background: #1890ff;
  color: #fff;
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 3px;
  box-shadow: 0 6px 16px rgba(24, 144, 255, 0.35);
  cursor: pointer;
}
.agg-editor-recognize[disabled] {
  opacity: 0.55;
  cursor: default;
}
/* 图片来源选择：底部弹层（相册多选 / 拍照） */
.agg-picker-wrap {
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.agg-picker-wrap .ant-modal {
  top: 0;
  margin: 0;
  padding-bottom: 0;
  width: 100%;
  max-width: 520px;
}
.agg-picker-wrap .ant-modal-content {
  border-radius: 18px 18px 0 0;
}
.agg-picker-wrap .ant-modal-body {
  padding: 14px 14px 16px;
}
.agg-picker-head {
  display: flex;
  align-items: center;
}
.agg-picker-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2023;
}
.agg-picker-close {
  margin-left: auto;
  padding: 4px;
  font-size: 17px;
  color: #98a2b3;
}
.agg-picker-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 17px;
  color: #98a2b3;
}
.agg-picker-grid {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}
.agg-picker-tile {
  flex: 1;
  height: 96px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  border: 1px dashed #c7d2e3;
  border-radius: 12px;
  background: #f7f9fc;
  font-size: 13px;
  color: #445064;
  cursor: pointer;
}
.agg-picker-ico {
  font-size: 22px;
  color: #1890ff;
}
.agg-picker-sub {
  font-size: 11px;
  color: #98a2b3;
}
.agg-picker-cancel {
  width: 100%;
  height: 44px;
  margin-top: 12px;
  border: 1px solid #e5e8ee;
  border-radius: 22px;
  background: #fff;
  color: #595959;
  font-size: 15px;
  cursor: pointer;
}
/* 属性选择弹层：手机端底部弹起，桌面端居中 */
@media (max-width: 767px) {
  /* 底部弹起：只调整弹层位置，不覆盖 a-modal 的显示/隐藏开关，避免关闭后残留透明层 */
  .agg-attr-modal-wrap .ant-modal {
    top: auto;
    bottom: 0;
    margin: 0 auto;
    padding-bottom: 0;
    width: 100% !important;
    max-width: 100% !important;
  }
  .agg-attr-modal-wrap .ant-modal-content {
    border-radius: 18px 18px 0 0;
  }
}
.agg-attr-modal-wrap .ant-modal-body {
  padding: 14px 14px calc(16px + env(safe-area-inset-bottom, 0px));
}
.agg-attr-sheet {
  color: #1f2023;
}
.agg-attr-head {
  display: flex;
  align-items: center;
}
.agg-attr-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2023;
}
.agg-attr-close {
  margin-left: auto;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #98a2b3;
  font-size: 18px;
  cursor: pointer;
}
.agg-attr-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 17px;
  color: #98a2b3;
}
.agg-attr-block {
  margin-top: 14px;
}
.agg-attr-label {
  font-size: 13px;
  font-weight: 600;
  color: #4a5160;
}
.agg-attr-req {
  color: #f5222d;
  margin-left: 2px;
}
.agg-attr-block .ant-select {
  margin-top: 7px;
}
.agg-attr-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}
.agg-attr-chip {
  height: 32px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: 1px solid #e3e6eb;
  border-radius: 16px;
  background: #fff;
  font-size: 13px;
  color: #445064;
  cursor: pointer;
  user-select: none;
}
.agg-attr-chip.is-on {
  border-color: #91d5ff;
  background: #e6f7ff;
  color: #1890ff;
}
.agg-attr-chip-tick {
  font-size: 11px;
}
.agg-attr-hint {
  margin-top: 10px;
  font-size: 11px;
  line-height: 16px;
  color: #98a2b3;
}
.agg-attr-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}
.agg-attr-cancel {
  width: 104px;
  height: 46px;
  border: 1px solid #e5e8ee;
  border-radius: 23px;
  background: #fff;
  color: #595959;
  font-size: 15px;
  cursor: pointer;
}
.agg-attr-confirm {
  flex: 1;
  height: 46px;
  border: 0;
  border-radius: 23px;
  background: #1890ff;
  color: #fff;
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 2px;
  box-shadow: 0 8px 20px rgba(24, 144, 255, 0.32);
  cursor: pointer;
}
.agg-attr-confirm[disabled] {
  background: #b9d5f7;
  box-shadow: none;
  cursor: not-allowed;
}
/* 角度刻度尺：左右拖动微调，黄色游标指示当前角度 */
.agg-image-angle {
  flex: none;
  position: relative;
  height: 46px;
  margin: 8px 12px 12px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.94);
  border-radius: 10px;
  touch-action: none;
  user-select: none;
  cursor: ew-resize;
}
.agg-image-angle-ruler {
  position: absolute;
  inset: 0;
  will-change: transform;
  pointer-events: none;
}
.agg-image-angle-tick {
  position: absolute;
  top: 50%;
  width: 1px;
  height: 10px;
  margin-top: -3px;
  background: #c9d0db;
  transform: translateX(-50%);
  pointer-events: none;
}
.agg-image-angle-tick.is-major {
  height: 18px;
  margin-top: -7px;
  background: #98a1b0;
}
.agg-image-angle-cursor {
  position: absolute;
  left: 50%;
  top: 6px;
  bottom: 6px;
  width: 2px;
  margin-left: -1px;
  background: #f5b301;
  pointer-events: none;
}
.agg-image-angle-value {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  padding-left: 6px;
  font-size: 11px;
  color: #5b6678;
  background: rgba(255, 255, 255, 0.92);
  pointer-events: none;
}
/* 规格值列表下方：添加规格值虚线按钮 */
.agg-spec-add-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  width: 100%;
  height: 32px;
  margin: 2px 0 0;
  padding: 0;
  border: 1px dashed #9cc7ff;
  border-radius: 9px;
  background: #f7fbff;
  color: #1890ff;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
}
.agg-spec-add-btn:active {
  background: #eef6ff;
}
/* 合并页价格卡片：与上方规格卡片留出间距，四周圆角 */
.agg-price-sheet {
  margin-top: 8px;
}
.mm-sheet-modal.agg-sheet-modal .agg-sheet-card.agg-price-sheet {
  border-radius: 16px;
}
.agg-price-hint {
  margin-top: 6px;
  font-size: 12px;
  line-height: 18px;
  color: #8a9099;
}
.agg-price-selected {
  font-size: 12px;
  font-weight: 400;
  color: #98a0aa;
}
/* 合并页价格进度：左进度条 + 右批量设置（无卡片背景、无提示文本） */
.agg-price-progress {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 14px 0 4px;
}
.agg-price-progress-main {
  flex: 1;
  min-width: 0;
}
.agg-price-progress-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 6px;
}
.agg-price-progress-title {
  font-size: 13px;
  font-weight: 500;
  color: #4a5160;
}
.agg-price-progress-num {
  font-size: 12px;
  color: #8a9099;
}
.agg-price-progress-num b {
  font-size: 15px;
  font-weight: 600;
  color: #1890ff;
}
.agg-price-progress-track {
  height: 6px;
  border-radius: 999px;
  background: #eef0f3;
  overflow: hidden;
}
.agg-price-progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #4dabff, #1890ff);
  transition: width 0.25s ease;
}
.agg-price-batch-btn {
  flex: none;
  height: 34px;
  padding: 0 13px;
  border: 1px solid #1890ff;
  border-radius: 8px;
  background: #fff;
  color: #1890ff;
  font-size: 13px;
  font-weight: 500;
}
/* 识别原图查看弹层：透明内容区，遮罩深色 */
.agg-lightbox-wrap .ant-modal-mask {
  background: rgba(0, 0, 0, 0.9);
}
.agg-lightbox-wrap .ant-modal-content {
  background: transparent;
  box-shadow: none;
}
.agg-lightbox-wrap .ant-modal-body {
  padding: 0;
  background: transparent;
}
</style>
