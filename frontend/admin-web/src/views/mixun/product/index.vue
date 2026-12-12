<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="商品id" prop="productId">
        <el-input
          v-model="queryParams.productId"
          placeholder="请输入商品id"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="商品名称" prop="productName">
        <el-input
          v-model="queryParams.productName"
          placeholder="请输入商品名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="是否赠送" prop="haveCashback">
        <el-select v-model="queryParams.haveCashback" placeholder="请选择是否赠送" clearable>
          <el-option
            v-for="dict in dict.type.app_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in dict.type.app_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="商品类型" prop="productType">
        <el-select v-model="queryParams.productType" placeholder="请选择商品类型" clearable>
          <el-option
            v-for="dict in dict.type.product_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="系統商品" prop="isDefault">
        <el-select v-model="queryParams.isDefault" placeholder="请选择系統商品" clearable>
          <el-option
            v-for="dict in dict.type.app_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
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
          v-hasPermi="['mixun:product:add']"
        >新增</el-button>
      </el-col>
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="success"-->
<!--          plain-->
<!--          icon="Edit"-->
<!--          size="small"-->
<!--          :disabled="single"-->
<!--          @click="handleUpdate"-->
<!--          v-hasPermi="['mixun:product:edit']"-->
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
<!--          v-hasPermi="['mixun:product:remove']"-->
<!--        >删除</el-button>-->
<!--      </el-col>-->
<!--      <el-col :span="1.5">-->
<!--        <el-button-->
<!--          type="warning"-->
<!--          plain-->
<!--          icon="Download"-->
<!--          size="small"-->
<!--          @click="handleExport"-->
<!--          v-hasPermi="['mixun:product:export']"-->
<!--        >导出</el-button>-->
<!--      </el-col>-->
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="productList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="主键id" align="center" prop="id" />
      <el-table-column label="商品id" align="center" prop="productId" />
      <el-table-column label="商品名称" align="center" prop="productName" />
      <el-table-column label="获得总积分" align="center" prop="coinAmount" />
      <el-table-column label="是否赠送" align="center" prop="haveCashback">
        <template #default="scope">
          <dict-tag :options="dict.type.app_yes_no" :value="scope.row.haveCashback"/>
        </template>
      </el-table-column>
      <el-table-column label="赠送积分" align="center" prop="cashbackCoinAmount" />
      <el-table-column label="原价(分)" align="center" prop="originalProductPrice" />
      <el-table-column label="现价(分)" align="center" prop="productPrice" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="dict.type.app_yes_no" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="商品折扣" align="center" prop="discount" />
      <el-table-column label="商品类型" align="center" prop="productType">
        <template #default="scope">
          <dict-tag :options="dict.type.product_type" :value="scope.row.productType"/>
        </template>
      </el-table-column>
<!--      <el-table-column label="vip天数" align="center" prop="vipDays" />-->
      <el-table-column label="排序(倒序)" align="center" prop="weight" />
      <el-table-column label="系統商品" align="center" prop="isDefault">
        <template #default="scope">
          <dict-tag :options="dict.type.app_yes_no" :value="scope.row.isDefault"/>
        </template>
      </el-table-column>
      <el-table-column label="文案" align="center" prop="description" />
      <el-table-column label="角标文案" align="center" prop="cornerDesc" />
