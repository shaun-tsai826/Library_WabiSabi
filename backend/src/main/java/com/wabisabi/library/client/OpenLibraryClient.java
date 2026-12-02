package com.wabisabi.library.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.wabisabi.library.common.Isbns;
import com.wabisabi.library.common.SearchType;
import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;

/**
 * 呼叫 Open Library API，用 ISBN 查書（Google Books 查不到或無法使用時的備援來源）。
 * 免費、不需要 API 金鑰。
 *
 * 呼叫的網址：https://openlibrary.org/api/books?bibkeys=ISBN:9780132350884&format=json&jscmd=data
 * 書名、作者搜尋（v1.7.0，Google Books 查無或無法使用時的備援）：
 *   https://openlibrary.org/search.json?title=clean%20code&limit=20&fields=title,author_name,first_publish_year,isbn,cover_i
 *   https://openlibrary.org/search.json?author=Robert%20C.%20Martin&limit=20&fields=...（同上）
 * 逾時時間與 Google Books 共用 application.properties 的 spring.http.clients.* 設定。
 */
@Component
public class OpenLibraryClient {

	private static final Logger log = LoggerFactory.getLogger(OpenLibraryClient.class);

	/** Open Library 希望呼叫的程式在 User-Agent 標頭寫上自己的名字，方便他們辨識流量 */
	static final String USER_AGENT = "LibraryWabiSabi/1.0 (student project)";

	private final RestClient restClient;

	public OpenLibraryClient(RestClient.Builder builder) {
		this.restClient = builder
				.baseUrl("https://openlibrary.org")
				.defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
				.build();
	}

	/**
	 * 用 ISBN 查書。
	 *
	 * @return 查到 → 裝著 Book 的 Optional；Open Library 沒有這本書 → 空的 Optional
	 * @throws BookSourceUnavailableException Open Library 無法使用時
	 */
	public Optional<Book> findByIsbn(String isbn) {
		JsonNode root;
		try {
			root = restClient.get()
					.uri("/api/books?bibkeys=ISBN:{isbn}&format=json&jscmd=data", isbn)
					.retrieve()
					.body(JsonNode.class);
		} catch (RestClientException e) {
			log.warn("Open Library 查詢失敗（ISBN {}）：{}", isbn, e.getMessage());
			throw new BookSourceUnavailableException("Open Library", e);
		}
		return toBook(isbn, root);
	}

	/** 書名、作者搜尋最多要幾筆（有些沒有 ISBN 會被略過，所以多要一些，最後由 BookService 取前 10 本） */
	static final int SEARCH_FETCH_SIZE = 20;

	/**
	 * 用書名或作者搜尋候選書（BDD v1.7.0 需求 12）。回傳的 Book 只用來顯示清單，不會存進資料庫。
	 *
	 * @param type TITLE → title=關鍵字；AUTHOR → author=關鍵字
	 * @return 有 ISBN 的候選書（照 Open Library 的順序）；查無 → 空清單
	 * @throws BookSourceUnavailableException Open Library 無法使用時
	 */
	public List<Book> search(SearchType type, String keyword) {
		JsonNode root;
		try {
			// fields 只要我們用得到的欄位，回傳的資料會小很多
			root = restClient.get()
					.uri("/search.json?{param}={keyword}&limit={size}&fields=title,author_name,first_publish_year,isbn,cover_i",
							type.getOpenLibraryParam(), keyword, SEARCH_FETCH_SIZE)
					.retrieve()
					.body(JsonNode.class);
		} catch (RestClientException e) {
			log.warn("Open Library 搜尋失敗（{} {}）：{}", type, keyword, e.getMessage());
			throw new BookSourceUnavailableException("Open Library", e);
		}
		return toCandidates(root);
	}

