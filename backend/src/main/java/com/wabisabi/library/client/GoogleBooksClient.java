package com.wabisabi.library.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.wabisabi.library.common.Isbns;
import com.wabisabi.library.common.SearchType;
import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;

/**
 * 呼叫 Google Books API，用 ISBN 查書，或用書名、作者搜尋候選書（v1.7.0）。
 *
 * API 金鑰放在 application-local.properties 的 google.books.api-key（不進 git）：
 * - 有填：網址加上 &key=...，使用自己專案的額度
 * - 沒填：不帶金鑰呼叫（Google 給匿名呼叫的額度上限是 0，所以一定會回 429，畫面顯示「查詢失敗，請稍後再試」）
 *
 * 呼叫的網址：https://www.googleapis.com/books/v1/volumes?q=isbn:9789861343722&key=你的金鑰
 * 書名搜尋：  https://www.googleapis.com/books/v1/volumes?q=intitle:深度工作力&maxResults=20&key=你的金鑰
 * 作者搜尋：  https://www.googleapis.com/books/v1/volumes?q=inauthor:村上春樹&maxResults=20&key=你的金鑰
 * 逾時時間在 application.properties 設定（spring.http.clients.connect-timeout / read-timeout）。
 */
@Component
public class GoogleBooksClient {

	private static final Logger log = LoggerFactory.getLogger(GoogleBooksClient.class);

	private final RestClient restClient;
	private final String apiKey;

	/**
	 * @param builder Spring Boot 準備好的 RestClient 組裝器（已套用 application.properties 的逾時設定）
	 * @param apiKey  設定檔的 google.books.api-key；「:」後面沒寫東西代表沒設定時用空字串
	 */
	public GoogleBooksClient(RestClient.Builder builder, @Value("${google.books.api-key:}") String apiKey) {
		this.restClient = builder.baseUrl("https://www.googleapis.com/books/v1").build();
		this.apiKey = (apiKey == null) ? "" : apiKey.trim();
	}

	/**
	 * 用 ISBN 查書。
	 *
	 * @return 查到 → 裝著 Book 的 Optional；Google 沒有這本書 → 空的 Optional
	 * @throws BookSourceUnavailableException Google 無法使用時
	 */
	public Optional<Book> findByIsbn(String isbn) {
		JsonNode root;
		try {
			RestClient.RequestHeadersSpec<?> request = apiKey.isEmpty()
					? restClient.get().uri("/volumes?q=isbn:{isbn}", isbn)
					: restClient.get().uri("/volumes?q=isbn:{isbn}&key={key}", isbn, apiKey);
			root = request.retrieve().body(JsonNode.class);
		} catch (RestClientException e) {
			// 把原因印在後端主控台（例如 429 Too Many Requests、timed out），方便除錯。
			// 錯誤訊息裡可能含有完整網址，所以先把金鑰遮掉，避免金鑰出現在紀錄檔裡
			log.warn("Google Books 查詢失敗（ISBN {}）：{}", isbn, maskKey(e.getMessage(), apiKey));
			throw new BookSourceUnavailableException("Google Books", e);
		}
		return toBook(isbn, root);
	}

	/** 書名、作者搜尋最多向 Google 要幾筆（有些沒有 ISBN 會被略過，所以多要一些，最後由 BookService 取前 10 本） */
	static final int SEARCH_FETCH_SIZE = 20;

	/**
	 * 用書名或作者搜尋候選書（BDD v1.7.0 需求 12）。回傳的 Book 只用來顯示清單，不會存進資料庫。
	 *
	 * @param type    TITLE → q=intitle:關鍵字（只比對書名）；AUTHOR → q=inauthor:關鍵字（只比對作者）
	 * @return 有 ISBN 的候選書（照 Google 的順序）；Google 查無 → 空清單
	 * @throws BookSourceUnavailableException Google 無法使用時
	 */
	public List<Book> search(SearchType type, String keyword) {
		JsonNode root;
		try {
			// intitle: / inauthor: 代表只比對書名或作者，不會因為簡介剛好有這幾個字就被找出來
			String prefix = type.getGooglePrefix();
			RestClient.RequestHeadersSpec<?> request = apiKey.isEmpty()
					? restClient.get().uri("/volumes?q={prefix}:{keyword}&maxResults={size}", prefix, keyword,
							SEARCH_FETCH_SIZE)
					: restClient.get().uri("/volumes?q={prefix}:{keyword}&maxResults={size}&key={key}", prefix,
							keyword, SEARCH_FETCH_SIZE, apiKey);
			root = request.retrieve().body(JsonNode.class);
		} catch (RestClientException e) {
			log.warn("Google Books 搜尋失敗（{} {}）：{}", type, keyword, maskKey(e.getMessage(), apiKey));
			throw new BookSourceUnavailableException("Google Books", e);
		}
		return toCandidates(root);
	}

