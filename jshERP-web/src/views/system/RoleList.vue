<template>
  <div class="role-list-page">
    <!-- ==================== 手机端：标准手机页面 ==================== -->
    <mobile-search-page
      v-if="isNarrowScreen"
      v-model="mobileKeyword"
      title="角色管理"
      placeholder="搜索角色名称"
      scroll-body
      :filter-visible.sync="mobileFilterVisible"
      @back="$router.back()"
      @search="mobileSearch"
      @filter-clear="resetMobileFilter">
      <template #actions>
        <mobile-header-actions :actions="mobileHeaderActions" />
      </template>

      <div class="rl-mobile">
        <div v-if="loading" class="rl-loading">加载中...</div>
        <div class="rl-split">
          <!-- 左侧：角色名称按钮 -->
          <aside class="rl-side">
            <button
              v-for="role in dataSource"
              :key="role.id"
              type="button"
              class="rl-role"
              :class="{ active: mobileRole && mobileRole.id === role.id }"
              @click="selectMobileRole(role)">{{ role.name }}</button>
            <div v-if="!loading && dataSource.length === 0" class="rl-side-empty">暂无角色</div>
          </aside>

          <!-- 右侧：角色详情与操作卡片 -->
          <main class="rl-main">
            <template v-if="mobileRole">
              <section class="rl-card">
                <div class="rl-card-head">
                  <span class="rl-role-name">{{ mobileRole.name }}</span>
                  <span class="rl-tag" :class="{ off: !mobileRole.enabled }">{{ mobileRole.enabled ? '启用' : '禁用' }}</span>
                </div>
                <div class="rl-row"><span class="rl-k">数据类型</span><span class="rl-v">{{ mobileRole.type || '-' }}</span></div>
                <div class="rl-row"><span class="rl-k">价格屏蔽</span><span class="rl-v">{{ mobileRole.priceLimitStr || '无' }}</span></div>
                <div class="rl-row"><span class="rl-k">备注</span><span class="rl-v">{{ mobileRole.description || '-' }}</span></div>
                <div class="rl-row"><span class="rl-k">排序</span><span class="rl-v">{{ mobileRole.sort }}</span></div>
              </section>

              <section class="rl-card">
                <div class="rl-actions">
                  <button type="button" class="rl-action" :class="{ active: mobileSection === 'menu' }" @click="toggleMobileSection('menu')">分配菜单</button>
                  <button type="button" class="rl-action" :class="{ active: mobileSection === 'btn' }" @click="toggleMobileSection('btn')">分配按钮</button>
                </div>
              </section>

              <!-- 菜单权限卡片 -->
              <section v-if="mobileSection === 'menu'" class="rl-card">
                <div class="rl-section-head">
                  <span class="rl-section-title">菜单权限</span>
                  <span class="rl-section-sub">已选 {{ mobileMenuKeys.length }} 项</span>
                </div>
                <div v-if="mobileMenuOptions.length" class="rl-grid">
                  <button
                    v-for="m in mobileMenuOptions"
                    :key="m.key"
                    type="button"
                    class="rl-perm"
                    :class="{ selected: mobileMenuKeys.indexOf(m.key) > -1 }"
                    @click="toggleMobileMenu(m.key)">{{ m.title }}</button>
                </div>
                <div v-else class="rl-empty">该角色暂无可分配菜单</div>
                <a-button class="rl-save" block type="primary" :loading="mobileSavingMenu" @click="saveMobileMenu">保存菜单权限</a-button>
              </section>

              <!-- 按钮权限卡片 -->
              <section v-if="mobileSection === 'btn'" class="rl-card">
                <div class="rl-section-head">
                  <span class="rl-section-title">按钮权限</span>
                  <span class="rl-section-sub">已选 {{ mobileBtnCount }} 项</span>
                </div>
                <div v-if="mobileBtnRows.length" class="rl-grid">
                  <button
                    v-for="b in mobileBtnOptions"
                    :key="b.code"
                    type="button"
                    class="rl-perm"
                    :class="{ selected: !!mobileBtnSelected[b.code] }"
                    @click="toggleMobileBtn(b.code)">{{ b.label }}</button>
                </div>
                <div v-else class="rl-empty">请先为该角色分配菜单</div>
                <a-button class="rl-save" block type="primary" :loading="mobileSavingBtn" :disabled="!mobileBtnRows.length" @click="saveMobileBtns">保存按钮权限</a-button>
              </section>
            </template>
            <div v-else class="rl-main-empty">请选择左侧角色</div>
          </main>
        </div>
      </div>

      <template #filter-extra>
        <div class="rl-filter-field">
          <span class="rl-filter-label">备注</span>
          <a-input v-model="queryParam.description" placeholder="请输入备注" allow-clear />
        </div>
        <a-button block type="primary" @click="applyMobileFilter">确定</a-button>
      </template>

      <template #overlay>
        <role-modal ref="modalForm" @ok="modalFormOk"></role-modal>
      </template>
    </mobile-search-page>

    <!-- ==================== 电脑端布局（保持原样） ==================== -->
    <a-row v-else :gutter="24">
      <a-col :md="24">
        <a-card :style="cardStyle" :bordered="false">
          <!-- 查询区域 -->
          <div class="table-page-search-wrapper">
            <!-- 搜索区域 -->
            <a-form layout="inline" @keyup.enter.native="searchQuery">
              <a-row :gutter="24">
                <a-col :md="6" :sm="24">
                  <a-form-item label="角色名称" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入角色名称查询" v-model="queryParam.name"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="备注" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入备注查询" v-model="queryParam.description"></a-input>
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
          <div class="table-operator"  style="margin-top: 5px">
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleAdd" type="primary" icon="plus">新增</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchDel" icon="delete">删除</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(true)" icon="check-square">启用</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(false)" icon="close-square">禁用</a-button>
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
                <a @click="handleSetFunction(record)">分配菜单</a>
                <a-divider type="vertical" />
                <a @click="handleSetPushBtn(record.id, record.name)">分配按钮</a>
                <a-divider type="vertical" />
                <a @click="handleEdit(record)">编辑</a>
                <a-divider v-if="btnEnableList.indexOf(1)>-1" type="vertical" />
                <a-popconfirm v-if="btnEnableList.indexOf(1)>-1" title="确定删除吗?" @confirm="() => handleDelete(record.id)">
                  <a>删除</a>
                </a-popconfirm>
                <a-modal v-model="roleModalVisible" title="操作提示" @ok="handleRoleTip">
                  <p>保存角色已经操作成功！现在继续<b>分配菜单</b>吗？</p>
                </a-modal>
              </span>
              <span slot="typeTitle">
                数据类型
                <a-tooltip title="1、全部数据-该角色对应的用户可以看到全部单据；2、本部门数据-该角色对应的用户可以看到自己所在部门的全部单据；
                  3、个人数据-该角色对应的用户只可以看到自己的单据。单据是指采购入库、销售出库等">
                  <a-icon type="question-circle" />
                </a-tooltip>
              </span>
              <span slot="priceLimitTitle">
                价格屏蔽
                <a-tooltip title="价格屏蔽支持多选，可以对首页和单据进行价格屏蔽，还可以对商品库存和进销存统计报表进行成本价屏蔽">
                  <a-icon type="question-circle" />
                </a-tooltip>
              </span>
              <!-- 状态渲染模板 -->
              <template slot="customRenderFlag" slot-scope="enabled">
                <a-tag v-if="enabled" color="green">启用</a-tag>
                <a-tag v-if="!enabled" color="orange">禁用</a-tag>
              </template>
            </a-table>
          </div>
          <!-- table区域-end -->
          <!-- 表单区域 -->
          <role-modal ref="modalForm" @ok="roleModalFormOk"></role-modal>
          <role-function-modal ref="roleFunctionModal" @ok="roleFunctionModalFormOk"></role-function-modal>
          <role-push-btn-modal ref="rolePushBtnModal" @ok="modalFormOk"></role-push-btn-modal>
          <a-modal v-model="roleFunctionModalVisible" title="操作提示" @ok="handleRoleFunctionTip">
            <p>分配菜单已经操作成功！现在继续<b>分配按钮</b>吗？</p>
          </a-modal>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>
