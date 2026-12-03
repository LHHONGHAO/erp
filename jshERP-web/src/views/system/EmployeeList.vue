<template>
  <div class="employee-list-page">
    <!-- ==================== 手机端：标准手机页面（与角色管理一致） ==================== -->
    <mobile-search-page
      v-if="isNarrowScreen"
      v-model="mobileKeyword"
      title="员工管理"
      placeholder="搜索员工姓名"
      scroll-body
      :filter-visible.sync="mobileFilterVisible"
      @back="$router.back()"
      @search="mobileSearch"
      @filter-clear="resetMobileFilter">
      <template #actions>
        <mobile-header-actions :actions="mobileHeaderActions" />
      </template>

      <div class="em-mobile">
        <div v-if="loading" class="em-loading">加载中...</div>
        <div class="em-split">
          <!-- 左侧：员工姓名 -->
          <aside class="em-side">
            <button
              v-for="item in dataSource"
              :key="item.id"
              type="button"
              class="em-person"
              :class="{ active: mobileEmployee && mobileEmployee.id === item.id }"
              @click="selectMobileEmployee(item)">{{ item.name }}</button>
            <div v-if="!loading && dataSource.length === 0" class="em-side-empty">暂无员工</div>
          </aside>

          <!-- 右侧：员工详情与操作 -->
          <main class="em-main">
            <template v-if="mobileEmployee">
              <section class="em-card">
                <div class="em-card-head">
                  <span class="em-name">{{ mobileEmployee.name }}</span>
                  <span class="em-tag" :class="{ off: !mobileEmployee.enabled }">{{ mobileEmployee.enabled ? '启用' : '停用' }}</span>
                </div>
                <div class="em-row"><span class="em-k">工号</span><span class="em-v">{{ mobileEmployee.empNo || '-' }}</span></div>
                <div class="em-row"><span class="em-k">手机号</span><span class="em-v">{{ mobileEmployee.phone || '-' }}</span></div>
                <div class="em-row"><span class="em-k">部门</span><span class="em-v">{{ mobileEmployee.department || '-' }}</span></div>
                <div class="em-row"><span class="em-k">岗位</span><span class="em-v">{{ mobileEmployee.position || '-' }}</span></div>
                <div class="em-row"><span class="em-k">入职日期</span><span class="em-v">{{ mobileEmployee.entryDate || '-' }}</span></div>
                <div class="em-row"><span class="em-k">备注</span><span class="em-v">{{ mobileEmployee.remark || '-' }}</span></div>
              </section>

              <section class="em-card">
                <div class="em-actions">
                  <button type="button" class="em-action" @click="handleEdit(mobileEmployee)">编辑</button>
                  <button type="button" class="em-action" @click="toggleMobileStatus">{{ mobileEmployee.enabled ? '停用' : '启用' }}</button>
                </div>
              </section>
            </template>
            <div v-else class="em-main-empty">请选择左侧员工</div>
          </main>
        </div>
      </div>

      <template #filter-extra>
        <div class="em-filter-field">
          <span class="em-filter-label">手机号</span>
          <a-input v-model="queryParam.phone" placeholder="请输入手机号" allow-clear />
        </div>
        <div class="em-filter-field">
          <span class="em-filter-label">部门</span>
          <a-input v-model="queryParam.department" placeholder="请输入部门" allow-clear />
        </div>
        <div class="em-filter-field">
          <span class="em-filter-label">状态</span>
          <a-select v-model="queryParam.enabled" placeholder="全部状态" allow-clear style="width:100%">
            <a-select-option value="1">启用</a-select-option>
            <a-select-option value="0">停用</a-select-option>
          </a-select>
        </div>
        <a-button block type="primary" @click="applyMobileFilter">确定</a-button>
      </template>

      <template #overlay>
        <employee-modal ref="modalForm" @ok="modalFormOk"></employee-modal>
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
  </div>
</template>

