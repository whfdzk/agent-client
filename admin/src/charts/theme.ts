import type { EChartsCoreOption } from 'echarts/core'
import { shortDay } from '@/utils/format'

export type ChartOption = EChartsCoreOption

/** 图表画在画布上，不认识 var(--xx) 这种写法，要先把颜色的真实值取出来 */
export const cssColor = (name: string) => getComputedStyle(document.documentElement).getPropertyValue(name).trim()

interface DayChart {
  days: string[]
  series: { name: string; type: 'line' | 'bar'; color: string; data: (number | null)[]; stack?: string }[]
  /** 竖轴和提示框里的数怎么写 */
  format: (value: number) => string
  max?: number
}

/** 按天的图都长一个样：横轴是日期，线条尽量淡，让数据自己突出来 */
export function dayChart({ days, series, format, max }: DayChart): ChartOption {
  const label = { color: cssColor('--ink-3'), fontSize: 12 }
  return {
    grid: { left: 2, right: 10, top: 12, bottom: 2, containLabel: true },
    textStyle: { fontFamily: cssColor('--font') },
    xAxis: {
      type: 'category',
      data: days.map(shortDay),
      axisLabel: label,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: cssColor('--line-strong') } },
    },
    yAxis: {
      type: 'value',
      max,
      splitNumber: 4,
      axisLabel: { ...label, formatter: format },
      splitLine: { lineStyle: { color: cssColor('--line-soft') } },
    },
    tooltip: {
      trigger: 'axis',
      confine: true, // 提示框不许跑出图的范围，不然会把页面撑出滚动条
      axisPointer: { lineStyle: { color: cssColor('--line-strong') } },
      backgroundColor: cssColor('--surface'),
      borderColor: cssColor('--line-strong'),
      borderWidth: 1,
      padding: [6, 10],
      textStyle: { color: cssColor('--ink'), fontSize: 13 },
      extraCssText: 'box-shadow: none; border-radius: 4px;',
      valueFormatter: (value: number | null) => (value == null ? '没有数据' : format(value)),
    },
    series: series.map((s) => ({
      ...s,
      itemStyle: { color: s.color, borderColor: cssColor('--surface'), borderWidth: s.stack ? 1 : 0 },
      lineStyle: { width: 2, color: s.color },
      symbolSize: 7,
      barMaxWidth: 22,
    })),
  }
}
