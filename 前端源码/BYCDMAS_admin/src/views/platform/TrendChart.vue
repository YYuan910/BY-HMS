<template>
  <div class="trend-chart" v-if="hasData">
    <div class="legend">
      <span><i class="dot blue"></i>预约量</span>
      <span><i class="dot red"></i>违约量</span>
    </div>
    <div class="chart-scroll">
      <div class="chart-bars">
        <div class="day-column" v-for="(item, index) in series" :key="item.statDate" :title="tooltip(item)">
          <div class="bar-group">
            <div class="bar blue" :style="{ height: barHeight(item.totalAppointments) }"></div>
            <div class="bar red" :style="{ height: barHeight(item.violationCount) }"></div>
          </div>
          <div class="day-label" v-if="index % labelStep === 0">{{ shortDate(item.statDate) }}</div>
        </div>
      </div>
    </div>
  </div>
  <el-empty v-else description="所选周期内暂无趋势数据" :image-size="70" />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  series: { type: Array, default: function () { return [] } }
})

const hasData = computed(function () {
  return props.series.some(function (item) {
    return (item.totalAppointments || 0) > 0 || (item.violationCount || 0) > 0
  })
})

const maxValue = computed(function () {
  let max = 1
  for (const item of props.series) {
    if ((item.totalAppointments || 0) > max) max = item.totalAppointments
    if ((item.violationCount || 0) > max) max = item.violationCount
  }
  return max
})

const labelStep = computed(function () {
  const size = props.series.length
  if (size <= 10) return 1
  if (size <= 30) return 3
  return 7
})

function barHeight(value) {
  const num = value || 0
  if (num <= 0) return '2px'
  return Math.max(4, Math.round((num / maxValue.value) * 130)) + 'px'
}

function shortDate(date) {
  return String(date || '').substring(5)
}

function tooltip(item) {
  return item.statDate + ' 预约 ' + (item.totalAppointments || 0) + ' 单，退号 ' +
    (item.cancelledCount || 0) + ' 单，违约 ' + (item.violationCount || 0) + ' 次'
}
</script>

<style scoped>
.legend { display: flex; gap: 12px; font-size: 12px; color: #6b7280; margin-bottom: 6px; }
.legend span { display: flex; align-items: center; gap: 4px; }
.dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.dot.blue { background: #3b82f6; }
.dot.red { background: #ef4444; }
.chart-scroll { overflow-x: auto; padding-bottom: 4px; }
.chart-bars { display: flex; align-items: flex-end; gap: 6px; min-height: 180px; padding: 8px 2px 0; }
.day-column { flex: 1; min-width: 18px; display: flex; flex-direction: column; align-items: center; gap: 6px; }
.bar-group { height: 140px; display: flex; align-items: flex-end; gap: 2px; }
.bar { width: 7px; border-radius: 3px 3px 0 0; transition: height .2s; }
.bar.blue { background: #3b82f6; }
.bar.red { background: #ef4444; }
.day-label {
  font-size: 11px; color: #9ca3af; white-space: nowrap;
  transform: rotate(-35deg); transform-origin: center;
}
</style>
