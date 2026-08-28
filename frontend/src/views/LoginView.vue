<template>
  <main class="login-page">
    <section class="login-panel">
      <div class="brand-strip">
        <div class="brand-mark">微</div>
        <div>
          <h1>微信公众号扫码登录</h1>
          <p>扫码关注后，在公众号内接收 4 位验证码。</p>
        </div>
      </div>

      <div class="login-grid">
        <section class="qr-section">
          <div class="qr-frame" :class="{ muted: status === 'EXPIRED' }">
            <el-skeleton v-if="loading" animated>
              <template #template>
                <el-skeleton-item variant="image" class="qr-skeleton" />
              </template>
            </el-skeleton>
            <img v-else-if="qrCodeUrl" :src="qrCodeUrl" alt="微信公众号登录二维码" />
            <div v-else class="qr-empty">二维码生成中</div>
          </div>

          <div class="status-line">
            <span class="status-dot" :class="status.toLowerCase()" />
            <span>{{ statusText }}</span>
          </div>

          <div class="qr-actions">
            <el-button :icon="Refresh" :loading="loading" @click="createSession">刷新二维码</el-button>
            <el-button v-if="mockEnabled" :icon="Connection" @click="simulateScan">模拟扫码</el-button>
          </div>
        </section>

        <section class="verify-section">
          <el-steps :active="activeStep" finish-status="success" align-center>
            <el-step title="生成二维码" />
            <el-step title="微信扫码" />
            <el-step title="验证码登录" />
          </el-steps>

          <el-alert
            v-if="status === 'SCANNED'"
            title="扫码成功，请输入公众号收到的 4 位验证码。"
            type="success"
            :closable="false"
            show-icon
          />
          <el-alert
            v-if="status === 'EXPIRED'"
            title="二维码或验证码已过期，请刷新二维码重新登录。"
            type="warning"
            :closable="false"
            show-icon
          />

          <el-form class="code-form" @submit.prevent="submitCode">
            <el-form-item label="验证码">
              <el-input
                ref="codeInputRef"
                v-model="code"
                inputmode="numeric"
                maxlength="4"
                size="large"
                placeholder="0000"
                :disabled="status !== 'SCANNED'"
                @input="normalizeCode"
                @keyup.enter="submitCode"
              />
            </el-form-item>
            <el-button
              type="success"
              size="large"
              :icon="Check"
              :loading="verifying"
              :disabled="status !== 'SCANNED' || code.length !== 4"
              @click="submitCode"
            >
              登录系统
            </el-button>
          </el-form>

          <div class="session-meta">
            <span>会话</span>
            <code>{{ shortSessionId || '等待创建' }}</code>
          </div>
        </section>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Check, Connection, Refresh } from '@element-plus/icons-vue'
import { ElMessage, type InputInstance } from 'element-plus'
import {
  createLogin,
  mockScan,
  queryLoginStatus,
  verifyLoginCode,
  type LoginCreateParams,
  type LoginStatus,
  type LoginStatusResponse
} from '@/api/login'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const router = useRouter()

// ---- integration params from URL query ----
const integrationParams: LoginCreateParams = {
  clientId: (route.query.clientId as string) || undefined,
  redirectUri: (route.query.redirectUri as string) || undefined,
  state: (route.query.state as string) || undefined
}
const sessionId = ref('')
const qrCodeUrl = ref('')
const status = ref<LoginStatus>('WAIT_SCAN')
const code = ref('')
const loading = ref(false)
const verifying = ref(false)
const codeInputRef = ref<InputInstance>()
const mockEnabled = import.meta.env.VITE_ENABLE_MOCK_SCAN === 'true'

let socket: WebSocket | null = null
let pollTimer: number | undefined
let reconnectTimer: number | undefined

const statusText = computed(() => {
  const textMap: Record<LoginStatus, string> = {
    WAIT_SCAN: '等待微信扫码',
    SCANNED: '已扫码，等待验证码',
    LOGIN_SUCCESS: '登录成功',
    EXPIRED: '已过期'
  }
  return textMap[status.value]
})

const activeStep = computed(() => {
  if (status.value === 'LOGIN_SUCCESS') return 3
  if (status.value === 'SCANNED') return 2
  return 1
})

