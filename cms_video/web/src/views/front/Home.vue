<template>
  <section class="hero">
    <div class="stage">
      <div class="hero-row">
        <a class="hero-link" href="https://Y3X256.hj9919.com" target="_blank" rel="noopener" aria-label="皇家国际">
          <img class="hero-poster-half" :src="hjImg" alt="" />
        </a>
        <a class="hero-link" href="http://42.51.38.194:48806?Tesla=NTY1NzU1" target="_blank" rel="noopener" aria-label="欧亚国际">
          <img class="hero-poster-half" :src="ouImg" alt="" />
        </a>
      </div>
      <a class="hero-link" href="https://98yl950.cc" target="_blank" rel="noopener" aria-label="11大电子平台">
        <img class="hero-poster-wide" :src="dianImg" alt="" />
      </a>
    </div>
  </section>

  <section v-if="featured.length" class="carousel">
    <div class="car-main">
      <div class="car-bg" :style="coverStyle(featured[carIndex].cover)"></div>
      <div class="car-body">
        <div class="car-info">
          <span class="car-badge">🔥 热播</span>
          <h2>{{ featured[carIndex].title }}</h2>
          <p class="car-meta">{{ metaLine(featured[carIndex]) }}</p>
          <p class="car-intro">{{ featured[carIndex].intro || '暂无简介' }}</p>
          <div v-if="featured[carIndex].tags" class="car-tags">
            <span v-for="t in splitTags(featured[carIndex].tags).slice(0, 4)" :key="t" class="car-tag">{{ t }}</span>
          </div>
          <div class="car-actions">
            <router-link class="car-play" :to="`/series/${featured[carIndex].id}`">▶ 立即播放</router-link>
            <router-link class="car-detail" :to="`/series/${featured[carIndex].id}`">详情 ›</router-link>
          </div>
        </div>
        <router-link class="car-poster" :to="`/series/${featured[carIndex].id}`" :aria-label="featured[carIndex].title">
          <div class="car-poster-img" :style="coverStyle(featured[carIndex].cover)"></div>
        </router-link>
      </div>
    </div>
    <div class="car-dots">
      <button
        v-for="(item, i) in featured"
        :key="item.id"
        :class="{ active: i === carIndex }"
        @click="carIndex = i"
        :aria-label="item.title"
      ></button>
    </div>
  </section>

  <div class="notice">
    <span class="notice-tag">📣 公告</span>
    <div class="notice-marquee">
      <div class="notice-track">
        <span>茄子短剧永久地址：qz53.com&nbsp;&nbsp;·&nbsp;&nbsp;备用地址：qz53.top&nbsp;&nbsp;·&nbsp;&nbsp;qz53.xyz&nbsp;&nbsp;·&nbsp;&nbsp;收藏本站，永不迷路&nbsp;&nbsp;&nbsp;</span>
        <span>茄子短剧永久地址：qz53.com&nbsp;&nbsp;·&nbsp;&nbsp;备用地址：qz53.top&nbsp;&nbsp;·&nbsp;&nbsp;qz53.xyz&nbsp;&nbsp;·&nbsp;&nbsp;收藏本站，永不迷路&nbsp;&nbsp;&nbsp;</span>
      </div>
    </div>
  </div>

  <h1 class="site-h1">茄子短剧 · 海量 AI 原创短剧免费在线观看</h1>

  <section v-if="user.token && history.length" class="continue">
    <div class="cont-head">
      <h2>继续观看</h2>
      <router-link class="more" to="/history">全部足迹 →</router-link>
    </div>
    <div class="cont-row">
      <router-link
        v-for="item in history"
        :key="item.id"
        class="cont-card"
        :to="`/play/${item.lastVideoId}`"
      >
        <div class="cont-cover" :style="coverStyle(item.cover)">
          <span class="badge">第{{ item.lastEpNo || 1 }}集 · {{ item.lastProgress || 0 }}%</span>
        </div>
        <p class="cont-title">{{ item.title }}</p>
      </router-link>
    </div>
  </section>

  <section v-if="aiList.length" class="home-section">
    <div class="sec-head">
      <h2><span class="sec-icon">▶</span>AI短剧</h2>
      <button type="button" class="more" @click="pickCat('AI')">查看全部 →</button>
    </div>
    <div class="grid section-grid">
      <router-link v-for="item in aiList" :key="item.id" class="card" :to="`/series/${item.id}`">
        <div class="cover" :style="coverStyle(item.cover)">
          <span class="status-badge">更新中 · {{ item.epCount || 0 }}集</span>
        </div>
        <div class="meta">
          <h3>{{ item.title }}</h3>
          <p class="meta-line">{{ metaLine(item) }}</p>
          <p class="intro">{{ item.intro || '暂无简介' }}</p>
        </div>
      </router-link>
    </div>
    <div class="pager" v-if="aiTotalPages > 1">
      <button type="button" class="pg-btn" :disabled="aiPage <= 1" @click="goAiPage(aiPage - 1)">‹ 上一页</button>
      <template v-for="p in aiPageList" :key="p">
        <button
          v-if="p !== '…'"
          type="button"
          class="pg-num"
          :class="{ active: p === aiPage }"
          @click="goAiPage(p as number)"
        >{{ p }}</button>
        <span v-else class="pg-ellipsis">…</span>
      </template>
      <button type="button" class="pg-btn" :disabled="aiPage >= aiTotalPages" @click="goAiPage(aiPage + 1)">下一页 ›</button>
      <span class="pg-text">共 {{ aiTotalPages }} 页</span>
      <span class="pg-text">跳至</span>
      <input
        v-model.number="jumpAiPage"
        type="number"
        min="1"
        :max="aiTotalPages"
        class="pg-input"
        @keyup.enter="goAiJump"
      />
      <button type="button" class="pg-go" @click="goAiJump">确定</button>
      <span class="pg-text">页</span>
    </div>
  </section>

  <section v-if="realList.length" class="home-section">
    <div class="sec-head">
      <h2><span class="sec-icon">▶</span>真人视频</h2>
      <button type="button" class="more" @click="goReal">查看全部 →</button>
    </div>
    <div class="region-tabs">
      <button
        v-for="r in realRegions"
        :key="r"
        :class="{ active: r === realRegion }"
        @click="pickRealRegion(r)"
      >{{ r }}</button>
    </div>
    <div class="grid section-grid">
      <router-link v-for="item in realList" :key="item.id" class="card" :to="`/series/${item.id}`">
        <div class="cover" :style="coverStyle(item.cover)">
          <span class="status-badge">更新中 · {{ item.epCount || 0 }}集</span>
        </div>
        <div class="meta">
          <h3>{{ item.title }}</h3>
          <p class="meta-line">{{ metaLine(item) }}</p>
          <p class="intro">{{ item.intro || '暂无简介' }}</p>
        </div>
      </router-link>
    </div>
    <div class="pager" v-if="realTotalPages > 1">
      <button type="button" class="pg-btn" :disabled="realPage <= 1" @click="goRealPage(realPage - 1)">‹ 上一页</button>
      <template v-for="p in realPageList" :key="p">
        <button
          v-if="p !== '…'"
          type="button"
          class="pg-num"
          :class="{ active: p === realPage }"
          @click="goRealPage(p as number)"
        >{{ p }}</button>
        <span v-else class="pg-ellipsis">…</span>
      </template>
      <button type="button" class="pg-btn" :disabled="realPage >= realTotalPages" @click="goRealPage(realPage + 1)">下一页 ›</button>
      <span class="pg-text">共 {{ realTotalPages }} 页</span>
      <span class="pg-text">跳至</span>
      <input
        v-model.number="jumpRealPage"
        type="number"
        min="1"
        :max="realTotalPages"
        class="pg-input"
        @keyup.enter="goRealJump"
      />
      <button type="button" class="pg-go" @click="goRealJump">确定</button>
      <span class="pg-text">页</span>
    </div>
  </section>

  <section class="home-section all-section">
    <div class="sec-head">
      <h2><span class="sec-icon">▶</span>全部合集</h2>
    </div>
    <div class="cats">
      <button
        v-for="c in cats"
        :key="c"
        :class="{ active: c === category }"
        @click="pickCat(c)"
      >{{ c }}</button>
    </div>

    <div v-if="category === '真人'" class="region-tabs">
      <button
        v-for="r in realRegions"
        :key="r"
        :class="{ active: r === realRegion }"
        @click="pickRealRegion(r)"
      >{{ r }}</button>
    </div>

    <div class="sorts">
      <button
        v-for="s in sorts"
        :key="s.value"
        :class="{ active: sort === s.value }"
        @click="pickSort(s.value)"
      >{{ s.label }}</button>
      <span v-if="tag" class="tag-filter">#{{ tag }} <button class="tag-clear" @click="clearTag">✕</button></span>
    </div>

    <section class="grid">
      <router-link v-for="item in list" :key="item.id" class="card" :to="`/series/${item.id}`">
        <div class="cover" :style="coverStyle(item.cover)">
          <span class="status-badge">更新中 · {{ item.epCount || 0 }}集</span>
        </div>
        <div class="meta">
          <h3>{{ item.title }}</h3>
          <p class="meta-line">{{ metaLine(item) }}</p>
          <p class="intro">{{ item.intro || '暂无简介' }}</p>
          <div v-if="item.tags" class="tags">
            <span v-for="t in splitTags(item.tags)" :key="t" class="tag" @click.prevent.stop="pickTag(t)">{{ t }}</span>
          </div>
        </div>
      </router-link>
    </section>

    <div class="pager" v-if="totalPages > 1">
      <button type="button" class="pg-btn" :disabled="page <= 1" @click="goPage(page - 1)">‹ 上一页</button>
      <template v-for="p in pageList" :key="p">
        <button
          v-if="p !== '…'"
          type="button"
          class="pg-num"
          :class="{ active: p === page }"
          @click="goPage(p as number)"
        >{{ p }}</button>
        <span v-else class="pg-ellipsis">…</span>
      </template>
      <button type="button" class="pg-btn" :disabled="page >= totalPages" @click="goPage(page + 1)">下一页 ›</button>
      <span class="pg-text">共 {{ totalPages }} 页</span>
      <span class="pg-text">跳至</span>
      <input
        v-model.number="jumpPage"
        type="number"
        min="1"
        :max="totalPages"
        class="pg-input"
        @keyup.enter="goJump"
      />
      <button type="button" class="pg-go" @click="goJump">确定</button>
      <span class="pg-text">页</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '@/utils/http'
