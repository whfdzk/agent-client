<script setup lang="ts">
import { adminApi } from '@/api/admin'
import type { DocForm } from '@/api/types'
import { useRequest } from '@/composables/useRequest'
import { DOC_CATEGORIES } from '@/utils/labels'

// 文章的几个输入框。写新的、改旧的、审核草稿都用它
defineProps<{ disabled?: boolean }>()
const form = defineModel<DocForm>({ required: true })

const { data: products, run } = useRequest(adminApi.products)
void run()
</script>

<template>
  <el-form label-position="top" :disabled="disabled">
    <el-form-item label="标题">
      <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="顾客会怎么问，就怎么写" />
    </el-form-item>
    <div class="two">
      <el-form-item label="分类">
        <el-select v-model="form.category">
          <el-option v-for="c in DOC_CATEGORIES" :key="c" :label="c" :value="c" />
        </el-select>
      </el-form-item>
      <el-form-item label="讲的是哪个商品">
        <el-select v-model="form.productId" clearable :value-on-clear="null" placeholder="通用，不分商品">
          <el-option v-for="p in products" :key="p.id" :label="`${p.name} ${p.model}`" :value="p.id" />
        </el-select>
      </el-form-item>
    </div>
    <el-form-item label="正文">
      <el-input
        v-model="form.content"
        type="textarea"
        :autosize="{ minRows: 14, maxRows: 30 }"
        maxlength="8000"
        show-word-limit
        resize="none"
        placeholder="## 什么情况能退&#10;一件事写一个小节，小节标题前面加两个井号和一个空格。&#10;&#10;## 什么情况不能退&#10;AI 是一小节一小节去搜的，所以每个小节单独拿出来也要看得懂。"
      />
    </el-form-item>
  </el-form>
</template>

<style scoped lang="scss">
.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.el-form-item {
  margin-bottom: 14px;
}
</style>
