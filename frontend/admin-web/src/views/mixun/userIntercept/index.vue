<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="uid" prop="uid">
        <el-input v-model="queryParams.uid" placeholder="请输入uid" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="queryParams.nickname" placeholder="请输入昵称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="密询号" prop="mixunId">
        <el-input v-model="queryParams.mixunId" placeholder="请输入密询号" clearable @keyup.enter="handleQuery" />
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
          v-hasPermi="['mixun:userIntercept:add']"
        >新增</el-button>
      </el-col> -->
      <!-- <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          size="small"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['mixun:userIntercept:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['mixun:userIntercept:remove']"
        >删除</el-button>
      </el-col> -->
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" size="small" @click="handleExport"
          v-hasPermi="['mixun:userIntercept:export']">导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="userInterceptList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="昵称" align="center" prop="nickname" />
      <!-- <el-table-column label="头像" align="center" prop="icon" /> -->
      <el-table-column label="头像" align="center">
        <template width="90" #default="scope">
          <el-tooltip content="点击图片查看原图" placement="right-start">
            <el-image style="width:80px;height:80px;border:none;" :src="scope.row.icon"
              :preview-src-list="[scope.row.icon]" />
          </el-tooltip>
        </template>

      </el-table-column>
      <el-table-column label="密询号" align="center" prop="mixunId" />
      <el-table-column label="手机号" align="center" prop="phone" />
      <!-- <el-table-column label="关注奖励" align="center" prop="focusRewards" /> -->
      <!-- <el-table-column label="状态 0正常 1禁止登录" align="center" prop="status" /> -->
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-tag v-if="scope.row.status === 0">正常</el-tag>
          <el-tag v-else-if="scope.row.status === 1" type="success">注销</el-tag>
          <el-tag v-else-if="scope.row.status === 2" type="danger">禁止登录</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="禁登到期" align="center" prop="unlockTime" width="180">
        <template #default="scope">
          <span>{{ scope.row.unlockTime ? parseTime(scope.row.unlockTime, '{y}-{m}-{d} {h}:{i}:{s}') : (scope.row.status === 2 ? '未设置到期时间' : '—') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Edit" @click="forceOut(scope.row.uid)"
            v-hasPermi="['mixun:userIntercept:edit']">强制退出</el-button>
          <!-- <el-button size="small" link type="primary" icon="Delete" @click="forbiddenLogin(scope.row.uid)"
            v-hasPermi="['mixun:userIntercept:remove']">冻结</el-button> -->
          <el-button size="small" link type="primary" icon="Delete" @click="forbiddenLogin(scope.row.uid)"
            v-hasPermi="['mixun:userIntercept:remove']">封号</el-button>
          <el-button size="small" link type="primary" icon="Delete" @click="forbiddenLoginCancel(scope.row.uid)"
            v-hasPermi="['mixun:userIntercept:remove']">取消封号</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize"
      @pagination="getList" />


    <!-- 添加或修改登录信息对话框 -->
    <el-dialog :title="title" v-model="open">

      <div>
        <el-radio-group v-model="radio">
          <el-radio-button value="1">1天</el-radio-button>
          <el-radio-button value="3">3天</el-radio-button>
          <el-radio-button value="7">1周</el-radio-button>
          <el-radio-button value="30">1个月</el-radio-button>
          <el-radio-button value="180">半年</el-radio-button>
          <el-radio-button value="365">1年</el-radio-button>
          <el-radio-button value="730">2年</el-radio-button>
          <el-radio-button value="999">永久</el-radio-button>
        </el-radio-group>
      </div>

      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { listUserIntercept, delUserInterceptCancel, delUserIntercept, addUserIntercept, updateUserIntercept } from "@/api/mixun/userIntercept";

export default {
  name: "UserIntercept",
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
      // 登录信息表格数据
      userInterceptList: [],
      // 弹出层标题
      title: "选择封号的时长：",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        nickname: null,
        mixunId: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        createTime: [
          { required: true, message: "$comment不能为空", trigger: "blur" }
        ],
      },
      saveUid: null,
      selectDay: 1,
      radio: '1'
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询登录信息列表 */
    getList() {
      this.loading = true;
      listUserIntercept(this.queryParams).then(response => {
        this.userInterceptList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 取消按钮
    cancel() {
      this.open = false;
    },
    // 表单重置
    reset() {
      this.form = {
        uid: null,
        nickname: null,
        icon: null,
        openid: null,
        openidMp: null,
        password: null,
        mixunId: null,
        phone: null,
        unionid: null,
        shareUid: null,
        sessionKey: null,
        createTime: null,
        ch: null,
        registerId: null,
        rewardCount: null,
        focusRewards: null,
        status: 0,
        cancelTime: null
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
      this.ids = selection.map(item => item.uid)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加登录信息";
    },

    /** 修改按钮操作 */
    forceOut(uid) {
      updateUserIntercept(uid).then(response => {

        this.$modal.msgSuccess("操作成功");
      });
    },
    /** 提交按钮 */
    submitForm() {

      return delUserIntercept(this.saveUid,this.radio).then(response => {
        this.open = false;
        this.getList();
        this.$modal.msgSuccess("操作成功");
      });
    },
    /** 删除按钮操作 */
    forbiddenLogin(uid) {
      this.saveUid = uid;
      this.open = true;
    },

    forbiddenLoginCancel(uid) {
      return this.$modal.confirm('是否确认取消冻结用户id为"' + uid + '"的数据项？').then(function () {
        return delUserInterceptCancel(uid);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("操作成功");
      }).catch(() => { });
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/userIntercept/export', {
        ...this.queryParams
      }, `userIntercept_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
<style scoped>
.radio-group {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.radio-group .el-radio {
  flex: 0 0 24%;
  /* 每个单选按钮占据24%的宽度 */
  margin-bottom: 10px;
}
</style>