<template>
  <div class="app-container">
    <el-alert title="模拟资金模式：本页面不发生真实收款或转账；资金变更只能通过受控业务流程。" type="info" :closable="false" show-icon style="margin-bottom: 16px" />
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="ID" prop="id">
        <el-input
          v-model="queryParams.id"
          placeholder="请输入ID"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="用户ID" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入用户ID"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="提现状态" prop="withdrawStatus">
        <el-select v-model="queryParams.withdrawStatus" placeholder="请选择提现状态" clearable size="small">
          <el-option
            v-for="dict in withdrawStatusOptions"
            :key="(dict.value ?? dict.dictValue)"
            :label="(dict.label ?? dict.dictLabel)"
            :value="(dict.value ?? dict.dictValue)"
          />
        </el-select>
      </el-form-item>
  <el-form-item label="提现时间">
    <el-date-picker
        v-model="daterangeWithdrawTime"
        size="small"
        style="width: 240px"
        value-format="YYYY-MM-DD HH:mm:ss"
        type="datetimerange"
        range-separator="-"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
    ></el-date-picker>
  </el-form-item>

<!--      <el-form-item label="51结算" prop="settlementStatus">-->
<!--        <el-select v-model="queryParams.settlementStatus" placeholder="请选择51云账户结算状态" clearable size="small">-->
<!--          <el-option-->
<!--            v-for="dict in settlementStatusOptions"-->
<!--            :key="(dict.value ?? dict.dictValue)"-->
<!--            :label="(dict.label ?? dict.dictLabel)"-->
<!--            :value="(dict.value ?? dict.dictValue)"-->
<!--          />-->
<!--        </el-select>-->
<!--      </el-form-item>-->
  <el-form-item label="更新时间">
    <el-date-picker
        v-model="daterangeUpdateTime"
        size="small"
        style="width: 240px"
        value-format="YYYY-MM-DD HH:mm:ss"
        type="datetimerange"
        range-separator="-"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
    ></el-date-picker>
  </el-form-item>

