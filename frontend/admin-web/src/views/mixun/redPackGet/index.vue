<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="uid" prop="uid">
        <el-input
          v-model="queryParams.uid"
          placeholder="请输入uid"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="领取状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择领取状态" clearable>
          <el-option
            v-for="dict in dict.type.app_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="领取时间">
        <el-date-picker
          v-model="daterangeGetTime"
          style="width: 240px"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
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
          v-hasPermi="['mixun:redPackGet:add']"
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
          v-hasPermi="['mixun:redPackGet:edit']"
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
          v-hasPermi="['mixun:redPackGet:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          size="small"
          @click="handleExport"
          v-hasPermi="['mixun:redPackGet:export']"
        >导出</el-button>
        <el-col :span="1.5">
          <el-button
            type="primary"
            plain
            icon="Plus"
            size="small"
            @click="handleImportRedPack"
            v-hasPermi="['mixun:redPackGet:add']"
          >导入红包链接</el-button>
        </el-col>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="redPackGetList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="id" align="center" prop="id" />
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="红包链接" align="center" prop="redPackUrl" />
      <el-table-column label="领取状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="dict.type.app_yes_no" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="领取时间" align="center" prop="getTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.getTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="添加时间" align="center" prop="createTime" width="180">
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
            v-hasPermi="['mixun:redPackGet:edit']"
          >修改</el-button>
          <el-button
            size="small"
            link type="primary"
            icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['mixun:redPackGet:remove']"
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

    <!-- 添加或修改红包配置领取对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
<!--        <el-form-item label="uid" prop="uid">-->
<!--          <el-input v-model="form.uid" placeholder="请输入uid" />-->
<!--        </el-form-item>-->
        <el-form-item label="红包链接" prop="redPackUrl">
          <el-input v-model="form.redPackUrl" type="textarea" placeholder="请输入内容" />
        </el-form-item>
<!--        <el-form-item label="领取状态" prop="status">-->
<!--          <el-select v-model="form.status" placeholder="请选择领取状态">-->
<!--            <el-option-->
<!--              v-for="dict in dict.type.app_yes_no"-->
<!--              :key="dict.value"-->
<!--              :label="dict.label"-->
<!--:value="dict.value"-->
<!--            ></el-option>-->
<!--          </el-select>-->
<!--        </el-form-item>-->
<!--        <el-form-item label="领取时间" prop="getTime">-->
<!--          <el-date-picker clearable-->
<!--            v-model="form.getTime"-->
<!--            type="date"-->
<!--            value-format="YYYY-MM-DD"-->
<!--            placeholder="请选择领取时间">-->
<!--          </el-date-picker>-->
<!--        </el-form-item>-->
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>

    <el-dialog :title="title" v-model="importRedPackUrl" width="500px" append-to-body>
      <el-form ref="importRedPackForm" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="上传文件" :label-width="formLabelWidth">
          <el-upload ref="uploadDemo" :auto-upload="false" action="#" accept=".txt" :limit="1" :on-change="fileChange" multiple >
            <el-button size="small" type="primary">选择文件</el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="submitFormImportRedPack">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div></template>
    </el-dialog>


  </div>
</template>

<script>
import { reactive } from "vue";
import { useDict } from "@/utils/dict";
import {
  listRedPackGet,
  getRedPackGet,
  delRedPackGet,
  addRedPackGet,
  updateRedPackGet,
  importRedPackUrl
} from "@/api/mixun/redPackGet";

export default {
  name: "RedPackGet",
  setup() {
    const type = reactive(useDict(...['app_yes_no']));
    return { dict: { type } };
  },

  data() {
    return {
      formLabelWidth : "90px",
      files: null,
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
      // 红包配置领取表格数据
      redPackGetList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      importRedPackUrl: false,
      // 领取时间时间范围
      daterangeGetTime: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        status: null,
        getTime: null,
        createTime: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        createTime: [
          { required: true, message: "添加时间不能为空", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    fileChange(file){
      var fileType = "text/plain";
      if(file.raw.type !== fileType && !file.name.toLowerCase().endsWith(".txt")){
        this.$modal.msgError("文件类型错误，清上传TXT文件");
        this.files = null;
        this.$refs.uploadDemo.clearFiles();
        return;
      }


      this.files = file.raw;
    },
    /** 查询红包配置领取列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeGetTime && '' != this.daterangeGetTime) {
        this.queryParams.params["beginGetTime"] = this.daterangeGetTime[0];
        this.queryParams.params["endGetTime"] = this.daterangeGetTime[1];
      }
      listRedPackGet(this.queryParams).then(response => {
        this.redPackGetList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).finally(() => { this.loading = false; });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.importRedPackUrl = false;
      this.files = null;
      this.$refs.uploadDemo?.clearFiles();
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        uid: null,
        redPackUrl: null,
        status: null,
        getTime: null,
        createTime: null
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
      this.daterangeGetTime = [];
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
      this.title = "添加红包配置领取";
    },
    handleImportRedPack() {
      this.reset();
      this.importRedPackUrl = true;
      this.title = "导入红包链接";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getRedPackGet(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改红包配置领取";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateRedPackGet(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addRedPackGet(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    submitFormImportRedPack() {
      if (!this.files) { this.$modal.msgWarning('请先选择TXT文件'); return; }
      this.$refs["importRedPackForm"].validate(valid => {
        if (valid) {
          let formData = new FormData();
          formData.append('file', this.files);
          importRedPackUrl(formData).then(response => {
            this.$modal.msgSuccess("导入成功");
            this.importRedPackUrl = false;
            this.getList();
          });
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认删除红包配置领取编号为"' + ids + '"的数据项？').then(function() {
        return delRedPackGet(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/redPackGet/export', {
        ...this.queryParams
      }, `redPackGet_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
