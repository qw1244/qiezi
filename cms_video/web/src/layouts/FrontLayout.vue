<template>
  <div class="front-shell" :class="{ theater: isPlay }">
    <header class="nav">
      <div class="front-wrap nav-inner">
        <router-link to="/" class="brand-logo-link" aria-label="茄子短剧">
          <BrandLogo class="sm" tone="dark" />
        </router-link>
        <nav class="links">
          <router-link to="/">发现</router-link>
          <router-link to="/fav">收藏</router-link>
          <router-link to="/history">足迹</router-link>
          <router-link to="/upload">投稿</router-link>
        </nav>
        <form class="nav-search" @submit.prevent="onSearch">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
            <circle cx="11" cy="11" r="7" />
            <path d="M20 20l-3.5-3.5" stroke-linecap="round" />
          </svg>
          <input v-model="navKeyword" type="search" placeholder="搜索合集名称" autocomplete="off" />
          <button type="submit">搜索</button>
        </form>
        <div class="actions">
          <template v-if="user.token">
            <router-link to="/profile" class="user">
              <img v-if="user.profile?.avatar" class="nav-avatar" :src="user.profile.avatar" alt="" />
              <span v-else class="nav-avatar letter">{{ navAvatarLetter }}</span>
              {{ user.profile?.nickname || '我的' }}
            </router-link>
            <button class="ghost" @click="onLogout">退出</button>
          </template>
          <template v-else>
            <router-link class="ghost" to="/login">登录</router-link>
            <router-link class="solid" to="/register">注册</router-link>
          </template>
        </div>
      </div>
    </header>
    <main :class="isPlay ? 'main theater-main' : 'front-wrap main'">
      <router-view />
    </main>
    <footer v-if="!isPlay" class="site-footer">
      <div class="front-wrap footer-inner">
        <div class="foot-col brand-col">
          <BrandLogo class="sm" tone="dark" />
          <p class="foot-slogan">茄子短剧——短剧新玩法，精彩不设限</p>
          <p class="foot-domain">qz53.com</p>
        </div>
        <div class="foot-col">
          <h4>热门分类</h4>
          <router-link to="/">AI短剧</router-link>
          <router-link to="/">真人视频</router-link>
          <router-link to="/">热播推荐</router-link>
        </div>
        <div class="foot-col">
          <h4>我的</h4>
          <router-link to="/fav">我的收藏</router-link>
          <router-link to="/history">观看足迹</router-link>
          <router-link to="/upload">投稿</router-link>
        </div>
        <div class="foot-col">
          <h4>账号</h4>
          <router-link to="/login">登录</router-link>
          <router-link to="/register">注册</router-link>
          <router-link to="/profile">个人中心</router-link>
        </div>
        <div class="foot-col">
          <h4>联系我们</h4>
          <a href="https://t.me/wc8887" target="_blank" rel="noopener">加入 Telegram 群</a>
        </div>
      </div>
      <div class="foot-bottom">© 2026 茄子短剧 版权所有 · All Rights Reserved</div>
    </footer>
    <div v-if="!isPlay" class="float-btns">
      <a class="float-btn tg-btn" href="https://t.me/wc8887" target="_blank" rel="noopener" title="加入 Telegram 群">
        <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor" aria-hidden="true"><path d="M11.944 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0a12 12 0 0 0-.056 0zm4.962 7.224c.1-.002.321.023.465.14a.506.506 0 0 1 .171.325c.016.093.036.306.02.472-.18 1.898-.962 6.502-1.36 8.627-.168.9-.499 1.201-.82 1.23-.696.065-1.225-.46-1.9-.902-1.056-.693-1.653-1.124-2.678-1.8-1.185-.78-.417-1.21.258-1.91.177-.184 3.247-2.977 3.307-3.23.007-.032.014-.15-.056-.212s-.174-.041-.249-.024c-.106.024-1.793 1.14-5.061 3.345-.48.33-.913.49-1.302.48-.428-.008-1.252-.241-1.865-.44-.752-.245-1.349-.374-1.297-.789.027-.216.325-.437.893-.663 3.498-1.524 5.83-2.529 6.998-3.014 3.332-1.386 4.025-1.627 4.476-1.635z" /></svg>
        <span>进群</span>
      </a>
      <router-link class="float-btn history-btn" to="/history" title="浏览记录">🕐<span>浏览记录</span></router-link>
      <button v-show="showTop" class="float-btn top-btn" type="button" title="返回顶部" @click="backToTop">↑<span>返回顶部</span></button>
    </div>

    <!-- 18+ 年龄确认弹窗：首次访问弹出，确认后记住，不再弹出 -->
    <Transition name="age-fade">
      <div v-if="showAgeGate" class="age-gate" role="dialog" aria-modal="true" aria-label="年龄确认">
        <div class="age-card">
          <div class="age-badge">18+</div>
          <div class="age-brand">
            <img class="age-logo" :src="eggplantMark" alt="茄子短剧" />
            <div class="age-brand-text">
              <div class="age-name">茄子短剧</div>
              <div class="age-domain">qz53.com</div>
            </div>
          </div>
          <p class="age-tip">进入茄子短剧前请确认你已年满 18 周岁。</p>
          <button type="button" class="age-confirm" @click="confirmAge">我已年满 18 周岁，进入网站</button>
          <button type="button" class="age-leave" @click="leaveSite">未满 18 周岁，离开</button>
          <p class="age-note">进入即表示您确认已年满 18 周岁，<br />并同意遵守当地法律法规。</p>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import BrandLogo from '@/components/BrandLogo.vue'
