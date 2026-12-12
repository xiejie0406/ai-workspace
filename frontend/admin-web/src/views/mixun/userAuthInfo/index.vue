<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch" >
      <el-form-item label="用户ID" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入用户ID"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="真实姓名" prop="realName">
        <el-input
          v-model="queryParams.realName"
          placeholder="请输入真实姓名"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="身份证号" prop="idCardNo">
        <el-input
          v-model="queryParams.idCardNo"
          placeholder="请输入身份证号"
          clearable
          size="small"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
<!--      <el-form-item label="身份证照片审核状态" prop="idCardAuditStatus">
        <el-select v-model="queryParams.idCardAuditStatus" placeholder="请选择身份证照片审核状态" clearable size="small">
          <el-option
            v-for="dict in idCardAuditStatusOptions"
            :key="dict.dictValue"
            :label="dict.dictLabel"
            :value="dict.dictValue"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="视频审核状态" prop="videoAuditStatus">
        <el-select v-model="queryParams.videoAuditStatus" placeholder="请选择视频审核状态" clearable size="small">
          <el-option
            v-for="dict in videoAuditStatusOptions"
            :key="dict.dictValue"
            :label="dict.dictLabel"
            :value="dict.dictValue"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="拍照认证图片审核状态" prop="pictureAuditStatus">
        <el-select v-model="queryParams.pictureAuditStatus" placeholder="请选择拍照认证图片审核状态" clearable size="small">
          <el-option
            v-for="dict in pictureAuditStatusOptions"
            :key="dict.dictValue"
            :label="dict.dictLabel"
            :value="dict.dictValue"
          />
        </el-select>
      </el-form-item>-->
      <el-form-item label="审核时间">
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
<!--      <el-form-item label="实名认证类型" prop="realNameAuthType">-->
<!--        <el-select v-model="queryParams.realNameAuthType" placeholder="请选择实名认证类型" clearable size="small">-->
<!--          <el-option-->
<!--            v-for="dict in realNameAuthTypeOptions"-->
<!--            :key="dict.dictValue"-->
<!--            :label="dict.dictLabel"-->
<!--            :value="dict.dictValue"-->
<!--          />-->
<!--        </el-select>-->
<!--      </el-form-item>-->
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

<!--    <el-row :gutter="10" class="mb8">-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="primary"-->
<!--          plain-->
<!--          icon="Plus"-->
<!--          size="small"-->
<!--          @click="handleAdd"-->
<!--          v-hasPermi="['mixun:userAuthInfo:add']"-->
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
<!--          v-hasPermi="['mixun:userAuthInfo:edit']"-->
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
<!--          v-hasPermi="['mixun:userAuthInfo:remove']"-->
<!--        >删除</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="warning"-->
<!--          plain-->
<!--          icon="Download"-->
<!--          size="small"-->
<!--		  :loading="exportLoading"-->
<!--          @click="handleExport"-->
<!--          v-hasPermi="['mixun:userAuthInfo:export']"-->
<!--        >导出</el-button>-->
<!--      </el-col>-->
<!--      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>-->
<!--    </el-row>-->

    <el-table v-loading="loading" :data="userAuthInfoList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="42" align="center" />
      <el-table-column label="id" align="center" prop="id" width="70"/>
      <el-table-column label="用户ID" align="center" prop="uid" />
      <el-table-column label="真实姓名" align="center" prop="realName" />
      <el-table-column label="身份证号" align="center" prop="idCardNo" />
