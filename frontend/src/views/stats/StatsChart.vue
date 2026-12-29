<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { init, use, type EChartsCoreOption, type EChartsType } from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([BarChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const props = defineProps<{ option: EChartsCoreOption }>()

// 图表文字用页面同一套字体和颜色
const themed = (option: EChartsCoreOption): EChartsCoreOption => ({
  backgroundColor: 'transparent',
  textStyle: {
    fontFamily: "'IBM Plex Mono', 'PingFang SC', 'Microsoft YaHei', sans-serif",
    color: '#b8b1a4',
  },
  ...option,
})
const host = ref<HTMLElement>()
let chart: EChartsType | undefined
let observer: ResizeObserver | undefined

onMounted(() => {
  const element = host.value!
  observer = new ResizeObserver(() => {
    if (!element.clientWidth) return
    if (chart) {
      chart.resize()
    } else {
      chart = init(element)
      chart.setOption(themed(props.option))
    }
  })
  observer.observe(element)
})

watch(() => props.option, (option) => chart?.setOption(themed(option), { notMerge: true }))
onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
})
</script>

<template>
  <div ref="host" class="stats-chart" aria-hidden="true" />
</template>

<style scoped>
.stats-chart { width: 100%; height: 260px; }
</style>
