<template>
  <div class="app-container" v-loading="loading" element-loading-text="文件上传中......">
    <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="8">
            <el-form-item label="关 键 字">
              <el-input style="width: 95%" v-model="searchObj.userId" placeholder="病人id"></el-input>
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
      <el-table-column prop="recordId" label="ID" width="180" />
      <el-table-column prop="userId" label="病人id" />
      <el-table-column prop="doctorId" label="医生id" />
      <el-table-column prop="consultationDate" label="咨询日期" />
      <el-table-column prop="consultationImg" label="咨询图片">
        <template #default="scope">
          <el-button v-if="scope.row.consultationImg" link type="primary" @click="viewAttachment(scope.row)">查看附件</el-button>
          <span v-else>无附件</span>
        </template>
      </el-table-column>
      <el-table-column prop="consultationContent" label="咨询内容" />
      <el-table-column prop="responseContent" label="医生回复内容" />
      <el-table-column label="操作" align="center" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.recordId)" title="修改" >修改</el-button>
          <el-button type="danger" size="small" @click="removeDataById(scope.row.recordId)"
            title="删除" >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="attachmentDialog" title="问诊附件" width="60%" @closed="releaseAttachment">
      <el-image v-if="attachmentUrl" :src="attachmentUrl" fit="contain" style="width:100%;max-height:70vh" />
    </el-dialog>
    <!-- 分页组件 -->
    <el-pagination :current-page="page" :total="total" :page-size="limit" style="padding: 30px 0; text-align: center"
      layout="total, prev, pager, next, jumper" @current-change="fetchData" />

    <!-- 对话框 -->
    <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
      <el-form ref="dataForm" :model="sysRecord" label-width="100px" size="small" style="padding-right: 40px">
        <el-form-item label="病人ID" prop="userId">
          <el-input v-model="sysRecord.userId" />
        </el-form-item>
        <el-form-item label="医生id" prop="doctorId">
          <el-input v-model="sysRecord.doctorId" />
        </el-form-item>
        <el-form-item label="咨询日期" prop="consultationDate">
          <el-date-picker v-model="sysRecord.consultationDate" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="咨询图片" prop="consultationImg">
          <el-upload class="upload-demo" name="uploadImage"
            :http-request="uploadImage" :limit="1" :on-success="handleImageSuccess"
            :before-upload="handleBeforeUpload" :show-file-list="false">
            <el-button size="small" type="primary">点击上传</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item label="咨询内容" prop="consultationContent">
          <el-input v-model="sysRecord.consultationContent" />
        </el-form-item>
        <el-form-item label="医生回复内容" prop="responseContent">
          <el-input v-model="sysRecord.responseContent" />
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
import api from "@/api/medical/consultation/consultation";
export default {
  data() {
    return {
      attachmentDialog: false,
      attachmentUrl: '',
      attachmentRequest: 0,
      attachmentDisposed: false,
      listLoading: false, // 数据是否正在加载
      list: [], // banner列表
      total: 0, // 数据库中的总记录数
      page: 1, // 默认页码
      limit: 10, // 每页记录数
      searchObj: {}, // 查询表单对象
      dialogVisible: false,
      loading: false,
      sysRecord: {},
      selectValueData: [],
    };
  },
  created() {
    this.fetchData();
  },
  beforeUnmount() {
    this.attachmentDisposed = true
    this.releaseAttachment()
  },
  methods: {
    releaseAttachment() {
      this.attachmentRequest++
      if (this.attachmentUrl) URL.revokeObjectURL(this.attachmentUrl)
      this.attachmentUrl = ''
    },
    async viewAttachment(row) {
      this.releaseAttachment()
      const revision = this.attachmentRequest
      try {
        const blob = await api.getAttachment(row.recordId)
        if (this.attachmentDisposed || revision !== this.attachmentRequest) return
        if (!(blob instanceof Blob) || !blob.type.startsWith('image/')) throw new Error('附件未迁入本地存储或返回格式无效')
        this.attachmentUrl = URL.createObjectURL(blob)
        this.attachmentDialog = true
      } catch (error) {
        if (!this.attachmentDisposed && revision === this.attachmentRequest) ElMessage.error(error.message || '附件读取失败')
      }
    },
    uploadImage(options) {
      const patientId = String(this.sysRecord.userId || '')
      if (!/^[1-9]\d*$/.test(patientId)) {
        const error = new Error('请先填写有效的就诊人 ID，再上传问诊附件')
        this.loading = false
        ElMessage.error(error.message)
        return Promise.reject(error)
      }
      return medicalUpload(options, '/admin/consultation/attachment/' + encodeURIComponent(patientId), 'file', this)
    },
    uploadVideo(options) { return medicalUpload(options, '/admin/system/upload/uploadVideo', 'uploadVideo', this) },
    importDoctors(options) { return medicalUpload(options, '/admin/doctor/import', 'file', this) },
    add() {
      //1.将弹框设置为true
      this.dialogVisible = true;
      //2.将之前表单数据清空
      this.sysRecord = {};
    },
    // 添加或者修改
    saveOrUpdate() {
      if (this.sysRecord.recordId != null) {


        this.updateRecord();
      } else {
        this.addRecord();
      }
    },
    edit(id) {
      //a.根据id去得到当前用户
      api.getRecordIdById(id).then((response) => {
        //b.将数据赋值给 sysRecord
        this.sysRecord = response.data;
        //c.打开弹框
        this.dialogVisible = true;
      });
    },
    addRecord() {
      api.save(this.sysRecord).then((response) => {
        //a.提示语
        ElMessage({
          message: "添加记录成功",
          type: "success",
        });
        //b.关闭弹框
        this.dialogVisible = false;
        //c.刷新数据列表
        this.fetchData();
      });
    },

    updateRecord() {

      api.updateById(this.sysRecord).then((response) => {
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
        .getConsultationPageInfo(this.page, this.limit, this.searchObj)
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
      ElMessageBox.confirm("此操作将永久删除该记录, 是否继续?", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        api.removeById(id).then((response) => {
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
      ElMessageBox.confirm("此操作将永久删除这些记录, 是否继续?", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        var ids = [];
        for (var i = 0; i < this.selectValueData.length; i++) {
          var obj = this.selectValueData[i];
          // 获取id值
          var id = obj.recordId;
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
    //文件开始上传,开始屏幕遮罩
    handleBeforeUpload() {
      this.loading = true;
    },
    //图片上传成功的钩子函数
    handleImageSuccess(res, file) {

      console.log(res);  // 得到的是图片地址
      console.log(file);  // 得到是一个对象  

      this.loading = false;
      if (file.response != "") {
        // this.sysMovie.image = file.response.data;
        this.sysRecord.consultationImg = file.response.data;
        console.log(this.sysRecord.consultationImg.data);

        ElMessage({
          type: "info",
          message: "图片上传成功",
          duration: 6000,
        });
      } else {
        ElMessage({
          type: "info",
          message: "图片上传失败",
          duration: 6000,
        });
      }
    },

  },
};
</script>

<style></style>