import eggplantMark from '@/assets/logo-eggplant.png'

const user = useUserStore()
const router = useRouter()
const route = useRoute()
const isPlay = computed(() => route.name === 'play')
const navKeyword = ref('')
const showTop = ref(false)
/* 18+ 年龄确认：首次访问弹出，确认后写入 localStorage，不再弹出 */
const AGE_KEY = 'qiezi_age_ok'
const showAgeGate = ref(false)
try {
  showAgeGate.value = localStorage.getItem(AGE_KEY) !== '1'
} catch {
  showAgeGate.value = true
}
function lockBodyScroll(lock: boolean) {
  try {
    document.body.style.overflow = lock ? 'hidden' : ''
  } catch { /* 忽略 */ }
}
function confirmAge() {
  try {
    localStorage.setItem(AGE_KEY, '1')
  } catch { /* 忽略 */ }
  showAgeGate.value = false
  lockBodyScroll(false)
}
function leaveSite() {
  window.location.href = 'https://www.baidu.com'
}
watch(showAgeGate, (v) => lockBodyScroll(v), { immediate: true })
function onScroll() {
  showTop.value = window.scrollY > 400
}
function backToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
function onSearch() {
  const q = navKeyword.value.trim()
  router.push({ name: 'home', query: q ? { keyword: q } : {} })
}
watch(
  () => route.query.keyword,
  (k) => { navKeyword.value = typeof k === 'string' ? k : '' },
  { immediate: true },
)
const navAvatarLetter = computed(() => {
  const name = user.profile?.nickname || user.profile?.username || '我'
  return String(name).trim().charAt(0).toUpperCase() || '我'
})

onMounted(() => {
  user.fetchProfile().catch(() => undefined)
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
})

function onLogout() {
  user.logout()
  router.push('/')
}
</script>

