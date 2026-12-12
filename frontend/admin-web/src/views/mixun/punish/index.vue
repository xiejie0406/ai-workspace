<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="Uid" prop="content">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入Uid"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>

      <el-form-item label="开始时间">
        <el-date-picker
          v-model="daterangeStartTime"
          size="small"
          style="width: 240px"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="datetimerange"
          range-separator="-"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
        ></el-date-picker>
      </el-form-item>

      <el-form-item label="结束时间">
        <el-date-picker
          v-model="daterangeEndTime"
          size="small"
          style="width: 240px"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="datetimerange"
          range-separator="-"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
        ></el-date-picker>
      </el-form-item>

      <el-form-item label="类型  " prop="type">
        <el-select v-model="queryParams.type" placeholder="请选择类型  " clearable size="small">
          <el-option
            v-for="dict in typeOptions"
            :key="(dict.value ?? dict.dictValue)"
            :label="(dict.label ?? dict.dictLabel)"
            :value="(dict.value ?? dict.dictValue)"
          />
        </el-select>
      </el-form-item>
<!--      <el-form-item label="扣除收益" prop="cutRevenue">
        <el-select v-model="queryParams.cutRevenue" placeholder="请选择是否扣除收益" clearable size="small">
          <el-option
            v-for="dict in cutRevenueOptions"
            :key="(dict.value ?? dict.dictValue)"
            :label="(dict.label ?? dict.dictLabel)"
            :value="(dict.value ?? dict.dictValue)"
          />
        </el-select>
      </el-form-item>-->
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['mixun:punish:add']"
        >新增</el-button>
      </el-col>
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="warning"-->
<!--          plain-->
<!--          icon="Download"-->
<!--          size="small"-->
<!--          :loading="exportLoading"-->
<!--          @click="handleExport"-->
<!--          v-hasPermi="['mixun:punish:export']"-->
<!--        >导出</el-button>-->
<!--      </el-col>-->
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="punishList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="42" align="center"/>
      <el-table-column label="主键" align="center" prop="id" width="70"/>
      <el-table-column label="uid" align="center" prop="uid"/>
      <el-table-column label="手机号" align="center" prop="mobile"/>
      <el-table-column label="身份证号" align="center" prop="idCard"/>
      <el-table-column label="开始时间" align="center" prop="startTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="结束时间" align="center" prop="endTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.endTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型  " align="center" prop="type">
        <template #default="scope">
          <dict-tag :options="dict.type.punish_type" :value="String(scope.row.type ?? '')"/>
        </template>
      </el-table-column>
<!--      <el-table-column label="处罚等级" align="center" prop="punishLevel"/>-->
      <el-table-column label="理由原因" align="center" prop="reason"/>
<!--      <el-table-column label="扣减收益" align="center" prop="cutRevenue">
        <template #default="scope">
          <dict-tag :options="cutRevenueOptions" :value="String(scope.row.cutRevenue ?? '')"/>
        </template>
      </el-table-column>-->
      <el-table-column label="创建人" align="center" prop="createBy" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
              <template #default="scope">
                  <el-button
                    size="small"
                    link type="primary"
                    icon="Edit"
                    @click="handleUpdate(scope.row)"
                    v-hasPermi="['mixun:punish:edit']"
                  >修改</el-button>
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

    <!-- 添加或修改处罚记录对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="uid" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入uid" />
        </el-form-item>
        <el-form-item label="手机号" prop="mobile">
          <el-input v-model="form.mobile" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="请输入内容" />
        </el-form-item>
<!--        <el-form-item label="内容" prop="content">-->
<!--          <el-input v-model="form.content" placeholder="请输入内容" />-->
<!--        </el-form-item>-->
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker clearable
                          v-model="form.startTime"
                          type="datetime"
                          default-time = "00:00:00"
                          value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="请选择开始时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker clearable
                          v-model="form.endTime"
                          type="datetime"
                          default-time = "23:59:59"
                          value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="请选择结束时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="处罚类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择处罚类型">
            <el-option
              v-for="dict in dict.type.punish_type"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="封禁原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" placeholder="请输入内容" />
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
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
  listPunish
  , getPunish
  , delPunish
  , addPunish
  , updatePunish
  , exportPunish
} from "@/api/mixun/punish";

