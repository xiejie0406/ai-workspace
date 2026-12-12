<template>
  <div class="app-container">
    <el-alert title="模拟资金模式：本页面不发生真实收款或转账；资金变更只能通过受控业务流程。" type="info" :closable="false" show-icon style="margin-bottom: 16px" />
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="用户ID" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入用户ID"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="支付宝" prop="alipayAccount">
        <el-input
          v-model="queryParams.alipayAccount"
          placeholder="请输入支付宝"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="金额" prop="rmbAmount">
        <el-input
          v-model="queryParams.rmbAmount"
          placeholder="查找大于该金额的记录"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="提现状态" prop="withdrawStatus">
        <el-select v-model="queryParams.withdrawStatus" placeholder="请选择提现状态" clearable size="small">
          <el-option
              v-for="option in withdrawStatusOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
        </el-select>
      </el-form-item>

      <el-form-item label="提现时间" prop="withdrawTime">
        <el-date-picker clearable
          v-model="queryParams.withdrawTime"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择提现时间">
        </el-date-picker>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <!-- <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['mixun:audit:add']"
         disabled title="请使用模拟支付或审核业务操作">新增</el-button>
      </el-col> -->
      <!-- <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          size="small"
          @click="handleUpdate"
          v-hasPermi="['mixun:audit:edit']"
         disabled title="请使用模拟支付或审核业务操作">修改</el-button>
      </el-col> -->
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          size="small"
          @click="handleBatchWithdraw"
         :disabled="!ids.length" v-hasPermi="['mixun:audit:edit']">批量模拟提现</el-button>
      </el-col> 
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
          @click="handleExport"
          v-hasPermi="['mixun:audit:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="auditList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键id" align="center" prop="id" />
      <el-table-column label="用户ID" align="center" prop="uid" />
      <!-- <el-table-column label="消耗密宝" align="center" prop="crystalAmount" /> -->
      <!-- <el-table-column label="提现金额(元)" align="center" prop="rmbAmount" /> -->
      <el-table-column label="消耗密宝" align="center" prop="crystalAmount">
        <template #default="scope">
          {{ Number(scope.row.crystalAmount ?? 0).toFixed(2) }}
        </template>
      </el-table-column>
      <el-table-column label="人民币金额" align="center" prop="rmbAmount">
        <template #default="scope">
          {{ Number(scope.row.rmbAmount ?? 0).toFixed(2) }}
        </template>
      </el-table-column>
      <el-table-column label="支付宝" align="center" prop="alipayAccount" />
      <!-- <el-table-column label="提现状态：0-在途，1-成功，2-失败，4-延时发放" align="center" prop="withdrawStatus" /> -->
      <el-table-column label="提现状态" align="center" prop="withdrawStatus">
      <template #default="scope">
        <el-tag v-if="scope.row.withdrawStatus === 0">在途</el-tag>
        <el-tag v-else-if="scope.row.withdrawStatus === 1" type="success">成功</el-tag>
        <el-tag v-else-if="scope.row.withdrawStatus === 2" type="danger">失败</el-tag>
        <el-tag v-else-if="scope.row.withdrawStatus === 3" type="danger">存在风险</el-tag>
        <el-tag v-else-if="scope.row.withdrawStatus === 4" type="warning">延时发放</el-tag>
        <el-tag v-else-if="scope.row.withdrawStatus === 5" type="warning">提现已撤回</el-tag>
      </template>
    </el-table-column>

      <el-table-column label="提现时间" align="center" prop="withdrawTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.withdrawTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="提现渠道" align="center" prop="withdrawChannel">
        <template #default="scope">
          <el-tag v-if="scope.row.withdrawChannel === 1" type="success">支付宝</el-tag>
          <el-tag v-else-if="scope.row.withdrawChannel === 2">微信</el-tag> 
        </template>
      </el-table-column>
      <el-table-column label="支付宝流水号" align="center" prop="tradeNo" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            type="warning"
            icon="Edit"
            @click="handleWithdraw(scope.row)"
            v-hasPermi="['mixun:audit:edit']"
          >模拟提现</el-button>
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:audit:edit']"
           disabled title="请使用模拟支付或审核业务操作">修改</el-button>
          <!-- <el-button
            size="small"
            link type="primary"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['mixun:audit:remove']"
           disabled title="请使用模拟支付或审核业务操作">删除</el-button> -->
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改用户提现审核对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="提现状态" prop="withdrawStatus">
          <el-select v-model="form.withdrawStatus" placeholder="请选择提现状态" clearable size="small">
            <el-option
              v-for="option in withdrawStatusOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
        <!-- <el-form-item label="用户ID" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入用户ID" />
        </el-form-item>
        <el-form-item label="消耗密宝" prop="crystalAmount">
          <el-input v-model="form.crystalAmount" placeholder="请输入消耗密宝" />
        </el-form-item>
        <el-form-item label="提现金额(元)" prop="rmbAmount">
          <el-input v-model="form.rmbAmount" placeholder="请输入提现金额(元)" />
        </el-form-item>
        <el-form-item label="支付宝" prop="alipayAccount">
          <el-input v-model="form.alipayAccount" placeholder="请输入支付宝" />
        </el-form-item>
        <el-form-item label="提现时间" prop="withdrawTime">
          <el-date-picker clearable
            v-model="form.withdrawTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择提现时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="提现渠道，1：支付宝，2：微信" prop="withdrawChannel">
          <el-input v-model="form.withdrawChannel" placeholder="请输入提现渠道，1：支付宝，2：微信" />
        </el-form-item>
        <el-form-item label="支付宝流水号" prop="tradeNo">
          <el-input v-model="form.tradeNo" placeholder="请输入支付宝流水号" />
        </el-form-item> -->
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm" disabled title="请使用模拟支付或审核业务操作">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { listAudit, getAudit, delAudit, addAudit, updateAudit,updateWithdraw } from "@/api/mixun/audit";

