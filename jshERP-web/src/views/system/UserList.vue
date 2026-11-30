<template>
  <div class="user-list-page">
    <!-- ==================== 手机端：左侧角色导航 + 右侧用户卡片 ==================== -->
    <div v-if="isNarrowScreen" class="um-page">
      <div class="um-body">
        <!-- 左侧导航：以用户角色分组 -->
        <div v-if="mobileRoles.length" class="um-nav">
          <div
            v-for="item in mobileRoleNav"
            :key="item.value"
            class="um-nav__item"
            :class="{ 'is-on': activeRole === item.value }"
            @click="selectRole(item.value)">{{ item.label }}</div>
        </div>

        <!-- 右侧用户卡片流 -->
        <div ref="feed" class="um-feed">
          <div v-if="loading" class="um-loading"><a-spin size="small" /></div>
          <div
            v-for="item in mobileUsers"
            :key="item.id"
            class="um-card"
            @click="handleEdit(item)">
            <div class="um-card__main">
              <div class="um-card__line">
                <span class="um-card__name">{{ item.loginName }}</span>
                <span v-if="item.status === 2" class="um-card__tag">禁用</span>
              </div>
              <div class="um-card__meta">
                <span class="um-card__role">{{ roleOfUser(item) }}</span>
                <span v-if="item.username" class="um-card__user">{{ item.username }}</span>
              </div>
            </div>
            <div class="um-card__more" @click.stop="openUserActions(item)">
              <a-icon type="ellipsis" />
            </div>
          </div>
          <div v-if="!loading && mobileUsers.length === 0" class="um-empty">暂无用户</div>
        </div>
      </div>

      <!-- 卡片操作面板 -->
      <div v-if="actionSheet.visible" class="um-sheet-mask" @click="closeUserActions">
        <div class="um-sheet" @click.stop>
          <div class="um-sheet__title">{{ actionSheet.user && actionSheet.user.loginName }}</div>
          <div
            v-for="action in mobileSheetActions"
            :key="action.key"
            class="um-sheet__item"
            :class="{ 'is-danger': action.danger }"
            @click="action.click">{{ action.label }}</div>
          <div class="um-sheet__cancel" @click="closeUserActions">取消</div>
        </div>
      </div>
    </div>

    <!-- ==================== 电脑端布局 ==================== -->
    <a-row v-else :gutter="24">
      <a-col :md="24">
        <a-card :style="cardStyle" :bordered="false">
          <!-- 查询区域 -->
          <div class="table-page-search-wrapper">
            <a-form layout="inline" @keyup.enter.native="searchQuery">
              <a-row :gutter="24">
                <a-col :md="6" :sm="24">
                  <a-form-item label="登录名称" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="输入登录名称模糊查询" v-model="queryParam.loginName"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="用户姓名" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="输入用户姓名模糊查询" v-model="queryParam.userName"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <span style="float: left;overflow: hidden;" class="table-page-search-submitButtons">
                    <a-button type="primary" @click="searchQuery">查询</a-button>
                    <a-button style="margin-left: 8px" @click="searchReset">重置</a-button>
                  </span>
                </a-col>
              </a-row>
            </a-form>
          </div>
          <!-- 操作按钮区域 -->
          <div class="table-operator" style="border-top: 5px">
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="handleAdd" type="primary" icon="plus">新增</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchDel" icon="delete">删除</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(0)" icon="check-square">启用</a-button>
            <a-button v-if="btnEnableList.indexOf(1)>-1" @click="batchSetStatus(2)" icon="close-square">禁用</a-button>
          </div>
          <!-- table区域-begin -->
          <div>
            <a-table
              ref="table"
              bordered
              size="middle"
              rowKey="id"
              :columns="columns"
              :dataSource="dataSource"
              :pagination="ipagination"
              :scroll="scroll"
              :loading="loading"
              :rowSelection="{selectedRowKeys: selectedRowKeys, onChange: onSelectChange}"
              @change="handleTableChange">
              <span slot="action" slot-scope="text, record">
                <a v-if="btnEnableList.indexOf(1)>-1 && depotFlag === '1' " @click="btnSetDepot(record)">分配仓库</a>
                <a-divider v-if="btnEnableList.indexOf(1)>-1 && depotFlag === '1'" type="vertical" />
                <a v-if="btnEnableList.indexOf(1)>-1 && customerFlag === '1'" @click="btnSetCustomer(record)">分配客户</a>
                <a-divider v-if="btnEnableList.indexOf(1)>-1 && customerFlag === '1'" type="vertical" />
                <a @click="handleEdit(record)">编辑</a>
                <a-divider v-if="btnEnableList.indexOf(1)>-1" type="vertical"/>
                <a-popconfirm v-if="btnEnableList.indexOf(1)>-1" title="确定删除吗?" @confirm="() => handleDelete(record.id)">
                  <a>删除</a>
                </a-popconfirm>
                <a-divider type="vertical"/>
                <a @click="handleResetModal(record)">重置密码</a>
              </span>
              <!-- 状态渲染模板 -->
              <template slot="customRenderFlag" slot-scope="status">
                <a-tag v-if="status===0" color="green">启用</a-tag>
                <a-tag v-if="status===2" color="orange">禁用</a-tag>
              </template>
            </a-table>
          </div>
          <!-- table区域-end -->
        </a-card>
      </a-col>
    </a-row>

    <!-- 弹窗组件：手机端与电脑端共用，必须放在两个布局分支之外 -->
    <user-modal ref="modalForm" @ok="modalFormOk"></user-modal>
    <user-depot-modal ref="userDepotModal" @ok="modalFormOk"></user-depot-modal>
    <user-customer-modal ref="userCustomerModal" @ok="modalFormOk"></user-customer-modal>
    <user-reset-modal ref="userResetModal" @ok="modalFormOk"></user-reset-modal>
  </div>
