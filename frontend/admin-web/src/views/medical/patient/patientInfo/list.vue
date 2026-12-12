<template>
  <div class="app-container">
    <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="8">
            <el-form-item label="关 键 字">
              <el-input style="width: 95%" v-model="searchObj.opatientName" placeholder="姓名"></el-input>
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
      <!-- <el-table-column prop="opatientId" label="ID" width="180" /> -->
      <el-table-column prop="opatientName" label="病人姓名" />
      <el-table-column prop="ogender" label="性别">
        <template #default="scope">
          <span v-if="scope.row.ogender === 0">女</span>
          <span v-else-if="scope.row.ogender === 1">男</span>
        </template>
      </el-table-column>
      <el-table-column prop="odateOfBirth" label="出生日期" />
      <el-table-column prop="ocontactNumber" label="联系电话" />
      <el-table-column prop="idCard" label="身份证" />
      <el-table-column prop="id" label="用户id" />
      <el-table-column label="操作" align="center" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.opatientId)" title="修改" >修改</el-button>
          <el-button type="danger" size="small" @click="removeDataById(scope.row.opatientId)"
            title="删除" >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <el-pagination :current-page="page" :total="total" :page-size="limit" style="padding: 30px 0; text-align: center"
      layout="total, prev, pager, next, jumper" @current-change="fetchData" />

    <!-- 对话框 -->
    <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
      <el-form ref="dataForm" :model="sysPatient" label-width="100px" size="small" style="padding-right: 40px">
        <el-form-item label="病人姓名" prop="opatientName">
          <el-input v-model="sysPatient.opatientName" />
        </el-form-item>
        <el-form-item label="性别" prop="ogender">
          <el-select v-model="sysPatient.ogender" placeholder="请选择性别">
            <el-option label="男" :value="1"></el-option>
            <el-option label="女" :value="0"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="出生日期" prop="odateOfBirth">
          <el-date-picker v-model="sysPatient.odateOfBirth" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="身份证" prop="idCard">
          <el-input v-model="sysPatient.idCard" />
        </el-form-item>
        <el-form-item label="联系电话" prop="ocontactNumber">
          <el-input v-model="sysPatient.ocontactNumber" />
        </el-form-item>
        <el-form-item label="用户id" prop="id">
          <el-input v-model="sysPatient.id" />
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
import api from "@/api/medical/patient/patient";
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
      sysPatient: {},
      selectValueData: [],
    };
  },
  created() {
    this.fetchData();
  },
  methods: {

    getImg() {
      api.getImage().then((response) => {
        console.log(response.data);
      })
    },
    add() {
      //1.将弹框设置为true
      this.dialogVisible = true;
      //2.将之前表单数据清空
      this.sysPatient = {};
    },
    // 添加或者修改
    saveOrUpdate() {
      if (this.sysPatient.opatientId != null) {


        this.updatePatient();
      } else {
        this.addPatient();
      }
    },
    edit(id) {
      //a.根据id去得到当前用户
      api.getPatientById(id).then((response) => {
        //b.将数据赋值给 sysPatient
        this.sysPatient = response.data;
        //c.打开弹框
        this.dialogVisible = true;
      });
    },
    addPatient() {
      api.save(this.sysPatient).then((response) => {
        //a.提示语
        ElMessage({
          message: "添加病人信息成功",
          type: "success",
        });
        //b.关闭弹框
        this.dialogVisible = false;
        //c.刷新数据列表
        this.fetchData();
      });
    },

    updatePatient() {

      api.updateById(this.sysPatient).then((response) => {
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
        .getPatientPageInfo(this.page, this.limit, this.searchObj)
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
          var id = obj.opatientId;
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