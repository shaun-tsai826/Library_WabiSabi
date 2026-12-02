package com.wabisabi.library.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.wabisabi.library.dto.BookResponse;
import com.wabisabi.library.service.BookService;

/**
 * 書籍 API（公開，不需要登入）。
 * Controller 只負責「接收請求、呼叫 Service、回傳結果」，規則都寫在 Service。
 */
@RestController
@RequestMapping("/api/books")
public class BookController {

	private final BookService bookService;

	public BookController(BookService bookService) {
		this.bookService = bookService;
	}

	/**
	 * GET /api/books/search?by=title&q=深度工作力
	 * GET /api/books/search?by=author&q=村上春樹（BDD v1.7.0 需求 12）
	 * 成功 200 + 候選書陣列；錯誤 400（關鍵字空白、by 不正確）/404（查無）/503（來源無法使用）。
	 *
	 * 為什麼不會被下面的 /{isbn} 搶走？Spring 比對網址時，固定的路徑（/search）優先於變數路徑（/{isbn}）。
	 * required = false：網址沒帶參數時不讓 Spring 自己回錯誤，交給 Service 回 BDD 定義的訊息。
	 */
	@GetMapping("/search")
	public List<BookResponse> search(@RequestParam(required = false) String by,
			@RequestParam(required = false) String q) {
		return bookService.search(by, q);
	}

	/**
	 * GET /api/books/9789861343722
	 * 成功 200 + 書籍資料；錯誤由 Service 丟出 ApiException，GlobalExceptionHandler 轉成 400/404/503。
	 */
	@GetMapping("/{isbn}")
	public BookResponse findByIsbn(@PathVariable String isbn) {
		return bookService.findByIsbn(isbn);
	}
}
