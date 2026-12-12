<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="事件名称" prop="eventName">
        <el-input
          v-model="queryParams.eventName"
          placeholder="请输入事件名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="事件页面入口" prop="pageFrom">
        <el-input
          v-model="queryParams.pageFrom"
          placeholder="请输入事件页面入口"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="uid" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入uid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="appid" prop="appId">
        <el-input
          v-model="queryParams.appId"
          placeholder="请输入appid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="渠道code" prop="ch">
        <el-input
          v-model="queryParams.ch"
          placeholder="请输入渠道code"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="应用版本号" prop="ver">
        <el-input
          v-model="queryParams.ver"
          placeholder="请输入应用版本号"
          clearable
          @keyup.enter="handleQuery"
        />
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
      <el-form-item label="设备id" prop="deviceId">
        <el-input
          v-model="queryParams.deviceId"
          placeholder="请输入设备id"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="imei" prop="imei">
        <el-input
          v-model="queryParams.imei"
          placeholder="请输入imei"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="oaid" prop="oaid">
        <el-input
          v-model="queryParams.oaid"
          placeholder="请输入oaid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="mac" prop="mac">
        <el-input
          v-model="queryParams.mac"
          placeholder="请输入mac"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="手机品牌" prop="brand">
        <el-input
          v-model="queryParams.brand"
          placeholder="请输入手机品牌"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="手机型号" prop="model">
        <el-input
          v-model="queryParams.model"
          placeholder="请输入手机型号"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="应用包名" prop="pkg">
        <el-input
          v-model="queryParams.pkg"
          placeholder="请输入应用包名"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="smid" prop="smid">
        <el-input
          v-model="queryParams.smid"
          placeholder="请输入smid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="ip" prop="ip">
        <el-input
          v-model="queryParams.ip"
          placeholder="请输入ip"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="时间" prop="time">
        <el-date-picker clearable
          v-model="queryParams.time"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择时间">
        </el-date-picker>
      </el-form-item>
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
          v-hasPermi="['mixun:eventTrackLog:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          size="small"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['mixun:eventTrackLog:edit']"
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
          v-hasPermi="['mixun:eventTrackLog:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
          @click="handleExport"
          v-hasPermi="['mixun:eventTrackLog:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="eventTrackLogList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="id" />
      <el-table-column label="事件类型" align="center" prop="eventType" />
      <el-table-column label="事件名称" align="center" prop="eventName" />
      <el-table-column label="事件页面入口" align="center" prop="pageFrom" />
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="appid" align="center" prop="appId" />
      <el-table-column label="小程序类型" align="center" prop="platType" />
      <el-table-column label="渠道code" align="center" prop="ch" />
      <el-table-column label="应用版本号" align="center" prop="ver" />
      <el-table-column label="设备类型" align="center" prop="deviceType">
        <template #default="scope">
          <dict-tag :options="dict.type.device_type" :value="scope.row.deviceType"/>
        </template>
      </el-table-column>
      <el-table-column label="设备id" align="center" prop="deviceId" />
      <el-table-column label="安卓id" align="center" prop="androidId" />
      <el-table-column label="imei" align="center" prop="imei" />
      <el-table-column label="oaid" align="center" prop="oaid" />
      <el-table-column label="mac" align="center" prop="mac" />
      <el-table-column label="手机品牌" align="center" prop="brand" />
      <el-table-column label="手机型号" align="center" prop="model" />
      <el-table-column label="应用包名" align="center" prop="pkg" />
      <el-table-column label="smid" align="center" prop="smid" />
      <el-table-column label="ip" align="center" prop="ip" />
      <el-table-column label="时间" align="center" prop="time" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.time, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:eventTrackLog:edit']"
          >修改</el-button>
          <el-button
            size="small"
            link type="primary"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['mixun:eventTrackLog:remove']"
          >删除</el-button>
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

    <!-- 添加或修改事件埋点数据对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="事件名称" prop="eventName">
          <el-input v-model="form.eventName" placeholder="请输入事件名称" />
        </el-form-item>
        <el-form-item label="事件页面入口" prop="pageFrom">
          <el-input v-model="form.pageFrom" placeholder="请输入事件页面入口" />
        </el-form-item>
        <el-form-item label="uid" prop="uid">
          <el-input v-model="form.uid" placeholder="请输入uid" />
        </el-form-item>
        <el-form-item label="appid" prop="appId">
          <el-input v-model="form.appId" placeholder="请输入appid" />
        </el-form-item>
        <el-form-item label="渠道code" prop="ch">
          <el-input v-model="form.ch" placeholder="请输入渠道code" />
        </el-form-item>
        <el-form-item label="应用版本号" prop="ver">
          <el-input v-model="form.ver" placeholder="请输入应用版本号" />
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
        <el-form-item label="设备id" prop="deviceId">
          <el-input v-model="form.deviceId" placeholder="请输入设备id" />
        </el-form-item>
        <el-form-item label="imei" prop="imei">
          <el-input v-model="form.imei" placeholder="请输入imei" />
        </el-form-item>
        <el-form-item label="oaid" prop="oaid">
          <el-input v-model="form.oaid" placeholder="请输入oaid" />
        </el-form-item>
        <el-form-item label="mac" prop="mac">
          <el-input v-model="form.mac" placeholder="请输入mac" />
        </el-form-item>
        <el-form-item label="手机品牌" prop="brand">
          <el-input v-model="form.brand" placeholder="请输入手机品牌" />
        </el-form-item>
        <el-form-item label="手机型号" prop="model">
          <el-input v-model="form.model" placeholder="请输入手机型号" />
        </el-form-item>
        <el-form-item label="应用包名" prop="pkg">
          <el-input v-model="form.pkg" placeholder="请输入应用包名" />
        </el-form-item>
        <el-form-item label="smid" prop="smid">
          <el-input v-model="form.smid" placeholder="请输入smid" />
        </el-form-item>
        <el-form-item label="ip" prop="ip">
          <el-input v-model="form.ip" placeholder="请输入ip" />
        </el-form-item>
        <el-form-item label="时间" prop="time">
          <el-date-picker clearable
            v-model="form.time"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择时间">
          </el-date-picker>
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
import { listEventTrackLog, getEventTrackLog, delEventTrackLog, addEventTrackLog, updateEventTrackLog } from "@/api/mixun/eventTrackLog";

