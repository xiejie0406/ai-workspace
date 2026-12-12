<template>
  <div class="app-container">
    <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="8">
            <el-form-item label="姓名">
              <el-input style="width: 95%" v-model="searchObj.name" placeholder="请输入姓名"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row style="display: flex">
          <el-button type="primary" size="small" @click="fetchData()">搜索</el-button>
          <el-button size="small" @click="resetData">重置</el-button>
        </el-row>
      </el-form>
    </div>

    <!-- 工具条 @click="add"-->
    <div class="tools-div">
      <el-button type="success" size="small" @click="add">添 加</el-button>
      <el-button class="btn-add" size="small" @click="batchRemove()">批量删除</el-button>
      <el-upload ref="upload" :http-request="importDoctors" :show-file-list="false" accept="xlsx"
        :on-success="handleExcelImportSuccess"  style="display: inline-block;margin-left: 15px">
        <el-button size="small" type="primary" class="ml-5">导入 <i class="el-icon-bottom"  ></i></el-button>
      </el-upload>
      <el-button type="primary" style="margin-left: 15px" @click="exportExel()" class="ml-5" size="small">导出 <i
          class="el-icon-top"></i></el-button>
    </div>

    <!-- 表格  :data="list"绑定表格数据 v-loading="listLoading"实现加载效果-->
    <el-table v-loading="listLoading" :data="list" stripe border style="width: 100%; margin-top: 10px"
      @selection-change="handleSelectionChange">
      <el-table-column type="selection" />
      <el-table-column label="序号" width="70" align="center">
        <template #default="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column prop="name" label="医生姓名" width="100" />
      <el-table-column prop="image" label="图片">
        <template #default="scope">
          <el-image :src="scope.row.image" :preview-src-list="[scope.row.image]" preview-teleported style="height:80px" />
        </template>
      </el-table-column>
      <el-table-column prop="deptName" label="科室" />
      <el-table-column prop="introduction" label="医生介绍" />
      <el-table-column prop="detail" label="详细介绍" />
      <el-table-column prop="scheduleStart" label="上班时间" />
      <el-table-column prop="scheduleEnd" label="下班时间" />
      <el-table-column label="操作" align="center" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.id)" title="修改" >修改</el-button>
          <el-button type="danger" size="small" @click="removeDataById(scope.row.id)" title="删除" >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <el-pagination :current-page="page" :total="total" :page-size="limit" style="padding: 30px 0; text-align: center"
      layout="total, prev, pager, next, jumper" @current-change="fetchData" />

    <!-- 对话框 -->
    <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
      <el-form ref="dataForm" :model="sysDoctor" label-width="100px" size="small" style="padding-right: 40px">
        <el-form-item label="医生姓名" prop="name">
          <el-input v-model="sysDoctor.name" />
        </el-form-item>

        <el-form-item label="影视图片" prop="image">
          <el-upload class="upload-demo" name="uploadImage"
            :http-request="uploadImage" :limit="1" :on-success="handleImageSuccess"
            :show-file-list="false">
            <el-button size="small" type="primary">点击上传</el-button>
          </el-upload>
        </el-form-item>

        <el-form-item label="科室" prop="deptId">
          <el-input v-model="sysDoctor.deptId" />
        </el-form-item>
        <el-form-item label="医生简介" prop="introduction">
          <el-input v-model="sysDoctor.introduction" />
        </el-form-item>
        <el-form-item label="详细介绍" prop="detail">
          <el-input v-model="sysDoctor.detail" />
        </el-form-item>
      </el-form>
      <template #footer><span class="dialog-footer">
        <el-button @click="dialogVisible = false" size="small">取 消</el-button>
        <el-button type="primary" @click="saveOrUpdate()" size="small">确 定</el-button>
      </span></template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import { medicalUpload, downloadDoctors } from '@/api/medical/client'
import api from "@/api/medical/doctor/doctor.js";

