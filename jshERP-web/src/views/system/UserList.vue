<template>
  <div class="user-list-page">
    <!-- ==================== 手机端：标准有侧边栏页面 ==================== -->
    <mobile-sidebar-page
      v-if="isNarrowScreen"
      ref="page"
      title="用户管理"
      nav-title="角色"
      :nav-items="sideNavItems"
      :active-key="sideNavActiveKey"
      :expanded-keys="sideNavExpandedKeys"
      :nav-empty-text="loading ? '' : '暂无角色'"
      :searchable="false"
      @back="$router.back()"
      @nav-select="onSideNavSelect"
      @nav-select-child="onSideNavSelectChild"
      @nav-toggle="onSideNavToggle">
      <template #actions>
        <mobile-header-actions :actions="mobileHeaderActions" />
      </template>

      <div class="um-content">
        <div v-if="loading" class="um-loading"><a-spin size="small" /></div>

        <!-- 用户视图：面包屑返回角色 + 用户业务数据标签卡片 -->
        <template v-else-if="activeUser">
          <div class="um-crumb" @click="backToRole">
            <a-icon type="left" />
            <span>{{ activeRoleGroup ? activeRoleGroup.name : '' }}</span>
            <span class="um-crumb__sep">/</span>
            <b>{{ activeUser.loginName }}</b>
          </div>

          <section class="um-block">
            <div class="um-user-head">
              <div class="um-avatar">{{ userInitial(activeUser) }}</div>
              <div class="um-user-head__main">
                <div class="um-user-head__name">{{ activeUser.loginName }}</div>
                <div class="um-user-head__meta">{{ activeUser.username || '-' }}</div>
              </div>
              <span class="um-status" :class="{ 'is-off': activeUser.status === 2 }">{{ activeUser.status === 2 ? '禁用' : '启用' }}</span>
              <div class="um-card__more" @click.stop="openUserActions(activeUser)">
                <a-icon type="ellipsis" />
              </div>
            </div>
          </section>

          <section class="um-block">
            <div class="um-block__head"><span class="um-block__title">业务数据</span><span class="um-block__sub">标签卡片</span></div>
            <div v-if="userBizTags.length" class="um-tags">
              <span v-for="tag in userBizTags" :key="tag.key" class="um-tag um-tag--muted">{{ tag.label }} {{ tag.value }}</span>
            </div>
            <div v-else class="um-block__empty">暂无业务数据</div>
          </section>

          <section class="um-block">
            <div class="um-block__head"><span class="um-block__title">基本信息</span></div>
            <div class="um-rows">
              <div class="um-row"><span>登录名称</span><b>{{ activeUser.loginName }}</b></div>
              <div class="um-row"><span>用户姓名</span><b>{{ activeUser.username || '-' }}</b></div>
              <div class="um-row"><span>部门</span><b>{{ activeUser.orgAbr || '未分配' }}</b></div>
              <div class="um-row"><span>职位</span><b>{{ activeUser.position || '未设置' }}</b></div>
              <div class="um-row"><span>电话</span><b>{{ activeUser.phonenum || '-' }}</b></div>
              <div class="um-row"><span>邮箱</span><b>{{ activeUser.email || '-' }}</b></div>
            </div>
          </section>

          <section class="um-block">
            <div class="um-block__head"><span class="um-block__title">用户操作</span></div>
            <div class="um-actions">
              <button type="button" class="um-action" @click="handleEdit(activeUser)">编辑资料</button>
              <button v-if="canManage && depotFlag === '1'" type="button" class="um-action" @click="btnSetDepot(activeUser)">分配仓库</button>
              <button v-if="canManage && customerFlag === '1'" type="button" class="um-action" @click="btnSetCustomer(activeUser)">分配客户</button>
              <button type="button" class="um-action" @click="handleResetModal(activeUser)">重置密码</button>
            </div>
          </section>
        </template>

        <!-- 角色视图：角色业务数据 + 页面/按钮权限标签卡片 -->
        <template v-else-if="activeRoleGroup">
          <section class="um-block">
            <div class="um-block__head">
              <span class="um-block__title um-block__title--lg">{{ activeRoleGroup.name }}</span>
              <span class="um-block__sub">{{ activeRoleGroup.users.length }} 名用户</span>
            </div>
            <div class="um-role-meta">角色 · {{ activeRoleGroup.users.length }} 名用户 · {{ roleStats.depts }} 个部门</div>
          </section>

          <section class="um-block">
            <div class="um-block__head"><span class="um-block__title">业务数据</span><span class="um-block__sub">实时汇总</span></div>
            <div class="um-kpis">
              <div class="um-kpi"><b>{{ roleStats.total }}</b><span>用户总数</span></div>
              <div class="um-kpi"><b>{{ roleStats.enabled }}</b><span>启用用户</span></div>
              <div class="um-kpi"><b>{{ roleStats.disabled }}</b><span>禁用用户</span></div>
              <div class="um-kpi"><b>{{ roleStats.depts }}</b><span>关联部门</span></div>
            </div>
          </section>

          <section class="um-block">
            <div class="um-block__head">
              <span class="um-block__title">页面权限</span>
              <span class="um-block__sub">{{ permLoading ? '加载中…' : roleMenuTitles.length + ' 项' }}</span>
            </div>
            <div v-if="roleMenuTitles.length" class="um-tags">
              <span v-for="title in visibleRoleMenus" :key="title" class="um-tag">{{ title }}</span>
              <span v-if="roleMenuTitles.length > visibleRoleMenus.length" class="um-tag">+{{ roleMenuTitles.length - visibleRoleMenus.length }}</span>
            </div>
            <div v-else class="um-block__empty">{{ permLoading ? '加载中…' : '该角色暂未分配页面权限' }}</div>
          </section>

          <section class="um-block">
            <div class="um-block__head">
              <span class="um-block__title">按钮权限</span>
              <span class="um-block__sub">{{ permLoading ? '加载中…' : roleBtnLabels.length + ' 项' }}</span>
            </div>
            <div v-if="roleBtnLabels.length" class="um-tags">
              <span v-for="label in visibleRoleBtns" :key="label" class="um-tag">{{ label }}</span>
              <span v-if="roleBtnLabels.length > visibleRoleBtns.length" class="um-tag">+{{ roleBtnLabels.length - visibleRoleBtns.length }}</span>
            </div>
            <div v-else class="um-block__empty">{{ permLoading ? '加载中…' : '该角色暂未分配按钮权限' }}</div>
          </section>
        </template>

        <div v-else class="um-empty">请在左侧选择角色</div>
      </div>

      <!-- 卡片操作面板 -->
      <template #overlay>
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
      </template>
    </mobile-sidebar-page>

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
  import {postAction, getAction} from '@/api/manage';
  import {getCurrentSystemConfig} from '@/api/api'
  import {JeecgListMixin} from '@/mixins/JeecgListMixin'
  import JInput from '@/components/jeecg/JInput'
  import MobileSidebarPage from '@/components/mobile/MobileSidebarPage'
  import MobileHeaderActions from '@/components/mobile/MobileHeaderActions'
  export default {
    name: "UserList",
    mixins: [JeecgListMixin],
    components: {
      UserModal,
      UserDepotModal,
      UserCustomerModal,
      UserResetModal,
      JInput,
      MobileSidebarPage,
      MobileHeaderActions
    },
    data() {
      return {
        // 手机端：是否窄屏 + 当前选中的角色/用户
        // 初始化即判断，保证首次 loadData 就按手机端全量拉取，避免桌面表格闪现
        isNarrowScreen: typeof window !== 'undefined' && window.innerWidth <= 768,
        activeRoleKey: '',
        expandedRoleKeys: {},
        activeUser: null,
        // 手机端角色权限与用户业务数据
        roleMenuTitles: [],
        roleBtnLabels: [],
        permLoading: false,
        permissionCache: {},
        userBiz: { depot: null, customer: null, loading: false },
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
    },
    beforeDestroy() {
      window.removeEventListener('resize', this._onResize)
    },
    computed: {
      // 手机端角色树：角色为主标题，用户挂在角色下
      mobileRoleGroups() {
        const groups = []
        const exists = {}
        ;(this.dataSource || []).forEach(item => {
          const roleName = this.roleOfUser(item)
          const roleId = item && item.roleId ? item.roleId : null
          const key = roleId ? 'role:' + roleId : 'role:name:' + roleName
          if (!exists[key]) {
            exists[key] = { key: key, roleId: roleId, name: roleName, users: [] }
            groups.push(exists[key])
          }
          exists[key].users.push(item)
        })
        return groups
      },
      /** 左侧导航数据：角色为父项，展开后显示用户名子标题 */
      sideNavItems() {
        return this.mobileRoleGroups.map(group => ({
          key: group.key,
          label: group.name,
          roleId: group.roleId,
          children: group.users.map(user => ({
            key: 'user:' + user.id,
            label: user.loginName,
            userId: user.id,
            roleKey: group.key
          }))
        }))
      },
      /** 左侧导航展开的角色 */
      sideNavExpandedKeys() {
        return Object.keys(this.expandedRoleKeys).filter(key => this.expandedRoleKeys[key])
      },
      /** 左侧导航选中项：优先用户，其次角色 */
      sideNavActiveKey() {
        if (this.activeUser) return 'user:' + this.activeUser.id
        return this.activeRoleKey
      },
      // 当前选中的角色分组
      activeRoleGroup() {
        if (!this.activeRoleKey) return null
        for (let i = 0; i < this.mobileRoleGroups.length; i++) {
          if (this.mobileRoleGroups[i].key === this.activeRoleKey) {
            return this.mobileRoleGroups[i]
          }
        }
        return null
      },
      // 角色业务数据统计
      roleStats() {
        const users = this.activeRoleGroup ? this.activeRoleGroup.users : []
        const depts = {}
        let enabled = 0
        let disabled = 0
        users.forEach(user => {
          if (user.status === 2) {
            disabled++
          } else {
            enabled++
          }
          if (user.orgAbr) depts[user.orgAbr] = true
        })
        return {
          total: users.length,
          enabled: enabled,
          disabled: disabled,
          depts: Object.keys(depts).length
        }
      },
      // 页面权限标签（最多展示 8 个）
      visibleRoleMenus() {
        return this.roleMenuTitles.slice(0, 8)
      },
      // 按钮权限标签（最多展示 8 个）
      visibleRoleBtns() {
        return this.roleBtnLabels.slice(0, 8)
      },
      // 用户业务数据标签
      userBizTags() {
        const user = this.activeUser
        if (!user) return []
        const tags = [
          { key: 'role', label: '角色', value: this.roleOfUser(user) },
          { key: 'dept', label: '部门', value: user.orgAbr || '未分配' },
          { key: 'position', label: '职位', value: user.position || '未设置' },
          { key: 'leader', label: '经理', value: String(user.leaderFlag) === '1' ? '是' : '否' }
        ]
        if (typeof this.userBiz.depot === 'number') {
          tags.push({ key: 'depot', label: '分配仓库', value: this.userBiz.depot })
        }
        if (typeof this.userBiz.customer === 'number') {
          tags.push({ key: 'customer', label: '分配客户', value: this.userBiz.customer })
        }
        return tags
      },
      // 是否有用户管理权限（新增/删除/启用/禁用/分配）
      canManage() {
        return this.btnEnableList.indexOf(1) > -1
      },
      // 手机端顶栏操作按钮：新增
      mobileHeaderActions() {
        return [
          { key: 'add', icon: 'plus', title: '新增', primary: true, visible: this.canManage, click: this.handleAdd }
        ]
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
      // 手机端一次拉取全部用户（需按角色分组）；电脑端恢复分页
      loadData(arg) {
        this.ipagination.pageSize = this.isNarrowScreen ? 1000 : this.desktopPageSize
        const promise = JeecgListMixin.methods.loadData.call(this, arg)
        if (promise && promise.then) {
          promise.then(() => {
            this.syncMobileSelection()
          })
        }
        return promise
      },
      roleOfUser(item) {
        const role = item && item.roleName ? String(item.roleName).trim() : ''
        return role || '未分配角色'
      },
      /** 列表刷新后同步手机端选中的角色与用户 */
      syncMobileSelection() {
        if (!this.isNarrowScreen) return
        const groups = this.mobileRoleGroups
        if (groups.length === 0) {
          this.activeRoleKey = ''
          this.activeUser = null
          this.expandedRoleKeys = {}
          return
        }
        let group = null
        for (let i = 0; i < groups.length; i++) {
          if (groups[i].key === this.activeRoleKey) {
            group = groups[i]
            break
          }
        }
        if (!group) group = groups[0]
        this.activeRoleKey = group.key
        this.$set(this.expandedRoleKeys, group.key, true)
        if (this.activeUser) {
          let found = null
          for (let i = 0; i < group.users.length; i++) {
            if (group.users[i].id === this.activeUser.id) {
              found = group.users[i]
              break
            }
          }
          this.activeUser = found
          if (found) this.loadUserBiz(found)
        }
        this.loadRolePermissions(group)
      },
      /** 左侧导航：点击角色（父项） */
      onSideNavSelect(item) {
        this.selectRole(item)
      },
      /** 左侧导航：点击用户名（子项） */
      onSideNavSelectChild(child) {
        const group = this.findRoleGroup(child.roleKey)
        if (!group) return
        let user = null
        for (let i = 0; i < group.users.length; i++) {
          if (group.users[i].id === child.userId) {
            user = group.users[i]
            break
          }
        }
        if (user) this.selectUser(user, group)
      },
      /** 左侧导航：展开/收起角色 */
      onSideNavToggle(item) {
        this.$set(this.expandedRoleKeys, item.key, !this.expandedRoleKeys[item.key])
      },
      findRoleGroup(key) {
        for (let i = 0; i < this.mobileRoleGroups.length; i++) {
          if (this.mobileRoleGroups[i].key === key) return this.mobileRoleGroups[i]
        }
        return null
      },
      /** 点击角色：展示角色业务数据并展开用户列表 */
      selectRole(group) {
        this.activeRoleKey = group.key
        this.activeUser = null
        this.userBiz = { depot: null, customer: null, loading: false }
        this.$set(this.expandedRoleKeys, group.key, true)
        this.loadRolePermissions(group)
        this.$nextTick(() => {
          if (this.$refs.page) this.$refs.page.scrollContentTop()
        })
      },
      /** 点击用户名：展示该用户的业务数据 */
      selectUser(user, group) {
        this.activeRoleKey = group.key
        this.$set(this.expandedRoleKeys, group.key, true)
        this.activeUser = user
        this.loadUserBiz(user)
        this.$nextTick(() => {
          if (this.$refs.page) this.$refs.page.scrollContentTop()
        })
      },
      backToRole() {
        this.activeUser = null
        this.userBiz = { depot: null, customer: null, loading: false }
        if (this.activeRoleGroup) this.loadRolePermissions(this.activeRoleGroup)
      },
      userInitial(user) {
        return String((user && user.loginName) || '?').slice(0, 2)
      },
      /** 加载角色的页面权限与按钮权限（带缓存） */
      loadRolePermissions(group) {
        if (!group) return
        if (!group.roleId) {
          this.roleMenuTitles = []
          this.roleBtnLabels = []
          this.permLoading = false
          return
        }
        const cached = this.permissionCache[group.key]
        if (cached) {
          this.roleMenuTitles = cached.menus
          this.roleBtnLabels = cached.btns
          return
        }
        const key = group.key
        this.roleMenuTitles = []
        this.roleBtnLabels = []
        this.permLoading = true
        Promise.all([
          getAction('/function/findRoleFunction', { UBType: 'RoleFunctions', UBKeyId: group.roleId }).catch(() => []),
          getAction('/function/findRoleFunctionsById', { roleId: group.roleId }).catch(() => null)
        ]).then(res => {
          const menuRes = res[0]
          const btnRes = res[1]
          const leaves = []
          if (Array.isArray(menuRes)) {
            menuRes.forEach(node => this.flattenMenus(node.children || [], leaves))
          }
          const menus = leaves.filter(item => item.checked).map(item => item.title).filter(title => !!title)
          const labels = []
          const rows = btnRes && btnRes.code === 200 && btnRes.data ? (btnRes.data.rows || []) : []
          rows.forEach(row => {
            String(row.btnStr || '').split(',').forEach(code => {
              const label = this.roleBtnLabel(code)
              if (label && labels.indexOf(label) === -1) labels.push(label)
            })
          })
          this.$set(this.permissionCache, key, { menus: menus, btns: labels })
          if (this.activeRoleKey === key && !this.activeUser) {
            this.roleMenuTitles = menus
            this.roleBtnLabels = labels
          }
        }).finally(() => {
          this.permLoading = false
        })
      },
      flattenMenus(nodes, out) {
        (nodes || []).forEach(node => {
          if (node.children && node.children.length) {
            this.flattenMenus(node.children, out)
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
      roleBtnLabel(code) {
        const map = {
          '1': '编辑',
          '2': '审核',
          '7': '反审核',
          '3': '导出',
          '4': '启用禁用',
          '5': '打印',
          '6': '作废'
        }
        return map[String(code).trim()] || ''
      },
      /** 加载用户的仓库/客户分配数量 */
      loadUserBiz(user) {
        const userId = user.id
        const state = { depot: null, customer: null, loading: this.depotFlag === '1' || this.customerFlag === '1' }
        this.userBiz = state
        if (!state.loading) return
        const tasks = []
        if (this.depotFlag === '1') {
          tasks.push(this.fetchUserBizCount(userId, 'UserDepot').then(count => {
            if (this.activeUser && this.activeUser.id === userId) state.depot = count
          }))
        }
        if (this.customerFlag === '1') {
          tasks.push(this.fetchUserBizCount(userId, 'UserCustomer').then(count => {
            if (this.activeUser && this.activeUser.id === userId) state.customer = count
          }))
        }
        Promise.all(tasks).then(() => {
          if (this.activeUser && this.activeUser.id === userId) state.loading = false
        })
      },
      fetchUserBizCount(userId, type) {
        return getAction('/userBusiness/getBasicData', { KeyId: userId, Type: type }).then(res => {
          const list = res && res.data && res.data.userBusinessList ? res.data.userBusinessList : []
          return this.countBizValue(list.length ? list[0].value : '')
        }).catch(() => null)
      },
      countBizValue(value) {
        const matched = String(value || '').match(/\d+/g) || []
        const uniq = {}
        matched.forEach(num => {
          if (num !== '0') uniq[num] = true
        })
        return Object.keys(uniq).length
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
            // 系统开关异步返回后，补拉当前用户的分配数量
            if (this.isNarrowScreen && this.activeUser) {
              this.loadUserBiz(this.activeUser)
            }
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

  /* ==================== 手机端：角色/用户数据卡片 ==================== */
  /* 页面骨架、侧边栏、留白、滚动由 MobileSidebarPage / MobileSideNav 统一提供 */
  .um-content {
    min-width: 0;
  }
  .um-block {
    background: #fff;
    border: 1px solid #f0f0f0;
    border-radius: 12px;
    padding: 12px;
    margin-bottom: 8px;
  }
  .um-block__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }
  .um-block__title {
    font-size: 14px;
    font-weight: 500;
    color: #171717;
  }
  .um-block__title--lg {
    font-size: 16px;
    font-weight: 600;
  }
  .um-block__sub {
    flex: none;
    font-size: 12px;
    color: #8a94a6;
  }
  .um-block__empty {
    padding: 12px 0 4px;
    font-size: 12px;
    color: #999;
  }
  .um-role-meta {
    margin-top: 4px;
    font-size: 12px;
    line-height: 18px;
    color: #8a94a6;
  }
  /* 角色业务数据：2×2 指标块 */
  .um-kpis {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    margin-top: 8px;
  }
  .um-kpi {
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 8px;
    background: #f7f8fa;
    border-radius: 8px;
  }
  .um-kpi b {
    font-size: 16px;
    font-weight: 600;
    line-height: 24px;
    color: #171717;
  }
  .um-kpi span {
    font-size: 12px;
    line-height: 18px;
    color: #8a94a6;
  }
  /* 权限/业务数据标签 */
  .um-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    margin-top: 8px;
  }
  .um-tag {
    padding: 0 8px;
    font-size: 12px;
    line-height: 20px;
    color: #0958b8;
    background: #e8f3ff;
    border-radius: 8px;
  }
  .um-tag--muted {
    color: #333;
    background: #f7f8fa;
    border: 1px solid #ebedf0;
  }
  /* 用户视图 */
  .um-crumb {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 2px 0 8px;
    font-size: 12px;
    color: #8a94a6;
    cursor: pointer;
  }
  .um-crumb__sep {
    color: #c9ced6;
  }
  .um-crumb b {
    font-weight: 600;
    color: #171717;
  }
  .um-user-head {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .um-avatar {
    flex: none;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    background: #e8f3ff;
    color: #0958b8;
    font-size: 14px;
    font-weight: 600;
    line-height: 36px;
    text-align: center;
    text-transform: uppercase;
  }
  .um-user-head__main {
    flex: 1;
    min-width: 0;
  }
  .um-user-head__name {
    font-size: 16px;
    font-weight: 600;
    line-height: 22px;
    color: #171717;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .um-user-head__meta {
    margin-top: 2px;
    font-size: 12px;
    line-height: 18px;
    color: #8a94a6;
  }
  .um-status {
    flex: none;
    padding: 0 8px;
    font-size: 12px;
    line-height: 18px;
    color: #1dc981;
    border: 1px solid #1dc981;
    border-radius: 999px;
  }
  .um-status.is-off {
    color: #faad14;
    border-color: #faad14;
  }
  .um-card__more {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    font-size: 20px;
    color: #8a94a6;
  }
  .um-rows {
    margin-top: 8px;
  }
  .um-row {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    line-height: 18px;
    color: #8a94a6;
  }
  .um-row + .um-row {
    margin-top: 4px;
  }
  .um-row b {
    min-width: 0;
    font-weight: 500;
    color: #333;
    text-align: right;
    word-break: break-all;
  }
  .um-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    margin-top: 8px;
  }
  .um-action {
    height: 34px;
    padding: 0 8px;
    font-size: 13px;
    color: #171717;
    background: #fff;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    cursor: pointer;
  }
  .um-action:active {
    background: #f7f8fa;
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
