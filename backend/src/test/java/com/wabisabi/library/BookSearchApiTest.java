package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.wabisabi.library.client.BookSourceUnavailableException;
import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.OpenLibraryClient;
import com.wabisabi.library.common.SearchType;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.repository.BookRepository;

/**
 * 需求 12：用書名或作者搜尋書籍（GET /api/books/search?by=title|author&q=...，BDD v1.7.0）。
 * 兩個外部來源都用 Mockito 模擬；沒有特別設定時，search 會回傳空清單（也就是「查無」）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookSearchApiTest {

	private static final String ISBN_A = "9789571394961";
	private static final String ISBN_B = "9789571395029";
	private static final String ISBN_C = "9789571394725";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BookRepository bookRepository;

	@MockitoBean
	private GoogleBooksClient googleBooksClient;

	@MockitoBean
	private OpenLibraryClient openLibraryClient;

	@BeforeEach
	void setUp() {
		bookRepository.deleteById(ISBN_A);
		bookRepository.deleteById(ISBN_B);
		bookRepository.deleteById(ISBN_C);
	}

	private static Book book(String isbn, String title, String author) {
		return new Book(isbn, title, author, "2021");
	}

	@Test
	@DisplayName("Scenario: 用書名搜尋，列出候選書（不存進本機 books 表，也不再問 Open Library）")
	void listsCandidatesFromGoogle() throws Exception {
		Book first = book(ISBN_A, "Deep Work深度工作力", "卡爾．紐波特");
		first.setPublisher("時報文化出版");
		when(googleBooksClient.search(SearchType.TITLE, "深度工作力")).thenReturn(List.of(
				first, book(ISBN_B, "Deep work深度工作力", ""), book(ISBN_C, "深度工作力", "Cal Newport")));

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "深度工作力"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].isbn").value(ISBN_A))
				.andExpect(jsonPath("$[0].title").value("Deep Work深度工作力"))
				.andExpect(jsonPath("$[0].author").value("卡爾．紐波特"))
				.andExpect(jsonPath("$[0].publisher").value("時報文化出版"))
				.andExpect(jsonPath("$[2].isbn").value(ISBN_C));

		assertThat(bookRepository.existsById(ISBN_A)).isFalse();
		assertThat(bookRepository.existsById(ISBN_B)).isFalse();
		assertThat(bookRepository.existsById(ISBN_C)).isFalse();
		verify(openLibraryClient, never()).search(any(), anyString());
	}

	@Test
	@DisplayName("規則：書名前後空白會先去除")
	void trimsTitle() throws Exception {
		when(googleBooksClient.search(SearchType.TITLE, "深度工作力")).thenReturn(List.of(book(ISBN_A, "深度工作力", "")));

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "  深度工作力  "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	@DisplayName("規則：同一個 ISBN 只出現一次，最多 10 本")
	void dedupesAndLimits() throws Exception {
		List<Book> many = new ArrayList<>();
		many.add(book(ISBN_A, "重複的書", ""));
		many.add(book(ISBN_A, "重複的書（第二次出現）", ""));
		for (int i = 0; i < 15; i++) {
			many.add(book(String.format("97800000000%02d", i), "書 " + i, ""));
		}
		when(googleBooksClient.search(SearchType.TITLE, "書")).thenReturn(many);

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "書"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(10))
				.andExpect(jsonPath("$[0].title").value("重複的書"))
				.andExpect(jsonPath("$[1].title").value("書 0"));
	}

	@Test
	@DisplayName("Scenario: Google Books 查無時改查 Open Library")
	void fallsBackToOpenLibrary() throws Exception {
		when(openLibraryClient.search(SearchType.TITLE, "Clean Code"))
				.thenReturn(List.of(book("9780132350884", "Clean Code", "Robert C. Martin")));

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "Clean Code"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].isbn").value("9780132350884"));
	}

	@Test
	@DisplayName("規則：Google Books 無法連線時，也改查 Open Library")
	void googleUnavailableStillAsksOpenLibrary() throws Exception {
		when(googleBooksClient.search(SearchType.TITLE, "Clean Code"))
				.thenThrow(new BookSourceUnavailableException("Google Books", new RuntimeException("429")));
		when(openLibraryClient.search(SearchType.TITLE, "Clean Code"))
				.thenReturn(List.of(book("9780132350884", "Clean Code", "Robert C. Martin")));

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "Clean Code"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].title").value("Clean Code"));
	}

	@Test
	@DisplayName("Scenario Outline: 書名或作者搜尋顯示錯誤訊息 | 空白 → 請輸入書名")
	void blankTitle() throws Exception {
		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("請輸入書名"));
		// 網址完全沒帶 q 也一樣
		mockMvc.perform(get("/api/books/search").param("by", "title"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("請輸入書名"));

		verify(googleBooksClient, never()).search(any(), anyString());
	}

	@Test
	@DisplayName("Scenario Outline: 書名或作者搜尋顯示錯誤訊息 | 兩個來源都查無 → 找不到符合書名的書籍")
	void notFound() throws Exception {
		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "不存在的書名xyz"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到符合書名的書籍"));
	}

	@Test
	@DisplayName("Scenario Outline: 書名或作者搜尋顯示錯誤訊息 | Google 無法連線且 Open Library 查無 → 查詢失敗，請稍後再試")
	void sourceUnavailable() throws Exception {
		when(googleBooksClient.search(SearchType.TITLE, "深度工作力"))
				.thenThrow(new BookSourceUnavailableException("Google Books", new RuntimeException("timeout")));

		mockMvc.perform(get("/api/books/search").param("by", "title").param("q", "深度工作力"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("查詢失敗，請稍後再試"));
	}

	@Test
	@DisplayName("Scenario: 用作者搜尋，列出候選書（不存進本機 books 表）")
	void listsCandidatesByAuthor() throws Exception {
		when(googleBooksClient.search(SearchType.AUTHOR, "Robert C. Martin"))
				.thenReturn(List.of(book(ISBN_A, "Clean Code", "Robert C. Martin")));

		mockMvc.perform(get("/api/books/search").param("by", "author").param("q", "Robert C. Martin"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].author").value("Robert C. Martin"));

		assertThat(bookRepository.existsById(ISBN_A)).isFalse();
		// 用的是作者搜尋，不是書名搜尋
		verify(googleBooksClient, never()).search(eq(SearchType.TITLE), anyString());
	}

	@Test
	@DisplayName("Scenario Outline: 書名或作者搜尋顯示錯誤訊息 | 作者空白 → 請輸入作者")
	void blankAuthor() throws Exception {
		mockMvc.perform(get("/api/books/search").param("by", "author").param("q", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("請輸入作者"));
	}

	@Test
	@DisplayName("Scenario Outline: 書名或作者搜尋顯示錯誤訊息 | 作者兩個來源都查無 → 找不到符合作者的書籍")
	void authorNotFound() throws Exception {
		mockMvc.perform(get("/api/books/search").param("by", "author").param("q", "不存在的作者xyz"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到符合作者的書籍"));
	}

	@Test
	@DisplayName("規則：搜尋方式不是 title 或 author → 400 搜尋方式不正確")
	void invalidSearchType() throws Exception {
		mockMvc.perform(get("/api/books/search").param("by", "publisher").param("q", "時報"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("搜尋方式不正確"));
		mockMvc.perform(get("/api/books/search").param("q", "時報"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("搜尋方式不正確"));

		verify(googleBooksClient, never()).search(any(), anyString());
	}
}
