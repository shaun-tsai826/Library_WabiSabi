<!--
  膠囊按鈕切換，樣式和種類按鈕列（4.11）相同。
  - 收藏頁的清單／統計切換（DESIGN.md 4.13）：<ViewToggle v-model="view" />
    v-model：'list'（清單）或 'stats'（統計）
  - 首頁的查詢方式切換（DESIGN.md 4.17，v1.7.0）：自己傳 options 進來
    <ViewToggle v-model="mode" :options="[{ value: 'isbn', label: 'ISBN' }, ...]" aria-label="選擇查詢方式" />
-->
<script setup>
const view = defineModel({ type: String, default: 'list' })

defineProps({
  /** 按鈕清單；沒傳時就是收藏頁的「清單／統計」 */
  options: {
    type: Array,
    default: () => [
      { value: 'list', label: '清單' },
      { value: 'stats', label: '統計' },
    ],
  },
  /** 給螢幕閱讀器念的群組名稱 */
  ariaLabel: { type: String, default: '切換檢視方式' },
  /** 查詢中時停用，避免切換後舊的結果才回來 */
  disabled: { type: Boolean, default: false },
})
</script>

<template>
  <div class="toggle" role="group" :aria-label="ariaLabel">
    <button
      v-for="option in options"
      :key="option.value"
      type="button"
      :class="['chip', { 'is-selected': view === option.value }]"
      :aria-pressed="view === option.value"
      :disabled="disabled"
      @click="view = option.value"
    >
      {{ option.label }}
    </button>
  </div>
</template>

<style scoped>
.toggle {
  display: flex;
  gap: 8px;
}

/* 膠囊形狀的按鈕（同 CategoryChips） */
.chip {
  min-height: var(--tap-min);
  padding: 0 20px;
  background: var(--color-surface);
  border: var(--line) solid var(--color-border);
  border-radius: 999px;
  color: var(--color-text);
  font: inherit;
  cursor: pointer;
}

.chip:hover {
  border-color: var(--color-text-muted);
}

.chip:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.chip.is-selected {
  background: var(--color-text);
  border-color: var(--color-text);
  color: var(--color-bg);
}

@media (max-width: 767px) {
  .chip {
    padding: 0 16px;
    font-size: 15px;
  }
}
</style>
