<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="uid" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入uid"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="被举报uid" prop="reportedUid">
        <el-input
          v-model="queryParams.reportedUid"
          placeholder="请输入被举报的用户uid"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="举报原因" prop="reason">
        <el-input
          v-model="queryParams.reason"
          placeholder="请输入举报原因"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="详情" prop="detail">
        <el-input
          v-model="queryParams.detail"
          placeholder="请输入详情"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态，1：有效举报，2：无效举报，0：未处理" clearable size="small">
          <el-option
            v-for="dict in statusOptions"
            :key="(dict.value ?? dict.dictValue)"
            :label="(dict.label ?? dict.dictLabel)"
            :value="(dict.value ?? dict.dictValue)"
          />
        </el-select>
      </el-form-item>
<!--      <el-form-item label="处罚结果" prop="punish">-->
<!--        <el-input-->
<!--          v-model="queryParams.punish"-->
<!--          placeholder="请输入处罚结果"-->
<!--          clearable-->
<!--          size="small"-->
<!--          @keyup.enter="handleQuery"-->
<!--        />-->
<!--      </el-form-item>-->
      <el-form-item label="审核结果" prop="auditResult">
        <el-input
          v-model="queryParams.auditResult"
          placeholder="请输入审核结果"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
  <el-form-item label="处理时间">
    <el-date-picker
        v-model="daterangeVerifyTime"
        size="small"
        style="width: 240px"
        value-format="YYYY-MM-DD HH:mm:ss"
        type="datetimerange"
        range-separator="-"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
    ></el-date-picker>
  </el-form-item>

      <el-form-item label="奖励" prop="rewardStatus">
        <el-select v-model="queryParams.rewardStatus" placeholder="请选择奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励" clearable size="small">
          <el-option
            v-for="dict in rewardStatusOptions"
            :key="(dict.value ?? dict.dictValue)"
            :label="(dict.label ?? dict.dictLabel)"
            :value="(dict.value ?? dict.dictValue)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="审核名称" prop="verifyName">
        <el-input
          v-model="queryParams.verifyName"
          placeholder="请输入审核名称"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

<!--    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>-->

    <el-table v-loading="loading" :data="userComplainInfoList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="42" align="center" />
      <!-- <el-table-column label="id" align="center" prop="id" width="50"/> -->
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="被举报uid" align="center" prop="reportedUid" />
      <el-table-column label="举报原因" align="center" prop="reason" />
      <el-table-column label="举报详情" align="center" prop="detail" />
      <el-table-column label="聊天记录" align="center" prop="chatMsg" />
      <el-table-column label="图片地址" align="center" prop="img" width="100">
        <template #default="scope">
          <image-preview :src="scope.row.img" :width="50" :height="50"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="dict.type.complain_info_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="举报类型" align="center" prop="complainType">
        <template #default="scope">
          <dict-tag :options="dict.type.report_type" :value="scope.row.complainType"/>
        </template>
      </el-table-column>
<!--      <el-table-column label="处罚结果" align="center" prop="punish" />-->
      <el-table-column label="备注" align="center" prop="remark" />
      <el-table-column label="审核结果" align="center" prop="auditResult" />
      <el-table-column label="举报时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>

      <!-- <el-table-column label="奖励" align="center" key="rewardStatus">
        <template #default="scope">
         <el-switch
             v-model="String(scope.row.rewardStatus ?? '')"
             active-value="1"
             inactive-value="0"
             @change="rewardStatusChange(scope.row)"
         ></el-switch>
          <dict-tag :options="rewardStatusOptions" :value="String(scope.row.rewardStatus ?? '')"/>
        </template>
      </el-table-column> -->
      <!-- <el-table-column label="处理时间" align="center" prop="verifyTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.verifyTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column> -->
<!--      <el-table-column label="处理人" align="center" prop="adminUid" />-->
      <el-table-column label="审核人" align="center" prop="verifyName" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:userComplainInfo:edit']"
          >处理</el-button>
          <!--          <el-button
                      size="small"
                      link type="primary"
                      icon="Delete"
                      @click="handleDelete(scope.row)"
                      v-hasPermi="['mixun:userinfo:remove']"
                    >删除</el-button>-->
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

    <!-- 添加或修改用户举报他人信息对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="150px">
        <el-form-item label="举报状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态">
            <el-option
              v-for="dict in statusOptions"
              :key="(dict.value ?? dict.dictValue)"
              :label="(dict.label ?? dict.dictLabel)"
              :value="(dict.value ?? dict.dictValue)"
            ></el-option>
          </el-select>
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
listUserComplainInfo
,getUserComplainInfo
,delUserComplainInfo
,addUserComplainInfo
,updateUserComplainInfo
,exportUserComplainInfo
,changerewardStatus
} from "@/api/mixun/userComplainInfo";

