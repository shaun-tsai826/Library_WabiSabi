<!--
  首頁 /：查詢書籍（DESIGN.md 5.1）。
  一個輸入框，用「ISBN／書名／作者」三個按鈕選擇查詢方式（v1.7.0）。
  - ISBN：直接查詳細資料
  - 書名、作者：先列出候選書，點選一本後再用它的 ISBN 查詳細資料，可「← 回到搜尋結果」
  狀態：初始（虛線空狀態框）、候選書清單、查詢成功（結果卡片）、查詢錯誤（紅色錯誤框）。
-->
<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseButton from '@/components/BaseButton.vue'
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'
import BookCandidateList from '@/components/BookCandidateList.vue'
import ViewToggle from '@/components/ViewToggle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'
import { validateIsbn } from '@/validators'

const router = useRouter()

// ===== 三種查詢方式各自的文字（DESIGN.md 5.1-a、5.1-d） =====
// 把「會因為查詢方式而不同的東西」集中放在一個物件，template 只要寫 currentMode.placeholder 就好
const MODES = {
  isbn: {
    label: 'ISBN 查詢',
    placeholder: '請輸入 13 位數 ISBN 碼...',
    inputmode: 'numeric', // 手機跳出數字鍵盤
    emptyText: '請在上方輸入 ISBN 碼並點擊「查詢」以檢視書籍詳細資訊',
  },
  title: {
    label: '書名查詢',
    placeholder: '請輸入書名關鍵字...',
    inputmode: undefined,
    emptyText: '請在上方輸入書名並點擊「查詢」以搜尋書籍',
    requiredMessage: MESSAGES.TITLE_REQUIRED,
  },
  author: {
    label: '作者查詢',
    placeholder: '請輸入作者姓名...',
    inputmode: undefined,
    emptyText: '請在上方輸入作者並點擊「查詢」以搜尋書籍',
    requiredMessage: MESSAGES.AUTHOR_REQUIRED,
  },
}

// 給 ViewToggle 的三個按鈕
const MODE_OPTIONS = [
  { value: 'isbn', label: 'ISBN' },
  { value: 'title', label: '書名' },
  { value: 'author', label: '作者' },
]

// ===== 畫面狀態（ref：值一改，畫面就自動更新） =====
const mode = ref('isbn') // 查詢方式：'isbn'、'title'、'author'（預設 ISBN）
const keyword = ref('') // 輸入框的內容（保留使用者輸入的原樣）
const book = ref(null) // 查到的書（詳細資料）；null = 沒有結果
const candidates = ref(null) // 書名／作者搜尋的候選書；null = 還沒搜尋
const detailOpen = ref(false) // 是否正在看某一本候選書的詳細資料（決定要不要顯示「← 回到搜尋結果」）
const errorMessage = ref('') // 錯誤訊息；'' = 沒有錯誤
const searching = ref(false) // 是否正在查詢（按鈕顯示「查詢中...」）
const adding = ref(false) // 是否正在加入收藏（避免連按）
const keywordField = ref(null) // 輸入框元件，清除或切換方式後用來把游標移回去

const currentMode = computed(() => MODES[mode.value])

// 什麼都沒有的時候，「清除」沒有東西可清，先停用
const nothingToClear = computed(
  () => !keyword.value && !book.value && !candidates.value && !errorMessage.value,
)

/** 清掉輸入框以外的所有結果 */
function resetResults() {
  book.value = null
  candidates.value = null
  detailOpen.value = false
  errorMessage.value = ''
}

// 切換查詢方式：清空輸入與結果，游標移到輸入框（BDD v1.7.0「切換查詢方式會清空輸入與結果」）
watch(mode, async () => {
  keyword.value = ''
  resetResults()
  await nextTick() // 等畫面更新完（placeholder 換好）再把游標移過去
  keywordField.value.focus()
})

/** 按下「查詢」：依照目前的查詢方式分兩條路 */
function search() {
  resetResults()
  if (mode.value === 'isbn') {
    searchByIsbn()
  } else {
    searchByKeyword()
  }
}

/** ISBN 查詢（原本的流程） */
async function searchByIsbn() {
  const isbn = keyword.value.trim()

  // 前端先驗證：空白、格式錯誤都不呼叫 API（設計決策 10）
  const invalid = validateIsbn(isbn)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  await loadBook(isbn)
}