import { useUserStore } from '@/stores/user'
import hjImg from '@/assets/ad-banner-huangjia.gif'
import ouImg from '@/assets/ad-banner-ouya.gif'
import dianImg from '@/assets/ad-banner-11dian.png'

const user = useUserStore()
const route = useRoute()
const router = useRouter()
const keyword = ref('')
const category = ref('全部')
const cats = ['全部', 'AI', '真人']
const sort = ref('latest')
const sorts = [
  { value: 'latest', label: '最新更新' },
  { value: 'hot', label: '当前热播' },
  { value: 'likes', label: '点赞最多' },
]
const tag = ref('')
const list = ref<any[]>([])
const aiList = ref<any[]>([])
const realList = ref<any[]>([])
const history = ref<any[]>([])
const featured = ref<any[]>([])
const carIndex = ref(0)
let carTimer: any = null
const page = ref(1)
const size = 18
const total = ref(0)
const jumpPage = ref(1)
// 生成带省略号的页码列表，如 [1, 2, 3, '…', 61]
function buildPageList(n: number, cur: number): (number | string)[] {
  if (n <= 7) return Array.from({ length: n }, (_, i) => i + 1)
  const pages: (number | string)[] = [1]
  let start = Math.max(2, cur - 1)
  let end = Math.min(n - 1, cur + 1)
  if (cur <= 3) end = 4
  if (cur >= n - 2) start = n - 3
  if (start > 2) pages.push('…')
  for (let i = start; i <= end; i++) pages.push(i)
  if (end < n - 1) pages.push('…')
  pages.push(n)
  return pages
}
// 全部合集总页数
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))
const pageList = computed<(number | string)[]>(() => buildPageList(totalPages.value, page.value))
function goPage(p: number) {
  const target = Math.min(Math.max(1, p), totalPages.value)
  if (target === page.value) return
  page.value = target
  jumpPage.value = target
  load()
  scrollToAll()
}
function goJump() {
  const target = Math.floor(Number(jumpPage.value) || 0)
  if (!target) return
  goPage(target)
}
// 筛选/分类等地方直接改 page 时，跳页输入框跟着同步
watch(page, (v) => { jumpPage.value = v })
/* AI短剧 板块分页（与 全部合集 同款） */
const aiTotalPages = computed(() => Math.max(1, Math.ceil(aiTotal.value / aiSectionSize.value)))
const aiPageList = computed<(number | string)[]>(() => buildPageList(aiTotalPages.value, aiPage.value))
const jumpAiPage = ref(1)
function goAiPage(p: number) {
  const target = Math.min(Math.max(1, p), aiTotalPages.value)
  if (target === aiPage.value) return
  aiPage.value = target
  jumpAiPage.value = target
  loadAi()
}
function goAiJump() {
  const target = Math.floor(Number(jumpAiPage.value) || 0)
  if (!target) return
  goAiPage(target)
}
/* 真人视频 板块分页（与 全部合集 同款） */
const realTotalPages = computed(() => Math.max(1, Math.ceil(realTotal.value / sectionSize.value)))
const realPageList = computed<(number | string)[]>(() => buildPageList(realTotalPages.value, realPage.value))
const jumpRealPage = ref(1)
function goRealPage(p: number) {
  const target = Math.min(Math.max(1, p), realTotalPages.value)
  if (target === realPage.value) return
  realPage.value = target
  jumpRealPage.value = target
  loadReal()
}
function goRealJump() {
  const target = Math.floor(Number(jumpRealPage.value) || 0)
  if (!target) return
  goRealPage(target)
}
// 板块每页显示两排：电脑 6 列 = 12 个，平板 4 列 = 8 个，手机 2 列 = 4 个
const winWidth = ref(typeof window !== 'undefined' ? window.innerWidth : 1200)
const sectionSize = computed(() => {
  if (winWidth.value <= 720) return 4
  if (winWidth.value <= 980) return 8
  return 12
})
// AI短剧 板块每页显示四排：电脑 6 列 = 24 个，平板 4 列 = 16 个，手机 2 列 = 8 个
const aiSectionSize = computed(() => {
  if (winWidth.value <= 720) return 8
  if (winWidth.value <= 980) return 16
  return 24
})
const aiPage = ref(1)
const aiTotal = ref(0)
const realPage = ref(1)
const realTotal = ref(0)
const realRegions = ['全部', '日本', '国产', '欧美']
const realRegion = ref('全部')
// 板块页码被别处重置（如切换地区）时，跳页输入框跟着同步
watch(aiPage, (v) => { jumpAiPage.value = v })
watch(realPage, (v) => { jumpRealPage.value = v })

