<template>
  <a-modal
    title="表单数据"
    :visible="visible"
    :width="'100%'"
    :maskClosable="true"
    :zIndex="3020"
    wrapClassName="lem-form-sheet-wrap"
    @cancel="$emit('cancel')"
  >
    <div class="lem-form-search">
      <a-input :value="keyword" placeholder="搜索字段" allowClear @change="$emit('update:keyword', $event.target.value)" />
    </div>

    <!-- 数据字段选择（按分组） -->
    <div class="lem-form-section">
      <div class="lem-form-section-title">数据字段选择</div>
      <div v-for="group in fieldGroups" :key="group.name" class="lem-form-group">
        <div class="lem-form-group-head">
          <a-checkbox
            :checked="group.checked"
            :indeterminate="group.indeterminate"
            @change="$emit('toggle-group', group)"
          />
          <span class="lem-form-group-name">{{ group.name }}</span>
          <span class="lem-form-group-count">{{ group.selectedCount }}/{{ group.count }}</span>
        </div>
        <div
          v-for="item in group.items"
          :key="item.key"
          class="lem-form-row"
          @click="$emit('toggle-item', item)"
        >
          <a-checkbox :checked="item.checked" @click.stop @change="$emit('toggle-item', item)" />
          <span class="lem-form-row-label">{{ item.label }}</span>
          <span class="lem-form-row-value">{{ item.valueText }}</span>
        </div>
      </div>
    </div>

    <div v-if="!fieldGroups.length" class="lem-form-empty">没有匹配的字段</div>
    <template slot="footer">
      <a-button type="primary" block @click="$emit('confirm')">确定</a-button>
    </template>
  </a-modal>
</template>

<script>
  /** 标准「表单数据」数据表：数据字段选择，供各表单复用；类别规格按标准配置自动生效 */
  export default {
    name: 'LabelFormDataSheet',
    props: {
      visible: { type: Boolean, default: false },
      keyword: { type: String, default: '' },
      fieldGroups: { type: Array, default: function() { return [] } }
    }
  }
</script>

<style>
.lem-form-sheet-wrap {
  display: flex;
  align-items: flex-end;
}

.lem-form-sheet-wrap .ant-modal {
  position: relative;
  top: auto;
  bottom: 0;
  width: 100% !important;
  max-width: 100%;
  margin: 0;
  padding-bottom: 0;
}

.lem-form-sheet-wrap .ant-modal-content {
  border-radius: 16px 16px 0 0;
  padding-bottom: env(safe-area-inset-bottom);
  overflow: hidden;
}

.lem-form-sheet-wrap .ant-modal-header {
  border-radius: 16px 16px 0 0;
  border-bottom: none;
  padding: 10px 16px 2px;
}

.lem-form-sheet-wrap .ant-modal-title {
  text-align: center;
  font-size: 15px;
}

.lem-form-sheet-wrap .ant-modal-body {
  padding: 4px 16px;
  max-height: 62vh;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.lem-form-sheet-wrap .ant-modal-footer {
  padding: 8px 16px 10px;
  border-top: 1px solid #f0f0f0;
}

.lem-form-sheet-wrap .ant-modal-footer .ant-btn {
  width: 100%;
  height: 40px;
  border-radius: 20px;
}

.lem-form-search {
  margin-bottom: 8px;
}

.lem-form-section {
  margin-bottom: 14px;
}

.lem-form-section-title {
  padding: 6px 2px 4px;
  font-size: 12px;
  font-weight: 600;
  color: #999;
}

.lem-form-group {
  margin-bottom: 10px;
}

.lem-form-group-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 2px;
  border-bottom: 1px solid #f0f0f0;
}

.lem-form-group-name {
  flex: 1 1 auto;
  font-size: 13px;
  font-weight: 600;
  color: #333;
}

.lem-form-group-count {
  flex: none;
  font-size: 11px;
  color: #999;
}

.lem-form-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 2px;
}

.lem-form-row-label {
  flex: none;
  max-width: 56%;
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lem-form-row-value {
  flex: 1 1 auto;
  min-width: 0;
  font-size: 12px;
  color: #999;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lem-form-empty {
  padding: 24px 0;
  text-align: center;
  font-size: 13px;
  color: #999;
}
</style>