export default {
  name: "UserComplainInfo",
  setup() {
    const type = reactive(useDict(...['report_type', 'complain_info_status']));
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
      // 用户举报他人信息表格数据
      userComplainInfoList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 状态，1：有效举报，2：无效举报，0：未处理字典
      statusOptions: [],
      // 处理时间时间范围
      daterangeVerifyTime: [],
      // 举报时间时间范围
      daterangeCreateTime: [],
      // 奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励字典
      rewardStatusOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        reportedUid: null,
        reason: null,
        detail: null,
        status: null,
        punish: null,
        auditResult: null,
        verifyTime: null,
        rewardStatus: null,
        verifyName: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        uid: [
          { required: true, message: "uid不能为空", trigger: "blur" }
        ],
        reportedUid: [
          { required: true, message: "被举报的用户uid不能为空", trigger: "blur" }
        ],
        reason: [
          { required: true, message: "举报原因不能为空", trigger: "blur" }
        ],
        detail: [
          { required: true, message: "详情不能为空", trigger: "blur" }
        ],
        createTime: [
          { required: true, message: "举报时间不能为空", trigger: "blur" }
        ],
        rewardStatus: [
          { required: true, message: "奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励不能为空", trigger: "blur" }
        ],
      }
    };
  },
  created() {
    this.getList();
    getDicts("complain_info_status").then(response => {
      this.statusOptions = response.data;
    });
    getDicts("complain_info_reward_status").then(response => {
      this.rewardStatusOptions = response.data;
    });
  },
  methods: {
    /** 查询用户举报他人信息列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeVerifyTime && '' != this.daterangeVerifyTime) {
        this.queryParams.params["beginVerifyTime"] = this.daterangeVerifyTime[0];
        this.queryParams.params["endVerifyTime"] = this.daterangeVerifyTime[1];
      }
      if (null != this.daterangeCreateTime && '' != this.daterangeCreateTime) {
        this.queryParams.params["beginCreateTime"] = this.daterangeCreateTime[0];
        this.queryParams.params["endCreateTime"] = this.daterangeCreateTime[1];
      }
      listUserComplainInfo(this.queryParams).then(response => {
        this.userComplainInfoList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 状态，1：有效举报，2：无效举报，0：未处理字典翻译
    statusFormat(row, column) {
      return this.selectDictLabel(this.statusOptions, row.status);
    },
    // 奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励字典翻译
    rewardStatusFormat(row, column) {
      return this.selectDictLabel(this.rewardStatusOptions, row.rewardStatus);
    },
  // 奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励修改
  rewardStatusChange(row) {
    let text = row.rewardStatus.toString() === "0" ? "启用" : "停用";
    let status = row.rewardStatus.toString() === "0" ? 1 : 0;
    this.$modal.confirm('确认要"' + text + '"吗?', "警告", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning"
    }).then(function() {
      row.rewardStatus = row.rewardStatus.toString() === "0" ? 1 : 0;
      return changerewardStatus(row.id, status);
    }).then(() => {
      this.$modal.msgSuccess(text + "成功");
    }).catch(function() {
      //row.rewardStatus = row.rewardStatus === 0 ? 1 : 0;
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
        uid: null,
        reportedUid: null,
        reasonIds: null,
        reason: null,
        detail: null,
        status: null,
        punish: null,
        remark: null,
        auditResult: null,
        adminUid: null,
        verifyTime: null,
        createTime: null,
        rewardStatus: 0,
        verifyName: null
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
      this.daterangeVerifyTime = [];
      this.daterangeCreateTime = [];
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
      this.reset();
      this.open = true;
      this.title = "添加用户举报他人信息";
                                                                },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getUserComplainInfo(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "处理举报";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateUserComplainInfo(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addUserComplainInfo(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除用户举报他人信息编号为"' + ids + '"的数据项?', "警告", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning"
        }).then(function() {
          return delUserComplainInfo(ids);
        }).then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      return this.download('/mixun/admin/userComplainInfo/export', { ...this.queryParams }, `userComplainInfo_${Date.now()}.xlsx`);
    }
  }
};
</script>
