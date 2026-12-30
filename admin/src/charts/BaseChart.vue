<script setup lang="ts">
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { connect, init, use, type EChartsType } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { ChartOption } from './theme'

// 只登记用到的部分，整个图表库都引进来要多下载一倍多
use([BarChart, LineChart, GridComponent, TooltipComponent, CanvasRenderer])

const props = defineProps<{
  option: ChartOption
  /** 给读屏软件念的 */
  label: string
  /** 同一组的几张图，鼠标指着其中一张，其他的一起显示同一天的数 */
  group?: string
}>()

const box = ref<HTMLDivElement>()
let chart: EChartsType | undefined
let resizer: ResizeObserver | undefined

onMounted(() => {
  chart = init(box.value!)
  chart.setOption(props.option)
  if (props.group) {
    chart.group = props.group
    connect(props.group)
  }
  // 图表不会自己跟着容器变宽，窗口一变就要叫它重新量一次
  resizer = new ResizeObserver(() => chart?.resize())
  resizer.observe(box.value!)
})

watch(() => props.option, (option) => chart?.setOption(option))

// 图表占着画布和事件监听，离开页面要手动释放，不然来回切几次内存就涨上去了
onBeforeUnmount(() => {
  resizer?.disconnect()
  chart?.dispose()
})
</script>

<template>
  <div ref="box" class="chart" role="img" :aria-label="label" />
</template>

<style scoped>
.chart {
  width: 100%;
  height: 210px;
}
</style>