const shortSessionId = computed(() => {
  if (!sessionId.value) return ''
  return `${sessionId.value.slice(0, 8)}...${sessionId.value.slice(-6)}`
})

onMounted(() => {
  createSession()
})

onBeforeUnmount(() => {
  closeRealtime()
})

async function createSession() {
  closeRealtime()
  loading.value = true
  code.value = ''
  status.value = 'WAIT_SCAN'
  try {
    const data = await createLogin(integrationParams)
    sessionId.value = data.sessionId
    qrCodeUrl.value = data.qrCodeUrl
    // store integration fields from response for later redirect
    if (data.redirectUri) integrationParams.redirectUri = data.redirectUri
    if (data.state) integrationParams.state = data.state
    openRealtime(data.sessionId)
    startPolling(data.sessionId)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

function openRealtime(id: string) {
  const base = import.meta.env.VITE_WS_BASE_URL || `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}`
  socket = new WebSocket(`${base}/ws/login?sessionId=${encodeURIComponent(id)}`)
  socket.onmessage = (event) => {
    const payload = JSON.parse(event.data) as LoginStatusResponse
    applyStatus(payload)
  }
  socket.onclose = () => {
    if (status.value !== 'LOGIN_SUCCESS' && status.value !== 'EXPIRED') {
      reconnectTimer = window.setTimeout(() => openRealtime(id), 2000)
    }
  }
}

function startPolling(id: string) {
  pollTimer = window.setInterval(async () => {
    try {
      const data = await queryLoginStatus(id)
      applyStatus(data)
    } catch {
      window.clearInterval(pollTimer)
    }
  }, 2500)
}

function closeRealtime() {
  if (socket) {
    socket.onclose = null
    socket.close()
    socket = null
  }
  window.clearInterval(pollTimer)
  window.clearTimeout(reconnectTimer)
}

async function applyStatus(payload: LoginStatusResponse) {
  if (!payload?.status) return
  status.value = payload.status
  if (payload.status === 'SCANNED') {
    await nextTick()
    codeInputRef.value?.focus()
  }
  if (payload.status === 'LOGIN_SUCCESS') {
    const token = payload.token || (sessionId.value ? (await queryLoginStatus(sessionId.value)).token : '')
    // update integration fields from push/poll response
    if (payload.redirectUri) integrationParams.redirectUri = payload.redirectUri
    if (payload.state) integrationParams.state = payload.state
    if (token) {
      localStorage.setItem('jwt_token', token)
      closeRealtime()
      await handleLoginRedirect(token)
    }
  }
  if (payload.status === 'EXPIRED') {
    closeRealtime()
  }
}

function normalizeCode(value: string) {
  code.value = value.replace(/\D/g, '').slice(0, 4)
}

async function submitCode() {
  if (status.value !== 'SCANNED' || code.value.length !== 4 || verifying.value) return
  verifying.value = true
  try {
    const data = await verifyLoginCode(sessionId.value, code.value)
    if (data.success) {
      localStorage.setItem('jwt_token', data.token)
      // update integration fields from verify response
      if (data.redirectUri) integrationParams.redirectUri = data.redirectUri
      if (data.state) integrationParams.state = data.state
      status.value = 'LOGIN_SUCCESS'
      closeRealtime()
      ElMessage.success('登录成功')
      await handleLoginRedirect(data.token)
    }
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    verifying.value = false
  }
}

/**
 * If redirectUri is present (whitelisted), redirect back to the calling app
 * with token and state. Otherwise go to the built-in dashboard.
 */
async function handleLoginRedirect(token: string) {
  const uri = integrationParams.redirectUri
  if (uri) {
    const sep = uri.includes('?') ? '&' : '?'
    const stateParam = integrationParams.state ? `&state=${encodeURIComponent(integrationParams.state)}` : ''
    window.location.href = `${uri}${sep}token=${encodeURIComponent(token)}${stateParam}`
    return
  }
  await router.push('/dashboard')
}

async function simulateScan() {
  if (!sessionId.value) return
  try {
    await mockScan(sessionId.value)
    ElMessage.success('已模拟扫码，验证码会打印在后端控制台')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  }
}
</script>
