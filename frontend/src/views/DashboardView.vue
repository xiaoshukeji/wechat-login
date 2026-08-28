<template>
  <main class="dashboard-page">
    <header class="dashboard-header">
      <div>
        <h1>登录成功</h1>
        <p>欢迎使用系统</p>
      </div>
      <el-button :icon="SwitchButton" @click="logout">退出登录</el-button>
    </header>

    <section class="dashboard-main">
      <div class="summary-panel">
        <Monitor class="summary-icon" />
        <div>
          <h2>当前账号</h2>
          <p>{{ user?.openid || '加载中' }}</p>
        </div>
      </div>

      <div class="info-grid">
        <div class="info-item">
          <span>登录会话</span>
          <strong>{{ user?.sessionId || '-' }}</strong>
        </div>
        <div class="info-item">
          <span>登录时间</span>
          <strong>{{ user?.loginTime || '-' }}</strong>
        </div>
        <div class="info-item">
          <span>认证方式</span>
          <strong>微信公众号扫码 + 验证码</strong>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Monitor, SwitchButton } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { fetchCurrentUser, type CurrentUser } from '@/api/user'
import { getErrorMessage } from '@/api/http'

const router = useRouter()
const user = ref<CurrentUser>()

onMounted(async () => {
  try {
    user.value = await fetchCurrentUser()
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
    logout()
  }
})

function logout() {
  localStorage.removeItem('jwt_token')
  router.push('/')
}
</script>