<!--      <el-table-column label="身份证正面照片url" align="center" prop="idCardFrontImg" />-->
<!--      <el-table-column label="身份证反面照片url" align="center" prop="idCardBackImg" />-->
<!--      <el-table-column label="身份证照片审核状态" align="center" key="idCardAuditStatus">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="idCardAuditStatusOptions" :value="String(scope.row.idCardAuditStatus ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--&lt;!&ndash;      <el-table-column label="视频url" align="center" prop="videoUrl" />&ndash;&gt;-->
<!--      <el-table-column label="视频审核状态" align="center" key="videoAuditStatus">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="videoAuditStatusOptions" :value="String(scope.row.videoAuditStatus ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--&lt;!&ndash;      <el-table-column label="拍照认证图片url" align="center" prop="pictureUrl" />&ndash;&gt;-->
<!--      <el-table-column label="拍照认证图片审核状态" align="center" key="pictureAuditStatus">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="pictureAuditStatusOptions" :value="String(scope.row.pictureAuditStatus ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
      <el-table-column label="审核时间" align="center" prop="verifyTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.verifyTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
<!--      <el-table-column label="审核人uid" align="center" prop="opUid" />-->
<!--      <el-table-column label="实名认证类型" align="center" prop="realNameAuthType">-->
<!--        <template #default="scope">-->
<!--          <dict-tag :options="realNameAuthTypeOptions" :value="String(scope.row.realNameAuthType ?? '')"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">-->
<!--        <template #default="scope">-->
<!--          <el-button-->
<!--            size="small"-->
<!--            link type="primary"-->
<!--            icon="Edit"-->
<!--            @click="handleUpdate(scope.row)"-->
<!--            v-hasPermi="['mixun:userAuthInfo:edit']"-->
<!--          >修改</el-button>-->
<!--          <el-button-->
<!--            size="small"-->
<!--            link type="primary"-->
<!--            icon="Delete"-->
<!--            @click="handleDelete(scope.row)"-->
<!--            v-hasPermi="['mixun:userAuthInfo:remove']"-->
<!--          >删除</el-button>-->
<!--        </template>-->
<!--      </el-table-column>-->
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改用户身份证认证信息对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="150px">
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { getDicts } from "@/api/system/dict/data";
import {
listUserAuthInfo
,getUserAuthInfo
,delUserAuthInfo
,addUserAuthInfo
,updateUserAuthInfo
,exportUserAuthInfo
,changeidCardAuditStatus
,changevideoAuditStatus
,changepictureAuditStatus
} from "@/api/mixun/userAuthInfo";

