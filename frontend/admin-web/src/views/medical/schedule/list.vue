<template>
    <div class="app-container">
        <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
        <div class="search-div">
            <el-form label-width="70px" size="small">
                <el-row>
                    <el-col :span="8">
                        <el-form-item label="关 键 字">
                            <el-input style="width: 95%" v-model="searchObj.doctorId"
                                placeholder="用户名/姓名/手机号码"></el-input>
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
            <el-table-column prop="doctorId" label="医生编号" width="180" />
            <el-table-column prop="deptName" label="所属部门" />
            <el-table-column prop="scheduleStart" label="上班时间" />
            <el-table-column prop="scheduleEnd" label="下班时间" />

            <el-table-column label="操作" align="center" fixed="right">
                <template #default="scope">
                    <el-button type="primary" size="small" @click="edit(scope.row.id)" title="修改" >修改</el-button>
                    <el-button type="danger" size="small" @click="removeDataById(scope.row.id)"
                        title="删除" >删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <!-- 分页组件 -->
        <el-pagination :current-page="page" :total="total" :page-size="limit"
            style="padding: 30px 0; text-align: center" layout="total, prev, pager, next, jumper"
            @current-change="fetchData" />

        <!-- 对话框 -->
        <el-dialog title="添加/修改" v-model="dialogVisible" width="40%">
            <el-form ref="dataForm" :model="DoctorSchedule" label-width="100px" size="small"
                style="padding-right: 40px">
                <el-form-item label="医生编号" prop="doctorId">
                    <el-input v-model="DoctorSchedule.doctorId" />
                </el-form-item>
                <el-form-item label="所属部门" prop="departmentId">
                    <el-select v-model="DoctorSchedule.departmentId" placeholder="请选择部门">
                        <el-option v-for="item in departments" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                </el-form-item>

                <el-form-item label="上班时间" prop="scheduleStart">
                    <el-date-picker v-model="DoctorSchedule.scheduleStart" type="datetime" placeholder="选择上班时间"
                        format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" />
                </el-form-item>

                <el-form-item label="下班时间" prop="scheduleEnd">
                    <el-date-picker v-model="DoctorSchedule.scheduleEnd" type="datetime" placeholder="选择下班时间"
                        format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" />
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
import api from "@/api/medical/schedule/schedule"
import deptapi from "@/api/medical/dept/dept"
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
            DoctorSchedule: {},
            selectValueData: [],
            // 部门列表
            departments: []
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
            this.DoctorSchedule = {};
        },
        // 添加或者修改
        saveOrUpdate() {
            if (this.DoctorSchedule.id != null) {
                this.updateDoctorSchedule();
            } else {
                this.addDoctorSchedule();
            }
        },

        edit(id) {
            //a.根据id去得到当前用户
            api.findDoctorSchedule(id).then((response) => {
                //b.将数据赋值给 sysDoctor
                this.DoctorSchedule = response.data;
                //c.打开弹框
                this.dialogVisible = true;
            });
        },
        addDoctorSchedule() {
            api.addDoctorSchedule(this.DoctorSchedule).then((response) => {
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
        updateDoctorSchedule() {
            api.updateDoctorSchedule(this.DoctorSchedule).then((response) => {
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
                .findDoctorScheduleByPageQuery(this.page, this.limit, this.searchObj)
                .then((response) => {
                    //this.list = response.data.list
                    this.list = response.data.records;
                    this.total = response.data.total;
                    // 数据加载并绑定成功
                    this.listLoading = false;
                });
            deptapi.getDeptPageInfo(1, 1000).then((response) => {
                this.departments = response.data.records;
                // console.log(this.departments);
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
                api.removeDoctorSchedule(id).then((response) => {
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
                api.removeDoctorScheduleByIds(ids).then((response) => {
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




    }


};
</script>

<style></style>