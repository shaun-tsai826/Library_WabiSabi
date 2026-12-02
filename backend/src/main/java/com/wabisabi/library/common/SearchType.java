package com.wabisabi.library.common;

/**
 * 首頁的搜尋方式（BDD v1.7.0 需求 12）：用書名或用作者。
 * （用 ISBN 查詢走另一支 API：GET /api/books/{isbn}，不在這裡。）
 *
 * enum（列舉）就是「只有固定幾個值」的型別，像紅綠燈只有紅、黃、綠。
 * 每個值把「這種搜尋方式」需要的東西放在一起，其他類別就不用到處寫 if (書名) ... else (作者) ...：
 * - param：API 網址上的寫法，例如 /api/books/search?by=title
 * - googlePrefix：Google Books 的搜尋語法，例如 q=intitle:深度工作力
 * - openLibraryParam：Open Library 的參數名稱，例如 search.json?title=clean code
 * - 兩則提示訊息（文字仍然集中在 Messages）
 */
public enum SearchType {

	TITLE("title", "intitle", "title", Messages.TITLE_REQUIRED, Messages.TITLE_NOT_FOUND),
	AUTHOR("author", "inauthor", "author", Messages.AUTHOR_REQUIRED, Messages.AUTHOR_NOT_FOUND);

	private final String param;
	private final String googlePrefix;
	private final String openLibraryParam;
	private final String requiredMessage;
	private final String notFoundMessage;

	SearchType(String param, String googlePrefix, String openLibraryParam, String requiredMessage,
			String notFoundMessage) {
		this.param = param;
		this.googlePrefix = googlePrefix;
		this.openLibraryParam = openLibraryParam;
		this.requiredMessage = requiredMessage;
		this.notFoundMessage = notFoundMessage;
	}

	/**
	 * 把網址上的 by=title / by=author 轉成 SearchType。
	 *
	 * @return 找不到對應的值時回傳 null（由 Service 回 400）
	 */
	public static SearchType fromParam(String value) {
		for (SearchType type : values()) {
			if (type.param.equals(value)) {
				return type;
			}
		}
		return null;
	}

	public String getGooglePrefix() {
		return googlePrefix;
	}

	public String getOpenLibraryParam() {
		return openLibraryParam;
	}

	public String getRequiredMessage() {
		return requiredMessage;
	}

	public String getNotFoundMessage() {
		return notFoundMessage;
	}
}
