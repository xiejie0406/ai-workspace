<template>
  <div class="app-container">
    <el-alert title="模拟资金模式：本页面不发生真实收款或转账；资金变更只能通过受控业务流程。" type="info" :closable="false" show-icon style="margin-bottom: 16px" />
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="充值单id" prop="rechargeId">
        <el-input
          v-model="queryParams.rechargeId"
          placeholder="请输入充值单id"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="用户UID" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入用户UID"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="商品id" prop="productId">
        <el-input
          v-model="queryParams.productId"
          placeholder="请输入商品id"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="产品平台" prop="productPlatType">
        <el-select v-model="queryParams.productPlatType" placeholder="请选择产品平台" clearable>
          <el-option
            v-for="dict in dict.type.product_plat_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="商品类型" prop="productType">
        <el-select v-model="queryParams.productType" placeholder="请选择商品类型" clearable>
          <el-option
            v-for="dict in dict.type.product_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="支付渠道" prop="rechargeChannel">
        <el-select v-model="queryParams.rechargeChannel" placeholder="请选择支付渠道" clearable>
          <el-option
            v-for="dict in dict.type.recharge_channel"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="充值状态" prop="rechargeStatus">
        <el-select v-model="queryParams.rechargeStatus" placeholder="请选择充值状态" clearable>
          <el-option
            v-for="dict in dict.type.app_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="支付时间">
        <el-date-picker
          v-model="daterangePayTime"
          style="width: 240px"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="平台类型" prop="platType">
        <el-select v-model="queryParams.platType" placeholder="请选择平台类型" clearable>
          <el-option
            v-for="dict in dict.type.plat_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="设备类型" prop="deviceType">
        <el-select v-model="queryParams.deviceType" placeholder="请选择设备类型" clearable>
          <el-option
            v-for="dict in dict.type.device_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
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
          v-hasPermi="['mixun:rechargeOrder:add']"
         disabled title="请使用模拟支付或审核业务操作">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          size="small"
          @click="handleUpdate"
          v-hasPermi="['mixun:rechargeOrder:edit']"
         disabled title="请使用模拟支付或审核业务操作">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          size="small"
          @click="handleDelete"
          v-hasPermi="['mixun:rechargeOrder:remove']"
         disabled title="请使用模拟支付或审核业务操作">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
          @click="handleExport"
          v-hasPermi="['mixun:rechargeOrder:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>-->

    <el-table v-loading="loading" :data="rechargeOrderList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
<!--      <el-table-column label="id" align="center" prop="id" />-->
      <el-table-column label="充值单id" align="center" prop="rechargeId" />
      <el-table-column label="用户UID" align="center" prop="uid" />
      <el-table-column label="商品id" align="center" prop="productId" />
      <el-table-column label="充值商品" align="center" prop="productName" />
      <el-table-column label="产品平台" align="center" prop="productPlatType">
        <template #default="scope">
          <dict-tag :options="dict.type.product_plat_type" :value="scope.row.productPlatType"/>
        </template>
      </el-table-column>
<!--      <el-table-column label="商品金额(分)" align="center" prop="productPrice" />-->
      <el-table-column label="商品类型" align="center" prop="productType">
        <template #default="scope">
          <dict-tag :options="dict.type.product_type" :value="scope.row.productType"/>
        </template>
      </el-table-column>
      <el-table-column label="钻石数量" align="center" prop="coinAmount" />
      <el-table-column label="赠送积分" align="center" prop="cashbackCoinAmount" />
<!--      <el-table-column label="vip天数" align="center" prop="vipDays" />-->
      <el-table-column label="金额(分)" align="center" prop="rechargeAmount" />
      <el-table-column label="支付渠道" align="center" prop="rechargeChannel">
        <template #default="scope">
          <dict-tag :options="dict.type.recharge_channel" :value="scope.row.rechargeChannel"/>
        </template>
      </el-table-column>
      <el-table-column label="充值IP" align="center" prop="rechargeIp" />
      <el-table-column label="充值状态" align="center" prop="rechargeStatus">
        <template #default="scope">
          <dict-tag :options="dict.type.app_yes_no" :value="scope.row.rechargeStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="渠道单号" align="center" prop="channelOrderNo" />
<!--      <el-table-column label="创建时间" align="center" prop="createAt" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createAt, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>-->
      <el-table-column label="支付时间" align="center" prop="payTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.payTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
