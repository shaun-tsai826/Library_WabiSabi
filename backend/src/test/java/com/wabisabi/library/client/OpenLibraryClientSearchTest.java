package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.wabisabi.library.common.SearchType;
import com.wabisabi.library.entity.Book;

import tools.jackson.databind.json.JsonMapper;

/**
 * 單元測試：OpenLibraryClient 的書名、作者搜尋（BDD v1.7.0 需求 12，Google 查無時的備援）。
 */
class OpenLibraryClientSearchTest {

	private static final String URL = "https://openlibrary.org/search.json?title=clean%20code&limit=20"
			+ "&fields=title,author_name,first_publish_year,isbn,cover_i";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private List<Book> parse(String json) {
		return OpenLibraryClient.toCandidates(jsonMapper.readTree(json));
	}

	@Test
	@DisplayName("每部作品取第一個 13 碼 ISBN；作者用「、」連接；出版年份與封面網址")
	void mapsCandidates() {
		List<Book> books = parse("""
				{"numFound": 1, "docs": [
				  {"title": "Clean Code", "author_name": ["Robert C. Martin", "某位共同作者"],
				   "first_publish_year": 2008, "cover_i": 9641232,
				   "isbn": ["3826655486", "9780132350884", "9780136083252"]}
				]}
				""");

		assertThat(books).hasSize(1);
		Book book = books.get(0);
		assertThat(book.getIsbn()).isEqualTo("9780132350884");
		assertThat(book.getAuthor()).isEqualTo("Robert C. Martin、某位共同作者");
		assertThat(book.getPublishDate()).isEqualTo("2008");
		assertThat(book.getCoverUrl()).isEqualTo("https://covers.openlibrary.org/b/id/9641232-M.jpg");
	}

	@Test
	@DisplayName("只有 10 碼時換算成 13 碼；完全沒有 ISBN 的作品略過")
	void isbnRules() {
		List<Book> books = parse("""
				{"numFound": 2, "docs": [
				  {"title": "只有 10 碼", "isbn": ["0132350882"]},
				  {"title": "沒有 ISBN"}
				]}
				""");

		assertThat(books).extracting(Book::getIsbn).containsExactly("9780132350884");
		assertThat(books.get(0).getCoverUrl()).isNull();
	}

	private record Setup(OpenLibraryClient client, MockRestServiceServer server) {
	}

	private Setup setup() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		return new Setup(new OpenLibraryClient(builder), server);
	}

	@Test
	@DisplayName("送出正確的網址，並在 User-Agent 帶上程式名稱")
	void sendsExpectedRequest() {
		Setup s = setup();
		s.server().expect(requestTo(URL))
				.andExpect(header(HttpHeaders.USER_AGENT, OpenLibraryClient.USER_AGENT))
				.andRespond(withSuccess("{\"numFound\": 0, \"docs\": []}", MediaType.APPLICATION_JSON));

		assertThat(s.client().search(SearchType.TITLE, "clean code")).isEmpty();
		s.server().verify();
	}

	@Test
	@DisplayName("作者搜尋送出 author=作者")
	void sendsAuthorRequest() {
		Setup s = setup();
		s.server().expect(requestTo("https://openlibrary.org/search.json?author=Robert%20C.%20Martin&limit=20"
				+ "&fields=title,author_name,first_publish_year,isbn,cover_i"))
				.andRespond(withSuccess("{\"numFound\": 0, \"docs\": []}", MediaType.APPLICATION_JSON));

		assertThat(s.client().search(SearchType.AUTHOR, "Robert C. Martin")).isEmpty();
		s.server().verify();
	}

	@Test
	@DisplayName("Open Library 回 500 → 丟出 BookSourceUnavailableException")
	void serverError() {
		Setup s = setup();
		s.server().expect(requestTo(URL)).andRespond(withServerError());

		assertThatThrownBy(() -> s.client().search(SearchType.TITLE, "clean code"))
				.isInstanceOf(BookSourceUnavailableException.class);
	}
}
