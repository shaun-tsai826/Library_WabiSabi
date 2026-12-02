package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.wabisabi.library.common.SearchType;
import com.wabisabi.library.entity.Book;

import tools.jackson.databind.json.JsonMapper;

/**
 * 單元測試：GoogleBooksClient 的書名、作者搜尋（BDD v1.7.0 需求 12）。
 * 前半段直接餵 JSON 給 toCandidates；後半段用 MockRestServiceServer 檢查送出的網址。
 */
class GoogleBooksClientSearchTest {

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private List<Book> parse(String json) {
		return GoogleBooksClient.toCandidates(jsonMapper.readTree(json));
	}

	@Test
	@DisplayName("Scenario: 用書名搜尋，列出候選書（ISBN-13 優先，欄位與 ISBN 查詢相同）")
	void mapsCandidates() {
		List<Book> books = parse("""
				{"totalItems": 2, "items": [
				  {"volumeInfo": {"title": "深度工作力", "authors": ["卡爾．紐波特"], "publisher": "時報文化出版",
				    "publishedDate": "2021-11-05",
				    "industryIdentifiers": [{"type": "ISBN_10", "identifier": "9571394963"},
				                            {"type": "ISBN_13", "identifier": "9789571394961"}]}},
				  {"volumeInfo": {"title": "深度工作力", "authors": ["Cal Newport"], "publishedDate": "2017",
				    "industryIdentifiers": [{"type": "ISBN_13", "identifier": "9789571370606"}]}}
				]}
				""");

		assertThat(books).extracting(Book::getIsbn).containsExactly("9789571394961", "9789571370606");
		assertThat(books.get(0).getAuthor()).isEqualTo("卡爾．紐波特");
		assertThat(books.get(0).getPublisher()).isEqualTo("時報文化出版");
		assertThat(books.get(1).getPublishDate()).isEqualTo("2017");
	}

	@Test
	@DisplayName("Scenario: 沒有 ISBN 的結果不列為候選書")
	void skipsItemsWithoutIsbn() {
		List<Book> books = parse("""
				{"totalItems": 2, "items": [
				  {"volumeInfo": {"title": "有 ISBN", "industryIdentifiers": [{"type": "ISBN_13", "identifier": "9789571394961"}]}},
				  {"volumeInfo": {"title": "沒有 ISBN", "industryIdentifiers": [{"type": "OTHER", "identifier": "UOM:39015058578630"}]}}
				]}
				""");

		assertThat(books).extracting(Book::getTitle).containsExactly("有 ISBN");
	}

	@Test
	@DisplayName("Scenario: 只有 ISBN-10 的結果換算成 13 碼")
	void convertsIsbn10() {
		List<Book> books = parse("""
				{"totalItems": 1, "items": [
				  {"volumeInfo": {"title": "Clean Code", "industryIdentifiers": [{"type": "ISBN_10", "identifier": "0132350882"}]}}
				]}
				""");

		assertThat(books).extracting(Book::getIsbn).containsExactly("9780132350884");
	}

	@Test
	@DisplayName("Google 查無（totalItems 0，沒有 items）→ 空清單")
	void noItems() {
		assertThat(parse("{\"totalItems\": 0}")).isEmpty();
	}

	// ===== 實際送出的請求 =====

	private record Setup(GoogleBooksClient client, MockRestServiceServer server) {
	}

	private Setup setup(String apiKey) {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		return new Setup(new GoogleBooksClient(builder, apiKey), server);
	}

	@Test
	@DisplayName("送出 q=intitle:書名 與 maxResults，並帶上金鑰（書名的空白會編碼成 %20）")
	void sendsExpectedRequest() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(
				"https://www.googleapis.com/books/v1/volumes?q=intitle:clean%20code&maxResults=20&key=TEST_KEY"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"totalItems\": 0}", MediaType.APPLICATION_JSON));

		assertThat(s.client().search(SearchType.TITLE, "clean code")).isEmpty();
		s.server().verify();
	}

	@Test
	@DisplayName("Scenario: 用作者搜尋，列出候選書（送出 q=inauthor:作者）")
	void sendsAuthorRequest() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(
				"https://www.googleapis.com/books/v1/volumes?q=inauthor:Robert%20C.%20Martin&maxResults=20&key=TEST_KEY"))
				.andRespond(withSuccess("""
						{"totalItems": 1, "items": [{"volumeInfo": {"title": "Clean Code", "authors": ["Robert C. Martin"],
						  "industryIdentifiers": [{"type": "ISBN_13", "identifier": "9780132350884"}]}}]}
						""", MediaType.APPLICATION_JSON));

		List<Book> books = s.client().search(SearchType.AUTHOR, "Robert C. Martin");

		assertThat(books).extracting(Book::getIsbn).containsExactly("9780132350884");
		s.server().verify();
	}

	@Test
	@DisplayName("Google 回 429 → 丟出 BookSourceUnavailableException")
	void quotaExceeded() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(
				"https://www.googleapis.com/books/v1/volumes?q=intitle:abc&maxResults=20&key=TEST_KEY"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

		assertThatThrownBy(() -> s.client().search(SearchType.TITLE, "abc"))
				.isInstanceOf(BookSourceUnavailableException.class);
	}
}