<!--      <el-table-column label="创建者ID" align="center" prop="creatorId" />-->
<!--      <el-table-column label="更新者ID" align="center" prop="updaterId" />-->
<!--      <el-table-column label="创建时间" align="center" prop="createAt" width="180">-->
<!--        <template #default="scope">-->
<!--          <span>{{ parseTime(scope.row.createAt, '{y}-{m}-{d}') }}</span>-->
<!--        </template>-->
<!--      </el-table-column>-->
<!--      <el-table-column label="更新时间" align="center" prop="updateAt" width="180">-->
<!--        <template #default="scope">-->
<!--          <span>{{ parseTime(scope.row.updateAt, '{y}-{m}-{d}') }}</span>-->
<!--        </template>-->
<!--      </el-table-column>-->
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link type="primary"
            icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['mixun:product:edit']"
          >修改</el-button>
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

    <!-- 添加或修改充值商品配置对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="商品id" prop="productId">
          <el-input v-model="form.productId" placeholder="请输入商品id"/>
        </el-form-item>
        <el-form-item label="商品名称" prop="productName">
          <el-input v-model="form.productName" placeholder="请输入商品名称"/>
        </el-form-item>
        <el-form-item label="获得总积分数" prop="coinAmount">
          <el-input v-model="form.coinAmount" placeholder="请输入获得总积分数"/>
        </el-form-item>
        <el-form-item label="是否赠送" prop="haveCashback">
          <el-select v-model="form.haveCashback" placeholder="请选择是否赠送">
            <el-option
              v-for="dict in dict.type.app_yes_no"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="赠送积分数" prop="cashbackCoinAmount">
          <el-input v-model="form.cashbackCoinAmount" placeholder="请输入赠送积分数"/>
        </el-form-item>
        <el-form-item label="价格(分)" prop="productPrice">
          <el-input v-model="form.productPrice" placeholder="请输入价格(分)"/>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态" >
            <el-option
              v-for="dict in dict.type.app_yes_no"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="商品折扣" prop="discount">
          <el-input v-model="form.discount" placeholder="请输入商品折扣"/>
        </el-form-item>
        <el-form-item label="商品类型" prop="productType">
          <el-select v-model="form.productType" placeholder="请选择商品类型">
            <el-option
              v-for="dict in dict.type.product_type"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="vip天数" prop="vipDays">
          <el-input v-model="form.vipDays" placeholder="请输入vip天数"/>
        </el-form-item>
        <el-form-item label="排序(倒序)" prop="weight">
          <el-input v-model="form.weight" placeholder="请输入排序(倒序)" />
        </el-form-item>
        <el-form-item label="原价(分)" prop="originalProductPrice">
          <el-input v-model="form.originalProductPrice" placeholder="请输入原价(分)"/>
        </el-form-item>
        <el-form-item label="系統商品" prop="isDefault">
          <el-select v-model="form.isDefault" placeholder="请选择系統商品">
            <el-option
              v-for="dict in dict.type.app_yes_no"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="文案" prop="description">
          <el-input v-model="form.description" placeholder="请输入文案" />
        </el-form-item>
        <el-form-item label="角标文案" prop="cornerDesc">
          <el-input v-model="form.cornerDesc" placeholder="请输入角标文案" />
        </el-form-item>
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
import { listProduct, getProduct, delProduct, addProduct, updateProduct } from "@/api/mixun/product";

export default {
  name: "Product",
  setup() {
    const type = reactive(useDict(...['product_type', 'app_yes_no']));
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
      // 充值商品配置表格数据
      productList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        productId: null,
        productName: null,
        haveCashback: null,
        status: null,
        productType: null,
        isDefault: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        weight: [
          { required: true, message: "排序(倒序)不能为空", trigger: "blur" }
        ],
        isDefault: [
          { required: true, message: "系統商品不能为空", trigger: "change" }
        ],
        creatorId: [
          { required: true, message: "创建者ID不能为空", trigger: "blur" }
        ],
        updaterId: [
          { required: true, message: "更新者ID不能为空", trigger: "blur" }
        ],
        createAt: [
          { required: true, message: "创建时间不能为空", trigger: "blur" }
        ],
        updateAt: [
          { required: true, message: "更新时间不能为空", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询充值商品配置列表 */
    getList() {
      this.loading = true;
      listProduct(this.queryParams).then(response => {
        this.productList = response.rows;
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
        productId: null,
        productName: null,
        coinAmount: null,
        haveCashback: null,
        cashbackCoinAmount: null,
        productPrice: null,
        status: null,
        discount: null,
        productType: null,
        vipDays: null,
        weight: null,
        originalProductPrice: null,
        isDefault: null,
        description: null,
        cornerDesc: null,
        creatorId: null,
        updaterId: null,
        createAt: null,
        updateAt: null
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
      this.title = "添加充值商品配置";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids
      getProduct(id).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改充值商品配置";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateProduct(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addProduct(this.form).then(response => {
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
      this.$modal.confirm('是否确认删除充值商品配置编号为"' + ids + '"的数据项？').then(function() {
        return delProduct(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('/mixun/admin/product/export', {
        ...this.queryParams
      }, `product_${new Date().getTime()}.xlsx`)
    }
  }
};
</script>