function coverStyle(cover: string) {
  if (cover) {
    return { backgroundImage: `url(${cover})` }
  }
  return {
    backgroundImage: 'linear-gradient(145deg, #6e3b72, #3f7a5c)',
  }
}

function pickCat(c: string) {
  category.value = c
  realRegion.value = '全部'
  page.value = 1
  load()
  scrollToAll()
}

function goReal() {
  category.value = '真人'
  page.value = 1
  load()
  scrollToAll()
}

function pickRealRegion(r: string) {
  realRegion.value = r
  realPage.value = 1
  loadReal()
  if (category.value === '真人') {
    page.value = 1
    load()
  }
}

function pickSort(v: string) {
  sort.value = v
  page.value = 1
  load()
}

function scrollToAll() {
  const el = document.querySelector('.all-section')
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function formatHeat(n: number) {
  n = n || 0
  if (n >= 10000) {
    return (n / 10000).toFixed(1).replace(/\.0$/, '') + 'w'
  }
  return String(n)
}

function firstTag(tags: string) {
  return (tags || '').split(',').map((t) => t.trim()).filter(Boolean)[0] || ''
}

function metaLine(item: any) {
  const parts = [`${item.category || ''}短剧`]
  if (item.region) parts.push(item.region)
  const tag = firstTag(item.tags)
  if (tag) parts.push(tag)
  parts.push(`${formatHeat(item.playCount)} 热度`)
  return parts.join(' · ')
}

function splitTags(tags: string) {
  return (tags || '').split(',').map((t) => t.trim()).filter(Boolean)
}

function pickTag(t: string) {
  tag.value = t
  page.value = 1
  load()
}

function clearTag() {
  tag.value = ''
  page.value = 1
  load()
}

async function load() {
  const res: any = await http.get('/series/list', {
    params: { keyword: keyword.value, category: category.value === '全部' ? undefined : category.value, region: category.value === '真人' && realRegion.value !== '全部' ? realRegion.value : undefined, tag: tag.value || undefined, sort: sort.value, page: page.value, size },
  })
  list.value = res.data.list || []
  total.value = res.data.total || 0
}

async function loadFeatured() {
  try {
    const res: any = await http.get('/series/list', { params: { sort: 'hot', page: 1, size: 4 } })
    featured.value = res.data.list || []
  } catch {
    featured.value = []
  }
}

async function loadAi() {
  try {
    const res: any = await http.get('/series/list', { params: { category: 'AI', sort: 'latest', page: aiPage.value, size: aiSectionSize.value } })
    aiList.value = res.data.list || []
    aiTotal.value = res.data.total || 0
  } catch {
    aiList.value = []
  }
}

async function loadReal() {
  try {
    const res: any = await http.get('/series/list', { params: { category: '真人', region: realRegion.value === '全部' ? undefined : realRegion.value, sort: 'latest', page: realPage.value, size: sectionSize.value } })
    realList.value = res.data.list || []
    realTotal.value = res.data.total || 0
  } catch {
    realList.value = []
  }
}

function onResize() {
  const w = window.innerWidth
  const oldSize = sectionSize.value
  winWidth.value = w
  if (sectionSize.value !== oldSize) {
    aiPage.value = 1
    realPage.value = 1
    loadAi()
    loadReal()
  }
}

async function loadHistory() {
  if (!user.token) return
  try {
    const res: any = await http.get('/interact/history', { params: { page: 1, size: 8 } })
    history.value = (res.data.list || []).filter((item: any) => item.lastVideoId)
  } catch {
    history.value = []
  }
}

function startCarousel() {
  stopCarousel()
  if (featured.value.length > 1) {
    carTimer = setInterval(() => {
      carIndex.value = (carIndex.value + 1) % featured.value.length
    }, 6000)
  }
}

function stopCarousel() {
  if (carTimer) {
    clearInterval(carTimer)
    carTimer = null
  }
}

watch(
  () => route.query.keyword,
  (k) => {
    keyword.value = typeof k === 'string' ? k : ''
    page.value = 1
    load()
  },
)

onMounted(() => {
  keyword.value = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  load()
  loadFeatured().then(startCarousel)
  loadAi()
  loadReal()
  loadHistory()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  stopCarousel()
  window.removeEventListener('resize', onResize)
})
</script>

<style scoped lang="scss">
.hero {
  padding: 0.8rem 0 1.6rem;
}
.stage {
  position: relative;
  display: grid;
  place-items: center;
  gap: 0.8rem;
}
.hero-link {
  display: block;
}
.hero-row {
  display: flex;
  gap: 0.8rem;
  width: 100%;
  .hero-link {
    flex: 1;
    min-width: 0;
  }
}
.hero-poster-half {
  width: 100%;
  display: block;
  border-radius: 18px;
  box-shadow: 0 24px 50px rgba(0, 0, 0, 0.45);
  aspect-ratio: 3 / 1;
  object-fit: cover;
  object-position: center;
  animation: adFlash 2.2s ease-in-out infinite;
}
@media (max-width: 720px) {
  .hero-row {
    flex-direction: column;
  }
}
.hero-poster {
  width: 100%;
  display: block;
  border-radius: 18px;
  box-shadow: 0 24px 50px rgba(0, 0, 0, 0.45);
  aspect-ratio: 33 / 10;
  object-fit: cover;
  object-position: center;
  animation: adFlash 2.2s ease-in-out infinite;
}
/* 细长横幅：按图片自身比例显示，不裁切 */
.hero-poster-wide {
  width: 100%;
  display: block;
  border-radius: 18px;
  box-shadow: 0 24px 50px rgba(0, 0, 0, 0.45);
  animation: adFlash 2.2s ease-in-out infinite;
}

@keyframes adFlash {
  0%, 100% {
    filter: brightness(1);
    box-shadow: 0 24px 50px rgba(0, 0, 0, 0.45), 0 0 0 rgba(255, 210, 31, 0);
  }
  50% {
    filter: brightness(1.18);
    box-shadow: 0 24px 50px rgba(0, 0, 0, 0.45), 0 0 36px rgba(255, 210, 31, 0.6);
  }
}

/* 轮播图 */
.carousel {
  position: relative;
  border-radius: 18px;
  overflow: hidden;
  margin-bottom: 1.2rem;
}
.car-main {
  position: relative;
  background: #171110;
  min-height: 300px;
}
.car-bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  filter: blur(28px) brightness(0.45);
  transform: scale(1.2);
}
.car-body {
  position: relative;
  display: flex;
  align-items: center;
  gap: 2.2rem;
  padding: 2rem 2.4rem 2.8rem;
}
.car-info {
  flex: 1;
  min-width: 0;
  color: #fff;
  .car-badge {
    display: inline-block;
    background: #22c55e;
    color: #fff;
    font-size: 0.75rem;
    font-weight: 700;
    border-radius: 6px;
    padding: 0.2rem 0.55rem;
    margin-bottom: 0.7rem;
  }
  h2 {
    margin: 0 0 0.5rem;
    font-size: 1.7rem;
    line-height: 1.3;
  }
  .car-meta {
    margin: 0 0 0.6rem;
    color: rgba(255, 255, 255, 0.65);
    font-size: 0.88rem;
  }
  .car-intro {
    margin: 0 0 0.8rem;
    color: rgba(255, 255, 255, 0.8);
    font-size: 0.92rem;
    line-height: 1.6;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .car-tags {
    display: flex;
    gap: 0.45rem;
    flex-wrap: wrap;
    margin-bottom: 1rem;
  }
  .car-tag {
    font-size: 0.78rem;
    color: rgba(255, 255, 255, 0.85);
    background: rgba(255, 255, 255, 0.12);
    border: 1px solid rgba(255, 255, 255, 0.14);
    border-radius: 999px;
    padding: 0.25rem 0.7rem;
  }
  .car-actions {
    display: flex;
    align-items: center;
    gap: 1rem;
  }
  .car-play {
    display: inline-block;
    border-radius: 999px;
    padding: 0.7rem 1.6rem;
    background: linear-gradient(135deg, #ff3d2e, #ff7a18);
    color: #fff;
    font-weight: 700;
    font-size: 0.95rem;
    box-shadow: 0 6px 20px rgba(255, 61, 46, 0.4);
  }
  .car-detail {
    color: rgba(255, 255, 255, 0.75);
    font-size: 0.9rem;
  }
}
.car-poster {
  flex: 0 0 180px;
  display: block;
}
.car-poster-img {
  aspect-ratio: 3 / 4;
  background-size: cover;
  background-position: center;
  border-radius: 12px;
  box-shadow: 0 14px 36px rgba(0, 0, 0, 0.55);
}
.car-dots {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  bottom: 0.9rem;
  display: flex;
  gap: 0.4rem;
  button {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    border: 0;
    padding: 0;
    background: rgba(255, 255, 255, 0.35);
    cursor: pointer;
    &.active {
      width: 22px;
      background: #ff3d2e;
    }
  }
}

/* 公告条 */
.notice {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  border-radius: 12px;
  background: linear-gradient(90deg, #e02424, #b91c1c);
  padding: 0.65rem 1rem;
  margin-bottom: 1.4rem;
  overflow: hidden;
}
.notice-tag {
  flex: 0 0 auto;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.28);
  color: #fff;
  font-size: 0.8rem;
  font-weight: 700;
  padding: 0.25rem 0.7rem;
}
.notice-marquee {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}
.notice-track {
  display: flex;
  width: max-content;
  animation: noticeScroll 22s linear infinite;
  span {
    color: #fff;
    font-size: 0.9rem;
    white-space: nowrap;
  }
}
@keyframes noticeScroll {
  from { transform: translateX(0); }
  to { transform: translateX(-50%); }
}

.site-h1 {
  margin: 0 0 1.4rem;
  font-size: 1.4rem;
  font-weight: 800;
  color: var(--ink);
}

.cats {
  display: flex;
  gap: 0.6rem;
  flex-wrap: wrap;
  margin-bottom: 1.4rem;
}
.cats button {
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 0.5rem 1.2rem;
  font: inherit;
  font-size: 0.92rem;
  cursor: pointer;
  transition: all 0.18s ease;
}
.cats button:hover {
  border-color: rgba(245, 197, 24, 0.5);
}
.cats button.active {
  background: linear-gradient(135deg, #f5c518, #f59e0b);
  border-color: transparent;
  color: #111;
  font-weight: 600;
}

.region-tabs {
  display: flex;
  gap: 0.6rem;
  flex-wrap: wrap;
  margin-bottom: 1.1rem;
}
.region-tabs button {
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 0.4rem 1rem;
  font: inherit;
  font-size: 0.88rem;
  cursor: pointer;
  transition: all 0.18s ease;
}
.region-tabs button:hover {
  border-color: rgba(245, 197, 24, 0.5);
}
.region-tabs button.active {
  background: linear-gradient(135deg, #f5c518, #f59e0b);
  border-color: transparent;
  color: #111;
  font-weight: 600;
}

.sorts {
  display: flex;
  gap: 0.6rem;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 1.4rem;
}
.sorts button {
  border: 0;
  background: transparent;
  color: var(--muted);
  font: inherit;
  font-size: 0.92rem;
  cursor: pointer;
  padding: 0.3rem 0.2rem;
}
.sorts button.active {
  color: var(--ink);
  font-weight: 700;
  border-bottom: 2px solid var(--accent);
}
.tag-filter {
  margin-left: auto;
  font-size: 0.88rem;
  color: var(--accent);
}
.tag-clear {
  border: 0;
  background: transparent;
  color: var(--accent);
  cursor: pointer;
  font: inherit;
}

.continue {
  margin-bottom: 1.8rem;
}
.cont-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 0.8rem;
  h2 {
    margin: 0;
    font-size: 1.15rem;
  }
  .more {
    color: var(--muted);
    font-size: 0.86rem;
  }
}
.cont-row {
  display: flex;
  gap: 0.9rem;
  overflow-x: auto;
  padding-bottom: 0.4rem;
  scroll-snap-type: x mandatory;
}
.cont-card {
  flex: 0 0 150px;
  scroll-snap-align: start;
  background: transparent;
  border: 0;
  border-radius: 12px;
  overflow: hidden;
}
.cont-cover {
  aspect-ratio: 3 / 4;
  background-size: cover;
  background-position: center;
  position: relative;
  border-radius: 12px;
  overflow: hidden;
}
.cont-title {
  margin: 0;
  padding: 0.55rem 0.15rem 0;
  font-size: 0.88rem;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.home-section {
  margin-bottom: 2rem;
}
.sec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.9rem;
  h2 {
    margin: 0;
    font-size: 1.55rem;
    display: flex;
    align-items: center;
    gap: 0.55rem;
    color: #f5c518;
  }
  .more {
    border: 0;
    background: linear-gradient(135deg, #ffd21f, #f5a623);
    color: #111;
    font-size: 0.92rem;
    font-weight: 700;
    border-radius: 999px;
    padding: 0.5rem 1.1rem;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    gap: 0.35rem;
    box-shadow: 0 2px 10px rgba(245, 197, 24, 0.35);
    white-space: nowrap;
  }
  .more::before {
    content: '▶';
    font-size: 0.72rem;
  }
  .more:hover {
    filter: brightness(1.08);
  }
}
.sec-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.9rem;
  height: 1.9rem;
  border-radius: 999px;
  background: linear-gradient(135deg, #ffd21f, #f5a623);
  color: #111;
  font-size: 0.85rem;
  box-shadow: 0 2px 10px rgba(245, 197, 24, 0.35);
  flex: 0 0 auto;
}
.section-grid {
  grid-template-columns: repeat(6, 1fr);
}
.grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 1.1rem;
}
.card {
  background: transparent;
  border: 0;
  border-radius: 12px;
  overflow: hidden;
}
.cover {
  aspect-ratio: 3 / 4;
  background-size: cover;
  background-position: center;
  position: relative;
  border-radius: 12px;
  overflow: hidden;
}
.status-badge {
  position: absolute;
  left: 10px;
  bottom: 10px;
  background: rgba(18,20,26,0.72);
  color: #fff;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 999px;
}
.meta-line {
  margin: 0 0 0.3rem;
  color: var(--muted);
  font-size: 0.82rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.badge {
  position: absolute;
  left: 10px;
  bottom: 10px;
  background: rgba(18,20,26,0.72);
  color: #fff;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 999px;
}
.meta {
  padding: 0.6rem 0.15rem 0;
  h3 {
    margin: 0 0 0.25rem;
    font-size: 1rem;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .intro {
    display: none;
  }
  .tags {
    display: flex;
    gap: 0.35rem;
    flex-wrap: wrap;
    margin-top: 0.55rem;
  }
  .tag {
    font-size: 0.78rem;
    color: #fff;
    background: rgba(255, 255, 255, 0.14);
    border-radius: 6px;
    padding: 0.2rem 0.55rem;
    cursor: pointer;
  }
  .tag:hover {
    background: rgba(255, 255, 255, 0.24);
  }
}
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 1.8rem;
}
.pg-btn,
.pg-num,
.pg-go {
  border: 1px solid #333;
  background: #1b1b1b;
  color: #ddd;
  border-radius: 8px;
  padding: 0.45rem 0.85rem;
  font-size: 0.9rem;
  line-height: 1.2;
  cursor: pointer;
}
.pg-btn:hover:not(:disabled),
.pg-num:hover,
.pg-go:hover {
  border-color: #666;
  color: #fff;
}
.pg-btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.pg-num.active {
  background: #ff4d2d;
  border-color: #ff4d2d;
  color: #fff;
}
.pg-ellipsis {
  color: #888;
  padding: 0 0.15rem;
}
.pg-text {
  color: #bbb;
  font-size: 0.9rem;
}
.pg-input {
  width: 58px;
  text-align: center;
  border: 1px solid #333;
  background: #1b1b1b;
  color: #fff;
  border-radius: 8px;
  padding: 0.45rem 0.3rem;
  font-size: 0.9rem;
  line-height: 1.2;
  outline: none;
}
.pg-input:focus {
  border-color: #ff4d2d;
}
.pg-input::-webkit-outer-spin-button,
.pg-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}
@media (max-width: 980px) {
  .hero {
    min-height: auto;
  }
  .grid { grid-template-columns: repeat(4, 1fr); }
  .section-grid { grid-template-columns: repeat(4, 1fr); }
  .car-body { gap: 1.4rem; padding: 1.6rem 1.6rem 2.4rem; }
  .car-poster { flex-basis: 140px; }
}
@media (max-width: 720px) {
  .grid { grid-template-columns: repeat(2, 1fr); }
  .section-grid { grid-template-columns: repeat(2, 1fr); }
  .meta .tags {
    display: none;
  }
  .meta .intro {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    white-space: normal;
    overflow: hidden;
    margin: 0;
    color: var(--muted);
    font-size: 0.86rem;
  }
  .car-main {
    min-height: 220px;
  }
  .car-body {
    padding: 1.2rem 1.2rem 2rem;
    gap: 1rem;
  }
  .car-info {
    h2 { font-size: 1.25rem; }
    .car-tags { display: none; }
  }
  .car-poster { flex-basis: 96px; }
  .car-dots { bottom: 0.7rem; }
  .site-h1 { font-size: 1.15rem; }
}
</style>
