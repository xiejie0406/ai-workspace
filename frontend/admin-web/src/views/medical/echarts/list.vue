<template>
    <div style="margin: 20px;">
        <el-alert title="顶部四张卡片为原项目演示数据，非医疗实时统计；下方图表通过医疗接口加载。" type="info" :closable="false" style="margin-bottom: 16px" />
        <el-row :gutter="10" style="margin-bottom: 60px">
            <el-col :span="6">
                <el-card style="color: #409EFF">
                    <div><i class="el-icon-user-solid" /> 用户总数</div>
                    <div style="padding: 10px 0; text-align: center; font-weight: bold">
                        100
                    </div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card style="color: #F56C6C">
                    <div><i class="el-icon-money" /> 销售总量</div>
                    <div style="padding: 10px 0; text-align: center; font-weight: bold">
                        ￥ 1000000
                    </div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card style="color: #67C23A">
                    <div><i class="el-icon-bank-card" /> 收益总额</div>
                    <div style="padding: 10px 0; text-align: center; font-weight: bold">
                        ￥ 300000
                    </div>
                </el-card>
            </el-col>
            <el-col :span="6">
                <el-card style="color: #E6A23C">
                    <div><i class="el-icon-s-shop" /> 门店总数</div>
                    <div style="padding: 10px 0; text-align: center; font-weight: bold">
                        20
                    </div>
                </el-card>
            </el-col>
        </el-row>

        <!-- 准备静态页面 -->
        <el-row>
            <el-col :span="12">
                <div id="main" style="height: 400px"></div>
            </el-col>

            <el-col :span="12">
                <div id="pie1" style="height: 400px"></div>
            </el-col>
        </el-row>


        <el-row style="margin-top: 30px;">
            <el-col :span="12">
                <div id="pie" style="height: 400px"></div>
            </el-col>

            <el-col :span="12">
                <div id="line" style="height: 400px"></div>
            </el-col>
        </el-row>




    </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import api from "@/api/medical/echarts/echarts.js";
import phyapi from "@/api/medical/physicalexamination/Physicalexamination"
export default {
    name: "Home",
    data() {
        return {
            physicalExamination: [],
        }
    },
    mounted() {  // 页面元素渲染之后再触发
        var bargraph = {
            title: {
                text: '各个部门医生统计'
            },
            tooltip: {},
            legend: {
                data: ['人数']
            },
            color: 'pink',
            xAxis: {
                data: []
            },
            yAxis: {},
            series: [{
                name: '人数',
                type: 'bar',
                data: []
            }]
        };

        var chartDom1 = document.getElementById('main');
        var myChart1 = echarts.init(chartDom1);
        api.getDoctor().then(res => {

            console.log(res);
            console.log(res.data.names);
            console.log(res.data.counts);
            bargraph.xAxis.data = res.data.names
            bargraph.series[0].data = res.data.counts

            myChart1.setOption(bargraph);
        })
        // 第二个图
        var pie1Option = {
            title: {
                text: '核酸检测统计',
                subtext: '比例图',
                left: 'center'
            },
            tooltip: {
                trigger: 'item',
                formatter: '{a} <br/>{b} : {c} 人 ({d}%)'
            },
            legend: {
                left: 'center',
                top: 'bottom',
            },
            toolbox: {
                show: true,
                feature: {
                    mark: { show: true },
                    dataView: { show: true, readOnly: false },
                    restore: { show: true },
                    saveAsImage: { show: true }
                }
            },
            series: [
                {
                    name: '核酸检测情况：',
                    type: 'pie',
                    radius: [20, 140],
                    // center: ['75%', '50%'],
                    roseType: 'area',
                    itemStyle: {
                        borderRadius: 5
                    },
                    data: [
                        { name: '星期一' },
                        { name: '星期二' },
                        { name: '星期三' },
                        { name: '星期四' },
                        { name: '星期五' },
                        { name: '星期六' },
                        { name: '星期日' },
                    ]
                }
            ]
        };
        var pie1Dom = document.getElementById('pie1');
        var pie1Chart = echarts.init(pie1Dom);

        api.getNucleic().then((res) => {
            console.log(res);
            let names = res.data.names
            let counts = res.data.counts
            pie1Option.series[0].data = [
                { name: names[0], value: counts[0] },
                { name: names[1], value: counts[1] },
                { name: names[2], value: counts[2] },
                { name: names[3], value: counts[3] },
                { name: names[4], value: counts[4] },
                { name: names[5], value: counts[5] },
                { name: names[6], value: counts[6] },
            ]
            pie1Chart.setOption(pie1Option);

        })

        // 第三个图     
        // 饼图
        var pieOption = {
            title: {
                text: '体检套餐价格统计',
                subtext: '比例图',
                left: 'center'
            },
            tooltip: {
                trigger: 'item',
                formatter: '{a} <br/>{b} : {c}元 ({d}%)'
            },
            legend: {
                orient: 'vertical',
                left: 'left'
            },
            series: [
                {
                    name: "体检套餐:",
                    type: 'pie',
                    radius: '50%',
                    label: {            //饼图图形上的文本标签
                        normal: {
                            show: true,
                            position: 'inner', //标签的位置
                            textStyle: {
                                fontWeight: 300,
                                fontSize: 14,    //文字的字体大小
                                color: "#fff"
                            },
                            // formatter: '{c}({d}%)'
                            formatter: '({d}%)'
                        }
                    },
                    data: [],  // 填空
                    emphasis: {
                        itemStyle: {
                            shadowBlur: 10,
                            shadowOffsetX: 0,
                            shadowColor: 'rgba(0, 0, 0, 0.5)'
                        }
                    }
                }
            ],

        };
        var pieDom = document.getElementById('pie');
        var pieChart = echarts.init(pieDom);

        phyapi.findAll().then((res) => {
            this.physicalExamination = res.data
            let titles = this.physicalExamination.map(item => item.title);
            let prices = this.physicalExamination.map(item => item.price);
            console.log(titles, prices);

            pieOption.series[0].data = [
                { name: titles[0], value: prices[0] },
                { name: titles[1], value: prices[1] },
                { name: titles[2], value: prices[2] },
                { name: titles[3], value: prices[3] },
                { name: titles[4], value: prices[4] },
            ]
            pieChart.setOption(pieOption)

        })

        // 第四个图
        var lineOption = {
            title: {
                text: '近7日挂号预约人数统计',
                subtext: '折线图',
                left: 'center'
            },
            tooltip: {
                trigger: 'axis'
            },
            xAxis: {
                type: 'category',
                data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
            },
            yAxis: {
                type: 'value'
            },
            series: [
                {
                    data: [120, 200, 150, 80, 70, 110, 130],
                    type: 'line',
                    symbol: 'triangle',
                    symbolSize: 20,
                    lineStyle: {
                        color: '#5470C6',
                        width: 4,
                        type: 'dashed'
                    },
                    itemStyle: {
                        borderWidth: 3,
                        borderColor: '#EE6666',
                        color: 'yellow'
                    }
                }
            ]
        };


        var lineDom = document.getElementById('line');
        var lineChart = echarts.init(lineDom);
        // lineChart.setOption(lineOption);

        api.getAppointment().then(res => {

            console.log(res);
            console.log(res.data.weeks);
            console.log(res.data.counts);
            lineOption.xAxis.data = res.data.weeks.map(week => week.split(' ')[0].replace(/^.{5}/, ''));;
            lineOption.series[0].data = res.data.counts

            lineChart.setOption(lineOption);
        })

    }
}
</script>

<style scoped></style>