<!-- f r o m 7 5  2 7 1  8 9 2 0 -->
<script>
  import RoleModal from './modules/RoleModal'
  import RoleFunctionModal from './modules/RoleFunctionModal'
  import RolePushBtnModal from './modules/RolePushBtnModal'
  import MobileSearchPage from '@/components/mobile/MobileSearchPage'
  import MobileHeaderActions from '@/components/mobile/MobileHeaderActions'
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'
  import JDate from '@/components/jeecg/JDate'
  import { getAction } from '@/api/manage'
  import { addUserBusiness, editUserBusiness, checkUserBusiness, updateBtnStrByRoleId } from '@/api/api'
  export default {
    name: "RoleList",
    mixins:[JeecgListMixin],
    components: {
      RoleModal,
      RoleFunctionModal,
      RolePushBtnModal,
      JDate,
      MobileSearchPage,
      MobileHeaderActions
    },
    data () {
      return {
        description: '角色管理页面',
        roleModalVisible: false,
        roleFunctionModalVisible: false,
        currentRoleId: '',
        labelCol: {
          span: 5
        },
        wrapperCol: {
          span: 18,
          offset: 1
        },
        // 查询条件
        queryParam: {
          name: '',
          description: '',
        },
        urlPath: '/system/role',
        // 表头
        columns: [
          {
            title: '#',
            dataIndex: '',
            key:'rowIndex',
            width:40,
            align:"center",
            customRender:function (t,r,index) {
              return parseInt(index)+1;
            }
          },
            {
              title: '操作',
            dataIndex: 'action',
            align:"center",
            width: 200,
            fixed: 'right', scopedSlots: { customRender: 'action' },
          },
          {
            title: '角色名称', align:"left", dataIndex: 'name', width: 120
          },
          {
            align:"left", dataIndex: 'type', width: 100,
            slots: { title: 'typeTitle' }
          },
          {
            align:"left", dataIndex: 'priceLimitStr', width: 300,
            slots: { title: 'priceLimitTitle' }
          },
          {
            title: '备注', align:"left", dataIndex: 'description', width: 150
          },
          { title: '排序', align:"left", dataIndex: 'sort', width: 50},
          { title: '状态',dataIndex: 'enabled',width:60,align:"center",
            scopedSlots: { customRender: 'customRenderFlag' }
},
        ],
        url: {
          list: "/role/list",
          delete: "/role/delete",
          deleteBatch: "/role/deleteBatch",
          batchSetStatusUrl: "/role/batchSetStatus"
        },
        // ==================== 手机端状态 ====================
        isNarrowScreen: false,
        mobileKeyword: '',
        mobileFilterVisible: false,
        mobileRole: null,
        mobileSection: '',
        mobileMenuOptions: [],
        mobileMenuKeys: [],
        mobileBtnRows: [],
        mobileBtnOptions: [
          { code: '1', label: '编辑' },
          { code: '2', label: '审核' },
          { code: '7', label: '反审核' },
          { code: '3', label: '导出' },
          { code: '4', label: '启用禁用' },
          { code: '5', label: '打印' },
          { code: '6', label: '作废' }
        ],
        mobileBtnSelected: {},
        mobileSavingMenu: false,
        mobileSavingBtn: false
      }
    },
    computed: {
      importExcelUrl: function(){
        return `${window._CONFIG['domianURL']}/${this.url.importExcelUrl}`;
      },
      // 手机端顶栏操作按钮：新增 / 删除 / 启用 / 禁用
      mobileHeaderActions() {
        const can = this.btnEnableList || ''
        return [
          { key: 'add', icon: 'plus', title: '新增', primary: true, visible: can.indexOf(1) > -1, click: this.handleAdd },
          { key: 'delete', icon: 'delete', title: '删除', visible: can.indexOf(1) > -1, click: this.batchDel },
          { key: 'enable', icon: 'check-square', title: '启用', visible: can.indexOf(1) > -1, click: () => this.batchSetStatus(true) },
          { key: 'disable', icon: 'close-square', title: '禁用', visible: can.indexOf(1) > -1, click: () => this.batchSetStatus(false) }
        ]
      },
      mobileBtnCount() {
        const sel = this.mobileBtnSelected || {}
        return this.mobileBtnOptions.filter(b => sel[b.code]).length
      }
    },
    mounted() {
      this.isNarrowScreen = window.innerWidth <= 768
      this._onResize = () => {
        const mobile = window.innerWidth <= 768
        if (mobile === this.isNarrowScreen) return
        this.isNarrowScreen = mobile
        if (mobile) this.$nextTick(this.syncMobileRole)
      }
      window.addEventListener('resize', this._onResize)
      this.$nextTick(() => {
        if (this.isNarrowScreen) this.syncMobileRole()
      })
    },
    beforeDestroy() {
      window.removeEventListener('resize', this._onResize)
    },
    methods: {
      handleSetFunction(record) {
        this.$refs.roleFunctionModal.edit(record);
        this.$refs.roleFunctionModal.title = "分配菜单给：" + record.name + "【分配之后请继续分配按钮】"
        this.$refs.roleFunctionModal.disableSubmit = false;
      },
      handleSetPushBtn(roleId, roleName) {
        this.$refs.rolePushBtnModal.edit(roleId);
        this.$refs.rolePushBtnModal.title = "分配按钮给：" + roleName
        this.$refs.rolePushBtnModal.disableSubmit = false;
      },
      roleModalFormOk() {
        //重载列表
        this.loadData()
        this.roleModalVisible = true
      },
      roleFunctionModalFormOk(id) {
        //重载列表
        this.loadData()
        this.roleFunctionModalVisible = true
        this.currentRoleId = id
      },
      handleRoleTip() {
        let roleInfo
        if(this.currentRoleId) {
          //编辑的情况下
          for (let i = 0; i < this.dataSource.length; i++) {
            if(this.currentRoleId === this.dataSource[i].id) {
              roleInfo = this.dataSource[i]
            }
          }
        } else {
          //在新增的情况下
          if(this.dataSource.length) {
            roleInfo = this.dataSource[0]
          }
        }
        if(roleInfo) {
          this.roleModalVisible = false
          this.handleSetFunction(roleInfo)
        }
      },
      handleRoleFunctionTip() {
        if(this.currentRoleId) {
          this.roleFunctionModalVisible = false
          let roleName = ''
          for (let i = 0; i < this.dataSource.length; i++) {
            if(this.currentRoleId === this.dataSource[i].id) {
              roleName = this.dataSource[i].name
            }
          }
          this.handleSetPushBtn(this.currentRoleId, roleName)
        }
      },
      handleAdd: function () {
        this.currentRoleId = ''
        this.$refs.modalForm.add();
        this.$refs.modalForm.title = "新增【保存之后请继续分配菜单】";
        this.$refs.modalForm.disableSubmit = false;
      },
      handleEdit: function (record) {
        this.currentRoleId = record.id
        this.$refs.modalForm.edit(record);
        this.$refs.modalForm.title = "编辑【保存之后请继续分配菜单】";
        this.$refs.modalForm.disableSubmit = false;
        if(this.btnEnableList.indexOf(1)===-1) {
          this.$refs.modalForm.isReadOnly = true
        }
      },

      /* ==================== 手机端逻辑 ==================== */
      loadData(arg) {
        const p = JeecgListMixin.methods.loadData.call(this, arg)
        if (p && p.then) {
          p.then(() => {
            if (this.isNarrowScreen) this.$nextTick(this.syncMobileRole)
          })
        }
        return p
      },
      /** 列表刷新后同步当前选中的角色 */
      syncMobileRole() {
        if (!this.isNarrowScreen) return
        const list = this.dataSource || []
        if (!list.length) {
          this.mobileRole = null
          this.selectedRowKeys = []
          this.mobileSection = ''
          return
        }
        const curId = this.mobileRole ? this.mobileRole.id : null
        let found = null
        for (let i = 0; i < list.length; i++) {
          if (list[i].id === curId) {
            found = list[i]
            break
          }
        }
        if (found) {
          this.mobileRole = found
        } else {
          this.selectMobileRole(list[0])
        }
      },
      /** 选中角色：加载该角色的菜单与按钮权限，默认展开第一个卡片（分配菜单） */
      selectMobileRole(role) {
        if (!role) return
        this.mobileRole = role
        this.selectedRowKeys = [role.id]
        this.mobileSection = 'menu'
        this.mobileMenuOptions = []
        this.mobileMenuKeys = []
        this.mobileBtnRows = []
        this.mobileBtnSelected = {}
        this.loadMobileMenus(role.id)
        this.loadMobileBtnRows(role.id)
      },
      /** 展开/收起权限卡片区 */
      toggleMobileSection(type) {
        if (!this.mobileRole) {
          this.$message.warning('请先选择角色')
          return
        }
        this.mobileSection = this.mobileSection === type ? '' : type
      },
      /** 加载角色已分配的菜单（拍平为卡片） */
      loadMobileMenus(roleId) {
        getAction('/function/findRoleFunction', { UBType: 'RoleFunctions', UBKeyId: roleId }).then(res => {
          const leaves = []
          if (Array.isArray(res)) {
            res.forEach(node => this.flattenMobileMenus(node.children || [], leaves))
          }
          this.mobileMenuOptions = leaves
          this.mobileMenuKeys = leaves.filter(m => m.checked).map(m => m.key)
        }).catch(() => {
          this.mobileMenuOptions = []
          this.mobileMenuKeys = []
        })
      },
      flattenMobileMenus(nodes, out) {
        (nodes || []).forEach(node => {
          if (node.children && node.children.length) {
            this.flattenMobileMenus(node.children, out)
          } else if (node.id !== 0 && node.key !== 0 && node.key !== '0') {
            out.push({
              key: node.key,
              title: node.title || node.name || '',
              checked: !!node.checked
            })
          }
        })
        return out
      },
      toggleMobileMenu(key) {
        const next = this.mobileMenuKeys.slice()
        const idx = next.indexOf(key)
        if (idx > -1) {
          next.splice(idx, 1)
        } else {
          next.push(key)
        }
        this.mobileMenuKeys = next
      },
      /** 保存菜单权限（与弹窗逻辑一致） */
      saveMobileMenu() {
        if (!this.mobileRole) return
        const roleId = this.mobileRole.id
        const formData = {
          type: 'RoleFunctions',
          keyId: roleId,
          value: this.mobileMenuKeys
        }
        this.mobileSavingMenu = true
        checkUserBusiness({ type: 'RoleFunctions', keyId: roleId }).then(res => {
          const id = res && res.data && res.data.id
          if (id) {
            formData.id = id
            return editUserBusiness(formData)
          }
          return addUserBusiness(formData)
        }).then(res => {
          if (res && res.code === 200) {
            this.$message.success('保存成功')
            this.loadMobileBtnRows(roleId)
          } else {
            this.$message.warning((res && res.data && res.data.message) || '保存失败')
          }
        }).catch(() => {
          this.$message.error('保存失败')
        }).finally(() => {
          this.mobileSavingMenu = false
        })
      },
      /** 加载该角色可分配按钮的功能列表 */
      loadMobileBtnRows(roleId) {
        getAction('/function/findRoleFunctionsById', { roleId: roleId }).then(res => {
          if (res && res.code === 200 && res.data) {
            this.mobileBtnRows = (res.data.rows || []).map(row => Object.assign({}, row))
            this.initMobileBtnSelected()
          } else {
            this.mobileBtnRows = []
            this.mobileBtnSelected = {}
          }
        }).catch(() => {
          this.mobileBtnRows = []
          this.mobileBtnSelected = {}
        })
      },
      initMobileBtnSelected() {
        const state = {}
        this.mobileBtnOptions.forEach(opt => {
          const supported = this.mobileBtnRows.filter(row => this.rowSupportsBtn(row, opt.code))
          state[opt.code] = supported.length > 0 && supported.every(row => this.rowHasBtn(row, opt.code))
        })
        this.mobileBtnSelected = state
      },
      rowSupportsBtn(row, code) {
        return String(row.pushBtn || '').split(',').indexOf(code) > -1
      },
      rowHasBtn(row, code) {
        return String(row.btnStr || '').split(',').indexOf(code) > -1
      },
      /** 点击按钮卡片：对所有支持该按钮的功能统一勾选/取消 */
      toggleMobileBtn(code) {
        const next = !this.mobileBtnSelected[code]
        this.$set(this.mobileBtnSelected, code, next)
        this.mobileBtnRows.forEach(row => {
          if (!this.rowSupportsBtn(row, code)) return
          const arr = String(row.btnStr || '').split(',').filter(v => v !== '' && v !== 'null')
          const idx = arr.indexOf(code)
          if (next && idx === -1) {
            arr.push(code)
          } else if (!next && idx > -1) {
            arr.splice(idx, 1)
          }
          this.$set(row, 'btnStr', arr.join(','))
        })
      },
      /** 保存按钮权限（与弹窗逻辑一致） */
      saveMobileBtns() {
        if (!this.mobileRole) return
        const bindArr = []
        this.mobileBtnRows.forEach(item => {
          if (item.btnStr !== undefined && item.btnStr !== '' && item.btnStr !== 'null' && item.btnStr !== null) {
            bindArr.push({ funId: item.id, btnStr: item.btnStr })
          }
        })
        const btnStr = bindArr.length ? JSON.stringify(bindArr) : ''
        this.mobileSavingBtn = true
        updateBtnStrByRoleId({ roleId: this.mobileRole.id, btnStr: btnStr }).then(res => {
          if (res && res.code === 200) {
            this.$message.success('保存成功')
          } else {
            this.$message.warning((res && res.data) || '保存失败')
          }
        }).catch(() => {
          this.$message.error('保存失败')
        }).finally(() => {
          this.mobileSavingBtn = false
        })
      },
      mobileSearch() {
        this.queryParam.name = (this.mobileKeyword || '').trim()
        this.loadData(1)
      },
      applyMobileFilter() {
        this.mobileFilterVisible = false
        this.loadData(1)
      },
      resetMobileFilter() {
        this.mobileFilterVisible = false
        this.mobileKeyword = ''
        this.queryParam.name = ''
        this.queryParam.description = ''
        this.loadData(1)
      }
    }
  }
