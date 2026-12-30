<script setup lang="ts">
import { reactive, ref } from 'vue'
import { adminApi } from '@/api/admin'
import type { AdminUser, Role } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ErrorNotice from '@/components/ErrorNotice.vue'
import ListPager from '@/components/ListPager.vue'
import PageFrame from '@/components/PageFrame.vue'
import PickOne from '@/components/PickOne.vue'
import SearchBox from '@/components/SearchBox.vue'
import ToneTag from '@/components/ToneTag.vue'
import { useAction } from '@/composables/useAction'
import { usePagedList } from '@/composables/usePagedList'
import { askConfirm } from '@/utils/confirm'
import { formatTime } from '@/utils/format'
import { ROLE_LABEL } from '@/utils/labels'
import UserDialog from './UserDialog.vue'

const ROLES: { value: Role | undefined; label: string }[] = [
  { value: 'agent', label: '客服' },
  { value: 'customer', label: '顾客' },
  { value: 'admin', label: '管理员' },
  { value: undefined, label: '全部' },
]
const filters = reactive<{ role?: Role }>({ role: 'agent' })
const { pager, keyword, list, total, loading, error, search, reload } = usePagedList(adminApi.users, filters)

const dialogOpened = ref(false)
const { busyKey, act } = useAction()

async function setStatus(user: AdminUser, status: number) {
  if (status === 0) {
    const sure = await askConfirm({
      title: `停用 ${user.nickname}？`,
      message:
        user.role === 'agent'
          ? '他会马上被退出登录。手上没结的工单不会自动转给别人，先看看有没有。'
          : '他会马上被退出登录，之后登不上来。以后可以再启用。',
      confirmText: '停用',
      danger: true,
    })
    if (!sure) return
  }
  if (await act(user.id, () => adminApi.setUserStatus(user.id, status), status ? '启用了' : '停用了')) {
    void reload({ silent: true })
  }
}
</script>

<template>
  <PageFrame>
    <template #tools>
      <PickOne v-model="filters.role" label="身份" :options="ROLES" />
      <SearchBox v-model="keyword" placeholder="搜称呼或登录名" @search="search" />
      <el-button type="primary" @click="dialogOpened = true">新建客服</el-button>
    </template>

    <ErrorNotice v-if="error" :message="error" @retry="reload()" />
    <div class="sheet">
      <el-table v-loading="loading" :data="list">
        <el-table-column label="编号" prop="id" width="90" />
        <el-table-column label="称呼" prop="nickname" min-width="140" show-overflow-tooltip />
        <el-table-column label="登录名" prop="username" min-width="160" show-overflow-tooltip />
        <el-table-column label="身份" min-width="100">
          <template #default="{ row }">{{ ROLE_LABEL[row.role as Role] }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <ToneTag :tone="row.status ? 'ok' : 'plain'">{{ row.status ? '正常' : '已停用' }}</ToneTag>
          </template>
        </el-table-column>
        <el-table-column label="建于" min-width="130">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="" width="90" align="right">
          <template #default="{ row }">
            <!-- 管理员不能停用：万一把唯一的管理员停了，就没人能再启用他 -->
            <template v-if="row.role !== 'admin'">
              <el-button v-if="row.status" link type="danger" :loading="busyKey === row.id" @click="setStatus(row as AdminUser, 0)">停用</el-button>
              <el-button v-else link type="primary" :loading="busyKey === row.id" @click="setStatus(row as AdminUser, 1)">启用</el-button>
            </template>
          </template>
        </el-table-column>
        <template #empty><EmptyHint title="没有这样的用户" /></template>
      </el-table>
      <ListPager v-model:page="pager.page" v-model:size="pager.size" :total="total" unit="个" />
    </div>

    <UserDialog v-model="dialogOpened" @saved="reload({ silent: true })" />
  </PageFrame>
</template>