export default {
  name: "Punish",
  setup() {
    const type = reactive(useDict(...['punish_type']));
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
      // 处罚：用户登录、聊天、提现、设备、身份证表格数据
      punishList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 开始时间时间范围
      daterangeStartTime: [],
      // 结束时间时间范围
      daterangeEndTime: [],
      // 类型  字典
      typeOptions: [],
      // 创建时间时间范围
      daterangeCreateTime: [],
      cutRevenueOptions: [],
      // 更新时间时间范围
      daterangeUpdateTime: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        content:null,
        endTime: null,
        type: null,
        punishLevel: null,
        reason: null,
        cutRevenue: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        content: [
          {required: true, message: "内容(IP/UID/simd/身份证/手机号)不能为空", trigger: "blur"}
        ],
        startTime: [
          {required: true, message: "开始时间不能为空", trigger: "blur"}
        ],
        endTime: [
          {required: true, message: "结束时间不能为空", trigger: "blur"}
        ],
        type: [
          {required: true, message: "类型  不能为空", trigger: "change"}
        ],
        createBy: [
          {required: true, message: "创建人不能为空", trigger: "blur"}
        ],
        createTime: [
          {required: true, message: "创建时间不能为空", trigger: "blur"}
        ],
      }
    };
  },
  created() {
    this.getList();
    getDicts("punish_type").then(response => {
      this.typeOptions = response.data;
    });
    getDicts("app_yes_no").then(response => {
      this.cutRevenueOptions = response.data;
    });
  },
  methods: {
    /** 查询处罚：用户登录、聊天、提现、设备、身份证列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeStartTime && '' != this.daterangeStartTime) {
        this.queryParams.params["beginStartTime"] = this.daterangeStartTime[0];
        this.queryParams.params["endStartTime"] = this.daterangeStartTime[1];
      }
      if (null != this.daterangeEndTime && '' != this.daterangeEndTime) {
        this.queryParams.params["beginEndTime"] = this.daterangeEndTime[0];
        this.queryParams.params["endEndTime"] = this.daterangeEndTime[1];
      }
      if (null != this.daterangeCreateTime && '' != this.daterangeCreateTime) {
        this.queryParams.params["beginCreateTime"] = this.daterangeCreateTime[0];
        this.queryParams.params["endCreateTime"] = this.daterangeCreateTime[1];
      }
      if (null != this.daterangeUpdateTime && '' != this.daterangeUpdateTime) {
        this.queryParams.params["beginUpdateTime"] = this.daterangeUpdateTime[0];
        this.queryParams.params["endUpdateTime"] = this.daterangeUpdateTime[1];
      }
      listPunish(this.queryParams).then(response => {
        this.punishList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 类型  字典翻译
    typeFormat(row, column) {
      return this.selectDictLabel(this.typeOptions, row.type);
    },
    cutRevenueChange(row) {
      let text = row.cutRevenue.toString() === "0" ? "启用" : "停用";
      let status = row.cutRevenue.toString() === "0" ? 1 : 0;
      this.$modal.confirm('确认要"' + text + '"吗?', "警告", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }).then(function () {
        // row.cutRevenue = row.cutRevenue.toString() === "0" ? 1 : 0;
        // return changetaskStatus(row.id, status);
      }).then(() => {
        this.$modal.msgSuccess(text + "成功");
      }).catch(function () {
        //row.cutRevenue = row.cutRevenue === 0 ? 1 : 0;
      });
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
        content: null,
        startTime: null,
        endTime: null,
        type: null,
        punishLevel: null,
        reason: null,
        cutRevenue: null,
        createBy: null,
        updateBy: null,
        createTime: null,
        updateTime: null,
        remark: null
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
      this.daterangeStartTime = [];
      this.daterangeEndTime = [];
      this.daterangeCreateTime = [];
      this.daterangeUpdateTime = [];
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加处罚";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getPunish(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改处罚";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updatePunish(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addPunish(this.form).then(response => {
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
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认删除处罚：用户登录、聊天、提现、设备、身份证编号为"' + ids + '"的数据项?', "警告", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }).then(function () {
        return delPunish(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {
      });
    },
    /** 导出按钮操作 */
    handleExport() {
      return this.download('/mixun/admin/punish/export', { ...this.queryParams }, `punish_${Date.now()}.xlsx`);
    }
  }
};
</script>