	/**
	 * 把搜尋結果的 JSON 轉成候選書清單（書名、作者搜尋共用）。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * 每一筆 item 的 ISBN 在 volumeInfo.industryIdentifiers：
	 *   [ { "type": "ISBN_13", "identifier": "9789571394961" },
	 *     { "type": "ISBN_10", "identifier": "9571394963" } ]
	 * 有 ISBN_13 用 ISBN_13；只有 ISBN_10 就換算成 13 碼；都沒有（例如只有 "OTHER"）就略過這一筆。
	 */
	static List<Book> toCandidates(JsonNode root) {
		List<Book> books = new ArrayList<>();
		if (root == null) {
			return books;
		}
		for (JsonNode item : root.path("items")) {
			JsonNode info = item.path("volumeInfo");
			Optional<String> isbn = findIsbn13(info.path("industryIdentifiers"));
			if (isbn.isEmpty()) {
				continue; // 沒有 ISBN 就沒辦法查詳細資料、也沒辦法收藏
			}
			fromVolumeInfo(isbn.get(), info).ifPresent(books::add);
		}
		return books;
	}

	/** 從 industryIdentifiers 找出 ISBN-13（優先）或由 ISBN-10 換算 */
	private static Optional<String> findIsbn13(JsonNode identifiers) {
		String isbn10 = null;
		for (JsonNode id : identifiers) {
			String type = text(id.path("type"));
			String value = text(id.path("identifier"));
			if (type.equals("ISBN_13")) {
				Optional<String> isbn13 = Isbns.toIsbn13(value);
				if (isbn13.isPresent()) {
					return isbn13;
				}
			} else if (type.equals("ISBN_10") && isbn10 == null) {
				isbn10 = value;
			}
		}
		return Isbns.toIsbn13(isbn10);
	}

	/** 把文字裡的金鑰換成 ***（package 層級可見，方便單元測試） */
	static String maskKey(String text, String key) {
		if (text == null || key == null || key.isEmpty()) {
			return text;
		}
		return text.replace(key, "***");
	}

	/**
	 * 把 Google 回傳的 JSON 轉成 Book。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * Google 回傳的 JSON 大概長這樣（只列出我們用到的部分）：
	 * {
	 *   "totalItems": 1,
	 *   "items": [
	 *     { "volumeInfo": { "title": "書名", "subtitle": "副標題",
	 *                       "authors": ["作者甲", "作者乙"], "publishedDate": "2020-05",
	 *                       "publisher": "出版社", "pageCount": 320,
	 *                       "imageLinks": { "thumbnail": "http://books.google.com/books/content?id=..." } } }
	 *   ]
	 * }
	 */
	static Optional<Book> toBook(String isbn, JsonNode root) {
		if (root == null) {
			return Optional.empty();
		}
		JsonNode items = root.path("items");
		if (!items.isArray() || items.size() == 0) {
			return Optional.empty(); // Google 也查不到
		}

		return fromVolumeInfo(isbn, items.path(0).path("volumeInfo"));
	}

	/**
	 * 把一筆 volumeInfo 轉成 Book（ISBN 查詢與書名搜尋共用）。
	 *
	 * @return 沒有書名 → 空的 Optional
	 */
	private static Optional<Book> fromVolumeInfo(String isbn, JsonNode info) {
		// 書名只取 title，不含副標題（subtitle）
		String title = text(info.path("title"));
		if (title.isEmpty()) {
			return Optional.empty(); // 沒有書名的資料不可靠，當作查不到
		}

		// 多位作者用「、」連接
		List<String> authors = new ArrayList<>();
		for (JsonNode author : info.path("authors")) {
			String name = text(author);
			if (!name.isEmpty()) {
				authors.add(name);
			}
		}

		// 出版日期照原樣（可能是 "2020"、"2020-05" 或 "2020-05-01"）
		String publishDate = text(info.path("publishedDate"));

		// 長度不超過資料表欄位上限，避免存檔失敗
		Book book = new Book(isbn, limit(title, 255), limit(String.join("、", authors), 255),
				limit(publishDate, 20));
		book.setPublisher(limit(text(info.path("publisher")), 255));

		// 沒有頁數時 Google 會給 0 或乾脆沒有這個欄位，都當作 null
		int pageCount = info.path("pageCount").asInt(0);
		book.setPageCount(pageCount > 0 ? pageCount : null);

		// 封面網址是 http://，網站用 https 時瀏覽器會擋下，所以改成 https://
		String coverUrl = text(info.path("imageLinks").path("thumbnail")).replaceFirst("^http://", "https://");
		book.setCoverUrl(coverUrl.isEmpty() || coverUrl.length() > 500 ? null : coverUrl);
		return Optional.of(book);
	}

	/** 超過長度就截斷 */
	private static String limit(String value, int maxLength) {
		return value.length() > maxLength ? value.substring(0, maxLength) : value;
	}

	/** 取出文字；欄位不存在或是 null 時回傳空字串 */
	private static String text(JsonNode node) {
		if (node.isMissingNode() || node.isNull()) {
			return "";
		}
		return node.asString().trim();
	}
}
