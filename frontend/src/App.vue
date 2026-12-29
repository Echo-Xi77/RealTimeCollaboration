<script setup lang="ts">
import { RouterView } from 'vue-router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
</script>

<template>
  <!-- Element Plus 内置文案（分页、日期选择器、确认框按钮等）统一用中文 -->
  <el-config-provider :locale="zhCn">
    <RouterView />
  </el-config-provider>
</template>
