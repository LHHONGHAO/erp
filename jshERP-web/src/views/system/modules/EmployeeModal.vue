<template>
  <div ref="container">
    <a-modal
      :title="title"
      :width="700"
      :visible="visible"
      :confirmLoading="confirmLoading"
      :getContainer="() => $refs.container"
      :maskStyle="{'top':'93px','left':'154px'}"
      :wrapClassName="wrapClassNameInfo()"
      :mask="isDesktop()"
      :maskClosable="false"
      :okButtonProps="{ props: {disabled: disableSubmit} }"
      @ok="handleOk"
      @cancel="handleCancel"
      cancelText="取消"
      okText="保存"
      style="top:15%;height: 65%;">
      <template slot="footer">
        <a-button key="back" v-if="isReadOnly" @click="handleCancel">取消</a-button>
      </template>
      <a-spin :spinning="confirmLoading">
        <a-form :form="form" id="employeeModal">
          <a-row :gutter="24">
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="工号">
                <a-input placeholder="请输入工号" v-decorator.trim="['empNo']" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="姓名">
                <a-input placeholder="请输入姓名" v-decorator.trim="['name', validatorRules.name]" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="手机号">
                <a-input placeholder="请输入手机号" v-decorator.trim="['phone', validatorRules.phone]" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="部门">
                <a-input placeholder="请输入部门" v-decorator.trim="['department']" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="岗位">
                <a-input placeholder="请输入岗位" v-decorator.trim="['position']" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="入职日期">
                <a-date-picker
                  style="width: 100%"
                  format="YYYY-MM-DD"
                  placeholder="请选择入职日期"
                  v-decorator="['entryDate']" />
              </a-form-item>
            </a-col>
            <a-col :md="12" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="状态">
                <a-switch
                  checked-children="启用"
                  un-checked-children="停用"
                  v-decorator="['enabled', { valuePropName: 'checked', initialValue: true }]" />
              </a-form-item>
            </a-col>
          </a-row>
          <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="备注">
            <a-textarea placeholder="请输入备注" :rows="3" v-decorator.trim="['remark']" />
          </a-form-item>
        </a-form>
      </a-spin>
    </a-modal>
  </div>
</template>

<script>
  import pick from 'lodash.pick'
  import moment from 'moment'
  import { addEmployee, editEmployee, checkEmployee } from '@/api/api'
  import { autoJumpNextInput } from '@/utils/util'
  import { mixinDevice } from '@/utils/mixin'

  export default {
    name: 'EmployeeModal',
    mixins: [mixinDevice],
    data () {
      return {
        title: '操作',
        visible: false,
        model: {},
        isReadOnly: false,
        disableSubmit: false,
        labelCol: {
          xs: { span: 24 },
          sm: { span: 7 }
        },
        wrapperCol: {
          xs: { span: 24 },
          sm: { span: 15 }
        },
        confirmLoading: false,
        form: this.$form.createForm(this),
        validatorRules: {
          name: {
            rules: [
              { required: true, message: '请输入姓名!' },
              { min: 1, max: 30, message: '长度在 1 到 30 个字符', trigger: 'blur' },
              { validator: this.validateEmployeeName }
            ]
          },
          phone: {
            rules: [
              { pattern: /^$|^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
            ]
          }
        }
      }
    },
    methods: {
      add () {
        this.edit({})
      },
      edit (record) {
        this.form.resetFields()
        this.model = Object.assign({}, record)
        this.visible = true
        this.$nextTick(() => {
          let entryDate = record && record.entryDate ? moment(record.entryDate, 'YYYY-MM-DD') : null
          this.form.setFieldsValue(pick(this.model, 'empNo', 'name', 'phone', 'department', 'position', 'remark'))
          this.form.setFieldsValue({
            entryDate: entryDate,
            enabled: this.model.enabled === undefined || this.model.enabled === null ? true : !!this.model.enabled
          })
          autoJumpNextInput('employeeModal')
        })
      },
      close () {
        this.$emit('close')
        this.visible = false
      },
      handleOk () {
        const that = this
        this.form.validateFields((err, values) => {
          if (!err) {
            that.confirmLoading = true
            let formData = Object.assign(this.model, values)
            if (formData.entryDate && formData.entryDate.format) {
              formData.entryDate = formData.entryDate.format('YYYY-MM-DD')
            }
            let obj = formData.id ? editEmployee(formData) : addEmployee(formData)
            obj.then((res) => {
              if (res.code === 200) {
                that.$emit('ok')
                that.$message.success(formData.id ? '修改成功' : '新增成功')
              } else {
                that.$message.warning((res.data && res.data.message) || res.data)
              }
            }).finally(() => {
              that.confirmLoading = false
              that.close()
            })
          }
        })
      },
      handleCancel () {
        this.close()
      },
      validateEmployeeName (rule, value, callback) {
        let params = {
          name: value,
          id: this.model.id ? this.model.id : 0
        }
        checkEmployee(params).then((res) => {
          if (res && res.code === 200) {
            if (!res.data.status) {
              callback()
            } else {
              callback('员工姓名已存在')
            }
          } else {
            callback(res.data)
          }
        })
      }
    }
  }
</script>

<style scoped>
  @import '~@assets/less/common.less'
</style>
