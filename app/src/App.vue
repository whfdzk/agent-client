<script setup>
import { onLaunch } from '@dcloudio/uni-app'
import { startApp } from './store/app'
import { loadConfig } from './store/config'
import { session } from './store/session'

onLaunch(() => {
  loadConfig()
  if (session.token) startApp()
})
</script>

<style lang="scss">
@import './styles/base.scss';
</style>