/** 書名／作者搜尋：列出候選書（GET /api/books/search?by=title|author&q=…） */
async function searchByKeyword() {
  const q = keyword.value.trim()
  if (!q) {
    errorMessage.value = currentMode.value.requiredMessage // 空白時前端直接提示，不呼叫 API
    return
  }

  searching.value = true
  // encodeURIComponent：中文、空白、& 這些字元要先編碼，才能放進網址
  const result = await api.get(`/api/books/search?by=${mode.value}&q=${encodeURIComponent(q)}`)
  searching.value = false

  if (result.ok) {
    candidates.value = result.data
  } else {
    // 404 找不到符合書名（作者）的書籍、503 查詢失敗…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 用 ISBN 查詳細資料（ISBN 查詢、點選候選書共用） */
async function loadBook(isbn) {
  searching.value = true
  const result = await api.get(`/api/books/${encodeURIComponent(isbn)}`)
  searching.value = false

  if (result.ok) {
    book.value = result.data
  } else {
    // 404 找不到此書籍、503 查詢失敗，請稍後再試…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 點選一本候選書：用它的 ISBN 走原本的查詢流程（候選書清單留著，回去時不用重查） */
async function openCandidate(candidate) {
  detailOpen.value = true
  errorMessage.value = ''
  window.scrollTo({ top: 0 }) // 清單可能很長，回到頁面上方看詳細資料
  await loadBook(candidate.isbn)
}

/** 按下「← 回到搜尋結果」：用記憶體裡的候選書，不重新呼叫 API */
function backToCandidates() {
  book.value = null
  errorMessage.value = ''
  detailOpen.value = false
}

/** 按下「清除」：清空輸入框與所有結果，回到初始狀態，游標移回輸入框方便輸入下一本 */
function clearSearch() {
  keyword.value = ''
  resetResults()
  keywordField.value.focus()
}

/** 按下「+ 加入收藏」 */
async function addFavorite() {
  // 未登入：提示並導向登入/註冊頁
  if (!auth.user) {
    goLogin()
    return
  }

  adding.value = true
  const result = await api.post('/api/favorites/add', { isbn: book.value.isbn })
  adding.value = false

  if (result.ok) {
    showToast(result.data.message) // 已成功加入收藏
  } else if (result.status === 409) {
    showToast(result.data.message, 'warning') // 此書籍已在收藏清單中，請勿重複收藏
  } else if (result.status === 401) {
    // 畫面以為有登入，但 Session 已經失效：當作未登入處理
    setLoggedOut()
    goLogin()
  } else {
    showToast(result.data.message, 'error')
  }
}

function goLogin() {
  showToast(MESSAGES.FAVORITE_LOGIN_REQUIRED, 'warning')
  router.push('/login')
}

/** 欄位沒有資料時顯示「—」 */
function orDash(value) {
  return value ? value : '—'
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="首頁 — 書籍查詢" />

    <!-- 查詢方式：ISBN／書名／作者（DESIGN.md 4.17）；查詢中停用，避免切換後舊的結果才回來 -->
    <ViewToggle
      v-model="mode"
      :options="MODE_OPTIONS"
      aria-label="選擇查詢方式"
      :disabled="searching"
      class="modes"
    />

    <!-- form + @submit.prevent：按 Enter 也能查詢，而且不會重新整理網頁 -->
    <form class="search" @submit.prevent="search">
      <BaseInput
        ref="keywordField"
        v-model="keyword"
        class="search__input"
        :label="currentMode.label"
        :placeholder="currentMode.placeholder"
        :inputmode="currentMode.inputmode"
      />
      <div class="search__actions">
        <BaseButton type="submit" class="search__button" spaced :disabled="searching">
          {{ searching ? '查詢中...' : '查詢' }}
        </BaseButton>
        <!-- 查詢中停用，避免清除後舊的查詢結果才回來 -->
        <BaseButton
          variant="secondary"
          class="search__button"
          spaced
          :disabled="searching || nothingToClear"
          @click="clearSearch"
        >
          清除
        </BaseButton>
      </div>
    </form>

    <!-- 從候選書點進來的：可以回到原本的清單（DESIGN.md 4.18） -->
    <button v-if="candidates && detailOpen && !searching" type="button" class="back" @click="backToCandidates">
      ← 回到搜尋結果
    </button>

    <!-- 狀態 (c)：查詢錯誤 -->
    <ErrorBox v-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- 狀態 (b)：查詢成功 -->
    <BaseCard v-else-if="book">
      <!-- 左封面、右資訊（手機版改成上下排列，見下方 CSS） -->
      <div class="result">
        <BookCover
          :isbn="book.isbn"
          :title="book.title"
          :cover-url="book.coverUrl"
          size="lg"
          class="result__cover"
        />
        <div class="result__info">
          <p class="result__caption"><strong>查詢結果</strong> (Search Result)</p>
          <h2 class="result__title">書名：{{ book.title }}</h2>
          <p class="result__line">作者：{{ orDash(book.author) }}</p>
          <p class="result__line">出版日期：{{ orDash(book.publishDate) }}</p>
          <p class="result__line">出版社：{{ orDash(book.publisher) }}</p>
          <p class="result__line">頁數：{{ book.pageCount ? `${book.pageCount} 頁` : '—' }}</p>
          <p class="result__isbn">ISBN：{{ book.isbn }}</p>
          <BaseButton variant="secondary" class="result__add" :disabled="adding" @click="addFavorite">
            + 加入收藏
          </BaseButton>
        </div>
      </div>
    </BaseCard>

    <!-- 狀態 (d)：書名／作者搜尋的候選書清單 -->
    <BookCandidateList v-else-if="candidates && !detailOpen" :books="candidates" @select="openCandidate" />

    <!-- 狀態 (a)：初始（查詢中、或正在載入候選書的詳細資料時不顯示） -->
    <EmptyBox v-else-if="!searching && !detailOpen">
      {{ currentMode.emptyText }}
    </EmptyBox>
  </div>
</template>

<style scoped>
/* ===== 查詢方式切換：在輸入框上方、靠左（DESIGN.md 4.17） ===== */
.modes {
  margin-bottom: 20px;
}

/* ===== 「← 回到搜尋結果」：文字按鈕 ===== */
.back {
  min-height: var(--tap-min);
  margin-bottom: 12px;
  padding: 0 4px;
  background: none;
  border: none;
  color: var(--color-text-muted);
  font: inherit;
  cursor: pointer;
}

.back:hover {
  color: var(--color-text);
  text-decoration: underline;
}

/* ===== 查詢列：輸入框約 65%＋「查詢」「清除」兩個按鈕約 35%，同一列 ===== */
.search {
  display: flex;
  align-items: flex-end; /* 按鈕對齊輸入框底部（輸入框上方有標籤） */
  gap: 32px;
  margin-bottom: 48px;
}

.search__input {
  flex: 13;
}

.search__actions {
  flex: 7;
  display: flex;
  gap: 12px;
}

.search__button {
  flex: 1;
  padding: 0 12px; /* 兩個按鈕並排，左右內距縮小，避免文字被擠到換行 */
}

/* ===== 結果卡片：左封面（120×180）、右資訊（DESIGN.md 5.1-b、4.10） ===== */
.result {
  display: flex;
  align-items: flex-start;
  gap: 32px;
}

.result__info {
  flex: 1;
  min-width: 0; /* 讓長書名可以換行 */
}

.result__caption {
  margin: 0 0 24px;
  color: var(--color-text-muted);
}

.result__title {
  margin: 0 0 20px;
  font-size: 1.3em;
  font-weight: 700;
}

.result__line {
  margin: 0 0 16px;
}

.result__isbn {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.9em;
}

/* 「+ 加入收藏」：靠左、約卡片寬 35%；與 ISBN 行至少隔 16px（DESIGN.md 5.1-b）
   按鈕現在放在封面右側的資訊欄裡，資訊欄比整張卡片窄，所以用 40% 換算回來約等於卡片寬的 35% */
.result__add {
  width: 40%;
  margin-top: 24px;
}

/* 平板：按鈕約卡片寬 50% */
@media (max-width: 1023px) {
  .search {
    gap: 24px;
  }

  /* 平板：約卡片寬 50%（資訊欄較窄，換算成 65%） */
  .result__add {
    width: 65%;
  }
}

/* 手機：輸入框與按鈕上下排列、各自滿寬；加入收藏按鈕滿寬 */
@media (max-width: 767px) {
  .search {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
    margin-bottom: 32px;
  }

  /* 封面置中放在上方，資訊在下方 */
  .result {
    flex-direction: column;
    align-items: stretch;
    gap: 24px;
  }

  .result__cover {
    align-self: center;
  }

  .result__add {
    width: 100%;
  }
}
</style>