</template>
<!-- b y 7 5 2 7  1 8 9 2 0 -->
<script>
  import UserModal from './modules/UserModal'
  import UserDepotModal from './modules/UserDepotModal'
  import UserCustomerModal from './modules/UserCustomerModal'
  import UserResetModal from './modules/UserResetModal'
  import {postAction} from '@/api/manage';
  import {getCurrentSystemConfig} from '@/api/api'
  import {JeecgListMixin} from '@/mixins/JeecgListMixin'
  import JInput from '@/components/jeecg/JInput'
  import {setMobileHeaderActions, clearMobileHeaderActions} from '@/utils/mobilePageHeader'
  export default {
    name: "UserList",
    mixins: [JeecgListMixin],
    components: {
      UserModal,
      UserDepotModal,
      UserCustomerModal,
      UserResetModal,
      JInput
    },
    data() {
      return {
        // 手机端：是否窄屏 + 当前选中的角色（空字符串 = 全部）
        // 初始化即判断，保证首次 loadData 就按手机端全量拉取，避免桌面表格闪现
        isNarrowScreen: typeof window !== 'undefined' && window.innerWidth <= 768,
        activeRole: '',
        // 手机端卡片操作面板
        actionSheet: { visible: false, user: null },
        // 电脑端每页条数（手机端需要一次性拉取全部用户做角色分组）
        desktopPageSize: 10,
        labelCol: {
          span: 5
        },
        wrapperCol: {
          span: 18,
          offset: 1
        },
        queryParam: {},
        urlPath: '/system/user',
        depotFlag: '0',
        customerFlag: '0',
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
            fixed: 'right', scopedSlots: {customRender: 'action'},
            align: "center",
            width: 200
          },
          { title: '登录名称', dataIndex: 'loginName', width: 100, align: "left"},
          { title: '用户姓名', dataIndex: 'username', width: 100, align: "left"},
          { title: '用户类型', dataIndex: 'userType', width: 80, align: "left" },
          { title: '角色', dataIndex: 'roleName', width: 100, align: "left"},
          { title: '部门', dataIndex: 'orgAbr', width: 100, align: "left"},
          { title: '是否经理', dataIndex: 'leaderFlagStr', width: 60, align: "left"},
          { title: '电话号码', dataIndex: 'phonenum', width: 80, align: "left"},
          { title: '排序', dataIndex: 'userBlngOrgaDsplSeq', width: 40, align: "left"},
          { title: '状态',dataIndex: 'status',width:60,align:"center",
            scopedSlots: { customRender: 'customRenderFlag' }
},
        ],
        url: {
          list: "/user/list",
          delete: "/user/delete",
          deleteBatch: "/user/deleteBatch",
          resetPwd: "/user/resetPwd",
          batchSetStatusUrl: "/user/batchSetStatus"
        },
      }
    },
    created () {
      this.getSystemConfig()
    },
    mounted() {
      this._onResize = () => {
        const mobile = window.innerWidth <= 768
        if (mobile === this.isNarrowScreen) return
        this.isNarrowScreen = mobile
        this.closeUserActions()
        // 切换布局：手机端全量拉取、电脑端恢复分页
        this.loadData(1)
      }
      window.addEventListener('resize', this._onResize)
      this.registerMobileHeaderAction()
    },
    activated() {
      this.registerMobileHeaderAction()
    },
    deactivated() {
      clearMobileHeaderActions()
    },
    beforeDestroy() {
      window.removeEventListener('resize', this._onResize)
      clearMobileHeaderActions()
    },
    watch: {
      // 权限数据异步返回后刷新全局顶栏按钮
      canManage() {
        this.registerMobileHeaderAction()
      }
    },
    computed: {
      // 手机端角色导航：从用户数据中按角色去重
      mobileRoles() {
        const roles = []
        const exists = {}
        ;(this.dataSource || []).forEach(item => {
          const role = this.roleOfUser(item)
          if (!exists[role]) {
            exists[role] = true
            roles.push(role)
          }
        })
        return roles
      },
      // 手机端左侧导航数据：全部 + 各角色
      mobileRoleNav() {
        return [{ value: '', label: '全部' }].concat(
          this.mobileRoles.map(role => ({ value: role, label: role }))
        )
      },
      // 手机端当前角色下的用户卡片
      mobileUsers() {
        if (!this.activeRole) return this.dataSource || []
        return (this.dataSource || []).filter(item => this.roleOfUser(item) === this.activeRole)
      },
      // 是否有用户管理权限（新增/删除/启用/禁用/分配）
      canManage() {
        return this.btnEnableList.indexOf(1) > -1
      },
      // 手机端卡片操作面板项：按权限与系统开关动态生成
      mobileSheetActions() {
        const actions = [{ key: 'edit', label: '编辑', click: this.sheetEdit }]
        if (this.canManage && this.depotFlag === '1') {
          actions.push({ key: 'depot', label: '分配仓库', click: this.sheetSetDepot })
        }
        if (this.canManage && this.customerFlag === '1') {
          actions.push({ key: 'customer', label: '分配客户', click: this.sheetSetCustomer })
        }
        actions.push({ key: 'reset', label: '重置密码', click: this.sheetResetPwd })
        if (this.canManage) {
          actions.push({ key: 'delete', label: '删除', danger: true, click: this.sheetDelete })
        }
        return actions
      }
    },
    methods: {
      // 手机端新增按钮交给全局顶栏渲染，页面不再自绘顶栏
      registerMobileHeaderAction() {
        setMobileHeaderActions(
          this.canManage
            ? [{ key: 'add', icon: 'plus', handler: this.handleAdd }]
            : []
        )
      },
      // 手机端一次拉取全部用户（需按角色分组）；电脑端恢复分页
      loadData(arg) {
        this.ipagination.pageSize = this.isNarrowScreen ? 1000 : this.desktopPageSize
        const promise = JeecgListMixin.methods.loadData.call(this, arg)
        if (promise && promise.then) {
          promise.then(() => {
            // 当前角色已无用户（如删除后）时回到「全部」
            if (this.activeRole && this.mobileRoles.indexOf(this.activeRole) === -1) {
              this.activeRole = ''
            }
          })
        }
        return promise
      },
      roleOfUser(item) {
        const role = item && item.roleName ? String(item.roleName).trim() : ''
        return role || '未分配角色'
      },
      selectRole(role) {
        this.activeRole = role
        this.$nextTick(() => {
          if (this.$refs.feed) this.$refs.feed.scrollTop = 0
        })
      },
      openUserActions(item) {
        this.actionSheet.user = item
        this.actionSheet.visible = true
      },
      closeUserActions() {
        this.actionSheet.visible = false
        this.actionSheet.user = null
      },
      sheetEdit() {
        const user = this.actionSheet.user
        this.closeUserActions()
        if (user) this.handleEdit(user)
      },
      sheetSetDepot() {
        const user = this.actionSheet.user
        this.closeUserActions()
        if (user) this.btnSetDepot(user)
      },
      sheetSetCustomer() {
        const user = this.actionSheet.user
        this.closeUserActions()
        if (user) this.btnSetCustomer(user)
      },
      sheetResetPwd() {
        const user = this.actionSheet.user
        this.closeUserActions()
        if (user) this.handleResetModal(user)
      },
      sheetDelete() {
        const user = this.actionSheet.user
        this.closeUserActions()
        if (!user) return
        const that = this
        this.$confirm({
          title: '确认删除',
          content: '确定删除用户「' + user.loginName + '」吗？',
          okText: '删除',
          okType: 'danger',
          cancelText: '取消',
          onOk: function () {
            that.handleDelete(user.id)
          }
        })
      },
      getSystemConfig() {
        getCurrentSystemConfig().then((res) => {
          if(res.code === 200 && res.data){
            this.depotFlag = res.data.depotFlag
            this.customerFlag = res.data.customerFlag
          }
        })
      },
      searchQuery() {
        this.loadData(1);
        this.getSystemConfig();
      },
      searchReset() {
        this.queryParam = {}
        this.loadData(1);
        this.getSystemConfig();
      },
      handleEdit: function (record) {
        this.$refs.modalForm.edit(record);
        this.$refs.modalForm.title = "编辑";
        this.$refs.modalForm.disableSubmit = false;
        if(this.btnEnableList.indexOf(1)===-1) {
          this.$refs.modalForm.isReadOnly = true
        }
      },
      handleResetModal(record) {
        this.$refs.userResetModal.edit(record);
        this.$refs.userResetModal.title = "请输入" + record.loginName + "的新密码";
      },
      btnSetDepot(record) {
        this.$refs.userDepotModal.edit(record);
        this.$refs.userDepotModal.title = "分配仓库给：" + record.username
        this.$refs.userDepotModal.disableSubmit = false;
      },
      btnSetCustomer(record) {
        this.$refs.userCustomerModal.edit(record);
        this.$refs.userCustomerModal.title = "分配客户给：" + record.username
        this.$refs.userCustomerModal.disableSubmit = false;
      },
    }
  }