<script>
  import EmployeeModal from './modules/EmployeeModal'
  import MobileSearchPage from '@/components/mobile/MobileSearchPage'
  import MobileHeaderActions from '@/components/mobile/MobileHeaderActions'
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'

  export default {
    name: 'EmployeeList',
    mixins: [JeecgListMixin],
    components: {
      EmployeeModal,
      MobileSearchPage,
      MobileHeaderActions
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
        },
        // ==================== 手机端状态 ====================
        isNarrowScreen: false,
        mobileKeyword: '',
        mobileFilterVisible: false,
        mobileEmployee: null
      }
    },
    computed: {
      // 手机端顶栏操作：新增 / 删除 / 启用 / 停用
      mobileHeaderActions () {
        const can = this.btnEnableList || ''
        return [
          { key: 'add', icon: 'plus', title: '新增', primary: true, visible: can.indexOf(1) > -1, click: this.handleAdd },
          { key: 'delete', icon: 'delete', title: '删除', visible: can.indexOf(1) > -1, click: this.batchDel },
          { key: 'enable', icon: 'check-square', title: '启用', visible: can.indexOf(1) > -1, click: () => this.batchSetStatus(true) },
          { key: 'disable', icon: 'close-square', title: '停用', visible: can.indexOf(1) > -1, click: () => this.batchSetStatus(false) }
        ]
      }
    },
    mounted () {
      this.isNarrowScreen = window.innerWidth <= 768
      this._onResize = () => {
        const mobile = window.innerWidth <= 768
        if (mobile === this.isNarrowScreen) return
        this.isNarrowScreen = mobile
        if (mobile) this.$nextTick(this.syncMobileEmployee)
      }
      window.addEventListener('resize', this._onResize)
      this.$nextTick(() => {
        if (this.isNarrowScreen) this.syncMobileEmployee()
      })
    },
    beforeDestroy () {
      window.removeEventListener('resize', this._onResize)
    },
    methods: {
      handleEdit (record) {
        this.$refs.modalForm.edit(record)
        this.$refs.modalForm.title = '编辑员工'
        this.$refs.modalForm.disableSubmit = false
        if (this.btnEnableList.indexOf(1) === -1) {
          this.$refs.modalForm.isReadOnly = true
        }
      },

      /* ==================== 手机端逻辑 ==================== */
      loadData (arg) {
        const p = JeecgListMixin.methods.loadData.call(this, arg)
        if (p && p.then) {
          p.then(() => {
            if (this.isNarrowScreen) this.$nextTick(this.syncMobileEmployee)
          })
        }
        return p
      },
      /** 列表刷新后同步当前选中的员工 */
      syncMobileEmployee () {
        if (!this.isNarrowScreen) return
        const list = this.dataSource || []
        if (!list.length) {
          this.mobileEmployee = null
          this.selectedRowKeys = []
          return
        }
        const curId = this.mobileEmployee ? this.mobileEmployee.id : null
        let found = null
        for (let i = 0; i < list.length; i++) {
          if (list[i].id === curId) {
            found = list[i]
            break
          }
        }
        if (found) {
          this.mobileEmployee = found
        } else {
          this.selectMobileEmployee(list[0])
        }
      },
      /** 选中员工 */
      selectMobileEmployee (employee) {
        if (!employee) return
        this.mobileEmployee = employee
        this.selectedRowKeys = [employee.id]
      },
      /** 切换当前员工启用/停用状态 */
      toggleMobileStatus () {
        if (!this.mobileEmployee) return
        this.selectedRowKeys = [this.mobileEmployee.id]
        this.batchSetStatus(!this.mobileEmployee.enabled)
      },
      mobileSearch () {
        this.queryParam.name = (this.mobileKeyword || '').trim()
        this.loadData(1)
      },
      applyMobileFilter () {
        this.mobileFilterVisible = false
        this.loadData(1)
      },
      resetMobileFilter () {
        this.mobileFilterVisible = false
        this.mobileKeyword = ''
        this.queryParam.name = ''
        this.queryParam.phone = ''
        this.queryParam.department = ''
        this.queryParam.enabled = undefined
        this.loadData(1)
      }
    }
  }
</script>

<style scoped>
  @import '~@assets/less/common.less'

  .employee-list-page {
    min-height: 100%;
  }

  /* ==================== 手机端 ==================== */
  .em-mobile {
    padding: 12px 12px 0;
    box-sizing: border-box;
  }
  .em-loading {
    padding: 6px 0 10px;
    text-align: center;
    font-size: 13px;
    color: #999;
  }
  .em-split {
    display: flex;
    gap: 8px;
    align-items: flex-start;
  }
  .em-side {
    width: 96px;
    flex: 0 0 96px;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .em-person {
    width: 100%;
    padding: 10px 8px;
    box-sizing: border-box;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    background: #fff;
    color: #8c8c8c;
    font-size: 14px;
    line-height: 20px;
    text-align: left;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    cursor: pointer;
    transition: background .12s ease, color .12s ease, border-color .12s ease;
  }
  .em-person.active {
    background: #1890ff;
    border-color: #1890ff;
    color: #fff;
    font-weight: 500;
  }
  .em-side-empty {
    padding: 12px 4px;
    text-align: center;
    font-size: 12px;
    color: #999;
  }
  .em-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .em-main-empty {
    padding: 24px 0;
    text-align: center;
    font-size: 13px;
    color: #999;
    background: #fff;
    border-radius: 12px;
  }
  .em-card {
    background: #fff;
    border: 1px solid #f0f0f0;
    border-radius: 12px;
    padding: 12px;
    box-sizing: border-box;
  }
  .em-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }
  .em-name {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 16px;
    font-weight: 600;
    color: #222;
  }
  .em-tag {
    flex: 0 0 auto;
    padding: 0 8px;
    line-height: 20px;
    border-radius: 10px;
    background: #e6f7ff;
    color: #1890ff;
    font-size: 12px;
  }
  .em-tag.off {
    background: #fff7e6;
    color: #fa8c16;
  }
  .em-row {
    display: flex;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    line-height: 18px;
    color: #8c8c8c;
  }
  .em-row + .em-row {
    margin-top: 4px;
  }
  .em-k {
    flex: 0 0 auto;
  }
  .em-v {
    min-width: 0;
    text-align: right;
    color: #333;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .em-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
  }
  .em-action {
    height: 38px;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    background: #f5f5f5;
    color: #333;
    font-size: 14px;
    cursor: pointer;
    transition: background .12s ease, color .12s ease, border-color .12s ease;
  }
  .em-action:hover {
    background: #e6f7ff;
    border-color: #1890ff;
    color: #1890ff;
  }
  .em-filter-field {
    margin-bottom: 12px;
  }
  .em-filter-label {
    display: block;
    margin-bottom: 6px;
    font-size: 13px;
    color: #666;
  }
</style>
