<!-- src/views/admin/Dashboard.vue (增强刷新功能版) -->
<template>
  <div v-loading="loading" element-loading-text="正在加载仪表盘数据...">
    <!-- 顶部统计卡片 -->
    <el-card>
        <!-- ==================== START: 核心修改 1 ==================== -->
        <template #header>
            <div class="card-header">
                <span>数据总览</span>
                <el-button 
                    type="primary" 
                    :icon="RefreshRight" 
                    @click="fetchDashboardData" 
                    link
                >
                    刷新数据
                </el-button>
            </div>
        </template>
        <!-- ==================== END: 核心修改 1 ==================== -->

        <el-row :gutter="20">
            <el-col :span="6" v-for="item in statusList" :key="item.title">
                <el-card shadow="hover">
                    <el-statistic :title="item.title" :value="item.value">
                        <template #prefix v-if="item.icon">
                        <el-icon><component :is="item.icon" /></el-icon>
                        </template>
                    </el-statistic>
                </el-card>
            </el-col>
        </el-row>
    </el-card>

    <!-- 中部图表区域 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card>
          <template #header>用户注册趋势 (近7日)</template>
          <div ref="userTrendChartRef" style="width: 100%; height: 300px;"></div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <template #header>API 调用分布</template>
          <div ref="apiDistributionChartRef" style="width: 100%; height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>
    
    <!-- API调用趋势图 -->
    <el-row :gutter="20" style="margin-top: 20px;">
        <el-col :span="24">
            <el-card>
                <template #header>API 调用趋势 (近7日)</template>
                <div ref="apiTrendChartRef" style="width: 100%; height: 300px;"></div>
            </el-card>
        </el-col>
    </el-row>

  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue';
import { getDashboardStatsApi, getUsersApi } from '@/api/admin';
import { User, Files, Collection, Cpu, RefreshRight } from '@element-plus/icons-vue';
import * as echarts from 'echarts/core';
import {
  TitleComponent, TooltipComponent, GridComponent, LegendComponent, DataZoomComponent,
} from 'echarts/components';
import { LineChart, BarChart } from 'echarts/charts';
import { CanvasRenderer } from 'echarts/renderers';
import { ElMessage } from 'element-plus';

echarts.use([
  TitleComponent, TooltipComponent, GridComponent, LegendComponent, DataZoomComponent,
  LineChart, BarChart, CanvasRenderer
]);

const loading = ref(true);
const statusList = ref([
  { title: '注册用户总数', value: 0, icon: User, key: 'totalUsers' },
  { title: '公共知识库文档数', value: 0, icon: Files, key: 'totalPublicDocuments' },
  { title: '个人知识库文档数', value: 0, icon: Collection, key: 'totalPersonalDocuments' },
  { title: 'CPU 使用率', value: '0.00%', icon: Cpu, key: 'cpuUsage' },
]);

// ECharts 实例和 Refs
const userTrendChartRef = ref(null);
const apiDistributionChartRef = ref(null);
const apiTrendChartRef = ref(null);
let userTrendChart = null;
let apiDistributionChart = null;
let apiTrendChart = null;


const calculateDailyRegistrations = (users) => {
  if (!Array.isArray(users)) return { labels: [], data: [] };
  const stats = {};
  const labels = [];
  const today = new Date();
  today.setHours(0, 0, 0, 0);

  for (let i = 6; i >= 0; i--) {
    const date = new Date(today);
    date.setDate(today.getDate() - i);
    const month = (date.getMonth() + 1).toString().padStart(2, '0');
    const day = date.getDate().toString().padStart(2, '0');
    const label = `${month}-${day}`;
    labels.push(label);
    stats[label] = 0;
  }

  users.forEach(user => {
    if (user.createdAt) {
      const regDate = new Date(user.createdAt);
      // ==================== START: 核心修正 ====================
      // 将注册日期也标准化到当天的 00:00:00
      regDate.setHours(0, 0, 0, 0); 
      // ==================== END: 核心修正 ====================

      const diffDays = (today - regDate) / (1000 * 60 * 60 * 24);

      if (diffDays >= 0 && diffDays < 7) {
        const month = (regDate.getMonth() + 1).toString().padStart(2, '0');
        const day = regDate.getDate().toString().padStart(2, '0');
        const label = `${month}-${day}`;
        if (stats[label] !== undefined) {
          stats[label]++;
        }
      }
    }
  });

  const data = labels.map(label => stats[label]);
  return { labels, data };
};


