import { ElNotification } from 'element-plus'
import { onBeforeUnmount, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { endSession } from '@/api/http'
import type { Ticket } from '@/api/types'
import { closeLive, onLive, openLive } from '@/live/client'
import { useDeskStore } from '@/stores/desk'
import { useSessionStore } from '@/stores/session'
import { useSoundStore } from '@/stores/sound'
import { flashTitle, setWaitingCount } from '@/utils/attention'
import { usePolling } from './usePolling'

/** 连上长连接，来了新工单、新消息就提醒。整个后台只在外框里用一次，所以翻到哪个页面都收得到 */
export function useDeskAlerts() {
  const router = useRouter()
  const session = useSessionStore()
  const desk = useDeskStore()
  const sound = useSoundStore()

  function alertNewTicket(ticket: Ticket) {
    const urgent = ticket.risk === 'high'
    sound.ding(urgent)
    flashTitle(urgent ? '【高风险工单】' : '【新工单】')
    // 人就在工作台时，左栏会直接多出一张，不用再弹一个框挡着
    if (router.currentRoute.value.path === '/desk') return
    const notice = ElNotification({
      title: urgent ? '来了高风险工单' : '来了新工单',
      message: `${ticket.customerName}：${ticket.title}`,
      customClass: `ticket-notice ${urgent ? 'is-high' : ''}`,
      duration: urgent ? 0 : 8000, // 高风险的不自动消失
      onClick: () => {
        notice.close()
        void router.push({ path: '/desk', query: { ticket: ticket.id } })
      },
    })
  }

  let stops: (() => void)[] = []

  onMounted(() => {
    stops = [
      onLive('ready', desk.refreshSoon),
      onLive('conv', desk.refreshSoon),
      onLive('ticket', ({ ticket, action }) => {
        desk.refreshSoon()
        if (action === 'new') alertNewTicket(ticket)
      }),
      onLive('msg', ({ m }) => {
        if (!desk.receive(m)) return
        sound.ding()
        flashTitle('【顾客说话了】')
      }),
      onLive('auth-fail', ({ msg }) => endSession(msg || '登录过期了，请重新登录')),
      onLive('kicked', ({ msg }) => endSession(msg || '这个账号被停用了')),
    ]
    openLive(session.token)
  })

  // 长连接偶尔会漏，每 20 秒再主动对一遍账
  usePolling(desk.refresh, 20_000)

  const stopWatch = watch(() => desk.waiting.length, setWaitingCount, { immediate: true })

  onBeforeUnmount(() => {
    stops.forEach((stop) => stop())
    stopWatch()
    closeLive()
    desk.reset()
    setWaitingCount(0)
  })
}
