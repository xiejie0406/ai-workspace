<template>
  <div class="app-container">
    <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
    <div class="search-div">
      <el-form label-width="70px" size="small">
        <el-row>
          <el-col :span="8">
            <el-form-item label="关 键 字">
              <el-input style="width: 95%" v-model="searchObj.name" placeholder="用户名/姓名/手机号码"></el-input>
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
      <el-table-column prop="name" label="患者姓名" />
      <el-table-column prop="time" label="预约时间" />
      <el-table-column prop="status" label="预约状态" />
      <el-table-column prop="type" label="预约类型" width="100" />
      <el-table-column prop="number" label="预约人数" />
      <el-table-column prop="dept" label="预约科室" />
      <el-table-column prop="doctor" label="医生姓名" width="100" />
      <!-- <el-table-column prop="introduction" label="医生简介" /> -->
      <el-table-column prop="introduction" label="医生简介">
        <template #default="scope">
          <div class="text-ellipsis">{{ scope.row.introduction }}</div>
        </template>
      </el-table-column>

      <el-table-column prop="money" label="挂号费" />
      <el-table-column label="操作" align="center" fixed="right" width="130">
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
      <el-form ref="dataForm" :model="sysAppointment" label-width="100px" size="small" style="padding-right: 40px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="sysAppointment.name" />
        </el-form-item>
        <el-form-item label="预约状态" prop="status">
          <el-input v-model="sysAppointment.status" />
        </el-form-item>
        <el-form-item label="预约类型" prop="type">
          <el-input v-model="sysAppointment.type" />
        </el-form-item>
        <el-form-item label="预约日期" prop="time">
          <el-input v-model="sysAppointment.time" />
        </el-form-item>
        <el-form-item label="挂号费" prop="money">
          <el-input v-model="sysAppointment.money" />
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
import api from "@/api/medical/appointment/appointment.js";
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
      sysAppointment: {},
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
      this.sysAppointment = {};
    },
    // 添加或者修改
    saveOrUpdate() {
      if (this.sysAppointment.id != null) {
        this.updateAppointment();
      } else {
        this.addAppointment();
      }
    },
    edit(id) {
      //a.根据id去得到当前用户
      api.getAppointmentById(id).then((response) => {
        //b.将数据赋值给 sysAppointment
        this.sysAppointment = response.data;
        //c.打开弹框
        this.dialogVisible = true;
      });
    },
    addAppointment() {
      api.saveAppointment(this.sysAppointment).then((response) => {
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
    updateAppointment() {
      api.updateAppointment(this.sysAppointment).then((response) => {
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
        .getAppointmentPageInfo(this.page, this.limit, this.searchObj)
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
        api.removeAppointmentById(id).then((response) => {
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
    }

  },
};
</script>

<style scoped>

.text-ellipsis {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2; /* 限制显示两行 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: normal; /* 允许多行显示 */
}

</style>