export default {
  name: "Audit",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 用户提现审核表格数据
      auditList: [],
      withdrawStatusOptions: [
        { label: '在途', value: 0 },
        { label: '成功', value: 1 },
        { label: '失败', value: 2 },
        { label: '存在风险', value: 3 },
        { label: '延时发放', value: 4 },
        { label: '提现已撤回', value: 5 }
      ],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        alipayAccount: null,
        withdrawStatus: null,
        rmbAmount:null,
        withdrawTime: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        uid: [
          { required: true, message: "用户ID不能为空", trigger: "blur" }
        ],
        crystalAmount: [
          { required: true, message: "消耗密宝不能为空", trigger: "blur" }
        ],
        rmbAmount: [
          { required: true, message: "提现金额(元)不能为空", trigger: "blur" }
        ],
        alipayAccount: [
          { required: true, message: "支付宝不能为空", trigger: "blur" }
        ],
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询用户提现审核列表 */
    getList() {
      this.loading = true;
      listAudit(this.queryParams).then(response => {
        this.auditList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        uid: null,
        crystalAmount: null,
        rmbAmount: null,
        alipayAccount: null,
        withdrawStatus: null,
        withdrawTime: null,
        updateTime: null,
        withdrawChannel: null,
        tradeNo: null,
        updateBy: null
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length!==1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.reset();
      this.open = true;
      this.title = "添加用户提现审核";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.reset();
      const id = row.id || this.ids
      getAudit(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改用户提现审核";
      });
    },
    async handleBatchWithdraw() {
      await this.$modal.confirm('确认对选中申请执行模拟提现？不会发生真实转账。');
      try {
        for (const id of this.ids) {
          const response = await getAudit(id);
          await updateWithdraw(response.data);
        }
        this.$modal.msgSuccess('模拟提现处理完成');
      } finally { this.getList(); }
    },
    handleWithdraw(row) {
      this.reset();
      const id = row.id || this.ids
      this.$modal.confirm('确认执行模拟提现？不会发生真实转账。').then(() => updateWithdraw(row)).then(response => {
        this.$modal.msgSuccess("模拟提现处理完成");
        this.getList();
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateAudit(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addAudit(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认提现编号为"' + ids + '"的数据项？').then(function() {
        return delAudit(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("模拟提现处理完成");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/audit/export', {
        ...this.queryParams
      }, `audit_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