</script>
<style scoped>
  @import '~@assets/less/common.less'

  .role-list-page {
    min-height: 100%;
  }

  /* ==================== 手机端 ==================== */
  .rl-mobile {
    padding: 12px 12px 0;
    box-sizing: border-box;
  }
  .rl-loading {
    padding: 6px 0 10px;
    text-align: center;
    font-size: 13px;
    color: #999;
  }
  .rl-split {
    display: flex;
    gap: 8px;
    align-items: flex-start;
  }
  .rl-side {
    width: 92px;
    flex: 0 0 92px;
    background: #f7f8fa;
    border-radius: 8px;
    padding: 4px 0;
    overflow-y: auto;
  }
  .rl-role {
    position: relative;
    width: 100%;
    padding: 11px 4px;
    box-sizing: border-box;
    border: none;
    border-radius: 0;
    background: transparent;
    color: #52525b;
    font-size: 13px;
    line-height: 1.4;
    text-align: center;
    white-space: normal;
    word-break: break-all;
    cursor: pointer;
    margin: 0 2px;
    border-radius: 4px;
    transition: background .12s ease, color .12s ease;
  }
  .rl-role.active {
    background: #fff;
    color: #171717;
    font-weight: 600;
  }
  .rl-role.active::before {
    content: '';
    position: absolute;
    left: 0;
    top: 50%;
    transform: translateY(-50%);
    width: 3px;
    height: 18px;
    background: #1890ff;
    border-radius: 0 2px 2px 0;
  }
  .rl-side-empty {
    padding: 12px 4px;
    text-align: center;
    font-size: 12px;
    color: #999;
  }
  .rl-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .rl-main-empty {
    padding: 24px 0;
    text-align: center;
    font-size: 13px;
    color: #999;
    background: #fff;
    border-radius: 12px;
  }
  .rl-card {
    background: #fff;
    border: 1px solid #f0f0f0;
    border-radius: 12px;
    padding: 12px;
    box-sizing: border-box;
  }
  .rl-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }
  .rl-role-name {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 16px;
    font-weight: 600;
    color: #222;
  }
  .rl-tag {
    flex: 0 0 auto;
    padding: 0 8px;
    line-height: 20px;
    border-radius: 10px;
    background: #e6f7ff;
    color: #1890ff;
    font-size: 12px;
  }
  .rl-tag.off {
    background: #fff7e6;
    color: #fa8c16;
  }
  .rl-row {
    display: flex;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    line-height: 18px;
    color: #8c8c8c;
  }
  .rl-row + .rl-row {
    margin-top: 4px;
  }
  .rl-k {
    flex: 0 0 auto;
  }
  .rl-v {
    min-width: 0;
    text-align: right;
    color: #333;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .rl-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
  }
  .rl-action {
    height: 38px;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    background: #f5f5f5;
    color: #333;
    font-size: 14px;
    cursor: pointer;
    transition: background .12s ease, color .12s ease, border-color .12s ease;
  }
  .rl-action.active {
    background: #e6f7ff;
    border-color: #1890ff;
    color: #1890ff;
  }
  .rl-section-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }
  .rl-section-title {
    font-size: 14px;
    font-weight: 500;
    color: #333;
  }
  .rl-section-sub {
    font-size: 12px;
    color: #8c8c8c;
  }
  .rl-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
  }
  .rl-perm {
    height: 42px;
    padding: 0 8px;
    box-sizing: border-box;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    background: #fff;
    color: #8c8c8c;
    font-size: 14px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    cursor: pointer;
    transition: background .12s ease, color .12s ease, border-color .12s ease;
  }
  .rl-perm.selected {
    background: #1890ff;
    border-color: #1890ff;
    color: #fff;
  }
  .rl-perm.selected::before {
    content: "✓ ";
    font-weight: 600;
  }
  .rl-empty {
    padding: 16px 0;
    text-align: center;
    font-size: 13px;
    color: #999;
  }
  .rl-save {
    margin-top: 12px;
  }
  .rl-filter-field {
    margin-bottom: 12px;
  }
  .rl-filter-label {
    display: block;
    margin-bottom: 6px;
    font-size: 13px;
    color: #666;
  }
</style>
