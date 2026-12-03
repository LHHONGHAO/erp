<template>
  <a-row :gutter="24">
    <a-col :md="24">
      <a-card :style="cardStyle" :bordered="false">
        <!-- 查询区域 -->
        <div class="table-page-search-wrapper">
          <a-form layout="inline" @keyup.enter.native="searchQuery">
            <a-row :gutter="24">
              <a-col :md="6" :sm="24">
                <a-form-item label="姓名" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入姓名查询" v-model="queryParam.name"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="手机号" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入手机号查询" v-model="queryParam.phone"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="部门" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入部门查询" v-model="queryParam.department"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="状态" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-select placeholder="请选择状态" allow-clear v-model="queryParam.enabled">
                    <a-select-option value="1">启用</a-select-option>
                    <a-select-option value="0">停用</a-select-option>
                  </a-select>
                </a-form-item>
              </a-col>
              <span style="float: left;overflow: hidden;" class="table-page-search-submitButtons">
                <a-col :md="6" :sm="24">
                  <a-button type="primary" @click="searchQuery">查询</a-button>
                  <a-button style="margin-left: 8px" @click="searchReset">重置</a-button>
                </a-col>
              </span>
            </a-row>
          </a-form>
        </div>
        <!-- 操作按钮区域 -->
        <div class="table-operator" style="margin-top: 5px">
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleAdd" type="primary" icon="plus">新增</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchDel" icon="delete">删除</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(true)" icon="check-square">启用</a-button>
          <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(false)" icon="close-square">停用</a-button>
        </div>
        <!-- table区域-begin -->
        <div>
          <a-table
            ref="table"
            size="middle"
            bordered
            rowKey="id"
            :columns="columns"
            :dataSource="dataSource"
            :pagination="ipagination"
            :scroll="scroll"
            :loading="loading"
            :rowSelection="{selectedRowKeys: selectedRowKeys, onChange: onSelectChange}"
            @change="handleTableChange">
            <span slot="action" slot-scope="text, record">
              <a @click="handleEdit(record)">编辑</a>
              <a-divider v-if="btnEnableList.indexOf(1)>-1" type="vertical" />
              <a-popconfirm v-if="btnEnableList.indexOf(1)>-1" title="确定删除吗?" @confirm="() => handleDelete(record.id)">
                <a>删除</a>
              </a-popconfirm>
            </span>
            <template slot="customRenderFlag" slot-scope="enabled">
              <a-tag v-if="enabled" color="green">启用</a-tag>
              <a-tag v-if="!enabled" color="orange">停用</a-tag>
            </template>
          </a-table>
        </div>
        <!-- table区域-end -->
        <employee-modal ref="modalForm" @ok="modalFormOk"></employee-modal>
      </a-card>
    </a-col>
  </a-row>
</template>

<script>
  import EmployeeModal from './modules/EmployeeModal'
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'

  export default {
    name: 'EmployeeList',
    mixins: [JeecgListMixin],
    components: {
      EmployeeModal
    },
    data () {
      return {
        labelCol: {
          span: 6
        },
        wrapperCol: {
          span: 17,
          offset: 1
        },
        queryParam: {
          name: '',
          phone: '',
          department: '',
          enabled: undefined
        },
        columns: [
          {
            title: '#',
            dataIndex: '',
            key: 'rowIndex',
            width: 40,
            align: 'center',
            customRender: function (t, r, index) {
              return parseInt(index) + 1
            }
          },
          {
            title: '操作',
            dataIndex: 'action',
            align: 'center',
            width: 110,
            fixed: 'right',
            scopedSlots: { customRender: 'action' }
          },
          { title: '工号', align: 'left', dataIndex: 'empNo', width: 100, ellipsis: true },
          { title: '姓名', align: 'left', dataIndex: 'name', width: 120, ellipsis: true },
          { title: '手机号', align: 'left', dataIndex: 'phone', width: 130 },
          { title: '部门', align: 'left', dataIndex: 'department', width: 140, ellipsis: true },
          { title: '岗位', align: 'left', dataIndex: 'position', width: 140, ellipsis: true },
          { title: '入职日期', dataIndex: 'entryDate', width: 120 },
          {
            title: '状态',
            dataIndex: 'enabled',
            width: 80,
            align: 'center',
            scopedSlots: { customRender: 'customRenderFlag' }
          },
          { title: '备注', dataIndex: 'remark', width: 180, ellipsis: true }
        ],
        url: {
          list: '/employee/list',
          delete: '/employee/delete',
          deleteBatch: '/employee/deleteBatch',
          batchSetStatusUrl: '/employee/batchSetStatus'
        }
      }
    },
    methods: {
      handleEdit (record) {
        this.$refs.modalForm.edit(record)
        this.$refs.modalForm.title = '编辑员工'
        this.$refs.modalForm.disableSubmit = false
        if (this.btnEnableList.indexOf(1) === -1) {
          this.$refs.modalForm.isReadOnly = true
        }
      }
    }
  }
</script>

<style scoped>
  @import '~@assets/less/common.less'
</style>