export default {
  data() {
    return {

      

      listLoading: false, // 数据是否正在加载
      list: [], // banner列表
      total: 0, // 数据库中的总记录数
      page: 1, // 默认页码
      limit: 10, // 每页记录数
      searchObj: {}, // 查询表单对象
      dialogVisible: false,
      sysDoctor: {},
      selectValueData: [],
    };
  },
  created() {
    this.fetchData();
  },
  methods: {
    uploadImage(options) { return medicalUpload(options, '/admin/system/upload/uploadImage', 'uploadImage', this) },
    uploadVideo(options) { return medicalUpload(options, '/admin/system/upload/uploadVideo', 'uploadVideo', this) },
    importDoctors(options) { return medicalUpload(options, '/admin/doctor/import', 'file', this) },
    //图片上传成功的钩子函数
    handleImageSuccess(res, file) {

      console.log(res);  // 得到的是图片地址
      console.log(file);  // 得到是一个对象  

      this.loading = false;
      if (file.response != "") {
        // this.sysDoctor.image = file.response.data;
        this.sysDoctor.image = file.response.data;
        console.log(this.sysDoctor.image);

        ElMessage({
          type: "info",
          message: "图片上传成功",
        });
      } else {
        ElMessage({
          type: "info",
          message: "图片上传失败",
        });
      }
    },
    add() {
      //1.将弹框设置为true
      this.dialogVisible = true;
      //2.将之前表单数据清空
      this.sysDoctor = {};
    },
    // 添加或者修改
    saveOrUpdate() {
      if (this.sysDoctor.id != null) {
        this.updateDoctor();
      } else {
        this.addDoctor();
      }
    },
    edit(id) {
      //a.根据id去得到当前用户
      api.getDoctorById(id).then((response) => {
        //b.将数据赋值给 sysDoctor
        this.sysDoctor = response.data;
        //c.打开弹框
        this.dialogVisible = true;
      });
    },
    addDoctor() {
      api.saveDoctor(this.sysDoctor).then((response) => {
        //a.提示语
        ElMessage({
          message: "添加用户成功",
          type: "success",
        });
        //b.关闭弹框
        this.dialogVisible = false;
        //c.刷新数据列表
        this.fetchData();
      });
    },
    updateDoctor() {
      api.updateDoctor(this.sysDoctor).then((response) => {
        //a.提示语
        ElMessage({
          message: "修改用户成功",
          type: "success",
        });
        //b.关闭弹框
        this.dialogVisible = false;
        //c.刷新数据列表
        this.fetchData();
      });
    },

    resetData() {
      // 1.清空条件搜索
      this.searchObj = {};
      //3.刷新数据列表
      this.fetchData();
    },

    fetchData(page = 1) {
      this.page = page;
      // 拿到搜索表单数据
      api
        .getDoctorPageInfo(this.page, this.limit, this.searchObj)
        .then((response) => {
          //this.list = response.data.list
          this.list = response.data.records;
          this.total = response.data.total;
          // 数据加载并绑定成功
          this.listLoading = false;
        });
    },
    //添加以下方法
    handleSelectionChange(selectValue) {
      // console.log(selectValue);
      this.selectValueData = selectValue;
    },

    removeDataById(id) {
      ElMessageBox.confirm("此操作将永久删除该科目, 是否继续?", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        api.removeDoctorById(id).then((response) => {
          ElMessage({
            type: "success",
            message: "删除成功!",
          });
          this.fetchData();
        });
      });
    },
    batchRemove() {
      // 判断是否有选中select
      if (this.selectValueData.length == 0) {
        ElMessage.warning("请选择要删除的记录！");
        return;
      }
      ElMessageBox.confirm("此操作将永久删除该文件, 是否继续?", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        var ids = [];
        for (var i = 0; i < this.selectValueData.length; i++) {
          var obj = this.selectValueData[i];
          // 获取id值
          var id = obj.id;
          // 将id放进到数组中
          ids.push(id);
        }
        api.bactchremoveId(ids).then((response) => {
          // 提示
          ElMessage({
            type: "success",
            message: "删除成功!",
          });
          // 刷新页面
          this.fetchData();
        });
      });
    },
    exportExel() { return downloadDoctors() },
    handleExcelImportSuccess() {
      ElMessage.success("导入成功")
      this.fetchData()
    }

  }
}
</script>

<style></style>