export default {
  name: "UserAuthInfo",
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
      // 用户身份证认证信息表格数据
      userAuthInfoList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 身份证照片审核状态字典
      idCardAuditStatusOptions: [],
      // 视频审核状态字典
      videoAuditStatusOptions: [],
      // 拍照认证图片审核状态字典
      pictureAuditStatusOptions: [],
      // 审核时间时间范围
      daterangeVerifyTime: [],
      // 实名认证类型字典
      realNameAuthTypeOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        realName: null,
        idCardNo: null,
        idCardAuditStatus: null,
        videoAuditStatus: null,
        pictureAuditStatus: null,
        verifyTime: null,
        opUid: null,
        realNameAuthType: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        uid: [
          { required: true, message: "用户ID不能为空", trigger: "blur" }
        ],
        realNameAuthType: [
          { required: true, message: "实名认证类型不能为空", trigger: "change" }
        ]
      }
    };
  },
  created() {
    this.getList();
    getDicts("alipay_certify_audit_status").then(response => {
      this.idCardAuditStatusOptions = response.data;
    });
    getDicts("alipay_certify_audit_status").then(response => {
      this.videoAuditStatusOptions = response.data;
    });
    getDicts("alipay_certify_audit_status").then(response => {
      this.pictureAuditStatusOptions = response.data;
    });
    getDicts("alipay_certify_audit_type").then(response => {
      this.realNameAuthTypeOptions = response.data;
    });
  },
  methods: {
    /** 查询用户身份证认证信息列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeVerifyTime && '' != this.daterangeVerifyTime) {
        this.queryParams.params["beginVerifyTime"] = this.daterangeVerifyTime[0];
        this.queryParams.params["endVerifyTime"] = this.daterangeVerifyTime[1];
      }
      listUserAuthInfo(this.queryParams).then(response => {
        this.userAuthInfoList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 身份证照片审核状态字典翻译
    idCardAuditStatusFormat(row, column) {
      return this.selectDictLabel(this.idCardAuditStatusOptions, row.idCardAuditStatus);
    },
  // 身份证照片审核状态修改
  idCardAuditStatusChange(row) {
    let text = row.idCardAuditStatus.toString() === "0" ? "启用" : "停用";
    let status = row.idCardAuditStatus.toString() === "0" ? 1 : 0;
    this.$modal.confirm('确认要"' + text + '"吗?', "警告", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning"
    }).then(function() {
      row.idCardAuditStatus = row.idCardAuditStatus.toString() === "0" ? 1 : 0;
      return changeidCardAuditStatus(row.id, status);
    }).then(() => {
      this.$modal.msgSuccess(text + "成功");
    }).catch(function() {
      //row.idCardAuditStatus = row.idCardAuditStatus === 0 ? 1 : 0;
    });
  },
    // 视频审核状态字典翻译
    videoAuditStatusFormat(row, column) {
      return this.selectDictLabel(this.videoAuditStatusOptions, row.videoAuditStatus);
    },
  // 视频审核状态修改
  videoAuditStatusChange(row) {
    let text = row.videoAuditStatus.toString() === "0" ? "启用" : "停用";
    let status = row.videoAuditStatus.toString() === "0" ? 1 : 0;
    this.$modal.confirm('确认要"' + text + '"吗?', "警告", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning"
    }).then(function() {
      row.videoAuditStatus = row.videoAuditStatus.toString() === "0" ? 1 : 0;
      return changevideoAuditStatus(row.id, status);
    }).then(() => {
      this.$modal.msgSuccess(text + "成功");
    }).catch(function() {
      //row.videoAuditStatus = row.videoAuditStatus === 0 ? 1 : 0;
    });
  },
    // 拍照认证图片审核状态字典翻译
    pictureAuditStatusFormat(row, column) {
      return this.selectDictLabel(this.pictureAuditStatusOptions, row.pictureAuditStatus);
    },
  // 拍照认证图片审核状态修改
  pictureAuditStatusChange(row) {
    let text = row.pictureAuditStatus.toString() === "0" ? "启用" : "停用";
    let status = row.pictureAuditStatus.toString() === "0" ? 1 : 0;
    this.$modal.confirm('确认要"' + text + '"吗?', "警告", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning"
    }).then(function() {
      row.pictureAuditStatus = row.pictureAuditStatus.toString() === "0" ? 1 : 0;
      return changepictureAuditStatus(row.id, status);
    }).then(() => {
      this.$modal.msgSuccess(text + "成功");
    }).catch(function() {
      //row.pictureAuditStatus = row.pictureAuditStatus === 0 ? 1 : 0;
    });
  },
    // 实名认证类型字典翻译
    realNameAuthTypeFormat(row, column) {
      return this.selectDictLabel(this.realNameAuthTypeOptions, row.realNameAuthType);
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
        realName: null,
        idCardNo: null,
        idCardFrontImg: null,
        idCardBackImg: null,
        idCardAuditStatus: 0,
        videoUrl: null,
        videoAuditStatus: 0,
        pictureUrl: null,
        pictureAuditStatus: 0,
        verifyTime: null,
        opUid: null,
        realNameAuthType: null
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
      this.title = "添加用户身份证认证信息";
                                                            },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getUserAuthInfo(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改用户身份证认证信息";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateUserAuthInfo(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addUserAuthInfo(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除用户身份证认证信息编号为"' + ids + '"的数据项?', "警告", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning"
        }).then(function() {
          return delUserAuthInfo(ids);
        }).then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      return this.download('/mixun/admin/userAuthInfo/export', { ...this.queryParams }, `userAuthInfo_${Date.now()}.xlsx`);
    }
  }
};
</script>
