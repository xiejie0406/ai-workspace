<template>
  <div v-loading="loading" element-loading-text="文件上传中......">
    <!--查询表单-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="24">
            <el-form-item label="影视名称">
              <el-input style="width: 100%" v-model="searchObj.name" placeholder="影视名称"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row style="display: flex">
          <el-button type="primary" size="small" @click="fetchPageList()">搜索</el-button>
          <el-button size="small" @click="resetData">重置</el-button>
        </el-row>
      </el-form>
    </div>

    <!-- 工具条 -->
    <div class="tools-div">
      <el-button type="success" size="small" @click="add">添 加</el-button>
    </div>

    <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
      <el-form ref="dataForm" :model="sysMovie" label-width="150px" size="small" style="padding-right: 40px">
        <el-form-item label="影视名称">
          <el-input v-model="sysMovie.name" />
        </el-form-item>

        <el-form-item label="影视标题">
          <el-input v-model="sysMovie.title" />
        </el-form-item>

        <el-form-item label="关键字" prop="keyword">
          <el-input v-model="sysMovie.keyword"></el-input>
        </el-form-item>


        <el-form-item label="作者" prop="actor">
          <el-input v-model="sysMovie.actor"></el-input>
        </el-form-item>

        <el-form-item label="影视图片" prop="image">
          <el-upload class="upload-demo" name="uploadImage"
            :http-request="uploadImage" :limit="1" :on-success="handleImageSuccess"
            :before-upload="handleBeforeUpload" :show-file-list="false">
            <el-button size="small" type="primary">点击上传</el-button>
          </el-upload>
        </el-form-item>

        <el-form-item label="影视文件" prop="video">
          <el-upload class="upload-demo" name="uploadVideo"
            :http-request="uploadVideo" :limit="1" :on-success="handleVideoSuccess"
            :before-upload="handleBeforeUpload" :show-file-list="false">
            <el-button size="small" type="primary">点击上传</el-button>
          </el-upload>
        </el-form-item>

        <el-form-item label="影视描述" prop="description">
          <el-input v-model="sysMovie.description"></el-input>
        </el-form-item>
      </el-form>

      <template #footer><span class="dialog-footer">
        <el-button @click="dialogVisible = false" size="small">取 消</el-button>
        <el-button type="primary" @click="saveOrUpdate()" size="small">确 定</el-button>
      </span></template>
    </el-dialog>

    <!-- 表格 -->
    <el-table v-loading="listLoading" :data="list" stripe border style="width: 100%; margin-top: 10px">
      <el-table-column label="序号" width="70" align="center">
        <template #default="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>

      <el-table-column prop="name" label="影视名称" />
      <el-table-column prop="title" label="影视标题" />
      <el-table-column prop="description" label="描述" />
      <el-table-column prop="actor" label="作者" />


      <el-table-column prop="image" label="剧照">
        <template #default="scope">
          <el-image :src="scope.row.image" :preview-src-list="[scope.row.image]" preview-teleported style="height:80px" />
        </template>
      </el-table-column>


      <el-table-column label="操作" width="200" align="center">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.id)" title="修改" >修改</el-button>
          <el-button type="danger" size="small" @click="removeDataById(scope.row.id)" title="删除" >删除</el-button>
          <el-button type="warning" size="small" @click="showPlayPage(scope.row)" title="播放视频" >播放视频</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <el-pagination :current-page="page" :total="total" :page-size="limit" style="padding: 30px 0; text-align: center"
      layout="total, prev, pager, next, jumper" @current-change="fetchPageList" />


  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import { medicalUpload, downloadDoctors } from '@/api/medical/client'
// 导入
import api from "@/api/medical/movie/movie.js";

export default {
  data() {
    return {
      list: [],
      page: 1,
      limit: 10,
      total: 0,
      searchObj: {},
      listLoading: false,
      dialogVisible: false,
      sysMovie: {},
      // 影视分类列表
      categoryList: [],
      fileurl: "",
      loading: false,
      VideodialogVisible: false
    };
  },
  mounted() {

  },
  created() {
    //this.listLoading=true;
    this.fetchPageList();
  },
  methods: {
    uploadImage(options) { return medicalUpload(options, '/admin/system/upload/uploadImage', 'uploadImage', this) },
    uploadVideo(options) { return medicalUpload(options, '/admin/system/upload/uploadVideo', 'uploadVideo', this) },
    importDoctors(options) { return medicalUpload(options, '/admin/doctor/import', 'file', this) },
    cidformatter(row, cloumn) {
      if (row.cid == 2) {
        return '电影'
      }
      else if (row.cid == 1) {
        return '电视剧'
      }
    },
    showPlayPage(row) {
      console.log(row);
      this.$router.push('/medical/movie-player?id=' + row.id);
      // this.$router.push('movie/sysmovie/assignVideo');
      // this.$router.push('/system/assignVideo?id=' + row.id);
    },
    edit(id) {
      //1.弹框
      this.dialogVisible = true;
      //2.赋值
      api.getMovieById(id).then((response) => {
        this.sysMovie = response.data;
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
        this.sysMovie.image = file.response.data;
        console.log(this.sysMovie.image);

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
    handleVideoSuccess(res, file) {
      this.loading = false;
      if (file.response != "") {

        console.log(res);  // 得到的是 
        console.log(file);  // 得到是

        this.sysMovie.playId = file.response.data;
        ElMessage({
          type: "info",
          message: "视频上传成功",
          duration: 6000,
        });
      } else {
        ElMessage({
          type: "info",
          message: "视频上传失败",
          duration: 6000,
        });
      }
    },

    saveOrUpdate() {
      if (this.sysMovie.id != null) {
        this.updateMovie();
      } else {
        this.addMovie();
      }
    },
    addMovie() {
      api.addMovie(this.sysMovie).then((response) => {
        ElMessage({
          type: "success",
          message: "添加成功!",
        });
        //关闭弹框
        this.dialogVisible = false;
        // 刷新列表
        this.fetchPageList();
      });
    },
    updateMovie() {
      api.updateMovie(this.sysMovie).then((response) => {
        ElMessage({
          type: "success",
          message: "修改成功!",
        });
        //关闭弹框
        this.dialogVisible = false;
        // 刷新列表
        this.fetchPageList();
      });
    },
    add() {
      this.sysMovie = {};
      this.dialogVisible = true;

    },
    removeDataById(id) {
      ElMessageBox.confirm("此操作将永久删除该影视, 是否继续?", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        api.removeMovieById(id).then((response) => {
          ElMessage({
            type: "success",
            message: "删除成功!",
          });
          this.fetchPageList();
        });
      });
    },
    resetData() {
      //1.清空搜索条件
      this.searchObj = {};
      //2.再次刷新列表
      this.fetchPageList();
    },
    fetchPageList(page = 1) {
      this.page = page;
      api
        .getMoviePageInfo(this.page, this.limit, this.searchObj)
        .then((response) => {
          // this.listLoading=false;
          // console.log(response);
          this.list = response.data.records;
          this.total = response.data.total;
        });
    },
  },
};
</script>

<style lang="css" scoped></style>