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
      <el-form-item label="考卷状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择考卷状态" clearable>
          <el-option
            v-for="dict in dict.type.qa_paper_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间">
        <el-date-picker
          v-model="daterangeCreateTime"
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

<!--    <el-row :gutter="10" class="mb8">-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="primary"-->
<!--          plain-->
<!--          icon="Plus"-->
<!--          size="small"-->
<!--          @click="handleAdd"-->
<!--          v-hasPermi="['mixun:qaPaper:add']"-->
<!--        >新增</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="success"-->
<!--          plain-->
<!--          icon="Edit"-->
<!--          size="small"-->
<!--          :disabled="single"-->
<!--          @click="handleUpdate"-->
<!--          v-hasPermi="['mixun:qaPaper:edit']"-->
<!--        >修改</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="danger"-->
<!--          plain-->
<!--          icon="Delete"-->
<!--          size="small"-->
<!--          :disabled="multiple"-->
<!--          @click="handleDelete"-->
<!--          v-hasPermi="['mixun:qaPaper:remove']"-->
<!--        >删除</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="warning"-->
<!--          plain-->
<!--          icon="Download"-->
<!--          size="small"-->
<!--          @click="handleExport"-->
<!--          v-hasPermi="['mixun:qaPaper:export']"-->
<!--        >导出</el-button>-->
<!--      </el-col>-->
<!--      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>-->
<!--    </el-row>-->

    <el-table v-loading="loading" :data="qaPaperList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="id" align="center" prop="id" />
      <el-table-column label="uid" align="center" prop="uid" />
      <el-table-column label="考卷状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="dict.type.qa_paper_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="通过达标率" align="center" prop="passRate" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="审核备注" align="center" prop="remark" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:qaPaper:edit']"
          >预览审核</el-button>
<!--          <el-button-->
<!--            size="small"-->
<!--            link type="primary"-->
<!--            icon="Delete"-->
<!--            @click="handleDelete(scope.row)"-->
<!--            v-hasPermi="['mixun:qaPaper:remove']"-->
<!--          >删除</el-button>-->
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

    <!-- 添加或修改问答卷对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>

      <div class="questionBox" v-if="quesList[quesIndex]">
      	<div class="fs32 pb40">{{quesIndex+1}}. {{selectDictLabel(dict.type.question_type,quesList[quesIndex].questionType)}}</div>
      	<div>{{ quesList[quesIndex].title }}</div>
      	<div class="quesItems">
      		<ul>
      			<template v-for="(i,j) in quesList[quesIndex].qaAnswers">
      				<li :class="{'active': i.isAnswer == 1 }">
      					{{ i.optionContent }}
                <i class="Check" style="color: #fff;"></i>
      				</li>
      			</template>
      		</ul>
      	</div>
      	<div class="fs24 pt20 mb20">
          <span style="margin-right: 20px;">通过率：{{quesParams.passRate}}%</span>
          剩余题目 {{quesIndex+1}} / {{quesCount}}</div>
      	<div class="text-center quesImg" v-if="quesList[quesIndex].questionImg">
      		<el-image width="100%" height="50px" mode="aspectFit" :src="quesList[quesIndex].questionImg" :preview-src-list="[quesList[quesIndex].questionImg]"></el-image>
      	</div>

      	<div class="pt20" style="display: flex;justify-content: space-between;">
      		<div><el-button link type="primary" @click="preQues" :disabled="!(quesIndex > 0 && quesList.length > 0)">上一题</el-button></div>
      		<div><el-button link type="primary" @click="nextQues" :disabled="!isNext">下一题</el-button></div>
      	</div>
      </div>

      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
<!--        <el-form-item label="uid" prop="uid">-->
<!--          <el-input v-model="form.uid" placeholder="请输入uid" />-->
<!--        </el-form-item>-->
        <el-form-item label="考卷状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择考卷状态">
            <el-option
              v-for="dict in dict.type.qa_paper_status"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="备注原因" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注原因" />
        </el-form-item>
<!--        <el-form-item label="通过达标率" prop="passRate">-->
<!--          <el-input v-model="form.passRate" placeholder="请输入通过达标率" />-->
<!--        </el-form-item>-->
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
import { listQaPaper, getQaPaper, delQaPaper, addQaPaper, updateQaPaper } from "@/api/mixun/qaPaper";

export default {
  name: "QaPaper",
  setup() {
    const type = reactive(useDict(...['qa_paper_status','question_type']));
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
      // 问答卷表格数据
      qaPaperList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 通过达标率时间范围
      daterangeCreateTime: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        uid: null,
        status: null,
        createTime: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
      },
      quesList: [],//题目列表
      quesIndex: 0,//题目序号
      quesCount: 0,//题目总数
      quesParams: {},//问卷参数
      isNext: true,//是否有下一题的按钮
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询问答卷列表 */
    getList() {
      this.loading = true;
      this.queryParams.params = {};
      if (null != this.daterangeCreateTime && '' != this.daterangeCreateTime) {
        this.queryParams.params["beginCreateTime"] = this.daterangeCreateTime[0];
        this.queryParams.params["endCreateTime"] = this.daterangeCreateTime[1];
      }
      listQaPaper(this.queryParams).then(response => {
        this.qaPaperList = response.rows;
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
        uid: null,
        status: null,
        passRate: null,
        createTime: null
      };
      this.quesList = []
      this.quesIndex = 0
      this.quesCount = 0
      this.quesParams = {}
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.daterangeCreateTime = [];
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
      this.title = "添加问答卷";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getQaPaper(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "审核问答卷";
        if(response.data.qaPaperListReply){
          this.quesParams = response.data.qaPaperListReply
          this.quesList = response.data.qaPaperListReply.qaQuestionListReplies
          this.quesCount = this.quesList.length
          if(this.quesCount > 1){
            this.isNext = true;
          }else{
            this.isNext = false;
          }
        }
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateQaPaper(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addQaPaper(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除问答卷编号为"' + ids + '"的数据项？').then(function() {
        return delQaPaper(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/qaPaper/export', {
        ...this.queryParams
      }, `qaPaper_${new Date().getTime()}.xlsx`)
    },
    //上一题
    preQues(){
    	if(this.quesIndex > 0){
    		this.quesIndex --
    		this.isNext = true
    	}
    },
    //下一题
    nextQues(){
    	if(this.quesIndex < (this.quesList.length -1)){
    		this.quesIndex ++
    	}else{
        this.isNext = false
      }
    },
  }
};
</script>
<style lang="scss" scoped>
  .fs32{
    font-size: 16px;
  }
  .fs24{
    font-size: 12px;
  }
  .pb40{
    padding-bottom: 20px;
  }
  .pt20{
    padding-top: 10px;
  }
  .mb20{
    margin-bottom: 10px;
  }
  .questionBox{
    background: rgba(0,0,0,0.04);border-radius: 20px;padding: 16px;width: 100%;margin-bottom: 20px;
  	.quesItems{
  		ul{
        margin: 0;padding: 0;
  			li{
  				border: 1px solid #fff;padding: 5px 10px;color: #666;
  				display: flex;justify-content: space-between;background: #fff;
  				border-radius: 15px;margin-top: 10px;font-size: 13px;
  				&.active{
  					color: #fff;
  					background-image: linear-gradient(to right, #8f60fc, #a682e2);
  				}
  			}
  		}
  	}
  	.quesImg{
  		width: 100%;height: 50px;overflow: hidden;
  	}
  }
</style>