	/**
	 * 把搜尋結果的 JSON 轉成候選書清單（書名、作者搜尋共用）。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * JSON 大概長這樣：
	 * { "numFound": 52,
	 *   "docs": [ { "title": "Clean Code", "author_name": ["Robert C. Martin"],
	 *               "first_publish_year": 2008, "cover_i": 9641232,
	 *               "isbn": ["3826655486", "9780132350884", ...] } ] }
	 *
	 * 注意：Open Library 的一筆是一部「作品」，isbn 混著這部作品所有版本的 ISBN，
	 * 分不出哪個是哪個版本，所以這裡只取第一個能用的 ISBN（13 碼優先，沒有才用 10 碼換算）。
	 * 出版社也一樣分不出版本，所以候選書不放出版社；使用者點選後，會用這個 ISBN 查到該版本的完整資料。
	 */
	static List<Book> toCandidates(JsonNode root) {
		List<Book> books = new ArrayList<>();
		if (root == null) {
			return books;
		}
		for (JsonNode doc : root.path("docs")) {
			String title = text(doc.path("title"));
			Optional<String> isbn = findIsbn13(doc.path("isbn"));
			if (title.isEmpty() || isbn.isEmpty()) {
				continue;
			}

			List<String> authors = new ArrayList<>();
			for (JsonNode author : doc.path("author_name")) {
				String name = text(author);
				if (!name.isEmpty()) {
					authors.add(name);
				}
			}

			// first_publish_year 是數字（例如 2008），沒有時是空字串
			String year = text(doc.path("first_publish_year"));

			Book book = new Book(isbn.get(), limit(title, 255), limit(String.join("、", authors), 255),
					limit(year, 20));
			// cover_i 是封面編號，可以組成封面網址
			int coverId = doc.path("cover_i").asInt(0);
			if (coverId > 0) {
				book.setCoverUrl("https://covers.openlibrary.org/b/id/" + coverId + "-M.jpg");
			}
			books.add(book);
		}
		return books;
	}

	/** 從 isbn 清單找出第一個 13 碼的 ISBN；沒有的話，用第一個 10 碼的換算 */
	private static Optional<String> findIsbn13(JsonNode isbns) {
		Optional<String> fromIsbn10 = Optional.empty();
		for (JsonNode node : isbns) {
			String value = text(node);
			if (value.matches("[0-9]{13}")) {
				return Optional.of(value);
			}
			if (fromIsbn10.isEmpty()) {
				fromIsbn10 = Isbns.toIsbn13(value);
			}
		}
		return fromIsbn10;
	}

	/**
	 * 把 Open Library 回傳的 JSON 轉成 Book。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * 查到時的 JSON 大概長這樣（只列出我們用到的部分）；查不到時是空的 {}：
	 * {
	 *   "ISBN:9780132350884": {
	 *     "title": "Clean Code",
	 *     "subtitle": "A Handbook of Agile Software Craftsmanship",
	 *     "authors": [ { "name": "Robert C. Martin" } ],
	 *     "publish_date": "July 2008",
	 *     "publishers": [ { "name": "Prentice Hall" } ],
	 *     "number_of_pages": 431
	 *   }
	 * }
	 */
	static Optional<Book> toBook(String isbn, JsonNode root) {
		if (root == null) {
			return Optional.empty();
		}
		// 外層的欄位名稱就是我們送出的 "ISBN:xxxx"
		JsonNode data = root.path("ISBN:" + isbn);
		if (data.isMissingNode() || data.isNull()) {
			return Optional.empty(); // Open Library 也查不到
		}

		// 書名只取 title，不含副標題（subtitle），規則與 Google Books 相同
		String title = text(data.path("title"));
		if (title.isEmpty()) {
			return Optional.empty(); // 沒有書名的資料不可靠，當作查不到
		}

		// 多位作者用「、」連接；Open Library 的作者是 [{ "name": "..." }] 的格式
		List<String> authors = new ArrayList<>();
		for (JsonNode author : data.path("authors")) {
			String name = text(author.path("name"));
			if (!name.isEmpty()) {
				authors.add(name);
			}
		}

		// 出版日期照原樣（可能是 "1999"、"July 2008"、"December 27, 2017"）
		String publishDate = text(data.path("publish_date"));

		// 多家出版社用「、」連接；格式和作者一樣是 [{ "name": "..." }]
		List<String> publishers = new ArrayList<>();
		for (JsonNode publisher : data.path("publishers")) {
			String name = text(publisher.path("name"));
			if (!name.isEmpty()) {
				publishers.add(name);
			}
		}

		// 長度不超過資料表欄位上限，避免存檔失敗
		Book book = new Book(isbn, limit(title, 255), limit(String.join("、", authors), 255),
				limit(publishDate, 20));
		book.setPublisher(limit(String.join("、", publishers), 255));

		// 沒有頁數時欄位不存在，當作 null
		int pageCount = data.path("number_of_pages").asInt(0);
		book.setPageCount(pageCount > 0 ? pageCount : null);

		// 封面不用存：前端直接用 ISBN 向 Open Library 封面服務拿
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