<!--      <el-table-column label="回调时间" align="center" prop="notifyTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.notifyTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>-->
<!--      <el-table-column label="推广linkid" align="center" prop="linkId" />-->
<!--      <el-table-column label="充值来源" align="center" prop="paySource" />-->
<!--      <el-table-column label="平台类型" align="center" prop="platType">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="dict.type.plat_type" :value="scope.row.platType"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--      <el-table-column label="支付商户号" align="center" prop="mchId" />-->
<!--      <el-table-column label="小程序appid" align="center" prop="miniAppId" />-->
<!--      <el-table-column label="剧集ID" align="center" prop="movieId" />-->
<!--      <el-table-column label="启动来源" align="center" prop="startSource" />-->
      <el-table-column label="设备类型" align="center" prop="deviceType">
        <template #default="scope">
          <dict-tag :options="dict.type.device_type" :value="scope.row.deviceType"/>
        </template>
      </el-table-column>
<!--      <el-table-column label="分销商ID" align="center" prop="deptId" />-->
<!--      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:rechargeOrder:edit']"
           disabled title="请使用模拟支付或审核业务操作">修改</el-button>
          <el-button
            size="small"
            link type="primary"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['mixun:rechargeOrder:remove']"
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

    <!-- 添加或修改用户充值记录（充值单）对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="充值单id" prop="rechargeId">
          <el-input v-model="form.rechargeId" placeholder="请输入充值单id" />
        </el-form-item>
        <el-form-item label="用户UID" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入用户UID" />
        </el-form-item>
        <el-form-item label="商品id" prop="productId">
          <el-input v-model="form.productId" placeholder="请输入商品id" />
        </el-form-item>
        <el-form-item label="充值商品" prop="productName">
          <el-input v-model="form.productName" placeholder="请输入充值商品" />
        </el-form-item>
        <el-form-item label="产品平台" prop="productPlatType">
          <el-select v-model="form.productPlatType" placeholder="请选择产品平台">
            <el-option
              v-for="dict in dict.type.product_plat_type"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="商品金额(分)" prop="productPrice">
          <el-input v-model="form.productPrice" placeholder="请输入商品金额(分)" />
        </el-form-item>
        <el-form-item label="商品类型" prop="productType">
          <el-select v-model="form.productType" placeholder="请选择商品类型">
            <el-option
              v-for="dict in dict.type.product_type"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="钻石数量" prop="coinAmount">
          <el-input v-model="form.coinAmount" placeholder="请输入钻石数量" />
        </el-form-item>
        <el-form-item label="赠送K币数" prop="cashbackCoinAmount">
          <el-input v-model="form.cashbackCoinAmount" placeholder="请输入赠送K币数" />
        </el-form-item>
        <el-form-item label="vip天数" prop="vipDays">
          <el-input v-model="form.vipDays" placeholder="请输入vip天数" />
        </el-form-item>
        <el-form-item label="充值金额(分)" prop="rechargeAmount">
          <el-input v-model="form.rechargeAmount" placeholder="请输入充值金额(分)" />
        </el-form-item>
        <el-form-item label="支付渠道" prop="rechargeChannel">
          <el-select v-model="form.rechargeChannel" placeholder="请选择支付渠道">
            <el-option
              v-for="dict in dict.type.recharge_channel"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="充值IP" prop="rechargeIp">
          <el-input v-model="form.rechargeIp" placeholder="请输入充值IP" />
        </el-form-item>
        <el-form-item label="充值状态" prop="rechargeStatus">
          <el-select v-model="form.rechargeStatus" placeholder="请选择充值状态">
            <el-option
              v-for="dict in dict.type.app_yes_no"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="渠道单号" prop="channelOrderNo">
          <el-input v-model="form.channelOrderNo" placeholder="请输入渠道单号" />
        </el-form-item>
        <el-form-item label="创建时间" prop="createAt">
          <el-date-picker clearable
                          v-model="form.createAt"
                          type="date"
                          value-format="YYYY-MM-DD"
                          placeholder="请选择创建时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="支付时间" prop="payTime">
          <el-date-picker clearable
                          v-model="form.payTime"
                          type="date"
                          value-format="YYYY-MM-DD"
                          placeholder="请选择支付时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="回调时间" prop="notifyTime">
          <el-date-picker clearable
                          v-model="form.notifyTime"
                          type="date"
                          value-format="YYYY-MM-DD"
                          placeholder="请选择回调时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="推广linkid" prop="linkId">
          <el-input v-model="form.linkId" placeholder="请输入推广linkid" />
        </el-form-item>
        <el-form-item label="平台类型" prop="platType">
          <el-select v-model="form.platType" placeholder="请选择平台类型">
            <el-option
              v-for="dict in dict.type.plat_type"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="支付商户号" prop="mchId">
          <el-input v-model="form.mchId" placeholder="请输入支付商户号" />
        </el-form-item>
        <el-form-item label="小程序appid" prop="miniAppId">
          <el-input v-model="form.miniAppId" placeholder="请输入小程序appid" />
        </el-form-item>
        <el-form-item label="剧集ID" prop="movieId">
          <el-input v-model="form.movieId" placeholder="请输入剧集ID" />
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceType">
          <el-select v-model="form.deviceType" placeholder="请选择设备类型">
            <el-option
              v-for="dict in dict.type.device_type"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="分销商ID" prop="deptId">
          <el-input v-model="form.deptId" placeholder="请输入分销商ID" />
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
import { reactive } from "vue";
import { useDict } from "@/utils/dict";
import { listRechargeOrder, getRechargeOrder, delRechargeOrder, addRechargeOrder, updateRechargeOrder } from "@/api/mixun/rechargeOrder";

