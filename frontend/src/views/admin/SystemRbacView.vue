<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTabs, ElTabPane, ElTable, ElTableColumn } from 'element-plus'
import { adminApi } from '@/api/admin'

const users = ref<any[]>([])
const roles = ref<any[]>([])
const logs = ref<any[]>([])

onMounted(async () => {
  const [u, r, l] = await Promise.all([adminApi.sysUsers(), adminApi.sysRoles(), adminApi.sysLogs()])
  if (u.code === 200) users.value = u.data
  if (r.code === 200) roles.value = r.data
  if (l.code === 200) logs.value = l.data
})
</script>

<template>
  <ElCard>
    <ElTabs>
      <ElTabPane label="管理员账号">
        <ElTable :data="users" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="userName" label="账号" width="140" />
          <ElTableColumn prop="nickName" label="昵称" width="140" />
          <ElTableColumn prop="loginIp" label="最后登录 IP" width="140" />
          <ElTableColumn prop="loginTime" label="最后登录时间" />
        </ElTable>
      </ElTabPane>
      <ElTabPane label="角色列表">
        <ElTable :data="roles" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="roleName" label="角色名" width="140" />
          <ElTableColumn prop="roleKey" label="标识" width="140" />
          <ElTableColumn prop="remark" label="备注" />
        </ElTable>
      </ElTabPane>
      <ElTabPane label="操作审计日志">
        <ElTable :data="logs" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="title" label="操作" width="140" />
          <ElTableColumn prop="businessType" label="类型" width="100" />
          <ElTableColumn prop="operName" label="操作人" width="110" />
          <ElTableColumn prop="operUrl" label="路径" />
          <ElTableColumn prop="operTime" label="时间" width="170" />
        </ElTable>
      </ElTabPane>
    </ElTabs>
  </ElCard>
</template>