</script>
<style scoped>
  @import '~@assets/less/common.less';

  /* ==================== 手机端：左角色导航 + 右用户卡片 ==================== */
  /* 手机端页面：位于全局顶栏（49px）下方 */
  .um-page {
    position: fixed;
    top: 49px;
    left: 0;
    right: 0;
    bottom: 0;
    display: flex;
    flex-direction: column;
    background: #fff;
    overflow: hidden;
    z-index: 9;
  }
  /* 左右分栏：height:0 + flex-grow 撑开，兼容部分 iOS 内核 */
  .um-body {
    display: flex;
    height: 0;
    flex-grow: 1;
    min-height: 0;
  }
  /* 左侧角色导航：92px 浅灰底，激活项白底加粗 + 左缘蓝色指示条（与商品流导航一致） */
  .um-nav {
    position: relative;
    flex: none;
    width: 92px;
    background: #f7f8fa;
    overflow-y: auto;
    padding: 6px 0 16px;
  }
  .um-nav__item {
    position: relative;
    padding: 12px 8px;
    font-size: 14px;
    line-height: 1.4;
    color: #52525b;
    text-align: center;
    word-break: break-all;
    cursor: pointer;
  }
  .um-nav__item.is-on {
    background: #fff;
    color: #171717;
    font-weight: 600;
  }
  .um-nav__item.is-on::before {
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
  /* 右侧用户卡片流：独立滚动 */
  .um-feed {
    flex: 1;
    min-width: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 4px 12px 16px;
  }
  .um-card {
    display: flex;
    align-items: center;
    padding: 12px 16px;
    margin-bottom: 8px;
    background: #fff;
    border: 1px solid rgba(23, 23, 23, 0.12);
    border-radius: 12px;
  }
  .um-card:active {
    background: #fafbfc;
  }
  .um-card__main {
    flex: 1;
    min-width: 0;
  }
  .um-card__line {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
  }
  .um-card__name {
    font-size: 16px;
    font-weight: 600;
    color: #171717;
    word-break: break-all;
  }
  .um-card__tag {
    margin-left: 8px;
    padding: 0 4px;
    font-size: 12px;
    font-weight: 500;
    line-height: 18px;
    color: #faad14;
    border: 1px solid #faad14;
    border-radius: 8px;
  }
  .um-card__meta {
    display: flex;
    align-items: center;
    margin-top: 4px;
    font-size: 12px;
    line-height: 1.5;
  }
  .um-card__role {
    padding: 0 4px;
    font-weight: 500;
    color: #1890ff;
    background: #e8f3ff;
    border-radius: 8px;
    word-break: break-all;
  }
  .um-card__user {
    margin-left: 8px;
    font-size: 12px;
    color: #8a94a6;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .um-card__more {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    margin-left: 4px;
    font-size: 20px;
    color: #8a94a6;
  }
  .um-loading {
    padding: 20px 0;
    text-align: center;
  }
  .um-empty {
    padding: 60px 0;
    text-align: center;
    font-size: 14px;
    color: #999;
  }
  /* 卡片操作面板：底部弹出 */
  .um-sheet-mask {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 100;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
    background: rgba(0, 0, 0, 0.35);
  }
  .um-sheet {
    background: #f2f3f5;
    border-radius: 12px 12px 0 0;
    padding-bottom: 8px;
    overflow: hidden;
  }
  .um-sheet__title {
    padding: 12px 16px;
    font-size: 12px;
    color: #8a94a6;
    text-align: center;
    background: #fff;
    word-break: break-all;
  }
  .um-sheet__item {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 12px 16px;
    font-size: 16px;
    color: #171717;
    background: #fff;
    border-top: 1px solid #ebedf0;
    cursor: pointer;
  }
  .um-sheet__item:active {
    background: #f7f8fa;
  }
  .um-sheet__item.is-danger {
    color: #e8463a;
  }
  .um-sheet__cancel {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 12px 16px;
    margin-top: 8px;
    font-size: 16px;
    color: #171717;
    background: #fff;
    cursor: pointer;
  }
</style>
