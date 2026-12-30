<script setup>
/** 小满写字用的便签：右下角折起来一点。回答、正在出的字、查到的订单都写在上面 */
</script>

<template>
  <div class="paper"><slot /></div>
</template>

<style lang="scss" scoped>
.paper {
  position: relative;
  padding: 13px 16px 15px;
  border: 1px solid $line;
  border-radius: 4px;
  background: $paper;
  // 切掉右下角，再用下面那个小三角补成折角
  clip-path: polygon(0 0, 100% 0, 100% calc(100% - 15px), calc(100% - 15px) 100%, 0 100%);

  &::after {
    content: '';
    position: absolute;
    right: -1px;
    bottom: -1px;
    width: 15px;
    height: 15px;
    background: #dcc9ae;
    clip-path: polygon(0 0, 100% 0, 0 100%);
  }
}
</style>