<style scoped lang="scss">
.nav {
  position: sticky;
  top: 0;
  z-index: 20;
  backdrop-filter: blur(14px);
  background: rgba(10, 10, 10, 0.92);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  transition: background 0.25s ease, border-color 0.25s ease;
}
.theater .nav {
  background: rgba(12, 12, 16, 0.9);
  border-bottom-color: rgba(255, 255, 255, 0.06);
}
.theater .user,
.theater .ghost {
  color: #f2efe8;
}
.theater .links a {
  color: rgba(242, 239, 232, 0.62);
}
.theater .links a.router-link-active {
  color: #fff;
}
.theater .solid {
  background: #fe2c55;
  color: #fff;
}
.nav-inner {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  min-height: 64px;
}
.brand-logo-link {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
}
.brand-logo {
  height: 38px;
  width: auto;
  max-width: 176px;
  display: block;
  object-fit: contain;
  background: transparent;
}
.links {
  display: flex;
  gap: 1rem;
  flex: 1;
  a {
    color: var(--muted);
    font-weight: 500;
  }
  a.router-link-active {
    color: var(--ink);
  }
}
.nav-search {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.25rem 0.25rem 0.25rem 0.8rem;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  width: min(260px, 34vw);
  color: var(--muted);
  flex: 0 0 auto;
  svg { flex: 0 0 auto; }
  input {
    flex: 1;
    min-width: 0;
    border: 0;
    outline: none;
    background: transparent;
    font: inherit;
    font-size: 0.88rem;
    color: var(--ink);
    padding: 0.3rem 0;
  }
  input::placeholder { color: #666; }
  button {
    border: 0;
    border-radius: 999px;
    padding: 0.42rem 0.8rem;
    background: linear-gradient(135deg, #f5c518, #f59e0b);
    color: #111;
    font-size: 0.85rem;
    font-weight: 600;
    cursor: pointer;
    flex: 0 0 auto;
  }
}
.actions {
  display: flex;
  gap: 0.6rem;
  align-items: center;
}
.user {
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
  font-weight: 600;
}
.nav-avatar {
  width: 28px;
  height: 28px;
  border-radius: 9px;
  object-fit: cover;
  flex-shrink: 0;
  &.letter {
    display: grid;
    place-items: center;
    font-size: 0.72rem;
    font-weight: 700;
    color: #fff;
    background: linear-gradient(145deg, #6e3b72, #2f6b57);
  }
}
.ghost, .solid {
  border: 0;
  border-radius: 999px;
  padding: 0.45rem 0.95rem;
  cursor: pointer;
}
.ghost {
  background: transparent;
  color: var(--ink);
}
.solid {
  background: #f5c518;
  color: #111;
}
.main {
  padding: 1.5rem 0 3rem;
}
.theater-main {
  padding: 0;
  width: 100%;
  max-width: none;
}
.front-shell.theater {
  background: #0b0b0f;
}
.site-footer {
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  background: #0a0a0a;
  padding: 2.2rem 0 0;
  margin-top: 1rem;
}
.footer-inner {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr 1fr 1fr;
  gap: 2rem;
  padding-bottom: 1.8rem;
}
.foot-col {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  h4 {
    margin: 0 0 0.3rem;
    color: #fff;
    font-size: 0.95rem;
    border-bottom: 2px solid #f5c518;
    padding-bottom: 0.4rem;
    display: inline-block;
    align-self: flex-start;
  }
  a {
    color: var(--muted);
    font-size: 0.88rem;
  }
  a:hover { color: #fff; }
}
.foot-slogan {
  margin: 0.8rem 0 0.3rem;
  color: var(--muted);
  font-size: 0.88rem;
}
.foot-domain {
  margin: 0;
  color: var(--muted);
  font-size: 0.88rem;
}
.foot-bottom {
  text-align: center;
  padding: 1rem 0;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  color: var(--muted);
  font-size: 0.82rem;
}
.float-btns {
  position: fixed;
  right: 1rem;
  bottom: 1.2rem;
  z-index: 30;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  align-items: flex-end;
}
.float-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.1rem;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 0;
  cursor: pointer;
  font-size: 1.1rem;
  color: #111;
  background: linear-gradient(135deg, #f59e0b, #f97316);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.4);
  span {
    font-size: 0.62rem;
    font-weight: 600;
  }
}
.tg-btn {
  background: linear-gradient(135deg, #2AABEE, #229ED9);
  color: #fff;
  text-decoration: none;
}
/* 18+ 年龄确认弹窗 */
.age-gate {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  background: rgba(0, 0, 0, 0.72);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}
.age-card {
  width: min(420px, 100%);
  background: #161616;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 18px;
  padding: 2rem 1.8rem 1.6rem;
  text-align: center;
  box-shadow: 0 30px 80px rgba(0, 0, 0, 0.6);
}
.age-badge {
  width: 72px;
  height: 72px;
  margin: 0 auto 1.1rem;
  display: grid;
  place-items: center;
  border: 2px solid #ff2c55;
  border-radius: 50%;
  color: #ff2c55;
  font-size: 1.5rem;
  font-weight: 800;
  letter-spacing: 0.02em;
}
.age-brand {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.7rem;
  margin-bottom: 1.1rem;
}
.age-logo {
  width: 52px;
  height: 52px;
  object-fit: contain;
  filter: drop-shadow(0 4px 10px rgba(110, 50, 220, 0.35));
}
.age-brand-text {
  text-align: left;
  line-height: 1.15;
}
.age-name {
  font-size: 1.5rem;
  font-weight: 800;
  letter-spacing: 0.04em;
  background: linear-gradient(135deg, #fbbf24, #f97316);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.age-domain {
  font-size: 1.05rem;
  font-weight: 700;
  color: #ff2c55;
  letter-spacing: 0.02em;
}
.age-tip {
  margin: 0 0 1.4rem;
  color: #ddd;
  font-size: 0.95rem;
}
.age-confirm,
.age-leave {
  display: block;
  width: 100%;
  border: 0;
  border-radius: 999px;
  padding: 0.85rem 1rem;
  font-size: 1rem;
  font-weight: 700;
  cursor: pointer;
}
.age-confirm {
  background: linear-gradient(135deg, #ff2c55, #f43f5e);
  color: #fff;
  margin-bottom: 0.8rem;
}
.age-confirm:hover {
  filter: brightness(1.08);
}
.age-leave {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.25);
  color: #ddd;
}
.age-leave:hover {
  border-color: rgba(255, 255, 255, 0.45);
  color: #fff;
}
.age-note {
  margin: 1.3rem 0 0;
  color: #999;
  font-size: 0.82rem;
  line-height: 1.6;
}
.age-fade-enter-active,
.age-fade-leave-active {
  transition: opacity 0.25s ease;
}
.age-fade-enter-from,
.age-fade-leave-to {
  opacity: 0;
}
@media (max-width: 720px) {
  .footer-inner { grid-template-columns: 1fr 1fr; gap: 1.4rem; }
  .brand-col { grid-column: 1 / -1; }
}
@media (max-width: 720px) {
  .nav-inner { gap: 0.75rem; flex-wrap: wrap; }
  .links { display: flex; order: 3; flex-basis: 100%; padding-bottom: 0.6rem; overflow-x: auto; }
  .nav-search { order: 4; flex-basis: 100%; width: 100%; }
}
</style>