const fetchDashboardData = async () => {
  loading.value = true;
  try {
    const [statsData, allUsersResponse] = await Promise.all([
      getDashboardStatsApi(),
      getUsersApi({ page: 0, size: 99999, sort: 'createdAt,desc' }) 
    ]);
    
    const allUsers = allUsersResponse.content || [];

    // --- 更新卡片数据 ---
    const systemStatus = statsData.systemStatus || {};
    statusList.value.forEach(item => {
      if (item.key === 'totalUsers') {
          item.value = allUsers.length;
      } else if (systemStatus[item.key] !== undefined) {
        // ==================== START: 核心修正 ====================
        if (item.key === 'cpuUsage') {
          item.value = systemStatus[item.key].toFixed(2) + '%'; // 修正了拼写错误
        } else {
          item.value = systemStatus[item.key];
        }
        // ==================== END: 核心修正 ====================
      }
    });

    // --- 计算图表数据 ---
    const registrationData = calculateDailyRegistrations(allUsers);

    // --- 初始化或更新所有图表 ---
    nextTick(() => {
      initUserTrendChart(registrationData);
      initApiDistributionChart(statsData.apiCallsByFunction || {});
      initApiTrendChart(statsData.dailyApiCalls || { labels: [], data: [] });
    });

  } catch (error) {
    ElMessage.error('加载仪表盘数据失败，请检查控制台获取详细错误信息。');
    console.error("[Dashboard] CRITICAL ERROR in fetchDashboardData:", error);
  } finally {
    loading.value = false;
  }
};

// --- 图表初始化函数 (保持健壮性) ---
const initChart = (chartInstance, chartRef, option) => {
  if (chartRef.value) {
    let chart = chartInstance;
    if (!chart) {
      chart = echarts.init(chartRef.value);
    }
    chart.setOption(option, true);
    return chart;
  }
  return null;
};

const initUserTrendChart = (chartData) => {
  const option = {
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: chartData.labels, boundaryGap: false },
    yAxis: { type: 'value', name: '注册数' },
    series: [{ 
      name: '新增注册数', data: chartData.data, type: 'line', smooth: true,
      itemStyle: { color: '#67C23A' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(103, 194, 58, 0.5)' }, { offset: 1, color: 'rgba(103, 194, 58, 0)' }]) }
    }]
  };
  userTrendChart = initChart(userTrendChart, userTrendChartRef, option);
};

const initApiDistributionChart = (chartData) => {
  const categories = Object.keys(chartData);
  const values = Object.values(chartData);
  const option = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: categories, axisLabel: { interval: 0, rotate: 30 } },
    yAxis: { type: 'value', name: '调用次数' },
    series: [{ name: '调用次数', data: values, type: 'bar', barWidth: '60%', itemStyle: { color: '#5470c6' } }]
  };
  apiDistributionChart = initChart(apiDistributionChart, apiDistributionChartRef, option);
};

const initApiTrendChart = (chartData) => {
  const option = {
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: chartData.labels, boundaryGap: false },
    yAxis: { type: 'value', name: '调用次数' },
    series: [{
      name: 'API调用次数', data: chartData.data, type: 'line', smooth: true,
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(84, 112, 198, 0.5)' }, { offset: 1, color: 'rgba(84, 112, 198, 0)' }]) }
    }]
  };
  apiTrendChart = initChart(apiTrendChart, apiTrendChartRef, option);
};

// --- 生命周期钩子和事件监听 (保持不变) ---
const handleVisibilityChange = () => {
  if (document.visibilityState === 'visible') {
    fetchDashboardData();
  }
};

const resizeCharts = () => {
  userTrendChart?.resize();
  apiDistributionChart?.resize();
  apiTrendChart?.resize();
};

onMounted(() => {
  fetchDashboardData();
  window.addEventListener('resize', resizeCharts);
  document.addEventListener('visibilitychange', handleVisibilityChange);
});

onBeforeUnmount(() => {
  userTrendChart?.dispose();
  apiDistributionChart?.dispose();
  apiTrendChart?.dispose();
  window.removeEventListener('resize', resizeCharts);
  document.removeEventListener('visibilitychange', handleVisibilityChange);
});
</script>

<style scoped>
/* ==================== START: 核心修改 6 ==================== */
/* 为卡片标题和刷新按钮提供flex布局 */
.card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
}
/* ==================== END: 核心修改 6 ==================== */
</style>