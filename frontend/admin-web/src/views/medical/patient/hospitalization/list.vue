<template>
  <div class="app-container">
    <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="8">
            <el-form-item label="关 键 字">
              <el-input style="width: 95%" v-model="searchObj.opatientId" placeholder="病人id"></el-input>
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
      <el-table-column prop="ohospitalizationId" label="ID" width="180" />
      <el-table-column prop="opatientId" label="病人id" />
      <el-table-column prop="oadmissionDate" label="住院日期" />
      <el-table-column prop="odischargeDate" label="出院日期" />
      <el-table-column prop="obedNumber" label="床位号" />
      <el-table-column prop="odepartmentId" label="科室" />
      <el-table-column prop="odoctorId" label="主职医生ID" />
      <el-table-column label="操作" align="center" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.ohospitalizationId)"
            title="修改" >修改</el-button>
          <el-button type="danger" size="small"
            @click="removeDataById(scope.row.ohospitalizationId)" title="删除" >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <el-pagination :current-page="page" :total="total" :page-size="limit" style="padding: 30px 0; text-align: center"
      layout="total, prev, pager, next, jumper" @current-change="fetchData" />

    <!-- 对话框 -->
    <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
      <el-form ref="dataForm" :model="sysHospitalization" label-width="100px" size="small" style="padding-right: 40px">
        <el-form-item label="病人id" prop="opatientId">
          <el-input v-model="sysHospitalization.opatientId" />
        </el-form-item>
        <el-form-item label="入院时间" prop="oadmissionDate">
          <el-date-picker v-model="sysHospitalization.oadmissionDate" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="出院时间" prop="odischargeDate">
          <el-date-picker v-model="sysHospitalization.odischargeDate" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="床位号" prop="obedNumber">
          <el-input v-model="sysHospitalization.obedNumber" />
        </el-form-item>
        <el-form-item label="科室ID" prop="odepartmentId">
          <el-input v-model="sysHospitalization.odepartmentId" />
        </el-form-item>
        <el-form-item label="主治医师ID" prop="odoctorId">
          <el-input v-model="sysHospitalization.odoctorId" />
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
import api from "@/api/medical/hospitalization/hospitalization";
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
      sysHospitalization: {},
      selectValueData: [],
    };
  },
  created() {
    this.fetchData();
  },
  methods: {
    add() {
      //1.将弹框设置为true
      this.dialogVisible = true;
      //2.将之前表单数据清空
      this.sysHospitalization = {};
    },
    // 添加或者修改
    saveOrUpdate() {
      if (this.sysHospitalization.ohospitalizationId != null) {


        this.updateHospitalization();
      } else {
        this.addHospitalization();
      }
    },
    edit(id) {
      //a.根据id去得到当前用户
      api.gethospitalizationById(id).then((response) => {
        //b.将数据赋值给 sysHospitalization
        this.sysHospitalization = response.data;
        //c.打开弹框
        this.dialogVisible = true;
      });
    },
    addHospitalization() {
      api.save(this.sysHospitalization).then((response) => {
        //a.提示语
        ElMessage({
          message: "添加住院信息成功",
          type: "success",
        });
        //b.关闭弹框
        this.dialogVisible = false;
        //c.刷新数据列表
        this.fetchData();
      });
    },

    updateHospitalization() {

      api.updateById(this.sysHospitalization).then((response) => {
        //a.提示语
        ElMessage({
          message: "修改成功",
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
        .gethospitalizationPageInfo(this.page, this.limit, this.searchObj)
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
          var id = obj.ohospitalizationId;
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
    }

  },
};
</script>

<style></style>