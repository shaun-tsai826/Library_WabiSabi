package com.wabisabi.library.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 單元測試：ISBN 整理成 13 碼的規則（BDD v1.7.0 需求 12 的候選書規則）。
 */
class IsbnsTest {

	@Test
	@DisplayName("Scenario: 只有 ISBN-10 的結果換算成 13 碼（0132350882 → 9780132350884）")
	void convertsIsbn10() {
		assertThat(Isbns.toIsbn13("0132350882")).contains("9780132350884");
		// 檢查碼是 X 的 ISBN-10 也能換算（X 只出現在舊檢查碼，換算時會被丟掉）
		assertThat(Isbns.toIsbn13("080442957X")).contains("9780804429573");
	}

	@Test
	@DisplayName("13 碼原樣回傳；連字號與空白會先拿掉")
	void keepsIsbn13() {
		assertThat(Isbns.toIsbn13("9789571394961")).contains("9789571394961");
		assertThat(Isbns.toIsbn13("978-0-13-235088-4")).contains("9780132350884");
	}

	@Test
	@DisplayName("不是 ISBN 的內容 → 空的 Optional")
	void rejectsOthers() {
		assertThat(Isbns.toIsbn13(null)).isEmpty();
		assertThat(Isbns.toIsbn13("")).isEmpty();
		assertThat(Isbns.toIsbn13("UOM:39015058578630")).isEmpty();
		assertThat(Isbns.toIsbn13("12345")).isEmpty();
	}
}