export default {
  name: "RechargeOrder",
  setup() {
    const type = reactive(useDict(...['product_plat_type', 'plat_type', 'product_type', 'recharge_channel', 'device_type', 'app_yes_no']));
    return { dict: { type } };
  },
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
      // 用户充值记录（充值单）表格数据
      rechargeOrderList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 分销商ID时间范围
      daterangePayTime: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        rechargeId: null,
        uid: null,
        productId: null,
        productPlatType: null,
        productType: null,
        rechargeChannel: null,
        rechargeStatus: null,
        payTime: null,
        paySource: null,
        platType: null,
        startSource: null,
        deviceType: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        rechargeId: [
          { required: true, message: "充值单id不能为空", trigger: "blur" }
        ],
        uid: [
          { required: true, message: "用户UID不能为空", trigger: "blur" }
        ],
        productId: [
          { required: true, message: "商品id不能为空", trigger: "blur" }
        ],
        productName: [
          { required: true, message: "充值商品不能为空", trigger: "blur" }
        ],
        productPrice: [
          { required: true, message: "商品金额(分)不能为空", trigger: "blur" }
        ],
        productType: [
          { required: true, message: "商品类型不能为空", trigger: "change" }
        ],
        coinAmount: [
          { required: true, message: "钻石数量不能为空", trigger: "blur" }
        ],
        cashbackCoinAmount: [
          { required: true, message: "赠送K币数不能为空", trigger: "blur" }
        ],
        vipDays: [
          { required: true, message: "vip天数不能为空", trigger: "blur" }
        ],
        rechargeAmount: [
          { required: true, message: "充值金额(分)不能为空", trigger: "blur" }
        ],
        rechargeChannel: [
          { required: true, message: "支付渠道不能为空", trigger: "change" }
        ],
        rechargeIp: [
          { required: true, message: "充值IP不能为空", trigger: "blur" }
        ],
        rechargeStatus: [
          { required: true, message: "充值状态不能为空", trigger: "change" }
        ],
        createAt: [
          { required: true, message: "创建时间不能为空", trigger: "blur" }
        ],
        platType: [
          { required: true, message: "平台类型不能为空", trigger: "change" }
        ],
        movieId: [
          { required: true, message: "剧集ID不能为空", trigger: "blur" }
        ],
        deviceType: [
          { required: true, message: "设备类型不能为空", trigger: "change" }
        ],
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询用户充值记录（充值单）列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangePayTime && '' != this.daterangePayTime) {
        this.queryParams.params["beginPayTime"] = this.daterangePayTime[0];
        this.queryParams.params["endPayTime"] = this.daterangePayTime[1];
      }
      listRechargeOrder(this.queryParams).then(response => {
        this.rechargeOrderList = response.rows;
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
        rechargeId: null,
        uid: null,
        productId: null,
        productName: null,
        productPlatType: null,
        productPrice: null,
        productType: null,
        coinAmount: null,
        cashbackCoinAmount: null,
        vipDays: null,
        rechargeAmount: null,
        rechargeChannel: null,
        rechargeIp: null,
        rechargeStatus: null,
        channelOrderNo: null,
        createAt: null,
        payTime: null,
        notifyTime: null,
        linkId: null,
        paySource: null,
        platType: null,
        mchId: null,
        miniAppId: null,
        movieId: null,
        startSource: null,
        deviceType: null,
        deptId: null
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
      this.daterangePayTime = [];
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
      this.title = "添加用户充值记录（充值单）";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.reset();
      const id = row.id || this.ids
      getRechargeOrder(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改用户充值记录（充值单）";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$modal.msgWarning('资金记录禁止通用增删改，请使用模拟支付或审核业务操作');
      return;
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateRechargeOrder(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addRechargeOrder(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除用户充值记录（充值单）编号为"' + ids + '"的数据项？').then(function() {
        return delRechargeOrder(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/rechargeOrder/export', {
        ...this.queryParams
      }, `rechargeOrder_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