<!--      <el-form-item label="提现渠道" prop="withdrawChannel">-->
<!--        <el-select v-model="queryParams.withdrawChannel" placeholder="请选择提现渠道" clearable size="small">-->
<!--          <el-option-->
<!--            v-for="dict in withdrawChannelOptions"-->
<!--            :key="(dict.value ?? dict.dictValue)"-->
<!--            :label="(dict.label ?? dict.dictLabel)"-->
<!--            :value="(dict.value ?? dict.dictValue)"-->
<!--          />-->
<!--        </el-select>-->
<!--      </el-form-item>-->
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="primary"-->
<!--          plain-->
<!--          icon="Plus"-->
<!--          size="small"-->
<!--          @click="handleAdd"-->
<!--          v-hasPermi="['mixun:settleWithdrawDetail:add']"-->
<!--        >新增</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="success"-->
<!--          plain-->
<!--          icon="Edit"-->
<!--          size="small"-->
<!--          :disabled="single"-->
<!--          @click="handleUpdate"-->
<!--          v-hasPermi="['mixun:settleWithdrawDetail:edit']"-->
<!--        >修改</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="danger"-->
<!--          plain-->
<!--          icon="Delete"-->
<!--          size="small"-->
<!--          :disabled="multiple"-->
<!--          @click="handleDelete"-->
<!--          v-hasPermi="['mixun:settleWithdrawDetail:remove']"-->
<!--        >删除</el-button>-->
<!--      </el-col>-->
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
		  :loading="exportLoading"
          @click="handleExport"
          v-hasPermi="['mixun:settleWithdrawDetail:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="settleWithdrawDetailList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="42" align="center" />
      <el-table-column label="ID" align="center" prop="id" width="70"/>
      <el-table-column label="用户ID" align="center" prop="uid" />
      <el-table-column label="消耗积分" align="center" prop="crystalAmount" />
      <el-table-column label="提现金额(分)" align="center" prop="rmbAmount" />
      <el-table-column label="支付宝" align="center" prop="alipayAccount" />
      <el-table-column label="提现状态" align="center" prop="withdrawStatus">
        <template #default="scope">
          <dict-tag :options="dict.type.withdraw_status" :value="scope.row.withdrawStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="提现时间" align="center" prop="withdrawTime" width="100">
        <template #default="scope">
          <span>{{ parseTime(scope.row.withdrawTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
<!--      <el-table-column label="提现渠道" align="center" prop="withdrawChannel">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="withdrawChannelOptions" :value="String(scope.row.withdrawChannel ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--      <el-table-column label="51状态" align="center" prop="settlementStatus">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="settlementStatusOptions" :value="String(scope.row.settlementStatus ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--      <el-table-column label="计算公式" align="center" prop="nlms" />-->
      <el-table-column label="到账金额" align="center" prop="bizFee" />
<!--      <el-table-column label="商户唯一标识号" align="center" prop="incomeSourceId" />-->
<!--      <el-table-column label="结算单流水号" align="center" prop="settlementCode" />-->
<!--      <el-table-column label="结算明细id" align="center" prop="settlementDetailId" />-->
<!--      <el-table-column label="结算单状态描述" align="center" prop="settlementStatusTitle" />-->
<!--      <el-table-column label="错误码" align="center" prop="payResultCode" />-->
<!--      <el-table-column label="发放结果描述" align="center" prop="payResultMsg" />-->
      <el-table-column label="更新时间" align="center" prop="updateTime" width="100">
        <template #default="scope">
          <span>{{ parseTime(scope.row.updateTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
<!--      <el-table-column label="大珑企业订单号" align="center" prop="tradeNo" />-->
      <el-table-column label="操作人" align="center" prop="updateBy" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:settleWithdrawDetail:edit']"
           disabled title="请使用模拟支付或审核业务操作">修改</el-button>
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

    <!-- 添加或修改用户提现记录对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="150px">
<!--        <el-form-item label="用户ID" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入用户ID" />
        </el-form-item>
        <el-form-item label="提现消耗积分" prop="crystalAmount">
          <el-input v-model="form.crystalAmount" placeholder="请输入提现消耗积分" />
        </el-form-item>
        <el-form-item label="提现金额" prop="rmbAmount">
          <el-input v-model="form.rmbAmount" placeholder="请输入提现金额" />
        </el-form-item>
        <el-form-item label="支付宝账号" prop="alipayAccount">
          <el-input v-model="form.alipayAccount" placeholder="请输入支付宝账号" />
        </el-form-item>-->
        <el-form-item label="提现状态" prop="withdrawStatus">
          <el-select v-model="form.withdrawStatus" placeholder="请选择提现状态">
            <el-option
              v-for="dict in withdrawStatusOptions"
              :key="(dict.value ?? dict.dictValue)"
              :label="(dict.label ?? dict.dictLabel)"
              :value="parseInt((dict.value ?? dict.dictValue))"
            ></el-option>
          </el-select>
        </el-form-item>
<!--        <el-form-item label="提现时间" prop="withdrawTime">
          <el-date-picker clearable size="small"
                          v-model="form.withdrawTime"
                          type="datetime"
                          value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="选择提现时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="商户唯一标识号" prop="incomeSourceId">
          <el-input v-model="form.incomeSourceId" placeholder="请输入商户唯一标识号" />
        </el-form-item>
        <el-form-item label="结算单流水号" prop="settlementCode">
          <el-input v-model="form.settlementCode" placeholder="请输入结算单流水号" />
        </el-form-item>
        <el-form-item label="结算明细id" prop="settlementDetailId">
          <el-input v-model="form.settlementDetailId" placeholder="请输入结算明细id" />
        </el-form-item>
        <el-form-item label="51云账户结算状态" prop="settlementStatus">
          <el-select v-model="form.settlementStatus" placeholder="请选择结算状态">
            <el-option
              v-for="dict in settlementStatusOptions"
              :key="(dict.value ?? dict.dictValue)"
              :label="(dict.label ?? dict.dictLabel)"
              :value="parseInt((dict.value ?? dict.dictValue))"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="结算单状态描述" prop="settlementStatusTitle">
          <el-select v-model="form.settlementStatusTitle" placeholder="请选择结算单状态描述">
            <el-option label="请选择字典生成" value="" />
          </el-select>
        </el-form-item>
        <el-form-item label="错误码" prop="payResultCode">
          <el-input v-model="form.payResultCode" placeholder="请输入错误码" />
        </el-form-item>
        <el-form-item label="发放结果描述" prop="payResultMsg">
          <el-input v-model="form.payResultMsg" placeholder="请输入发放结果描述" />
        </el-form-item>
        <el-form-item label="提现渠道" prop="withdrawChannel">
          <el-select v-model="form.withdrawChannel" placeholder="请选择提现渠道">
            <el-option
              v-for="dict in withdrawChannelOptions"
              :key="(dict.value ?? dict.dictValue)"
              :label="(dict.label ?? dict.dictLabel)"
              :value="parseInt((dict.value ?? dict.dictValue))"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="大珑企业订单号" prop="tradeNo">
          <el-input v-model="form.tradeNo" placeholder="请输入大珑企业订单号" />
        </el-form-item>
        <el-form-item label="扣税后的金额" prop="bizFee">
          <el-input v-model="form.bizFee" placeholder="请输入扣税后的金额" />
        </el-form-item>-->
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm" disabled title="请使用模拟支付或审核业务操作">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { reactive } from "vue";
import { useDict } from "@/utils/dict";
import { getDicts } from "@/api/system/dict/data";
import {
  addSettleWithdrawDetail,
  delSettleWithdrawDetail,
  exportSettleWithdrawDetail,
  getSettleWithdrawDetail,
  listSettleWithdrawDetail,
  retry,
  returnUserCrystal,
  updateSettleWithdrawDetail
} from "@/api/mixun/settleWithdrawDetail";

export default {
  name: "SettleWithdrawDetail",
  setup() {
    const type = reactive(useDict(...['withdraw_status']));
    return { dict: { type } };
  },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 导出遮罩层
      exportLoading: false,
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
      // 用户提现记录表格数据
      settleWithdrawDetailList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 提现状态字典
      withdrawStatusOptions: [],
      // 提现时间时间范围
      daterangeWithdrawTime: [],
      // 结算状态字典
      settlementStatusOptions: [],
      // 更新时间时间范围
      daterangeUpdateTime: [],
      // 提现渠道字典
      withdrawChannelOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        id: null,
        uid: null,
        withdrawStatus: null,
        withdrawTime: null,
        settlementStatus: null,
        updateTime: null,
        withdrawChannel: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        uid: [
          { required: true, message: "用户ID不能为空", trigger: "blur" }
        ],
        crystalAmount: [
          { required: true, message: "提现消耗积分不能为空", trigger: "blur" }
        ],
        rmbAmount: [
          { required: true, message: "提现金额不能为空", trigger: "blur" }
        ],
        alipayAccount: [
          { required: true, message: "支付宝账号不能为空", trigger: "blur" }
        ],
        withdrawStatus: [
          { required: true, message: "提现状态不能为空", trigger: "change" }
        ],
        withdrawTime: [
          { required: true, message: "提现时间不能为空", trigger: "blur" }
        ],
        incomeSourceId: [
          { required: true, message: "商户唯一标识号不能为空", trigger: "blur" }
        ],
        settlementCode: [
          { required: true, message: "结算单流水号不能为空", trigger: "blur" }
        ],
        settlementDetailId: [
          { required: true, message: "结算明细id不能为空", trigger: "blur" }
        ],
        settlementStatusTitle: [
          { required: true, message: "结算单状态描述不能为空", trigger: "change" }
        ],
        payResultCode: [
          { required: true, message: "错误码不能为空", trigger: "blur" }
        ],
        payResultMsg: [
          { required: true, message: "发放结果描述不能为空", trigger: "blur" }
        ],
        updateTime: [
          { required: true, message: "更新时间不能为空", trigger: "blur" }
        ],
        withdrawChannel: [
          { required: true, message: "提现渠道不能为空", trigger: "change" }
        ],
        tradeNo: [
          { required: true, message: "大珑企业订单号不能为空", trigger: "blur" }
        ],
        bizFee: [
          { required: true, message: "扣税后的金额不能为空", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
    getDicts("withdraw_status").then(response => {
      this.withdrawStatusOptions = response.data;
    });
    getDicts("settlement_status").then(response => {
      this.settlementStatusOptions = response.data;
    });
    getDicts("withdraw_channel").then(response => {
      this.withdrawChannelOptions = response.data;
    });
  },
  methods: {
    /** 查询用户提现记录列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeWithdrawTime && '' != this.daterangeWithdrawTime) {
        this.queryParams.params["beginWithdrawTime"] = this.daterangeWithdrawTime[0];
        this.queryParams.params["endWithdrawTime"] = this.daterangeWithdrawTime[1];
      }
      if (null != this.daterangeUpdateTime && '' != this.daterangeUpdateTime) {
        this.queryParams.params["beginUpdateTime"] = this.daterangeUpdateTime[0];
        this.queryParams.params["endUpdateTime"] = this.daterangeUpdateTime[1];
      }
      listSettleWithdrawDetail(this.queryParams).then(response => {
        this.settleWithdrawDetailList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 提现状态字典翻译
    withdrawStatusFormat(row, column) {
      return this.selectDictLabel(this.withdrawStatusOptions, row.withdrawStatus);
    },
    // 结算状态字典翻译
    settlementStatusFormat(row, column) {
      return this.selectDictLabel(this.settlementStatusOptions, row.settlementStatus);
    },
    // 提现渠道字典翻译
    withdrawChannelFormat(row, column) {
      return this.selectDictLabel(this.withdrawChannelOptions, row.withdrawChannel);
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
        incomeSourceId: null,
        settlementCode: null,
        settlementDetailId: null,
        settlementStatus: null,
        settlementStatusTitle: null,
        payResultCode: null,
        payResultMsg: null,
        updateTime: null,
        withdrawChannel: null,
        tradeNo: null,
        bizFee: null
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
      this.daterangeWithdrawTime = [];
      this.daterangeUpdateTime = [];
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
      this.title = "添加用户提现记录";
                                                                            },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.reset();
      const id = row.id || this.ids
      getSettleWithdrawDetail(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改用户提现记录";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateSettleWithdrawDetail(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addSettleWithdrawDetail(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除用户提现记录编号为"' + ids + '"的数据项?', "警告", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning"
        }).then(function() {
          return delSettleWithdrawDetail(ids);
        }).then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        }).catch(() => {});
    },
    retry(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否重新执行模拟提现?', "警告", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }).then(function() {
        return retry(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("重新执行模拟提现");
      }).catch(() => {});
    },
    returnCrystal(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否退积分?', "警告", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }).then(function() {
        return returnUserCrystal(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("退积分成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      return this.download('/mixun/admin/settleWithdrawDetail/export', { ...this.queryParams }, `settleWithdrawDetail_${Date.now()}.xlsx`);
    }
  }
};
</script>
