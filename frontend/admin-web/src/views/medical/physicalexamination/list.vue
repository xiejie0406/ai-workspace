<template>
    <div class="app-container">
        <!-- 搜索 v-model绑定数据  @click="fetchData()"搜索数据-->
        <div class="search-div">
            <el-form label-width="70px" size="small">
                <el-row>
                    <el-col :span="8">
                        <el-form-item label="关 键 字">
                            <el-input style="width: 95%" v-model="searchObj.title" placeholder="标题"></el-input>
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
            <el-table-column prop="title" label="标题" />
            <el-table-column prop="detail" label="详情" width="300" />
            <el-table-column prop="type" label="类型" />
            <el-table-column prop="price" label="价格" />
            <el-table-column prop="reservedQuantity" label="已约数量" />
            <el-table-column prop="description" label="描述" />
            <el-table-column prop="applicablePeople" label="适用人群" />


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
            <el-form ref="dataForm" :model="PhysicalExamination" label-width="100px" size="small"
                style="padding-right: 40px">
                <el-form-item label="标题" prop="title">
                    <el-input v-model="PhysicalExamination.title" />
                </el-form-item>
                <el-form-item label="详情" prop="detail">
                    <el-input v-model="PhysicalExamination.detail" />
                </el-form-item>
                <!-- <el-form-item label="看诊时间" prop="time">
                    <el-input v-model="PhysicalExamination.time" />
                </el-form-item> -->
                <el-form-item label="看诊价格" prop="price">
                    <el-input v-model="PhysicalExamination.price" />
                </el-form-item>
                <el-form-item label="已约数量" prop="reservedQuantity">
                    <el-input v-model="PhysicalExamination.reservedQuantity" />
                </el-form-item>
                <el-form-item label="描述" prop="description">
                    <el-input v-model="PhysicalExamination.description" />
                </el-form-item>
                <el-form-item label="适用人群" prop="applicablePeople">
                    <el-input v-model="PhysicalExamination.applicablePeople" />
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
import api from "@/api/medical/physicalexamination/Physicalexamination"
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
            PhysicalExamination: {},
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
            this.PhysicalExamination = {};
        },
        // 添加或者修改
        saveOrUpdate() {
            if (this.PhysicalExamination.id != null) {
                this.updatePhysicalExamination();
            } else {
                this.addPhysicalExamination();
            }
        },

        edit(id) {
            console.log("id", id);
            //a.根据id去得到当前用户
            api.findPhysicalExamination(id).then((response) => {
                console.log(response);
                //b.将数据赋值给 sysDoctor
                this.PhysicalExamination = response.data;
                console.log(this.PhysicalExamination);
                //c.打开弹框
                this.dialogVisible = true;
            });
        },
        addPhysicalExamination() {
            api.addPhysicalExamination(this.PhysicalExamination).then((response) => {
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
        updatePhysicalExamination() {
            api.updatePhysicalExamination(this.PhysicalExamination).then((response) => {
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
                .findPhysicalExaminationByPageQuery(this.page, this.limit, this.searchObj)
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
                api.removePhysicalExamination(id).then((response) => {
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
                api.removePhysicalExaminationByIds(ids).then((response) => {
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