export default {
  name: "EventTrackLog",
  setup() {
    const type = reactive(useDict(...['device_type']));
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
      // 事件埋点数据表格数据
      eventTrackLogList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        eventType: null,
        eventName: null,
        pageFrom: null,
        uid: null,
        appId: null,
        platType: null,
        ch: null,
        ver: null,
        deviceType: null,
        deviceId: null,
        androidId: null,
        imei: null,
        oaid: null,
        mac: null,
        brand: null,
        model: null,
        pkg: null,
        smid: null,
        ip: null,
        time: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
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
    /** 查询事件埋点数据列表 */
    getList() {
      this.loading = true;
      listEventTrackLog(this.queryParams).then(response => {
        this.eventTrackLogList = response.rows;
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
        eventType: null,
        eventName: null,
        pageFrom: null,
        uid: null,
        appId: null,
        platType: null,
        ch: null,
        ver: null,
        deviceType: null,
        deviceId: null,
        androidId: null,
        imei: null,
        oaid: null,
        mac: null,
        brand: null,
        model: null,
        pkg: null,
        smid: null,
        ip: null,
        time: null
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
      this.reset();
      this.open = true;
      this.title = "添加事件埋点数据";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getEventTrackLog(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改事件埋点数据";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateEventTrackLog(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addEventTrackLog(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除事件埋点数据编号为"' + ids + '"的数据项？').then(function() {
        return delEventTrackLog(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/eventTrackLog/export', {
        ...this.queryParams
      }, `eventTrackLog_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
