<!--
  候選書清單（DESIGN.md 4.18，v1.7.0）：書名或作者搜尋的結果。
  每本一列：左封面縮圖、右書名／作者／出版社 · 年份；整列是一個按鈕，點了就通知父元件。
  用法：<BookCandidateList :books="candidates" @select="openBook" />
-->
<script setup>
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'

defineProps({
  books: { type: Array, required: true },
})

// emit：子元件「通知」父元件發生了什麼事，這裡是「使用者選了哪一本」
const emit = defineEmits(['select'])

/** 出版社 · 年份；沒有資料的部分省略（DESIGN.md 4.18：不顯示「—」） */
function metaLine(book) {
  const year = (book.publishDate || '').match(/\d{4}/) // "2021-11-05"、"July 2008" 都取出 4 位數年份
  return [book.publisher, year ? year[0] : ''].filter((part) => part).join(' · ')
}
</script>

<template>
  <BaseCard>
    <div class="head">
      <p class="head__caption"><strong>搜尋結果</strong> (Search Results)</p>
      <p class="head__count">找到 {{ books.length }} 本</p>
    </div>

    <ul class="list">
      <li v-for="book in books" :key="book.isbn">
        <!-- 用 <button>：滑鼠點、鍵盤 Tab＋Enter 都能選 -->
        <button type="button" class="item" @click="emit('select', book)">
          <BookCover :isbn="book.isbn" :title="book.title" :cover-url="book.coverUrl" size="sm" lazy />
          <span class="item__info">
            <span class="item__title">{{ book.title }}</span>
            <span v-if="book.author" class="item__line">{{ book.author }}</span>
            <span v-if="metaLine(book)" class="item__meta">{{ metaLine(book) }}</span>
          </span>
        </button>
      </li>
    </ul>
  </BaseCard>
</template>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 16px;
}

.head__caption,
.head__count {
  margin: 0;
  color: var(--color-text-muted);
}

.list {
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 列與列之間的細分隔線 */
.list li + li {
  border-top: var(--line) solid var(--color-border);
}

.item {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  width: 100%;
  padding: 16px 8px;
  background: none;
  border: none;
  border-radius: var(--radius-btn);
  color: var(--color-text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

/* 滑鼠移上去或用鍵盤選到時，背景稍深 */
.item:hover,
.item:focus-visible {
  background: var(--color-bg);
}

.item__info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0; /* 讓長書名可以換行 */
  overflow-wrap: anywhere;
}

.item__title {
  font-weight: 700;
}

.item__meta {
  color: var(--color-text-muted);
  font-size: 0.9em;
}

@media (max-width: 767px) {
  .item {
    gap: 16px;
    padding: 12px 4px;
  }
}
</style>
