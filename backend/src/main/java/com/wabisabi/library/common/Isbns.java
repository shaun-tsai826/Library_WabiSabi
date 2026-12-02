package com.wabisabi.library.common;

import java.util.Optional;

/**
 * ISBN 小工具（書名搜尋時，兩個外部來源共用）。
 *
 * ISBN 有兩種長度：
 * - ISBN-13：13 碼數字，例如 9780132350884（2007 年後的標準，本專案一律用這種）
 * - ISBN-10：10 碼，最後一碼可能是 X，例如 0132350882（舊標準）
 * ISBN-10 可以換算成 ISBN-13：前面加 978、去掉舊的檢查碼、再重算新的檢查碼。
 */
public final class Isbns {

	private Isbns() {
		// 只放靜態方法，不需要建立物件
	}

	/**
	 * 把外部來源給的 ISBN 整理成 13 碼。
	 * 先拿掉「-」和空白（有些資料寫成 978-0-13-235088-4）。
	 *
	 * @return 13 碼 → 原樣；10 碼 → 換算成 13 碼；其他 → 空的 Optional（不能用）
	 */
	public static Optional<String> toIsbn13(String raw) {
		if (raw == null) {
			return Optional.empty();
		}
		String isbn = raw.replace("-", "").replace(" ", "").toUpperCase();
		if (isbn.matches("[0-9]{13}")) {
			return Optional.of(isbn);
		}
		if (isbn.matches("[0-9]{9}[0-9X]")) {
			return Optional.of(isbn10To13(isbn));
		}
		return Optional.empty();
	}

	/**
	 * ISBN-10 → ISBN-13。
	 * 例：0132350882 → 978 + 013235088 → 978013235088 + 檢查碼 4 → 9780132350884
	 *
	 * 檢查碼算法：前 12 碼由左到右，奇數位 ×1、偶數位 ×3 加總；
	 * 檢查碼 = (10 - 總和除以 10 的餘數) 再除以 10 的餘數。
	 */
	static String isbn10To13(String isbn10) {
		String first12 = "978" + isbn10.substring(0, 9);
		int sum = 0;
		for (int i = 0; i < 12; i++) {
			int digit = first12.charAt(i) - '0';
			sum += (i % 2 == 0) ? digit : digit * 3;
		}
		int check = (10 - sum % 10) % 10;
		return first12 + check;
	}
}
