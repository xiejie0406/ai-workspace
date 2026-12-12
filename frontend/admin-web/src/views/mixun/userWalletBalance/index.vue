<template>
  <div class="app-container">
    <el-alert title="模拟资金模式：本页面不发生真实收款或转账；资金变更只能通过受控业务流程。" type="info" :closable="false" show-icon style="margin-bottom: 16px" />
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="uid" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入uid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="最后充值">
        <el-date-picker
          v-model="daterangeLastRechargeTime"
          style="width: 240px"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="更新时间" prop="updateTime">
        <el-date-picker clearable
          v-model="queryParams.updateTime"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择更新时间">
        </el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

<!--    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['mixun:userWalletBalance:add']"
         disabled title="请使用模拟支付或审核业务操作">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          size="small"
          @click="handleUpdate"
          v-hasPermi="['mixun:userWalletBalance:edit']"
         disabled title="请使用模拟支付或审核业务操作">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          size="small"
          @click="handleDelete"
          v-hasPermi="['mixun:userWalletBalance:remove']"
         disabled title="请使用模拟支付或审核业务操作">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
          @click="handleExport"
          v-hasPermi="['mixun:userWalletBalance:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>-->

    <el-table v-loading="loading" :data="userWalletBalanceList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="id" align="center" prop="id" />
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="充值积分" align="center" prop="rechargePoints" />
      <el-table-column label="免费积分" align="center" prop="freePoints" />
      <el-table-column label="收益积分" align="center" prop="revenuePoints" />
      <el-table-column label="会员等级" align="center" prop="memberLevel">
        <template #default="scope">{{ scope.row.memberLevel ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="最后充值时间" align="center" prop="lastRechargeTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.lastRechargeTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" align="center" prop="updateTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.updateTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
<!--      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:userWalletBalance:edit']"
           disabled title="请使用模拟支付或审核业务操作">修改</el-button>
          <el-button
            size="small"
            link type="primary"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['mixun:userWalletBalance:remove']"
           disabled title="请使用模拟支付或审核业务操作">删除</el-button>
        </template>
      </el-table-column>-->
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改用户钱包对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="uid" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入uid" />
        </el-form-item>
        <el-form-item label="充值积分" prop="rechargePoints">
          <el-input v-model="form.rechargePoints" placeholder="请输入充值积分" />
        </el-form-item>
        <el-form-item label="免费积分" prop="freePoints">
          <el-input v-model="form.freePoints" placeholder="请输入免费积分" />
        </el-form-item>
        <el-form-item label="收益积分" prop="revenuePoints">
          <el-input v-model="form.revenuePoints" placeholder="请输入收益积分" />
        </el-form-item>
        <el-form-item label="会员等级" prop="memberLevel">
          <el-input v-model="form.memberLevel" placeholder="请输入会员等级" />
        </el-form-item>
        <el-form-item label="最后充值时间" prop="lastRechargeTime">
          <el-date-picker clearable
            v-model="form.lastRechargeTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择最后充值时间">
          </el-date-picker>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm" disabled title="请使用模拟支付或审核业务操作">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { listUserWalletBalance, getUserWalletBalance, delUserWalletBalance, addUserWalletBalance, updateUserWalletBalance } from "@/api/mixun/userWalletBalance";

export default {
  name: "UserWalletBalance",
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
      // 用户钱包表格数据
      userWalletBalanceList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 最后充值时间时间范围
      daterangeLastRechargeTime: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        rechargePoints: null,
        freePoints: null,
        revenuePoints: null,
        memberLevel: null,
        lastRechargeTime: null,
        updateTime: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询用户钱包列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeLastRechargeTime && '' != this.daterangeLastRechargeTime) {
        this.queryParams.params["beginLastRechargeTime"] = this.daterangeLastRechargeTime[0];
        this.queryParams.params["endLastRechargeTime"] = this.daterangeLastRechargeTime[1];
      }
      listUserWalletBalance(this.queryParams).then(response => {
        this.userWalletBalanceList = response.rows;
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
        rechargePoints: null,
        freePoints: null,
        revenuePoints: null,
        memberLevel: null,
        lastRechargeTime: null,
        createTime: null,
        updateTime: null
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
      this.daterangeLastRechargeTime = [];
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
      this.title = "添加用户钱包";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.reset();
      const id = row.id || this.ids
      getUserWalletBalance(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改用户钱包";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateUserWalletBalance(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addUserWalletBalance(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除用户钱包编号为"' + ids + '"的数据项？').then(function() {
        return delUserWalletBalance(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/userWalletBalance/export', {
        ...this.queryParams
      }, `userWalletBalance_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
