# STEPS.md：Library_WabiSabi 開發步驟紀錄

> 對應文件：BDD.md v1.6.0、DESIGN.md v1.6.0、PROMPT.md v1.7.0（步驟 18 起；步驟 17 對應 DESIGN v1.5.0；步驟 16 對應 BDD v1.5.0、DESIGN v1.4.0；步驟 15 對應 BDD v1.4.0、DESIGN v1.3.0；步驟 14 對應 BDD v1.3.0、DESIGN v1.2.0；步驟 13 對應 BDD v1.2.0；步驟 0～12 對應 BDD v1.1.0、DESIGN v1.1.0）
> 這份文件記錄每一步「做了什麼、為什麼這樣做、怎麼確認成功」。照著從頭做一遍，就能自己重建整個專案。

---

## 目錄

- [開始之前：整體架構一張圖](#開始之前整體架構一張圖)
- [Spring Boot 4.x 與網路教學（3.x）的差異](#spring-boot-4x-與網路教學3x的差異)
- [步驟 0：建立 .gitignore](#步驟-0建立-gitignore)
- [步驟 1：建立後端專案並連上資料庫](#步驟-1建立後端專案並連上資料庫)
- [步驟 2：建立資料表（Entity）與種子資料](#步驟-2建立資料表entity與種子資料)
- [步驟 3：查書 API、Google Books 與全域例外處理](#步驟-3查書-apigoogle-books-與全域例外處理)
- [步驟 4：登入/註冊、Session 與攔截器](#步驟-4登入註冊session-與攔截器)
- [步驟 5：收藏 API（加入、清單、刪除）](#步驟-5收藏-api加入清單刪除)
- [步驟 6：建立前端專案、共用元件與路由守衛](#步驟-6建立前端專案共用元件與路由守衛)
- [步驟 7：首頁（查詢、錯誤提示、加入收藏）](#步驟-7首頁查詢錯誤提示加入收藏)
- [步驟 8：登入 / 註冊頁](#步驟-8登入--註冊頁)
- [步驟 9：收藏頁（清單、刪除、Session 失效備用畫面）](#步驟-9收藏頁清單刪除session-失效備用畫面)
- [步驟 10：個人頁與登出](#步驟-10個人頁與登出)
- [步驟 11：總驗收與手動測試清單](#步驟-11總驗收與手動測試清單)
- [步驟 12：Google Books API 金鑰](#步驟-12google-books-api-金鑰)
- [步驟 13：Open Library 備援資料來源（BDD v1.2.0）](#步驟-13open-library-備援資料來源bdd-v120)
- [步驟 14：書籍封面（BDD v1.3.0、DESIGN v1.2.0）](#步驟-14書籍封面bdd-v130design-v120)
- [步驟 15：收藏書籍種類與搜尋（BDD v1.4.0、DESIGN v1.3.0）](#步驟-15收藏書籍種類與搜尋bdd-v140design-v130)
- [步驟 16：收藏統計 Dashboard（BDD v1.5.0、DESIGN v1.4.0）](#步驟-16收藏統計-dashboardbdd-v150design-v140)
- [步驟 17：出版社、頁數、備用封面與清除按鈕（BDD v1.6.0、DESIGN v1.5.0）](#步驟-17出版社頁數備用封面與清除按鈕bdd-v160design-v150)
- [步驟 18：網站名稱改為「侘寂藏書」（DESIGN v1.6.0）](#步驟-18網站名稱改為侘寂藏書design-v160)
- [如何快速上手](#如何快速上手)

---

## 開始之前：整體架構一張圖

```
 瀏覽器                     Vite 開發伺服器（5173）          Spring Boot（8080）              MySQL
┌──────────┐   打開網頁   ┌──────────────────┐  /api/...  ┌────────────────────┐  JPA  ┌──────────┐
│  Vue 畫面 │ ──────────▶ │ 提供 Vue 網頁     │ ─────────▶ │ Controller          │ ────▶ │ library  │
│          │             │ 把 /api 轉給後端   │  (proxy)   │  → Service          │       │ 資料庫    │
└──────────┘             └──────────────────┘            │  → Repository       │       └──────────┘
                                                          │ GoogleBooksClient ──┼──▶ Google Books API
                                                          └────────────────────┘
```

**生活化比喻：餐廳**
- **前端（Vue）** 是「菜單與點餐畫面」，客人只看得到它。
- **Controller** 是「櫃檯服務生」：接單、把結果端給客人，自己不做菜。
- **Service** 是「廚師」：真正的規則（驗證、判斷能不能登入）都在這裡。
- **Repository** 是「倉庫管理員」：只負責到資料庫拿東西、放東西。
- **Entity** 是「倉庫裡每一格的標籤」：一個 Java 類別對應一張資料表。

這種分層叫 **MVC 分層**。好處是每一層只做一件事，出錯時很容易知道該去哪一層找。

---

## Spring Boot 4.x 與網路教學（3.x）的差異

網路上的教學大多是 Spring Boot 3.x。本專案用 **4.1.1**，遇到下面這些地方，照本專案的寫法即可：

| 項目 | 3.x 教學常見寫法 | 本專案（4.x）寫法 |
|---|---|---|
| Web starter 名稱 | `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| RestClient | 包含在 web starter 裡 | 要另外加 `spring-boot-starter-restclient` |
| 測試 starter | 一個 `spring-boot-starter-test` 全包 | 依功能拆開：`spring-boot-starter-webmvc-test`、`spring-boot-starter-data-jpa-test` |
| 測試中模擬（mock）某個元件 | `@MockBean` | `@MockitoBean`（package：`org.springframework.test.context.bean.override.mockito`） |
| `@AutoConfigureMockMvc` 的 package | `org.springframework.boot.test.autoconfigure.web.servlet` | `org.springframework.boot.webmvc.test.autoconfigure` |
| Jackson（JSON 工具）| Jackson 2：`com.fasterxml.jackson.databind.*` | Jackson 3：`tools.jackson.databind.*`（但註解 `com.fasterxml.jackson.annotation.*` 沒變） |
| `JsonNode` 取出文字 | `node.asText()` | `node.asString()`（Jackson 3 改名） |
| Hibernate | 6.x | 7.x（寫法大致相同） |
| 版本號 | `3.x.x` | `4.1.1`（pom.xml 寫 `4.1.1`，不要寫成 `4.1.1.RELEASE`） |

> 小提醒：如果照網路教學貼了程式碼卻出現「找不到類別」，先檢查是不是上表的 package 名稱不同。

---

## 步驟 0：建立 .gitignore

### 目標
告訴 git「哪些檔案不要記錄」：編譯產生的檔案、Eclipse 設定檔、套件資料夾，以及**最重要的：放資料庫密碼的 `application-local.properties`**。

### 建立的檔案
- `.gitignore`（專案根目錄）

### 完整程式碼

```gitignore
# ===== 後端（Spring Boot / Maven / Eclipse）=====
backend/target/
backend/.classpath
backend/.project
backend/.settings/
backend/.factorypath
backend/.apt_generated/
# 資料庫帳號密碼：只放在自己電腦，絕對不能進 git
backend/src/main/resources/application-local.properties

# ===== 前端（Vue / Vite）=====
frontend/node_modules/
frontend/dist/

# ===== 作業系統與編輯器 =====
.DS_Store
.idea/
.vscode/
*.log
```

### 白話解釋
| 項目 | 為什麼不進 git |
|---|---|
| `backend/target/` | Maven 編譯出來的檔案，隨時可以重新產生 |
| `.classpath`、`.project`、`.settings/` | Eclipse 匯入專案時自動產生的個人設定，每台電腦不一樣 |
| `application-local.properties` | 裡面有資料庫密碼。密碼一旦推上 GitHub，就算之後刪掉，歷史紀錄裡還是查得到 |
| `node_modules/` | 前端套件，動輒上萬個檔案，用 `npm install` 就能裝回來 |
| `dist/` | 前端打包結果，可重新產生 |
| `.DS_Store` | macOS 自動產生的資料夾顯示設定 |

### 對應的 Scenario
無（專案基礎建設）。

### 怎麼驗證成功
步驟 1 建好檔案後，在專案根目錄執行：
```bash
git status --ignored
```
`application-local.properties` 應該出現在「Ignored files」區塊，而**不是**「Untracked files」。

---

## 步驟 1：建立後端專案並連上資料庫

### 目標
1. 用官方工具產生 Spring Boot 4.1.1 專案（含 Maven Wrapper）。
2. 設定好「正式執行連 MySQL、跑測試用 H2」兩套環境。
3. 確認專案能編譯、測試能通過、能在 Eclipse 匯入、能連上 MySQL 啟動。

### 名詞先解釋
- **Maven**：Java 的「採購＋組裝」工具。你在 `pom.xml` 寫下需要哪些套件，它會自動下載並編譯專案。
- **Maven Wrapper（`mvnw`）**：專案附帶的小腳本。電腦**不用先安裝 Maven**，第一次執行時它會自己下載正確版本的 Maven。
- **Starter**：Spring Boot 的「套餐」。例如 `spring-boot-starter-webmvc` 一次幫你帶齊寫 REST API 需要的所有套件，不用一個一個挑。
- **Profile（設定檔）**：同一個程式在不同場合用不同設定。就像手機的「上班模式／睡眠模式」。本專案啟用 `local` 模式，Spring Boot 就會多讀一個 `application-local.properties`。
- **H2**：一個用 Java 寫的小型資料庫，可以只存在記憶體裡。測試時用它，測完資料就消失，不會弄髒你的 MySQL。

### 建立或修改的檔案
```
backend/
├── .gitattributes                         （產生器附帶，讓 mvnw 在各系統換行正確）
├── .mvn/wrapper/maven-wrapper.properties  （Maven Wrapper 設定：要用哪一版 Maven）
├── mvnw、mvnw.cmd                          （Maven Wrapper 腳本：macOS 用 mvnw、Windows 用 mvnw.cmd）
├── pom.xml                                 （修改：套件清單）
└── src/
    ├── main/java/com/wabisabi/library/LibraryApplication.java   （程式進入點）
    ├── main/resources/application.properties                    （修改：共用設定）
    ├── main/resources/application-local.properties.example      （新增：資料庫設定範本）
    ├── test/java/com/wabisabi/library/LibraryApplicationTests.java
    └── test/resources/application.properties                    （新增：測試專用設定）
```

### 1-1 用 start.spring.io 產生專案

到 <https://start.spring.io> 選擇：

| 欄位 | 值 |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | 4.1.1 |
| Group | `com.wabisabi` |
| Artifact | `library` |
| Package name | `com.wabisabi.library` |
| Packaging | Jar |
| Java | 21 |
| Dependencies | Spring Web、Spring Data JPA、MySQL Driver、H2 Database、HTTP Client |

按「GENERATE」下載 zip，解壓縮後把內容放進 `backend/`。
產生器附帶的 `.gitignore` 和 `HELP.md` **不用複製**（根目錄已經有 `.gitignore` 了，一個專案只維護一份比較單純）。

### 1-2 修改 pom.xml

產生器的預設值有三個地方要調整：
1. 版本號 `4.1.1.RELEASE` 改成 `4.1.1`（Maven 中央倉庫上的正式名稱沒有 `.RELEASE`）。
2. H2 從 `runtime` 改成 `test`，並刪掉 `spring-boot-h2console`：H2 只給測試用，正式執行不需要它。
3. 刪掉 `spring-boot-starter-restclient-test`：我們會用 Mockito 直接模擬自己寫的 Google Books 類別，用不到它。

**完整內容：`backend/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
	xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
	<modelVersion>4.0.0</modelVersion>

	<!-- 繼承 Spring Boot 的「家長設定」：所有套件的版本都由它決定，下面就不用自己寫版本號 -->
	<parent>
		<groupId>org.springframework.boot</groupId>
		<artifactId>spring-boot-starter-parent</artifactId>
		<version>4.1.1</version>
		<relativePath/>
	</parent>

	<groupId>com.wabisabi</groupId>
	<artifactId>library</artifactId>
	<version>0.0.1-SNAPSHOT</version>
	<name>library</name>
	<description>Library_WabiSabi 後端</description>

	<properties>
		<java.version>21</java.version>
	</properties>

	<dependencies>
		<!-- 寫 REST API 用（Spring Boot 3.x 叫 spring-boot-starter-web，4.x 改名為 webmvc） -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-webmvc</artifactId>
		</dependency>

		<!-- JPA：用 Java 類別操作資料表，不用自己寫 SQL -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa</artifactId>
		</dependency>

		<!-- RestClient：呼叫 Google Books API 用（4.x 獨立成一個 starter） -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-restclient</artifactId>
		</dependency>

		<!-- MySQL 驅動程式：讓 Java 能連上 MySQL（只在執行時需要） -->
		<dependency>
			<groupId>com.mysql</groupId>
			<artifactId>mysql-connector-j</artifactId>
			<scope>runtime</scope>
		</dependency>

		<!-- ===== 以下只在跑測試時使用 ===== -->

		<!-- MockMvc（模擬發送 HTTP 請求）+ JUnit 5 + Mockito -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-webmvc-test</artifactId>
			<scope>test</scope>
		</dependency>

		<!-- JPA 相關的測試支援 -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa-test</artifactId>
			<scope>test</scope>
		</dependency>

		<!-- H2 記憶體資料庫：測試時用，測完就消失，不會碰到 MySQL -->
		<dependency>
			<groupId>com.h2database</groupId>
			<artifactId>h2</artifactId>
			<scope>test</scope>
		</dependency>
	</dependencies>

	<build>
		<plugins>
			<plugin>
				<groupId>org.springframework.boot</groupId>
				<artifactId>spring-boot-maven-plugin</artifactId>
			</plugin>
		</plugins>
	</build>

</project>
```

**白話解釋**
- `<parent>`：像加入一個「會員制量販店」，店裡每樣商品（套件）的版本都已經搭配好，彼此不會打架。所以下面的 `<dependency>` 都不用寫版本號。
- `<scope>`：這個套件「什麼時候需要」。
  - 不寫 = 編譯、執行都需要。
  - `runtime` = 寫程式時用不到它的類別，執行時才需要（例如 MySQL 驅動）。
  - `test` = 只有跑測試時才需要，打包正式程式時不會帶進去。
- 沒有 Lombok、沒有 Spring Security、沒有 Bean Validation：照新手友善原則，所有 getter/setter、驗證都手寫，看得見、好除錯。

### 1-3 程式進入點（產生器已建立，不用修改）

**`backend/src/main/java/com/wabisabi/library/LibraryApplication.java`**

```java
package com.wabisabi.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LibraryApplication {

	public static void main(String[] args) {
		SpringApplication.run(LibraryApplication.class, args);
	}

}
```

**白話解釋**
- `main` 方法：Java 程式的「大門」，執行程式就是從這裡進來。
- `@SpringBootApplication`：告訴 Spring「從這個 package（`com.wabisabi.library`）開始，往下找所有我寫的類別，自動組裝起來」。
  所以之後所有類別都要放在 `com.wabisabi.library` 底下（例如 `com.wabisabi.library.controller`），否則 Spring 會找不到。

### 1-4 共用設定：application.properties

**`backend/src/main/resources/application.properties`**

```properties
# ===== 基本設定 =====
spring.application.name=library
# 後端埠號（Vite 開發伺服器會把 /api 轉到這裡）
server.port=8080

# 啟用 local 設定檔：Spring Boot 會額外讀取 application-local.properties
# （資料庫網址、帳號、密碼放在那裡，不進 git）
spring.profiles.active=local

# ===== JPA 設定 =====
# update：啟動時依照 Entity 類別自動建立／補上資料表欄位。
# 注意：僅限練習使用！正式專案應改用 Flyway 等工具管理資料表變更。
spring.jpa.hibernate.ddl-auto=update
# 關閉 open-in-view：資料庫連線只在 Service 裡使用，避免新手踩到隱藏的效能問題
spring.jpa.open-in-view=false
# 想看 JPA 實際執行的 SQL 時，把下面改成 true
spring.jpa.show-sql=false
```

**白話解釋**
- `spring.profiles.active=local`：Spring Boot 會讀 `application.properties`，**再加讀** `application-local.properties`。這樣密碼就能放在另一個不進 git 的檔案裡。
- `ddl-auto=update`：DDL 是「建表、改表」的 SQL。設成 `update` 後，Spring 啟動時會比對你的 Java 類別和資料表，**缺什麼就補什麼**（但不會刪除欄位）。
  ⚠️ **只適合練習**：正式專案改資料表要很謹慎，通常會用 Flyway 這類工具，把每一次變更寫成有編號的 SQL 檔案。
- `open-in-view=false`：預設值 `true` 會讓資料庫連線一路開到畫面輸出完才關，容易藏著效能問題。關掉之後，資料庫操作都要在 Service 裡完成，規則比較清楚。

### 1-5 資料庫設定範本

**`backend/src/main/resources/application-local.properties.example`**（會進 git）

```properties
# 使用方式：
# 1. 複製這個檔案，改名為 application-local.properties（放在同一個資料夾）
# 2. 填入你自己的資料庫連線資訊
# 3. application-local.properties 已列在 .gitignore，不會被提交到 git
#
# 網址範例：jdbc:mysql://localhost:3306/library?serverTimezone=Asia/Taipei
spring.datasource.url=
spring.datasource.username=
spring.datasource.password=
```

**白話解釋**
- `.example` 是「空白表格」，讓別人（或未來的你）知道要填哪些欄位；真正填好的 `application-local.properties` 只留在自己電腦。
- `serverTimezone=Asia/Taipei`：告訴驅動程式資料庫用台灣時間，`created_at` 才不會差 8 小時。

**你要自己做的事（只需要做一次）：**
1. 用 MySQL Workbench 或其他工具建立資料庫和專用帳號（**不要用 root**）。參考 SQL（密碼請自己換掉）：
   ```sql
   CREATE DATABASE library CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'library_app'@'localhost' IDENTIFIED BY '請換成你自己的密碼';
   GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
     ON library.* TO 'library_app'@'localhost';
   ```
   - `utf8mb4`：完整支援中文和 emoji 的字元集。
   - 權限包含 `CREATE`、`ALTER`、`INDEX`、`REFERENCES`，因為 `ddl-auto=update` 要能建表、建索引和外鍵。
2. 把範本複製成 `application-local.properties`，填入網址、帳號、密碼。

### 1-6 測試專用設定

**`backend/src/test/resources/application.properties`**

```properties
# ===== 測試專用設定 =====
# 跑測試時，這個檔案會「蓋掉」src/main/resources/application.properties，
# 而且這裡沒有啟用 local 設定檔，所以測試完全不會讀取 application-local.properties，也不會連 MySQL。

spring.application.name=library-test

# H2 記憶體資料庫：MODE=MySQL 讓語法盡量接近 MySQL；程式結束資料就消失
spring.datasource.url=jdbc:h2:mem:librarytest;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1
spring.datasource.username=sa
spring.datasource.password=

# 每次測試啟動時重新建表，結束時刪除
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.open-in-view=false
```

**白話解釋**
- 跑測試時，`src/test/resources` 排在 `src/main/resources` 前面。兩邊都有 `application.properties` 時，Spring Boot 只讀**排前面的那一份**，也就是測試版。
- 測試版沒寫 `spring.profiles.active=local`，所以不會讀密碼檔，也不會連 MySQL。就算你的電腦沒有 MySQL，測試照樣能跑。
- `create-drop`：每次測試都從空的資料表開始，結果不會被上一次測試影響。
- `DB_CLOSE_DELAY=-1`：同一次測試過程中，資料庫不會因為暫時沒有連線就被清掉。

### 1-7 在 Eclipse 匯入專案

1. Eclipse 選單：`File` → `Import...` → `Maven` → `Existing Maven Projects` → `Next`。
2. `Root Directory` 選 `Library_WabiSabi/backend`，勾選 `/pom.xml` → `Finish`。
3. 等右下角進度條跑完（第一次會下載套件，需要幾分鐘）。
4. 對專案按右鍵 → `Properties` → `Java Build Path` → `Libraries`，確認 JRE 是 **JavaSE-21**。
5. 執行：對 `LibraryApplication.java` 按右鍵 → `Run As` → `Java Application`（或 `Spring Boot App`）。

> Eclipse 版本要 2023-12（4.30）以上才完整支援 Java 21。本機是 4.38，沒問題。

### 對應的 Scenario
無（專案基礎建設）。這一步完成後，後面所有 Scenario 的測試才有地方跑。

### 怎麼驗證成功

**驗證 1：測試能通過（不需要 MySQL）**
```bash
cd backend
./mvnw test
```
預期結果（2026-10-16 實測）：
```
:: Spring Boot ::                (v4.1.1)
... Starting LibraryApplicationTests using Java 21.0.11
... No active profile set, falling back to 1 default profile: "default"   ← 沒啟用 local，代表沒讀密碼檔 ✅
... Added connection conn0: url=jdbc:h2:mem:librarytest                   ← 連的是 H2 ✅
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```
> 會看到一段 `Mockito is currently self-attaching...` 和 `WARNING: A Java agent has been loaded dynamically` 的警告：這是 Mockito 在新版 JDK 上的提醒，**不影響測試結果**，可以先忽略。

**驗證 2：連上 MySQL 啟動**
建好 `application-local.properties` 後：
```bash
cd backend
./mvnw spring-boot:run
```
預期看到 `The following 1 profile is active: "local"` 和 `Tomcat started on port 8080`，而且程式沒有結束。按 `Ctrl + C` 停止。
（現在還沒有任何 API，所以用瀏覽器開 `http://localhost:8080` 會看到 404 錯誤頁，這是正常的。）

### 常見錯誤

**還沒建立 `application-local.properties` 就啟動**（2026-10-16 實際跑出來的訊息）：
```
The following 1 profile is active: "local"
APPLICATION FAILED TO START
Description:
Failed to configure a DataSource: 'url' attribute is not specified and no embedded datasource could be configured.
```
→ 意思是「找不到資料庫網址」。檢查檔案是否存在、檔名是否拼對（`application-local.properties`，不是 `.example`）、`spring.datasource.url` 是否有填。

**`Access denied for user ...`** → 帳號或密碼錯誤，或帳號沒有 `library` 資料庫的權限。

**`Unknown database 'library'`** → 資料庫還沒建立。

**`Communications link failure`** → MySQL 沒有啟動，或網址的埠號不是 3306。

### 實測結果（2026-10-16）
```
The following 1 profile is active: "local"
Database JDBC URL [jdbc:mysql://localhost:3306/library?serverTimezone=Asia/Taipei]
Database version: 8.0.46
Tomcat started on port 8080 (http) with context path '/'
Started LibraryApplication in 3.16 seconds
```

---

## 步驟 2：建立資料表（Entity）與種子資料

### 目標
1. 寫 3 個 Entity 類別（User、Book、Favorite），讓 JPA 自動在 MySQL 建出 `users`、`books`、`favorites` 三張表。
2. 寫 3 個 Repository，之後就能用 Java 方法存取資料。
3. 寫 DataSeeder，啟動時自動放入 BDD.md Background 的 2 本書和會員 Cooqle。

### 名詞先解釋：JPA 是什麼？

**JPA（Java Persistence API）** 是一套「讓 Java 物件和資料表互相轉換」的規則；**Hibernate** 是實際做這件事的工具；**Spring Data JPA** 再幫你把常用操作包裝好。

**比喻：翻譯員。** 你只會說 Java，資料庫只聽得懂 SQL。JPA 就是站在中間的翻譯員：
- 你說 `userRepository.save(user)` → 翻譯員對資料庫說 `INSERT INTO users ...`
- 你說 `bookRepository.findById("978...")` → 翻譯員說 `SELECT * FROM books WHERE isbn = '978...'`

| 你寫的 Java | JPA 幫你對應到 |
|---|---|
| 一個 `@Entity` 類別 | 一張資料表 |
| 類別裡的一個欄位（field） | 資料表的一個欄位（column） |
| 一個物件（`new Book(...)`） | 資料表的一列（row） |
| `Repository` 介面 | 這張表的「增刪改查」工具 |

### 建立的檔案
```
backend/src/main/java/com/wabisabi/library/
├── entity/
│   ├── User.java           會員 → users 表
│   ├── Book.java           書籍 → books 表
│   └── Favorite.java       收藏 → favorites 表
├── repository/
│   ├── UserRepository.java
│   ├── BookRepository.java
│   └── FavoriteRepository.java
└── config/
    └── DataSeeder.java     種子資料
backend/src/test/java/com/wabisabi/library/
└── DataSeederTest.java     Background 測試
```

### 2-1 會員：User.java

**`backend/src/main/java/com/wabisabi/library/entity/User.java`**

```java
package com.wabisabi.library.entity;

import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 會員：對應資料表 users。
 */
@Entity
@Table(name = "users")
public class User {

	/** 會員編號：資料庫自動遞增（1, 2, 3...） */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 暱稱原樣（例如 Cooqle），用來顯示 */
	@Column(name = "nickname", nullable = false, length = 20)
	private String nickname;

	/** 暱稱小寫（例如 cooqle），用來比對；唯一，所以大小寫不同也算同一個暱稱 */
	@Column(name = "nickname_lower", nullable = false, length = 20, unique = true)
	private String nicknameLower;

	/** 手機號碼：用字串存，開頭的 0 才不會消失；唯一 */
	@Column(name = "mobile", nullable = false, length = 10, unique = true)
	private String mobile;

	/** 建立時間 */
	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	/** JPA 規定一定要有一個沒有參數的建構子（它從資料庫讀資料時會用到） */
	public User() {
	}

	/** 建立新會員時用：自動填好小寫暱稱與建立時間 */
	public User(String nickname, String mobile) {
		setNickname(nickname);
		this.mobile = mobile;
		this.createdAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNickname() {
		return nickname;
	}

	/** 設定暱稱時，同時更新小寫版本，兩個欄位永遠一致 */
	public void setNickname(String nickname) {
		this.nickname = nickname;
		this.nicknameLower = nickname.toLowerCase(Locale.ROOT);
	}

	public String getNicknameLower() {
		return nicknameLower;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
```

**白話解釋**
- `@Entity`：貼上這張標籤，JPA 就知道「這個類別要對應到一張資料表」。
- `@Table(name = "users")`：表名叫 `users`。不用 `user`，因為 `user` 在很多資料庫是保留字，容易出錯。
- `@Id` ＋ `@GeneratedValue(strategy = GenerationType.IDENTITY)`：這是主鍵，號碼交給 MySQL 的 `AUTO_INCREMENT` 自動發，就像銀行的號碼牌。
- `@Column(...)`：
  - `name`：資料表裡的欄位名稱。Java 習慣寫 `nicknameLower`（駝峰式），資料庫習慣寫 `nickname_lower`（底線式），這裡明確寫出來，一看就知道對應關係。
  - `nullable = false`：不可以是空值（NOT NULL）。
  - `length = 20`：`VARCHAR(20)`。
  - `unique = true`：整張表不能有重複值。
- **為什麼暱稱要存兩欄？** 規則是「大小寫視為相同」，但畫面要顯示使用者原本輸入的樣子。
  - `nickname`：`Cooqle`（顯示用）
  - `nickname_lower`：`cooqle`（比對用，唯一）
  有人用 `COOQLE` 註冊時，轉小寫後是 `cooqle`，跟現有資料重複，資料庫就會擋下來。
- **`setNickname` 為什麼要同時改兩欄？** 這樣兩欄**永遠不會不一致**。所以刻意不寫 `setNicknameLower`，避免有人只改了其中一欄。
- `Locale.ROOT`：轉小寫時不受電腦語系影響（例如在土耳其語系下，`I` 轉小寫不是 `i`）。
- **為什麼要有空的建構子 `public User() {}`？** JPA 從資料庫讀資料時，會先 `new User()` 再一欄一欄填值，所以一定要有它。
- **手機為什麼用 `String`？** 如果用數字型態，`0900123456` 會變成 `900123456`，開頭的 0 就消失了。

### 2-2 書籍：Book.java

**`backend/src/main/java/com/wabisabi/library/entity/Book.java`**

```java
package com.wabisabi.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 書籍：對應資料表 books。
 */
@Entity
@Table(name = "books")
public class Book {

	/** ISBN：13 碼數字，直接當主鍵（每本書的 ISBN 本來就不重複） */
	@Id
	@Column(name = "isbn", length = 13)
	private String isbn;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	/** 作者：多位作者用「、」連接 */
	@Column(name = "author", length = 255)
	private String author;

	/** 出版日期：用字串，因為 Google Books 可能只給「2020」或「2020-05」 */
	@Column(name = "publish_date", length = 20)
	private String publishDate;

	public Book() {
	}

	public Book(String isbn, String title, String author, String publishDate) {
		this.isbn = isbn;
		this.title = title;
		this.author = author;
		this.publishDate = publishDate;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getPublishDate() {
		return publishDate;
	}

	public void setPublishDate(String publishDate) {
		this.publishDate = publishDate;
	}
}
```

**白話解釋**
- ISBN 本身就是全世界唯一的書號，所以直接拿來當主鍵，不另外加流水號。也因為是我們自己指定的值，所以**沒有** `@GeneratedValue`。
- `publishDate` 用 `String` 而不是日期型態：Google Books 有時只回「2020」，日期型態存不下「只有年份」的資料。

### 2-3 收藏：Favorite.java

**`backend/src/main/java/com/wabisabi/library/entity/Favorite.java`**

```java
package com.wabisabi.library.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 收藏：對應資料表 favorites，記錄「哪位會員收藏了哪本書」。
 * 同一位會員不能重複收藏同一本書：(user_id, isbn) 設為唯一鍵。
 */
@Entity
@Table(name = "favorites",
		uniqueConstraints = @UniqueConstraint(name = "uk_favorites_user_isbn", columnNames = { "user_id", "isbn" }))
public class Favorite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 多筆收藏 → 屬於一位會員。資料表裡存的是 user_id 欄位（外鍵，指向 users.id） */
	@ManyToOne(optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	/** 多筆收藏 → 指向一本書。資料表裡存的是 isbn 欄位（外鍵，指向 books.isbn） */
	@ManyToOne(optional = false)
	@JoinColumn(name = "isbn", nullable = false)
	private Book book;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	public Favorite() {
	}

	/** 新增收藏時用：自動填好建立時間 */
	public Favorite(User user, Book book) {
		this.user = user;
		this.book = book;
		this.createdAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Book getBook() {
		return book;
	}

	public void setBook(Book book) {
		this.book = book;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
```

**白話解釋**
- **外鍵（Foreign Key）是什麼？** 就像借書單上寫的「借書證號碼」，一定要是真的存在的會員。資料庫會幫你檢查：`favorites.user_id` 必須是 `users` 表裡真的有的 id，`favorites.isbn` 必須是 `books` 表裡真的有的書。
- `@ManyToOne`：「多對一」。一位會員可以有**多筆**收藏，但每一筆收藏只屬於**一位**會員。
  - 在 Java 裡，欄位型態是 `User`（整個會員物件），寫 `favorite.getUser().getNickname()` 就能拿到暱稱。
  - 在資料表裡，只存一個 `user_id` 數字。`@JoinColumn(name = "user_id")` 指定這個欄位的名稱。
  - JPA 看到 `@ManyToOne` 會自動建外鍵，這也是我們用它、而不是只存一個 `Long userId` 的原因。
- `@UniqueConstraint(columnNames = { "user_id", "isbn" })`：「會員＋書」這個組合不能重複。Cooqle 可以收藏很多本書，但同一本書只能收藏一次。這是資料庫層級的最後一道防線；步驟 5 的 Service 會先檢查並回傳友善的提示訊息。
- `optional = false`：一筆收藏一定要有會員和書，不可以是空的。

### 2-4 Repository：資料庫的「倉庫管理員」

**`backend/src/main/java/com/wabisabi/library/repository/UserRepository.java`**

```java
package com.wabisabi.library.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wabisabi.library.entity.User;

/**
 * 會員的資料庫操作。
 * 繼承 JpaRepository 後，save、findById、count、delete 等常用方法都自動有了。
 */
public interface UserRepository extends JpaRepository<User, Long> {

	/** 用手機號碼找會員。Spring 看方法名稱就會自動產生 SQL：WHERE mobile = ? */
	Optional<User> findByMobile(String mobile);
}
```

**`backend/src/main/java/com/wabisabi/library/repository/BookRepository.java`**

```java
package com.wabisabi.library.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wabisabi.library.entity.Book;

/**
 * 書籍的資料庫操作。主鍵是 ISBN（String），所以第二個型別寫 String。
 */
public interface BookRepository extends JpaRepository<Book, String> {
}
```

**`backend/src/main/java/com/wabisabi/library/repository/FavoriteRepository.java`**

```java
package com.wabisabi.library.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wabisabi.library.entity.Favorite;

/**
 * 收藏的資料庫操作。步驟 5 做收藏功能時再加上查詢方法。
 */
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
}
```

**白話解釋**
- 這三個都是 `interface`（介面），**沒有寫任何實作**，卻能直接使用。因為 Spring Data JPA 在啟動時會自動幫你產生實作類別。
- `JpaRepository<User, Long>`：第一個是「管哪個 Entity」，第二個是「主鍵的型別」。
- 繼承後免費得到的常用方法：

  | 方法 | 作用 |
  |---|---|
  | `save(物件)` | 新增或更新 |
  | `findById(主鍵)` | 用主鍵找一筆，回傳 `Optional` |
  | `existsById(主鍵)` | 這筆存不存在（true/false） |
  | `findAll()` | 全部找出來 |
  | `count()` | 總共幾筆 |
  | `delete(物件)` | 刪除 |

- **用方法名稱查詢**：`findByMobile(String mobile)`，Spring 會把名稱拆開讀成「find（找）By（條件是）Mobile（mobile 欄位）」，自動產生 `WHERE mobile = ?`。名稱一定要跟 Entity 的欄位名稱對得上，拼錯的話啟動時就會報錯。
- **`Optional` 是什麼？** 一個「可能有、也可能是空的盒子」。查不到資料時，不會給你 `null`（容易造成 NullPointerException），而是給一個空盒子：
  ```java
  Optional<User> box = userRepository.findByMobile("0900123456");
  if (box.isPresent()) {          // 盒子裡有東西嗎？
      User user = box.get();      // 拿出來
  }
  ```

### 2-5 種子資料：DataSeeder.java

**`backend/src/main/java/com/wabisabi/library/config/DataSeeder.java`**

```java
package com.wabisabi.library.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.repository.BookRepository;
import com.wabisabi.library.repository.UserRepository;

/**
 * 種子資料：程式啟動完成後自動執行一次，寫入 BDD.md Background 的書籍與會員。
 * 資料已經存在就略過，所以重複啟動也不會重複新增。
 */
@Component
public class DataSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

	private final BookRepository bookRepository;
	private final UserRepository userRepository;

	/** 建構子注入：Spring 會自動把 Repository 傳進來 */
	public DataSeeder(BookRepository bookRepository, UserRepository userRepository) {
		this.bookRepository = bookRepository;
		this.userRepository = userRepository;
	}

	@Override
	public void run(String... args) {
		addBookIfMissing(new Book("9789861343722", "侘寂：尋找日常中的不完美之美", "雷納·克魯克", "2020-05-01"));
		addBookIfMissing(new Book("9789863980315", "提問的設計", "安齋勇樹", "2021-09-10"));
		addUserIfMissing("Cooqle", "0900123456");
	}

	private void addBookIfMissing(Book book) {
		if (bookRepository.existsById(book.getIsbn())) {
			log.info("種子資料：書籍 {} 已存在，略過", book.getIsbn());
			return;
		}
		bookRepository.save(book);
		log.info("種子資料：新增書籍 {}（{}）", book.getIsbn(), book.getTitle());
	}

	private void addUserIfMissing(String nickname, String mobile) {
		if (userRepository.findByMobile(mobile).isPresent()) {
			log.info("種子資料：會員 {} 已存在，略過", nickname);
			return;
		}
		userRepository.save(new User(nickname, mobile));
		log.info("種子資料：新增會員 {}", nickname);
	}
}
```

**白話解釋**
- **種子資料**：程式第一次跑起來就要有的資料，像新開的書店要先擺幾本書上架。
- `CommandLineRunner`：Spring Boot 啟動完成後，會自動呼叫所有實作它的類別的 `run` 方法，而且只呼叫一次。
- `@Component`：告訴 Spring「這個類別交給你管理」。Spring 會自動建立它，不用自己 `new`。
- **建構子注入（Dependency Injection）**：我們沒有寫 `new BookRepository()`，而是在建構子參數列出「我需要什麼」，Spring 就會自動遞進來。比喻：去餐廳不用自己帶碗筷，坐下來服務生就會擺好。
- **「不存在才寫入」**：`existsById` / `findByMobile` 先檢查，所以重複啟動 10 次也只會有 2 本書、1 位會員。
- `log.info(...)`：在主控台印出訊息，比 `System.out.println` 多了時間和來源類別，方便除錯。`{}` 是佔位符號，會依序換成後面的參數。

### 2-6 Background 測試：DataSeederTest.java

**`backend/src/test/java/com/wabisabi/library/DataSeederTest.java`**

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.wabisabi.library.config.DataSeeder;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.repository.BookRepository;
import com.wabisabi.library.repository.UserRepository;

/**
 * 驗證種子資料（對應 BDD.md 的 Background）。
 * 測試啟動時 DataSeeder 已經自動執行過一次，資料寫在 H2 記憶體資料庫。
 */
@SpringBootTest
class DataSeederTest {

	@Autowired
	private DataSeeder dataSeeder;

	@Autowired
	private BookRepository bookRepository;

	@Autowired
	private UserRepository userRepository;

	@Test
	@DisplayName("Background：系統中存在 2 本書籍資料")
	void backgroundBooksExist() {
		Book wabiSabi = bookRepository.findById("9789861343722").orElseThrow();
		assertThat(wabiSabi.getTitle()).isEqualTo("侘寂：尋找日常中的不完美之美");
		assertThat(wabiSabi.getAuthor()).isEqualTo("雷納·克魯克");
		assertThat(wabiSabi.getPublishDate()).isEqualTo("2020-05-01");

		Book question = bookRepository.findById("9789863980315").orElseThrow();
		assertThat(question.getTitle()).isEqualTo("提問的設計");
		assertThat(question.getAuthor()).isEqualTo("安齋勇樹");
		assertThat(question.getPublishDate()).isEqualTo("2021-09-10");
	}

	@Test
	@DisplayName("Background：系統中已存在會員 Cooqle / 0900123456")
	void backgroundUserExists() {
		User cooqle = userRepository.findByMobile("0900123456").orElseThrow();
		assertThat(cooqle.getNickname()).isEqualTo("Cooqle");
		assertThat(cooqle.getNicknameLower()).isEqualTo("cooqle");
		assertThat(cooqle.getCreatedAt()).isNotNull();
	}

	@Test
	@DisplayName("種子資料已存在時再執行一次，不會重複新增")
	void seederDoesNotDuplicate() {
		long booksBefore = bookRepository.count();
		long usersBefore = userRepository.count();

		dataSeeder.run();

		assertThat(bookRepository.count()).isEqualTo(booksBefore);
		assertThat(userRepository.count()).isEqualTo(usersBefore);
	}
}
```

**白話解釋**
- `@SpringBootTest`：把整個 Spring 程式啟動起來再測試，跟正式執行幾乎一樣，只是資料庫換成 H2。
- `@Autowired`：在測試類別裡，請 Spring 把需要的元件遞進來（測試類別不能用建構子注入，所以用這個寫法）。
- `@DisplayName`：測試報告上顯示的名字。我們用它標註對應的 BDD Scenario。
- `orElseThrow()`：從 `Optional` 盒子拿東西；盒子是空的就直接讓測試失敗。
- `assertThat(實際值).isEqualTo(預期值)`：「我斷言兩個值相等」，不相等測試就會失敗並印出差異。

### 對應的 Scenario
- **Background**（2 本書＋會員 Cooqle）✅：BDD 每一個 Scenario 都建立在它之上。

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-16）：
```
種子資料：新增書籍 9789861343722（侘寂：尋找日常中的不完美之美）
種子資料：新增書籍 9789863980315（提問的設計）
種子資料：新增會員 Cooqle
種子資料：書籍 9789861343722 已存在，略過     ← 第 3 個測試手動再跑一次 seeder
...
Tests run: 1, Failures: 0, Errors: 0 -- in LibraryApplicationTests
Tests run: 3, Failures: 0, Errors: 0 -- in DataSeederTest
```

**驗證 2：連 MySQL 啟動，看 JPA 建了哪些表**
想看 JPA 實際送出的 SQL，可以暫時打開 show-sql：
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.jpa.show-sql=true"
```
第 1 次啟動（實測，節錄）：
```
Hibernate: create table books (isbn varchar(13) not null, author varchar(255), publish_date varchar(20), title varchar(255) not null, primary key (isbn)) engine=InnoDB
Hibernate: create table favorites (id bigint not null auto_increment, created_at datetime(6) not null, isbn varchar(13) not null, user_id bigint not null, primary key (id)) engine=InnoDB
Hibernate: create table users (id bigint not null auto_increment, created_at datetime(6) not null, mobile varchar(10) not null, nickname varchar(20) not null, nickname_lower varchar(20) not null, primary key (id)) engine=InnoDB
Hibernate: alter table favorites add constraint uk_favorites_user_isbn unique (user_id, isbn)
Hibernate: alter table users add constraint UK63cf... unique (mobile)
Hibernate: alter table users add constraint UKs5c3... unique (nickname_lower)
Hibernate: alter table favorites add constraint FK3i6p... foreign key (isbn) references books (isbn)
Hibernate: alter table favorites add constraint FKk7du... foreign key (user_id) references users (id)
種子資料：新增書籍 9789861343722（侘寂：尋找日常中的不完美之美）
種子資料：新增書籍 9789863980315（提問的設計）
種子資料：新增會員 Cooqle
```
第 2 次啟動：
```
種子資料：書籍 9789861343722 已存在，略過
種子資料：書籍 9789863980315 已存在，略過
種子資料：會員 Cooqle 已存在，略過
```

**看懂這些 SQL**
- 3 個 `create table`：對應 3 個 Entity，欄位型態都跟 `@Column` 寫的一樣（例如 `mobile varchar(10)`）。
- `unique (...)`：唯一鍵。`@Column(unique = true)` 產生的名稱是亂碼般的 `UK63cf...`，那是 Hibernate 自動取的名字，不影響功能；收藏表用 `@UniqueConstraint` 自己取了名字 `uk_favorites_user_isbn`，比較好認。
- `foreign key ... references ...`：兩個外鍵，由 `@ManyToOne` 產生。
- 第 1 次啟動時，你可能還會看到 `alter table ... drop index ...`：這是 Hibernate 「先刪掉舊的再重建」的習慣，表是新建的就沒東西可刪，**不是錯誤**。

**驗證 3（選做）：用 MySQL Workbench 看資料**
```sql
USE library;
SHOW TABLES;                 -- 應該有 books、favorites、users
SELECT * FROM books;         -- 2 本書，中文正常顯示
SELECT * FROM users;         -- Cooqle / cooqle / 0900123456
```

---

## 步驟 3：查書 API、Google Books 與全域例外處理

### 目標
1. 完成 `GET /api/books/{isbn}`：先查本機，查不到再問 Google Books，查到就存回本機。
2. 建立「所有提示訊息集中一處」的 `Messages`。
3. 建立全域例外處理：任何錯誤都統一回傳 `{"message": "..."}`。
4. 依 BDD 需求 1 的 Scenario 寫 MockMvc 測試，Google Books 用 Mockito 模擬。

### 名詞先解釋

**DTO（Data Transfer Object，資料傳輸物件）**
專門用來「打包要回傳給前端的資料」的類別。比喻：Entity 是倉庫裡的原始貨品，DTO 是「出貨用的包裝盒」。
為什麼不直接回傳 Entity？
- 可以只挑前端需要的欄位（例如會員的 `nickname_lower` 不需要給前端看）。
- 之後改資料表時，前端拿到的 JSON 格式不會跟著亂變。
- 避免 `@ManyToOne` 互相參照造成 JSON 無限循環。

**全域例外處理（Global Exception Handler）**
- **例外（Exception）**：程式執行時發生的「意外狀況」，例如找不到書。Java 用 `throw` 把它「丟出去」。
- 比喻：**百貨公司的客服中心**。各樓層櫃位（Service、Controller）遇到問題，不用各自想辦法跟客人解釋，只要把問題單「丟」出去，就會一路送到客服中心。客服中心用**統一的格式**回覆客人：`{"message": "找不到此書籍"}`。
- 好處：
  1. Service 只要寫一行 `throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);`，不用管 JSON 怎麼組。
  2. 不管哪支 API 出錯，前端拿到的格式都一樣，只要讀 `message` 就能顯示提示。
  3. 沒預料到的錯誤（程式 bug）也會被接住，前端只看到「系統發生錯誤，請稍後再試」，不會看到一大串技術細節；完整錯誤則印在後端主控台給你除錯。

**HTTP 狀態碼**：伺服器回應時附上的「結果代號」。
| 代號 | 意思 | 本專案用在 |
|---|---|---|
| 200 | 成功 | 查到書 |
| 400 | 你送來的資料有問題 | ISBN 格式錯誤 |
| 404 | 找不到 | 找不到此書籍 |
| 503 | 伺服器暫時無法提供服務 | Google Books 無法使用 |

**RestClient**：Spring 內建的「打電話給別的網站」工具。我們用它呼叫 Google Books。

**Mockito／模擬（Mock）**：測試時用「假的替身」取代真的元件。比喻：拍電影的**替身演員**，危險動作（連網、可能失敗、可能被限流）交給替身，劇本由你決定，例如「這次就回答查不到」或「這次假裝斷線」。

### 建立的檔案
```
backend/src/main/java/com/wabisabi/library/
├── common/Messages.java                       所有提示訊息
├── exception/ApiException.java                「預料中的錯誤」
├── exception/GlobalExceptionHandler.java      全域例外處理
├── dto/MessageResponse.java                   {"message": "..."}
├── dto/BookResponse.java                      書籍回應 DTO
├── client/GoogleBooksClient.java              呼叫 Google Books
├── client/GoogleBooksUnavailableException.java Google 無法使用
├── service/BookService.java                   查書規則
└── controller/BookController.java             GET /api/books/{isbn}
backend/src/test/java/com/wabisabi/library/
├── BookApiTest.java                           需求 1 的 Scenario 測試
└── client/GoogleBooksClientTest.java          JSON 轉換規則的單元測試
```

### 一個請求的旅程

```
GET /api/books/9780000000000
   │
   ▼
BookController.findByIsbn()          櫃檯：收單，交給廚師
   │
   ▼
BookService.findByIsbn()             廚師：
   ├─ 去空白、檢查 13 碼數字 ──── 不合格 → throw ApiException(400, ISBN_INVALID)
   ├─ bookRepository.findById() ── 有 → 回傳 BookResponse（200）
   └─ googleBooksClient.findByIsbn()
         ├─ 連不上／429 ─────────── throw ApiException(503, BOOK_LOOKUP_FAILED)
         ├─ 查不到 ──────────────── throw ApiException(404, BOOK_NOT_FOUND)
         └─ 查到 → 存回 books 表 → 回傳 BookResponse（200）
   │
   ▼（如果有 throw）
GlobalExceptionHandler               客服中心：轉成 {"message": "找不到此書籍"} + 404
```

### 3-1 所有提示訊息：Messages.java

**`backend/src/main/java/com/wabisabi/library/common/Messages.java`**

```java
package com.wabisabi.library.common;

/**
 * 所有提示訊息集中在這裡（文字來自 BDD.md）。
 * 要改文字只改這一個檔案，其他類別一律寫 Messages.XXX，不要直接寫中文字串。
 */
public final class Messages {

	private Messages() {
		// 只放常數，不需要建立物件
	}

	// ===== 書籍查詢 =====
	public static final String ISBN_REQUIRED = "請輸入 ISBN 碼";
	public static final String ISBN_INVALID = "ISBN 碼格式錯誤或無效";
	public static final String BOOK_NOT_FOUND = "找不到此書籍";
	public static final String BOOK_LOOKUP_FAILED = "查詢失敗，請稍後再試";

	// ===== 登入 / 註冊 =====
	public static final String NICKNAME_REQUIRED = "請輸入暱稱";
	public static final String MOBILE_REQUIRED = "請輸入手機號碼";
	public static final String NICKNAME_INVALID = "暱稱僅限英文、數字、- 與 _";
	public static final String NICKNAME_TOO_LONG = "暱稱長度不可超過 20 個字元";
	public static final String MOBILE_INVALID = "請輸入有效的手機號碼格式 (10碼)";
	public static final String NICKNAME_MOBILE_MISMATCH = "暱稱與手機號碼不符";
	public static final String NICKNAME_TAKEN = "此暱稱已被使用";
	public static final String LOGIN_SUCCESS = "登入成功";
	public static final String LOGOUT_SUCCESS = "已成功登出";
	/** 未登入呼叫需要登入的 API（401） */
	public static final String LOGIN_REQUIRED = "請先註冊/登入";

	// ===== 收藏 =====
	public static final String FAVORITE_ADDED = "已成功加入收藏";
	public static final String FAVORITE_DUPLICATE = "此書籍已在收藏清單中，請勿重複收藏";
	public static final String FAVORITE_REMOVED = "已移除收藏";
	/** 刪除時找不到收藏，或收藏不是自己的（BDD 未定義，計畫階段補充） */
	public static final String FAVORITE_NOT_FOUND = "找不到此收藏";

	// ===== 通用（BDD 未定義，計畫階段補充） =====
	/** 程式沒預料到的錯誤（500） */
	public static final String SERVER_ERROR = "系統發生錯誤，請稍後再試";
	/** 網址不存在、HTTP 方法不對、JSON 格式壞掉等 Spring 自己擋下的請求 */
	public static final String REQUEST_FAILED = "無法處理此請求";
}
```

**白話解釋**
- `public static final String`：「公開的、屬於類別本身的、不可改的字串」，也就是常數。用法：`Messages.BOOK_NOT_FOUND`。
- `private Messages() {}`：把建構子設成私有，別人就不能 `new Messages()`。這個類別只是「訊息清單」，不需要物件。
- 為什麼要集中？想改文字時只改這裡；Service 裡寫的是有意義的名字（`BOOK_NOT_FOUND`），比直接寫中文更不容易打錯字。
- 這次就把後面步驟會用到的訊息一次列齊，方便一眼看完整份清單。
- 標註「BDD 未定義」的 4 則（`LOGIN_REQUIRED`、`FAVORITE_NOT_FOUND`、`SERVER_ERROR`、`REQUEST_FAILED`）是計畫階段補充的。
- 前端的提示文字之後會集中在 `frontend/src/messages.js`（步驟 6）。

### 3-2 預料中的錯誤：ApiException.java

**`backend/src/main/java/com/wabisabi/library/exception/ApiException.java`**

```java
package com.wabisabi.library.exception;

import org.springframework.http.HttpStatus;

/**
 * 「預料中的錯誤」：例如 ISBN 格式錯誤、找不到書、重複收藏。
 * 丟出時帶上 HTTP 狀態碼和要給使用者看的訊息，
 * GlobalExceptionHandler 會把它轉成 {"message": "..."} 回傳給前端。
 *
 * 用法：throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);
 */
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	public ApiException(HttpStatus status, String message) {
		super(message);
		this.status = status;
	}

	public HttpStatus getStatus() {
		return status;
	}
}
```

**白話解釋**
- `extends RuntimeException`：繼承「執行期例外」。好處是丟出時不用在每個方法上寫 `throws`，程式比較乾淨。
- 它多帶了一個 `status`（HTTP 狀態碼），客服中心就知道要回 400、404 還是 409。
- `super(message)`：把訊息交給父類別保存，之後用 `e.getMessage()` 就能取回。
- 整個專案**只有這一個**自訂錯誤類別給 Controller 使用，新手只要記住它就好。

### 3-3 統一的訊息回應：MessageResponse.java

**`backend/src/main/java/com/wabisabi/library/dto/MessageResponse.java`**

```java
package com.wabisabi.library.dto;

/**
 * 只有一段訊息的回應，轉成 JSON 後長這樣：{"message": "找不到此書籍"}
 * 錯誤回應、登入成功、加入收藏成功等都用它。
 */
public class MessageResponse {

	private String message;

	public MessageResponse() {
	}

	public MessageResponse(String message) {
		this.message = message;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
}
```

**白話解釋**
- Spring 會用 **Jackson**（內建的 JSON 工具）把物件轉成 JSON。它看的是 **getter**：有 `getMessage()`，JSON 就會有 `"message"` 欄位。
- 所以 DTO 一定要寫 getter，否則 JSON 會是空的 `{}`。

### 3-4 全域例外處理：GlobalExceptionHandler.java

**`backend/src/main/java/com/wabisabi/library/exception/GlobalExceptionHandler.java`**

```java
package com.wabisabi.library.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.MessageResponse;

/**
 * 全域例外處理：所有 Controller 丟出來、沒人接住的例外，最後都會來到這裡，
 * 統一轉成 {"message": "..."} 的 JSON 回傳。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** 1. 我們自己丟的「預料中的錯誤」：狀態碼和訊息照它帶來的回傳 */
	@ExceptionHandler(ApiException.class)
	public ResponseEntity<MessageResponse> handleApiException(ApiException e) {
		return ResponseEntity.status(e.getStatus()).body(new MessageResponse(e.getMessage()));
	}

	/** 2. 請求內容不是正確的 JSON（例如少了括號） */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<MessageResponse> handleBadJson(HttpMessageNotReadableException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new MessageResponse(Messages.REQUEST_FAILED));
	}

	/** 3. 其他所有例外 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<MessageResponse> handleOther(Exception e) {
		// Spring 自己擋下的請求（網址不存在 404、HTTP 方法不對 405 等）會帶著狀態碼，照用
		if (e instanceof ErrorResponse errorResponse) {
			HttpStatusCode status = errorResponse.getStatusCode();
			return ResponseEntity.status(status).body(new MessageResponse(Messages.REQUEST_FAILED));
		}
		// 真正沒預料到的錯誤：把完整錯誤印在後端主控台方便除錯，前端只看到通用訊息
		log.error("未預期的錯誤", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new MessageResponse(Messages.SERVER_ERROR));
	}
}
```

**白話解釋**
- `@RestControllerAdvice`：「給所有 Controller 的建議」。貼上它，這個類別就變成全站的客服中心。
- `@ExceptionHandler(ApiException.class)`：「遇到 `ApiException` 就交給這個方法處理」。
- Spring 會挑**最精確**的方法：丟出 `ApiException` 就走第 1 個方法，而不是第 3 個（`Exception` 是所有例外的祖先，最籠統）。
- `ResponseEntity`：可以同時設定「狀態碼」和「內容」的回應。`ResponseEntity.status(404).body(...)` 就是「回 404，內容是這個物件」。
- 第 3 個方法的 `instanceof ErrorResponse`：網址打錯（404）、用錯 HTTP 方法（405）這類錯誤是 Spring 自己擋下的，它們本身就帶著正確的狀態碼，直接沿用就好，不要誤報成 500。
- `log.error("未預期的錯誤", e)`：把完整的錯誤堆疊印在後端主控台。**前端只看到通用訊息，細節留給開發者看**，這也是安全上的好習慣。

### 3-5 書籍回應 DTO：BookResponse.java

**`backend/src/main/java/com/wabisabi/library/dto/BookResponse.java`**

```java
package com.wabisabi.library.dto;

import com.wabisabi.library.entity.Book;

/**
 * 回傳給前端的書籍資料。轉成 JSON 後長這樣：
 * {"isbn": "9789861343722", "title": "...", "author": "...", "publishDate": "2020-05-01"}
 */
public class BookResponse {

	private String isbn;
	private String title;
	private String author;
	private String publishDate;

	public BookResponse() {
	}

	/** 從 Entity 複製資料過來 */
	public BookResponse(Book book) {
		this.isbn = book.getIsbn();
		this.title = book.getTitle();
		this.author = book.getAuthor();
		this.publishDate = book.getPublishDate();
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getPublishDate() {
		return publishDate;
	}

	public void setPublishDate(String publishDate) {
		this.publishDate = publishDate;
	}
}
```

**白話解釋**
- `BookResponse(Book book)`：從 Entity「抄」一份資料到包裝盒。Controller 回傳它，Jackson 轉成 JSON：
  `{"isbn":"9789861343722","title":"侘寂：尋找日常中的不完美之美","author":"雷納·克魯克","publishDate":"2020-05-01"}`

### 3-6 Google 無法使用：GoogleBooksUnavailableException.java

**`backend/src/main/java/com/wabisabi/library/client/GoogleBooksUnavailableException.java`**

```java
package com.wabisabi.library.client;

/**
 * Google Books 無法使用：連不上、逾時、回傳錯誤狀態碼（例如 429 查詢太頻繁）或回傳內容看不懂。
 * BookService 接到它之後，會回給前端「查詢失敗，請稍後再試」（503）。
 */
public class GoogleBooksUnavailableException extends RuntimeException {

	public GoogleBooksUnavailableException(Throwable cause) {
		super("Google Books 無法使用", cause);
	}
}
```

**白話解釋**
- 為什麼不在 GoogleBooksClient 裡直接丟 `ApiException(503)`？因為 Client 的工作只是「跟 Google 講電話」，不該決定要回給使用者什麼訊息，那是 Service 的工作。分清楚之後，測試時也能精準模擬「Google 斷線」的情境。

### 3-7 呼叫 Google Books：GoogleBooksClient.java

**`backend/src/main/java/com/wabisabi/library/client/GoogleBooksClient.java`**

```java
package com.wabisabi.library.client;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;

/**
 * 呼叫 Google Books API，用 ISBN 查書。
 * 不使用 API 金鑰：匿名呼叫和全世界的匿名使用者共用每日額度，額度用完時 Google 會回 429，
 * 這時我們回給前端「查詢失敗，請稍後再試」。
 *
 * 呼叫的網址：https://www.googleapis.com/books/v1/volumes?q=isbn:9789861343722
 */
@Component
public class GoogleBooksClient {

	private static final Logger log = LoggerFactory.getLogger(GoogleBooksClient.class);

	private final RestClient restClient;

	public GoogleBooksClient(RestClient.Builder builder) {
		// 設定逾時：Google 連不上時最多等幾秒就放棄，不會讓使用者一直卡在「查詢中...」
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(3));
		requestFactory.setReadTimeout(Duration.ofSeconds(5));

		this.restClient = builder
				.baseUrl("https://www.googleapis.com/books/v1")
				.requestFactory(requestFactory)
				.build();
	}

	/**
	 * 用 ISBN 查書。
	 *
	 * @return 查到 → 裝著 Book 的 Optional；Google 沒有這本書 → 空的 Optional
	 * @throws GoogleBooksUnavailableException Google 無法使用時
	 */
	public Optional<Book> findByIsbn(String isbn) {
		JsonNode root;
		try {
			root = restClient.get()
					.uri("/volumes?q=isbn:{isbn}", isbn)
					.retrieve()
					.body(JsonNode.class);
		} catch (RestClientException e) {
			// 把原因印在後端主控台（例如 429 Too Many Requests、Connect timed out），方便除錯
			log.warn("Google Books 查詢失敗（ISBN {}）：{}", isbn, e.getMessage());
			throw new GoogleBooksUnavailableException(e);
		}
		return toBook(isbn, root);
	}

	/**
	 * 把 Google 回傳的 JSON 轉成 Book。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * Google 回傳的 JSON 大概長這樣（只列出我們用到的部分）：
	 * {
	 *   "totalItems": 1,
	 *   "items": [
	 *     { "volumeInfo": { "title": "書名", "subtitle": "副標題",
	 *                       "authors": ["作者甲", "作者乙"], "publishedDate": "2020-05" } }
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

		JsonNode info = items.path(0).path("volumeInfo");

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
		return Optional.of(new Book(isbn, limit(title, 255), limit(String.join("、", authors), 255),
				limit(publishDate, 20)));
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
```

**白話解釋**
- `RestClient.Builder builder`：Spring Boot 已經準備好的 RestClient「組裝器」（內建 Jackson 轉換功能），我們只要設定網址和逾時再 `build()`。
- **逾時（timeout）**：
  - `setConnectTimeout(3 秒)`：撥電話 3 秒沒人接就掛斷。
  - `setReadTimeout(5 秒)`：接通了但對方 5 秒都不說話也掛斷。
  沒設定的話，網路異常時使用者可能要等很久。
- `.uri("/volumes?q=isbn:{isbn}", isbn)`：`{isbn}` 是佔位符號，會換成實際的 ISBN，並自動處理特殊字元。
- `.retrieve().body(JsonNode.class)`：送出請求，把回傳的 JSON 讀成 `JsonNode`（一棵可以一層一層往下走的樹）。
- **`retrieve()` 遇到 4xx/5xx 會自動丟出 `RestClientException`**；連不上、逾時也是丟這個。所以只要接住它，就能處理所有「Google 無法使用」的情況，包括 **429 Too Many Requests**（查詢太頻繁／額度用完）。
- `JsonNode.path("items")`：往下走一層。欄位不存在時**不會**回傳 `null`，而是回傳一個「MissingNode」（空節點），所以可以放心一直 `.path().path()` 往下走，不會出現 NullPointerException。
- `asString()`：取出文字。⚠️ **Jackson 3 的新名字**；Jackson 2 的教學寫 `asText()`（3.x 仍可用但已不建議）。
- `import tools.jackson.databind.JsonNode;`：⚠️ **Jackson 3 的 package 是 `tools.jackson`**，Jackson 2 是 `com.fasterxml.jackson`。
- `toBook` 刻意寫成 `static` 而且不加 `private`（package 層級可見），同一個 package 的單元測試才能直接餵假 JSON 給它。
- `limit(...)`：Google 偶爾會有超長的書名或作者清單，截斷到欄位上限，避免存檔失敗。

### 3-8 查書規則：BookService.java

**`backend/src/main/java/com/wabisabi/library/service/BookService.java`**

```java
package com.wabisabi.library.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.GoogleBooksUnavailableException;
import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.BookResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;

/**
 * 書籍查詢的規則都在這裡。
 */
@Service
public class BookService {

	private final BookRepository bookRepository;
	private final GoogleBooksClient googleBooksClient;

	public BookService(BookRepository bookRepository, GoogleBooksClient googleBooksClient) {
		this.bookRepository = bookRepository;
		this.googleBooksClient = googleBooksClient;
	}

	/**
	 * 用 ISBN 查書。順序：
	 * 1. 去除前後空白，檢查是不是空的、是不是 13 碼數字
	 * 2. 先查本機 books 表，有就直接回傳
	 * 3. 本機沒有 → 問 Google Books；查到就存回本機再回傳
	 */
	public BookResponse findByIsbn(String rawIsbn) {
		String isbn = (rawIsbn == null) ? "" : rawIsbn.trim();

		// 1. 格式檢查（正常情況前端已經擋掉空白，這裡是第二道防線）
		if (isbn.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_REQUIRED);
		}
		if (!isbn.matches("[0-9]{13}")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_INVALID);
		}

		// 2. 先查本機
		Optional<Book> localBook = bookRepository.findById(isbn);
		if (localBook.isPresent()) {
			return new BookResponse(localBook.get());
		}

		// 3. 本機沒有，問 Google Books
		Optional<Book> googleBook;
		try {
			googleBook = googleBooksClient.findByIsbn(isbn);
		} catch (GoogleBooksUnavailableException e) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Messages.BOOK_LOOKUP_FAILED);
		}
		if (googleBook.isEmpty()) {
			throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);
		}

		// 查到了：存回本機，下次就不用再問 Google
		Book saved = bookRepository.save(googleBook.get());
		return new BookResponse(saved);
	}
}
```

**白話解釋**
- `@Service`：跟 `@Component` 一樣讓 Spring 管理，只是名字更清楚地表示「這是放規則的地方」。
- `isbn.matches("[0-9]{13}")`：**正規表示式（Regular Expression）**，用來描述「字串長什麼樣子」。
  - `[0-9]`：一個 0～9 的數字
  - `{13}`：剛好 13 個
  - `matches` 要求**整個字串**都符合，所以 `978986134372`（12 碼）和 `INVALID_ISBN` 都不會通過。
- 檢查順序就是設計決策 1、2 的順序：格式 → 本機 → Google。
- `try { ... } catch (GoogleBooksUnavailableException e) { throw new ApiException(503, ...); }`：把「Google 出問題」翻譯成「給使用者看的訊息」。
- `bookRepository.save(...)`：存回本機。下次查同一本書就不用再問 Google，也比較不會碰到 Google 的次數限制。

### 3-9 書籍 API：BookController.java

**`backend/src/main/java/com/wabisabi/library/controller/BookController.java`**

```java
package com.wabisabi.library.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
	 * GET /api/books/9789861343722
	 * 成功 200 + 書籍資料；錯誤由 Service 丟出 ApiException，GlobalExceptionHandler 轉成 400/404/503。
	 */
	@GetMapping("/{isbn}")
	public BookResponse findByIsbn(@PathVariable String isbn) {
		return bookService.findByIsbn(isbn);
	}
}
```

**白話解釋**
- `@RestController`：這個類別的方法回傳值會自動轉成 JSON。
- `@RequestMapping("/api/books")`：這個類別所有 API 的網址都以 `/api/books` 開頭。加 `/api` 是為了不要跟前端頁面網址（`/favorites`、`/profile`）撞名。
- `@GetMapping("/{isbn}")` ＋ `@PathVariable String isbn`：網址 `/api/books/9789861343722` 的最後一段會被拿出來，放進 `isbn` 參數。
- Controller 裡**沒有任何 if**：它只負責轉交，所有規則都在 Service。這就是分層的精神。

### 3-10 測試：BookApiTest.java

**`backend/src/test/java/com/wabisabi/library/BookApiTest.java`**

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.GoogleBooksUnavailableException;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.repository.BookRepository;

/**
 * 需求 1：首頁查詢書籍（GET /api/books/{isbn}）。
 * Google Books 用 Mockito 模擬（@MockitoBean），測試時不會真的連網。
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookApiTest {

	/** Google Books 有收錄、但本機沒有的測試用 ISBN */
	private static final String GOOGLE_ONLY_ISBN = "9780306406157";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BookRepository bookRepository;

	/** 用假的 GoogleBooksClient 取代真的，可以自由決定它要回傳什麼 */
	@MockitoBean
	private GoogleBooksClient googleBooksClient;

	@BeforeEach
	void setUp() {
		// 每個測試開始前，確保這本書不在本機（避免被上一個測試影響）
		bookRepository.deleteById(GOOGLE_ONLY_ISBN);
	}

	@Test
	@DisplayName("Scenario: 成功查詢到存在的書籍資訊")
	void findExistingBook() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "9789861343722"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isbn").value("9789861343722"))
				.andExpect(jsonPath("$.title").value("侘寂：尋找日常中的不完美之美"))
				.andExpect(jsonPath("$.author").value("雷納·克魯克"))
				.andExpect(jsonPath("$.publishDate").value("2020-05-01"));

		// 本機就有，不應該去問 Google
		verify(googleBooksClient, never()).findByIsbn(anyString());
	}

	@Test
	@DisplayName("Scenario: 本機沒有但 Google Books 有收錄的書籍，可查詢並存回本機（出版日期只有年，照原樣顯示）")
	void findBookFromGoogleAndSave() throws Exception {
		when(googleBooksClient.findByIsbn(GOOGLE_ONLY_ISBN))
				.thenReturn(Optional.of(new Book(GOOGLE_ONLY_ISBN, "Google 測試書", "作者甲、作者乙", "2004")));

		mockMvc.perform(get("/api/books/{isbn}", GOOGLE_ONLY_ISBN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Google 測試書"))
				.andExpect(jsonPath("$.author").value("作者甲、作者乙"))
				.andExpect(jsonPath("$.publishDate").value("2004"));

		// 應該已經存進本機 books 表
		Book saved = bookRepository.findById(GOOGLE_ONLY_ISBN).orElseThrow();
		assertThat(saved.getTitle()).isEqualTo("Google 測試書");
		assertThat(saved.getPublishDate()).isEqualTo("2004");
	}

	@Test
	@DisplayName("Scenario: 本機沒有且 Google Books 無法連線時顯示錯誤")
	void googleUnavailable() throws Exception {
		when(googleBooksClient.findByIsbn("9780000000001"))
				.thenThrow(new GoogleBooksUnavailableException(new RuntimeException("模擬連線失敗")));

		mockMvc.perform(get("/api/books/{isbn}", "9780000000001"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("查詢失敗，請稍後再試"))
				.andExpect(jsonPath("$.title").doesNotExist());

		assertThat(bookRepository.existsById("9780000000001")).isFalse();
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 9780000000000 → 找不到此書籍")
	void bookNotFound() throws Exception {
		when(googleBooksClient.findByIsbn("9780000000000")).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/books/{isbn}", "9780000000000"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此書籍"))
				.andExpect(jsonPath("$.title").doesNotExist());
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | INVALID_ISBN → ISBN 碼格式錯誤或無效")
	void invalidIsbnLetters() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "INVALID_ISBN"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"))
				.andExpect(jsonPath("$.title").doesNotExist());

		// 格式錯誤就不該去問 Google
		verify(googleBooksClient, never()).findByIsbn(anyString());
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 978986134372（12 碼）→ ISBN 碼格式錯誤或無效")
	void invalidIsbnTwelveDigits() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "978986134372"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"));
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 空白 → 請輸入 ISBN 碼（後端第二道防線，正常由前端擋下）")
	void blankIsbn() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("請輸入 ISBN 碼"));
	}

	@Test
	@DisplayName("規則：ISBN 前後空白會先去除")
	void isbnIsTrimmed() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "  9789861343722  "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isbn").value("9789861343722"));
	}
}
```

**白話解釋**
- **MockMvc**：「模擬的瀏覽器」。不用真的啟動伺服器，就能發送 HTTP 請求並檢查回應。
- `@AutoConfigureMockMvc`：請 Spring 準備好 MockMvc。⚠️ **4.x 的 package 是 `org.springframework.boot.webmvc.test.autoconfigure`**。
- `@MockitoBean`：用替身取代 Spring 裡真正的 `GoogleBooksClient`。⚠️ **3.x 教學寫 `@MockBean`，4.x 已移除，要改用 `@MockitoBean`**。
- `when(替身.方法(參數)).thenReturn(結果)`：寫劇本，「有人這樣問你，你就這樣回答」。
- `thenThrow(...)`：劇本改成「有人問你，你就假裝斷線」。
- `verify(替身, never()).findByIsbn(anyString())`：事後檢查「替身完全沒被呼叫過」。用來證明本機有書時真的沒去問 Google。
- `jsonPath("$.title")`：從回應 JSON 取出 `title` 欄位。`$` 代表整個 JSON 的最外層。
- `doesNotExist()`：確認回應**沒有**書籍資料，對應 BDD 的「頁面不應顯示任何書籍詳細資訊」。
- `@BeforeEach`：每個測試開始前都會執行一次。先把測試用的書刪掉，每個測試就都從同樣的狀態開始。
- `@DisplayName`：測試報告上的名字，標註對應的 BDD Scenario。

### 3-11 測試：GoogleBooksClientTest.java

**`backend/src/test/java/com/wabisabi/library/client/GoogleBooksClientTest.java`**

```java
package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 單元測試：檢查「Google 回傳的 JSON → Book」的轉換規則（設計決策 12）。
 * 不啟動 Spring、不連網，直接餵假的 JSON 字串給 toBook。
 */
class GoogleBooksClientTest {

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private Optional<Book> parse(String json) {
		JsonNode root = jsonMapper.readTree(json);
		return GoogleBooksClient.toBook("9780306406157", root);
	}

	@Test
	@DisplayName("書名只取 title，多位作者用「、」連接，出版日期照原樣")
	void mapsFields() {
		Optional<Book> book = parse("""
				{"totalItems": 1, "items": [{"volumeInfo": {
				  "title": "主書名", "subtitle": "副標題",
				  "authors": ["作者甲", "作者乙", "作者丙"],
				  "publishedDate": "2020-05"
				}}]}
				""");

		assertThat(book).isPresent();
		assertThat(book.get().getIsbn()).isEqualTo("9780306406157");
		assertThat(book.get().getTitle()).isEqualTo("主書名");
		assertThat(book.get().getAuthor()).isEqualTo("作者甲、作者乙、作者丙");
		assertThat(book.get().getPublishDate()).isEqualTo("2020-05");
	}

	@Test
	@DisplayName("出版日期只有年份時照原樣")
	void yearOnlyDate() {
		Optional<Book> book = parse("""
				{"items": [{"volumeInfo": {"title": "書", "authors": ["某人"], "publishedDate": "2004"}}]}
				""");
		assertThat(book.get().getPublishDate()).isEqualTo("2004");
	}

	@Test
	@DisplayName("沒有作者或出版日期時存空字串")
	void missingAuthorAndDate() {
		Optional<Book> book = parse("""
				{"items": [{"volumeInfo": {"title": "只有書名"}}]}
				""");
		assertThat(book.get().getAuthor()).isEmpty();
		assertThat(book.get().getPublishDate()).isEmpty();
	}

	@Test
	@DisplayName("Google 查無資料（totalItems 0、沒有 items）→ 查不到")
	void noItems() {
		assertThat(parse("""
				{"kind": "books#volumes", "totalItems": 0}
				""")).isEmpty();
	}

	@Test
	@DisplayName("沒有書名 → 當作查不到")
	void missingTitle() {
		assertThat(parse("""
				{"items": [{"volumeInfo": {"authors": ["某人"]}}]}
				""")).isEmpty();
	}
}
```

**白話解釋**
- 這是**單元測試**：沒有 `@SpringBootTest`，不啟動 Spring、不連網，只測 `toBook` 這一個方法，所以跑得非常快（0.02 秒）。
- 為什麼需要它？`BookApiTest` 裡的 GoogleBooksClient 整個被替身取代，「JSON → Book」的轉換規則完全沒被測到，所以另外補上。
- `"""` ... `"""`：Java 的**文字區塊（Text Block）**，可以直接寫多行字串，不用一直加 `\n` 和 `+`。
- 放在 `com.wabisabi.library.client` package，才能呼叫 package 層級可見的 `toBook`。

### 對應的 Scenario

| BDD Scenario | 狀態 | 測試方法 |
|---|---|---|
| 成功查詢到存在的書籍資訊 | ✅ 後端通過 | `findExistingBook` |
| 本機沒有但 Google Books 有收錄的書籍，可查詢並存回本機 | ✅ 後端通過（Mock） | `findBookFromGoogleAndSave`、`GoogleBooksClientTest` |
| 本機沒有且 Google Books 無法連線時顯示錯誤 | ✅ 後端通過 | `googleUnavailable` |
| 輸入無效或不存在的 ISBN 碼：9780000000000 | ✅ 後端通過（Mock） | `bookNotFound` |
| 輸入無效或不存在的 ISBN 碼：INVALID_ISBN | ✅ 後端通過 | `invalidIsbnLetters` |
| 輸入無效或不存在的 ISBN 碼：978986134372 | ✅ 後端通過 | `invalidIsbnTwelveDigits` |
| 輸入無效或不存在的 ISBN 碼：空白 | 🔸 由前端處理（步驟 7）；後端有第二道防線 | `blankIsbn` |

「頁面應顯示…」「顯示加入收藏按鈕」這些畫面部分，會在步驟 7 做首頁時一起驗證。

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-16）：
```
Tests run: 8, Failures: 0, Errors: 0 -- in BookApiTest
Tests run: 5, Failures: 0, Errors: 0 -- in GoogleBooksClientTest
Tests run: 3, Failures: 0, Errors: 0 -- in DataSeederTest
Tests run: 1, Failures: 0, Errors: 0 -- in LibraryApplicationTests
```

**驗證 2：啟動程式，用 curl 實際呼叫**
先啟動後端：
```bash
cd backend
./mvnw spring-boot:run
```
再開另一個終端機視窗：
```bash
curl http://localhost:8080/api/books/9789861343722
```
`curl` 是命令列版的「瀏覽器」，可以直接送請求給 API。（也可以直接用瀏覽器打開這個網址。）

實測結果（2026-10-16，連 MySQL）：

| 請求 | 回應 | 說明 |
|---|---|---|
| `/api/books/9789861343722` | 200 `{"author":"雷納·克魯克","isbn":"9789861343722","publishDate":"2020-05-01","title":"侘寂：尋找日常中的不完美之美"}` | 中文從 MySQL 讀出來正常 ✅ |
| `/api/books/%209789863980315%20`（前後有空白） | 200 `提問的設計` | 空白有去掉 ✅ |
| `/api/books/INVALID_ISBN` | 400 `{"message":"ISBN 碼格式錯誤或無效"}` | ✅ |
| `/api/books/978986134372` | 400 `{"message":"ISBN 碼格式錯誤或無效"}` | ✅ |
| `/api/nothing` | 404 `{"message":"無法處理此請求"}` | 全域例外處理接住 Spring 的 404 ✅ |
| `POST /api/books/9789861343722` | 405 `{"message":"無法處理此請求"}` | 全域例外處理接住 405 ✅ |
| `/api/books/9780134685991`（本機沒有） | 503 `{"message":"查詢失敗，請稍後再試"}` | 見下方說明 |

**關於 503：不帶金鑰時 Google 一律回 429**
實測當天呼叫 Google Books 一律收到 503。後端主控台印出原因：
```
WARN ... GoogleBooksClient : Google Books 查詢失敗（ISBN 9780134685991）：429 Too Many Requests:
  "Quota exceeded for quota metric 'Queries' and limit 'Queries per day' ..."
```
我們的程式把它轉成「查詢失敗，請稍後再試」，這正是設計上的行為。但「Google 真的查到書並存回本機」這條路徑，當時無法用真實網路驗證，只靠 Mock 測試保證。

> ⚠️ **更正（2026-10-19）**：這裡原本寫「匿名呼叫和全世界共用每日額度，通常隔天會重置」，**這個判斷是錯的**。
> 連續幾天再測，Google 回應的詳細內容裡有一行 `"quota_limit_value": "0"`，代表 **Google 給不帶金鑰的呼叫的每日上限就是 0**，不是「用完了」，所以不管等多久都會是 429。
> 解法是申請免費的 API 金鑰，見[步驟 12](#步驟-12google-books-api-金鑰)。（上方程式碼註解裡「共用每日額度」的說法也一併以步驟 12 為準。）

---

## 步驟 4：登入/註冊、Session 與攔截器

### 目標
1. `POST /api/auth/login`：登入/註冊合一，依 BDD 的順序驗證。
2. 登入成功後用 **Session** 記住「你是誰」。
3. 寫一個 **攔截器（LoginInterceptor）**，擋下沒登入就想用收藏、個人資料、登出 API 的請求，回 401。
4. `GET /api/auth/me`（個人頁、判斷登入狀態用）和 `POST /api/auth/logout`。

### ⚠️ 先說清楚這個設計的限制
- **沒有密碼**：只要知道某人的暱稱和手機就能登入他的帳號。這是作業的簡化設計，**真實網站絕對不能這樣做**。
- **沒有 CSRF 防護**：CSRF（跨站請求偽造）是指壞網站趁你登入中，偷偷用你的身分送請求（例如在它的頁面藏一個表單，把你的收藏刪掉）。Spring Security 內建防護，但本專案為了簡單沒有用。**此做法僅適合練習與作業，正式上線需補強**（例如改用 Spring Security，或設定 Cookie 的 `SameSite` 屬性並加上 CSRF Token）。

### 名詞先解釋：Session 是什麼？

**問題：HTTP 是「健忘」的。** 瀏覽器每送一次請求，伺服器都當作第一次見面。你剛登入完，下一個請求伺服器就不記得你了。

**解法：Session（工作階段）。比喻：健身房的置物櫃手環。**
1. 你第一次到櫃台報到（登入）。櫃台確認身分後，在後面的櫃子開一格（**Session**），把你的會員編號放進去，再給你一個寫著櫃號的手環（**Session ID**）。
2. 手環就是瀏覽器的 **Cookie**：`JSESSIONID=8F3A...`。之後瀏覽器每次送請求都會**自動**戴著它。
3. 你要進重訓區（呼叫收藏 API）時，門口的人看一下手環號碼，打開那格櫃子，就知道「這是會員 1 號」。
4. 離開時歸還手環（**登出**），櫃台把那格清空（`session.invalidate()`）。舊手環號碼就沒用了。

**對應到程式碼：**
| 健身房 | 程式 |
|---|---|
| 開一格櫃子 | `request.getSession()` |
| 放會員編號進去 | `session.setAttribute("loginUserId", 1L)` |
| 從櫃子拿出會員編號 | `session.getAttribute("loginUserId")` |
| 手環 | Cookie `JSESSIONID`（Tomcat 自動處理，我們不用寫） |
| 清空櫃子 | `session.invalidate()` |

**重點：櫃子在伺服器那邊，瀏覽器只拿到號碼。** 所以使用者沒辦法自己改成「我是會員 2 號」。這也是為什麼 Controller **一律從 Session 取會員 id，絕不相信前端傳來的 user_id**：前端送來的任何東西都可能被竄改。

**為什麼登入時要換 Session ID（`request.changeSessionId()`）？**
防止「**Session 固定攻擊**」。比喻：壞人先去櫃台領了一個手環，想辦法塞給你戴上；你戴著它登入，櫃子裡就放了你的會員編號，壞人拿著同號碼的手環也能進去。登入成功時**換一個新號碼**，壞人手上的舊號碼就失效了。

### 名詞先解釋：攔截器（Interceptor）是什麼？

**比喻：大樓門口的警衛。** 每個請求在走進 Controller（辦公室）之前，都要先經過警衛。警衛只問一件事：「你的 Session 裡有會員編號嗎？」
- 有 → 放行（`return true`），請求繼續走到 Controller。
- 沒有 → 擋下來，直接回 401「請先註冊/登入」，Controller 完全不會被執行。

**為什麼不在每個 Controller 方法裡自己檢查？** 收藏有 3 支 API、加上 me 和 logout 共 5 支。每支都寫一樣的檢查，很容易漏掉一支，漏掉的那支就成了安全漏洞。交給一個警衛統一把關，**規則只寫一次**。

```
請求 ──▶ LoginInterceptor（警衛）──▶ Controller ──▶ Service ──▶ Repository
            │
            └─ 沒登入 → throw ApiException(401) ──▶ GlobalExceptionHandler ──▶ {"message":"請先註冊/登入"}
```

**401 和 403 的差別**
- 401 Unauthorized：「我不知道你是誰」，也就是**沒登入**。
- 403 Forbidden：「我知道你是誰，但你沒有權限」。

本專案未登入一律回 401。前端收到 401 時只會顯示提示，**後端不會把你導向任何登入頁**：API 只回資料，換頁是前端的工作。

### 建立或修改的檔案
```
backend/src/main/java/com/wabisabi/library/
├── common/SessionKeys.java          新增：Session 裡存資料用的名字
├── dto/LoginRequest.java            新增：登入請求 {"nickname","mobile"}
├── dto/LoginResponse.java           新增：登入成功回應
├── dto/UserResponse.java            新增：會員資料回應
├── repository/UserRepository.java   修改：加上 existsByNicknameLower
├── service/UserService.java         新增：登入/註冊規則與欄位驗證
├── controller/AuthController.java   新增：login / me / logout
├── config/LoginInterceptor.java     新增：門口警衛
└── config/WebConfig.java            新增：設定警衛要守哪些網址
backend/src/test/java/com/wabisabi/library/
└── AuthApiTest.java                 新增：19 個測試
```

### 4-1 Session 的鑰匙名稱：SessionKeys.java

**`backend/src/main/java/com/wabisabi/library/common/SessionKeys.java`**

```java
package com.wabisabi.library.common;

/**
 * Session 裡存放資料用的「名字」。集中寫在這裡，存和取才不會因為拼錯字而對不上。
 */
public final class SessionKeys {

	private SessionKeys() {
	}

	/** 登入者的會員 id（Long） */
	public static final String USER_ID = "loginUserId";
}
```

**白話解釋**
- Session 就像一個 `Map`，用「名字」存取資料。存的時候寫 `"loginUserId"`、取的時候寫成 `"loginUserID"`，就會永遠拿到 `null`，而且很難發現。所以名字集中寫成常數，存取兩邊都用 `SessionKeys.USER_ID`。

### 4-2 請求與回應的 DTO

**`backend/src/main/java/com/wabisabi/library/dto/LoginRequest.java`**

```java
package com.wabisabi.library.dto;

/**
 * 登入/註冊時前端送來的資料：{"nickname": "Cooqle", "mobile": "0900123456"}
 * Jackson 會用 setter 把 JSON 的值填進來。
 */
public class LoginRequest {

	private String nickname;
	private String mobile;

	public LoginRequest() {
	}

	public LoginRequest(String nickname, String mobile) {
		this.nickname = nickname;
		this.mobile = mobile;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/dto/LoginResponse.java`**

```java
package com.wabisabi.library.dto;

import com.wabisabi.library.entity.User;

/**
 * 登入成功的回應：{"message": "登入成功", "nickname": "Cooqle", "mobile": "0900123456"}
 * 前端拿到暱稱後，就能馬上更新導覽列的「Cooqle (個人頁)」。
 */
public class LoginResponse {

	private String message;
	private String nickname;
	private String mobile;

	public LoginResponse() {
	}

	public LoginResponse(String message, User user) {
		this.message = message;
		this.nickname = user.getNickname();
		this.mobile = user.getMobile();
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/dto/UserResponse.java`**

```java
package com.wabisabi.library.dto;

import com.wabisabi.library.entity.User;

/**
 * 回傳給前端的會員資料（GET /api/auth/me）：{"nickname": "Cooqle", "mobile": "0900123456"}
 * 不包含 id、nickname_lower 這些前端用不到的欄位。
 */
public class UserResponse {

	private String nickname;
	private String mobile;

	public UserResponse() {
	}

	public UserResponse(User user) {
		this.nickname = user.getNickname();
		this.mobile = user.getMobile();
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}
}
```

**白話解釋**
- `LoginRequest`：前端送來的 JSON 會被 Jackson 「倒進」這個物件。Jackson 先 `new LoginRequest()`（所以要有空的建構子），再呼叫 `setNickname(...)`、`setMobile(...)`。
- `LoginResponse` 多帶了 `nickname`：前端登入後馬上就能把導覽列改成「Cooqle (個人頁)」，不用再多問一次。
- 這三個 DTO 都**不包含會員 id**：前端不需要知道，也就不會有人拿它來假冒別人。

### 4-3 Repository 加一個方法

**`backend/src/main/java/com/wabisabi/library/repository/UserRepository.java`**（修改後全文）

```java
package com.wabisabi.library.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wabisabi.library.entity.User;

/**
 * 會員的資料庫操作。
 * 繼承 JpaRepository 後，save、findById、count、delete 等常用方法都自動有了。
 */
public interface UserRepository extends JpaRepository<User, Long> {

	/** 用手機號碼找會員。Spring 看方法名稱就會自動產生 SQL：WHERE mobile = ? */
	Optional<User> findByMobile(String mobile);

	/** 這個小寫暱稱有沒有人用過：WHERE nickname_lower = ?，回傳 true / false */
	boolean existsByNicknameLower(String nicknameLower);
}
```

**白話解釋**
- `existsByNicknameLower`：方法名稱拆開讀是「exists（存在嗎）By（條件）NicknameLower（nicknameLower 欄位）」，回傳 `boolean`。只回答「有或沒有」，不用把整筆資料讀出來。

### 4-4 登入/註冊規則：UserService.java

**`backend/src/main/java/com/wabisabi/library/service/UserService.java`**

```java
package com.wabisabi.library.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.LoginRequest;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.UserRepository;

/**
 * 會員的規則：登入/註冊合一（沒有密碼，只用暱稱＋手機）。
 */
@Service
public class UserService {

	/** 暱稱只能是英文字母、數字、- 與 _ */
	private static final String NICKNAME_PATTERN = "^[A-Za-z0-9_-]+$";
	private static final int NICKNAME_MAX_LENGTH = 20;
	/** 手機：剛好 10 碼數字 */
	private static final String MOBILE_PATTERN = "^[0-9]{10}$";

	private final UserRepository userRepository;

	public UserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/**
	 * 登入/註冊合一。判斷順序：
	 * a. 欄位驗證
	 * b. 用手機找會員：找到且暱稱（不分大小寫）相同 → 登入；暱稱不同 → 「暱稱與手機號碼不符」
	 * c. 手機找不到：暱稱已被別人使用 → 「此暱稱已被使用」；否則建立新會員
	 *
	 * @return 登入（或剛註冊）的會員
	 */
	public User login(LoginRequest request) {
		// 先去除前後空白（null 當作空字串）
		String nickname = trim(request.getNickname());
		String mobile = trim(request.getMobile());

		// a. 欄位驗證
		validate(nickname, mobile);

		String nicknameLower = nickname.toLowerCase(Locale.ROOT);

		// b. 用手機找會員
		Optional<User> found = userRepository.findByMobile(mobile);
		if (found.isPresent()) {
			User user = found.get();
			if (user.getNicknameLower().equals(nicknameLower)) {
				return user; // 暱稱相同（不分大小寫）→ 登入
			}
			throw new ApiException(HttpStatus.CONFLICT, Messages.NICKNAME_MOBILE_MISMATCH);
		}

		// c. 手機是新的：檢查暱稱有沒有被別人用走
		if (userRepository.existsByNicknameLower(nicknameLower)) {
			throw new ApiException(HttpStatus.CONFLICT, Messages.NICKNAME_TAKEN);
		}

		// 全新的暱稱＋手機 → 自動註冊
		return userRepository.save(new User(nickname, mobile));
	}

	/** 依 id 取得會員（GET /api/auth/me 用）；找不到回傳空的 Optional */
	public Optional<User> findById(Long id) {
		return userRepository.findById(id);
	}

	/**
	 * 欄位驗證，順序：暱稱空白 → 手機空白 → 暱稱格式 → 暱稱長度 → 手機格式。
	 * 一發現錯誤就丟出例外，所以使用者一次只會看到一則訊息。
	 */
	private void validate(String nickname, String mobile) {
		if (nickname.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.NICKNAME_REQUIRED);
		}
		if (mobile.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.MOBILE_REQUIRED);
		}
		if (!nickname.matches(NICKNAME_PATTERN)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.NICKNAME_INVALID);
		}
		if (nickname.length() > NICKNAME_MAX_LENGTH) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.NICKNAME_TOO_LONG);
		}
		if (!mobile.matches(MOBILE_PATTERN)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.MOBILE_INVALID);
		}
	}

	private String trim(String value) {
		return (value == null) ? "" : value.trim();
	}
}
```

**白話解釋**
- **驗證順序**（計畫階段 Q1 確認）：暱稱空白 → 手機空白 → 暱稱格式 → 暱稱長度 → 手機格式。一發現錯誤就 `throw`，後面的檢查不會執行，所以使用者一次只會看到一則訊息。
- **正規表示式 `^[A-Za-z0-9_-]+$`**：
  - `^` 開頭、`$` 結尾：從頭到尾整串都要符合。
  - `[A-Za-z0-9_-]`：一個英文字母（大小寫）、數字、底線或減號。
  - `+`：一個以上。
  - 所以 `Coo qle`（有空白）、`Cooqle!`（有驚嘆號）、`小明`（中文）都不會通過。
- **為什麼格式排在長度前面？** 輸入一長串中文時，先提示「只能用英文數字」比先說「太長了」更有用，因為改短了還是不合格。
- **`trim()` 去除前後空白**（計畫階段 Q4 確認）：使用者不小心多打的空白不該害他登入失敗。中間的空白（`Coo qle`）不會被去掉，所以照樣算格式錯誤。
- **判斷流程**（設計決策 5）：
  ```
  手機找得到會員嗎？
   ├─ 找得到 ── 小寫暱稱相同？ ── 是 → 登入
   │                         └─ 否 → 409「暱稱與手機號碼不符」
   └─ 找不到 ── 小寫暱稱被用過？ ── 是 → 409「此暱稱已被使用」
                               └─ 否 → 建立新會員 → 登入
  ```
- `409 Conflict`：「你的資料跟現有資料衝突」。
- 新會員註冊後的提示文字跟一般登入一樣是「登入成功」（設計決策 11），所以 Service 只回傳 `User`，不用區分是登入還是剛註冊。

### 4-5 API：AuthController.java

**`backend/src/main/java/com/wabisabi/library/controller/AuthController.java`**

```java
package com.wabisabi.library.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.common.SessionKeys;
import com.wabisabi.library.dto.LoginRequest;
import com.wabisabi.library.dto.LoginResponse;
import com.wabisabi.library.dto.MessageResponse;
import com.wabisabi.library.dto.UserResponse;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 登入/註冊、登出、取得目前登入者。
 * /api/auth/login 公開；/api/auth/me 與 /api/auth/logout 需要登入（由 LoginInterceptor 把關）。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final UserService userService;

	public AuthController(UserService userService) {
		this.userService = userService;
	}

	/**
	 * POST /api/auth/login，內容：{"nickname": "Cooqle", "mobile": "0900123456"}
	 * 成功 200；欄位錯誤 400；暱稱與手機不符、暱稱已被使用 409。
	 */
	@PostMapping("/login")
	public LoginResponse login(@RequestBody LoginRequest loginRequest, HttpServletRequest request) {
		// 1. 驗證並找出（或建立）會員；失敗會丟出 ApiException，下面就不會執行
		User user = userService.login(loginRequest);

		// 2. 取得 Session（沒有就建立一個），再換一個新的 Session ID，防止「Session 固定攻擊」
		HttpSession session = request.getSession();
		request.changeSessionId();

		// 3. 把會員 id 存進 Session：之後的請求就靠它認出「你是誰」
		session.setAttribute(SessionKeys.USER_ID, user.getId());

		return new LoginResponse(Messages.LOGIN_SUCCESS, user);
	}

	/**
	 * GET /api/auth/me：回傳目前登入者的暱稱與手機。
	 * 前端打開網頁時會先呼叫它，判斷「現在有沒有登入」。
	 */
	@GetMapping("/me")
	public UserResponse me(HttpSession session) {
		// 一律從 Session 取得登入者 id，不相信前端傳來的任何 id
		Long userId = (Long) session.getAttribute(SessionKeys.USER_ID);

		User user = userService.findById(userId).orElse(null);
		if (user == null) {
			// Session 裡有 id，但資料庫已經沒有這位會員：清掉 Session，當作未登入
			session.invalidate();
			throw new ApiException(HttpStatus.UNAUTHORIZED, Messages.LOGIN_REQUIRED);
		}
		return new UserResponse(user);
	}

	/** POST /api/auth/logout：清除 Session，回傳「已成功登出」 */
	@PostMapping("/logout")
	public MessageResponse logout(HttpSession session) {
		session.invalidate();
		return new MessageResponse(Messages.LOGOUT_SUCCESS);
	}
}
```

**白話解釋**
- `@RequestBody LoginRequest loginRequest`：把請求內容的 JSON 轉成 `LoginRequest` 物件。
- 方法參數寫 `HttpServletRequest request` 或 `HttpSession session`，Spring 就會自動把目前的請求或 Session 遞進來。
- **login 的順序很重要**：
  1. 先 `userService.login(...)`。驗證失敗會直接丟出例外，**不會**建立 Session。
  2. `request.getSession()`：取得 Session，沒有就建一個。
  3. `request.changeSessionId()`：換新號碼（防 Session 固定攻擊）。櫃子裡的東西不變，只是換號碼。
  4. `session.setAttribute(...)`：把會員 id 放進櫃子。
- **me**：能走到這裡，代表警衛已經確認 Session 裡有 id，所以可以放心直接取。萬一這位會員已經被從資料庫刪掉，就清掉 Session、回 401。
- **logout**：`session.invalidate()` 讓整個 Session 作廢，舊的 `JSESSIONID` 從此無效。
- `(Long) session.getAttribute(...)`：Session 裡存的東西型態都是 `Object`，取出來要**轉型**回 `Long`。

### 4-6 門口警衛：LoginInterceptor.java

**`backend/src/main/java/com/wabisabi/library/config/LoginInterceptor.java`**

```java
package com.wabisabi.library.config;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.common.SessionKeys;
import com.wabisabi.library.exception.ApiException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 登入檢查的「門口警衛」：請求進到 Controller 之前先檢查 Session 裡有沒有會員 id。
 * 沒有 → 丟出 401，請求不會進到 Controller。
 * 要保護哪些網址，在 WebConfig 設定。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		// getSession(false)：只拿「已經存在」的 Session，沒有就回傳 null，不會順手建立新的
		HttpSession session = request.getSession(false);

		if (session == null || session.getAttribute(SessionKeys.USER_ID) == null) {
			// 交給 GlobalExceptionHandler 轉成 401 + {"message": "請先註冊/登入"}
			throw new ApiException(HttpStatus.UNAUTHORIZED, Messages.LOGIN_REQUIRED);
		}
		return true; // true = 放行，繼續往 Controller 走
	}
}
```

**白話解釋**
- `implements HandlerInterceptor`：實作 Spring 的攔截器介面。`preHandle` 的意思是「在 Controller 之前執行」。
- `request.getSession(false)`：
  - `getSession()` 或 `getSession(true)`：沒有就**新建**一個。
  - `getSession(false)`：沒有就回傳 `null`。警衛只是檢查，不該幫沒登入的人開新櫃子，所以用 `false`。
- 擋人的方式是 `throw new ApiException(401, ...)`：攔截器丟出的例外一樣會被 GlobalExceptionHandler 接住，回傳格式跟其他錯誤完全一致。不用自己寫 JSON。
- `@Component`：讓 Spring 管理它，WebConfig 才能用建構子注入拿到它。

### 4-7 設定警衛守哪些門：WebConfig.java

**`backend/src/main/java/com/wabisabi/library/config/WebConfig.java`**

```java
package com.wabisabi.library.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 的設定：在這裡告訴 Spring「LoginInterceptor 要守哪些網址」。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final LoginInterceptor loginInterceptor;

	public WebConfig(LoginInterceptor loginInterceptor) {
		this.loginInterceptor = loginInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(loginInterceptor)
				// 用「白名單式」只列出需要登入的網址：
				// 查書（/api/books/**）和登入（/api/auth/login）必須保持公開，否則沒人能登入
				.addPathPatterns(
						"/api/favorites", // 查詢自己的收藏
						"/api/favorites/**", // 新增、刪除收藏
						"/api/auth/me", // 取得目前登入者
						"/api/auth/logout"); // 登出
	}
}
```

**白話解釋**
- `@Configuration`：「這是設定類別」，Spring 啟動時會讀取它。
- `implements WebMvcConfigurer`：Spring MVC 提供的「設定掛勾」。覆寫 `addInterceptors` 方法，就能把攔截器註冊進去。只寫 `LoginInterceptor` 而沒有註冊的話，它**完全不會執行**。
- **為什麼這樣設定路徑？**
  - 用 `addPathPatterns` **只列出需要登入的網址**，其他網址預設公開。
  - 一定要公開的：`/api/books/**`（未登入也能查書）、`/api/auth/login`（要登入當然不能先要求登入）。如果把攔截器套在 `/api/**` 全部，就沒有人能登入了。
  - `/api/favorites` 和 `/api/favorites/**` 兩個都列：前者是「查詢收藏清單」，後者是 `/api/favorites/add`、`/api/favorites/5` 這類子路徑。`**` 代表「底下任意層」。（其實 `/**` 也包含零層，但兩個都寫比較一目了然。）
  - `/api/auth/me`、`/api/auth/logout`：要知道「你是誰」或「把你登出」，前提當然是已經登入。

### 4-8 測試：AuthApiTest.java

**`backend/src/test/java/com/wabisabi/library/AuthApiTest.java`**

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.wabisabi.library.common.SessionKeys;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.repository.FavoriteRepository;
import com.wabisabi.library.repository.UserRepository;

import tools.jackson.databind.json.JsonMapper;

/**
 * 需求 5～8：登入/註冊、個人頁（/api/auth/me）、登出。
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthApiTest {

	private static final String SEED_MOBILE = "0900123456";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private FavoriteRepository favoriteRepository;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@BeforeEach
	void setUp() {
		// 每個測試都從「只有種子會員 Cooqle」的狀態開始
		favoriteRepository.deleteAll();
		for (User user : userRepository.findAll()) {
			if (!user.getMobile().equals(SEED_MOBILE)) {
				userRepository.delete(user);
			}
		}
	}

	// ===== 小工具 =====

	/** 送出登入請求 */
	private ResultActions login(String nickname, String mobile) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("nickname", nickname, "mobile", mobile));
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** 登入成功後，取出這次登入的 Session（之後的請求帶著它，就等於「已登入」） */
	private MockHttpSession loginAndGetSession(String nickname, String mobile) throws Exception {
		MvcResult result = login(nickname, mobile).andExpect(status().isOk()).andReturn();
		return (MockHttpSession) result.getRequest().getSession(false);
	}

	/** 這次請求結束後，Session 裡有沒有登入者 id */
	private boolean isLoggedIn(MvcResult result) {
		var session = result.getRequest().getSession(false);
		return session != null && session.getAttribute(SessionKeys.USER_ID) != null;
	}

	// ===== 登入 / 註冊 =====

	@Test
	@DisplayName("Scenario: 使用暱稱與手機號碼成功登入")
	void loginSuccess() throws Exception {
		MvcResult result = login("Cooqle", "0900123456")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("登入成功"))
				.andExpect(jsonPath("$.nickname").value("Cooqle"))
				.andReturn();

		Long cooqleId = userRepository.findByMobile(SEED_MOBILE).orElseThrow().getId();
		assertThat(result.getRequest().getSession().getAttribute(SessionKeys.USER_ID)).isEqualTo(cooqleId);
	}

	@Test
	@DisplayName("Scenario: 暱稱大小寫視為相同，可登入同一個帳號")
	void loginCaseInsensitive() throws Exception {
		long countBefore = userRepository.count();

		MvcResult result = login("cooqle", "0900123456")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("登入成功"))
				.andExpect(jsonPath("$.nickname").value("Cooqle")) // 顯示的是註冊時的原樣
				.andReturn();

		assertThat(isLoggedIn(result)).isTrue();
		assertThat(userRepository.count()).isEqualTo(countBefore); // 沒有建立新會員
	}

	@Test
	@DisplayName("Scenario: 使用全新暱稱與手機號碼自動完成註冊並登入")
	void registerNewUser() throws Exception {
		MvcResult result = login("Wabi_Sabi", "0987654321")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("登入成功"))
				.andExpect(jsonPath("$.nickname").value("Wabi_Sabi"))
				.andReturn();

		User created = userRepository.findByMobile("0987654321").orElseThrow();
		assertThat(created.getNickname()).isEqualTo("Wabi_Sabi");
		assertThat(created.getNicknameLower()).isEqualTo("wabi_sabi");
		assertThat(isLoggedIn(result)).isTrue();
	}

	@ParameterizedTest(name = "Scenario Outline: 登入/註冊時輸入無效資料 | 暱稱「{0}」手機「{1}」→ {2}")
	@CsvSource({
			"'',                          0900123456, 請輸入暱稱",
			"Cooqle,                      '',         請輸入手機號碼",
			"Cooqle,                      12345,      請輸入有效的手機號碼格式 (10碼)",
			"小明,                         0900123456, 暱稱僅限英文、數字、- 與 _",
			"Coo qle,                     0900123456, 暱稱僅限英文、數字、- 與 _",
			"Cooqle!,                     0900123456, 暱稱僅限英文、數字、- 與 _",
			"ThisNicknameIsWayTooLong123, 0900123456, 暱稱長度不可超過 20 個字元"
	})
	void invalidInput(String nickname, String mobile, String expectedMessage) throws Exception {
		long countBefore = userRepository.count();

		MvcResult result = login(nickname, mobile)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(expectedMessage))
				.andReturn();

		assertThat(isLoggedIn(result)).isFalse(); // 不應執行登入
		assertThat(userRepository.count()).isEqualTo(countBefore);
	}

	@Test
	@DisplayName("Scenario: 手機號碼已註冊但暱稱不同")
	void mobileExistsButNicknameDiffers() throws Exception {
		long countBefore = userRepository.count();

		MvcResult result = login("Another_One", "0900123456")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("暱稱與手機號碼不符"))
				.andReturn();

		assertThat(isLoggedIn(result)).isFalse();
		assertThat(userRepository.count()).isEqualTo(countBefore);
	}

	@Test
	@DisplayName("Scenario: 手機號碼是新的但暱稱已被使用 (不分大小寫)")
	void nicknameTaken() throws Exception {
		long countBefore = userRepository.count();

		MvcResult result = login("COOQLE", "0955000111")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("此暱稱已被使用"))
				.andReturn();

		assertThat(isLoggedIn(result)).isFalse();
		assertThat(userRepository.count()).isEqualTo(countBefore);
	}

	@Test
	@DisplayName("規則：暱稱與手機前後空白會先去除")
	void inputIsTrimmed() throws Exception {
		login("  Cooqle  ", " 0900123456 ")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nickname").value("Cooqle"));
	}

	@Test
	@DisplayName("規則：暱稱剛好 20 個字元可以註冊，21 個字元不行")
	void nicknameLengthBoundary() throws Exception {
		login("A2345678901234567890", "0911000001").andExpect(status().isOk());
		login("A23456789012345678901", "0911000002")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("暱稱長度不可超過 20 個字元"));
	}

	@Test
	@DisplayName("規則：登入成功後會更換 Session ID（防止 Session 固定攻擊）")
	void sessionIdChangesOnLogin() throws Exception {
		MockHttpSession oldSession = new MockHttpSession();
		String oldId = oldSession.getId();

		String json = jsonMapper.writeValueAsString(Map.of("nickname", "Cooqle", "mobile", "0900123456"));
		MvcResult result = mockMvc.perform(post("/api/auth/login")
				.session(oldSession).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isOk())
				.andReturn();

		assertThat(result.getRequest().getSession().getId()).isNotEqualTo(oldId);
	}

	// ===== 個人頁 =====

	@Test
	@DisplayName("Scenario: 在個人頁面檢視個人資訊（GET /api/auth/me）")
	void meReturnsProfile() throws Exception {
		MockHttpSession session = loginAndGetSession("Cooqle", "0900123456");

		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nickname").value("Cooqle"))
				.andExpect(jsonPath("$.mobile").value("0900123456"));
	}

	@Test
	@DisplayName("Scenario: 未登入使用者嘗試訪問個人頁面被拒絕（API 回 401）")
	void meRequiresLogin() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"))
				.andExpect(jsonPath("$.nickname").doesNotExist());
	}

	// ===== 登出 =====

	@Test
	@DisplayName("Scenario: 在個人頁面登出後無法再查看個人資訊（Session 已清除）")
	void logoutClearsSession() throws Exception {
		MockHttpSession session = loginAndGetSession("Cooqle", "0900123456");

		mockMvc.perform(post("/api/auth/logout").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已成功登出"));

		assertThat(session.isInvalid()).isTrue();

		// 拿舊的 Session 再來，應該被當作未登入
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("規則：未登入時呼叫登出 API 回 401")
	void logoutRequiresLogin() throws Exception {
		mockMvc.perform(post("/api/auth/logout"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));
	}
}
```

**白話解釋**
- `@ParameterizedTest` ＋ `@CsvSource`：**參數化測試**，同一段測試程式跑很多組資料，剛好對應 BDD 的 Scenario Outline（Examples 表格）。每一行是一組「暱稱, 手機, 預期訊息」。
  - `''`（兩個單引號）代表空字串，對應 BDD 表格裡空白的格子。
- `MockHttpSession`：模擬瀏覽器的 Session。登入成功後把它存起來，之後的請求 `.session(session)` 帶著它，就等於「已登入的瀏覽器」。
- `isLoggedIn(result)`：檢查請求結束後 Session 裡有沒有會員 id，對應 BDD 的「系統不應執行登入」。
- `userRepository.count()` 前後比較：對應 BDD 的「系統不應建立新的會員帳號」。
- `@BeforeEach` 清掉種子以外的會員和所有收藏：讓每個測試都從 Background 的狀態開始，測試之間不會互相影響。
- `session.isInvalid()`：確認登出後 Session 真的作廢了。

### 對應的 Scenario

| BDD Scenario | 狀態 | 測試方法 |
|---|---|---|
| 使用暱稱與手機號碼成功登入 | ✅ 後端通過 | `loginSuccess` |
| 暱稱大小寫視為相同，可登入同一個帳號 | ✅ 後端通過 | `loginCaseInsensitive` |
| 使用全新暱稱與手機號碼自動完成註冊並登入 | ✅ 後端通過 | `registerNewUser` |
| 登入/註冊時輸入無效資料（7 組） | ✅ 後端通過 | `invalidInput` ×7 |
| 手機號碼已註冊但暱稱不同 | ✅ 後端通過 | `mobileExistsButNicknameDiffers` |
| 手機號碼是新的但暱稱已被使用 (不分大小寫) | ✅ 後端通過 | `nicknameTaken` |
| 在個人頁面檢視個人資訊 | ✅ 後端 API 通過（畫面在步驟 10） | `meReturnsProfile` |
| 未登入使用者嘗試訪問個人頁面被拒絕 | ✅ 後端 API 回 401（提示與導向在前端，步驟 6） | `meRequiresLogin` |
| 在個人頁面登出後無法再查看收藏內容 | 🔸 部分：登出與 Session 清除已通過；「看不到收藏」在步驟 5 補測 | `logoutClearsSession` |

「跳出提示」「跳轉至首頁」這些畫面行為會在前端步驟驗證。

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-16）：
```
Tests run: 19, Failures: 0, Errors: 0 -- in AuthApiTest
Tests run: 8,  Failures: 0, Errors: 0 -- in BookApiTest
Tests run: 5,  Failures: 0, Errors: 0 -- in GoogleBooksClientTest
Tests run: 3,  Failures: 0, Errors: 0 -- in DataSeederTest
Tests run: 1,  Failures: 0, Errors: 0 -- in LibraryApplicationTests
```

**驗證 2：用 curl 模擬瀏覽器（連 MySQL）**
curl 預設不會記住 Cookie。加上 `-c cookies.txt`（把收到的 Cookie 存起來）和 `-b cookies.txt`（送請求時帶上 Cookie），它就像瀏覽器一樣會「戴手環」。

```bash
# 登入（Cookie 存進 cookies.txt）
curl -c cookies.txt -b cookies.txt -X POST -H "Content-Type: application/json" \
     -d '{"nickname":"cooqle","mobile":"0900123456"}' http://localhost:8080/api/auth/login

# 帶著 Cookie 查詢自己的資料
curl -c cookies.txt -b cookies.txt http://localhost:8080/api/auth/me

# 登出
curl -c cookies.txt -b cookies.txt -X POST http://localhost:8080/api/auth/logout
```

實測結果（2026-10-16）：

| # | 請求 | 回應 |
|---|---|---|
| 1 | 未登入 `GET /api/auth/me` | 401 `{"message":"請先註冊/登入"}` |
| 2 | 登入：暱稱空白 | 400 `{"message":"請輸入暱稱"}` |
| 3 | 登入：暱稱「小明」 | 400 `{"message":"暱稱僅限英文、數字、- 與 _"}` |
| 4 | 登入：手機「12345」 | 400 `{"message":"請輸入有效的手機號碼格式 (10碼)"}` |
| 5 | 登入：Another_One / 0900123456 | 409 `{"message":"暱稱與手機號碼不符"}` |
| 6 | 登入：COOQLE / 0955000111 | 409 `{"message":"此暱稱已被使用"}` |
| 7 | 登入：JSON 格式壞掉 | 400 `{"message":"無法處理此請求"}` |
| 8 | 登入：cooqle / 0900123456 | 200 `{"message":"登入成功","mobile":"0900123456","nickname":"Cooqle"}`，回應標頭有 `Set-Cookie: JSESSIONID=...; Path=/; HttpOnly` |
| 9 | 已登入 `GET /api/auth/me` | 200 `{"mobile":"0900123456","nickname":"Cooqle"}` |
| 10 | 登出 | 200 `{"message":"已成功登出"}` |
| 11 | 登出後 `GET /api/auth/me` | 401 `{"message":"請先註冊/登入"}` |

- 第 8 步的 `HttpOnly`：這個 Cookie 不能被網頁的 JavaScript 讀取，可以降低被惡意程式偷走的風險（Tomcat 預設就會加）。
- 第 8 步輸入小寫 `cooqle`，回應的是原樣 `Cooqle`：暱稱大小寫視為相同 ✅

---

## 步驟 5：收藏 API（加入、清單、刪除）

### 目標
1. `POST /api/favorites/add`：加入收藏（201），重複收藏回 409，書不存在回 404。
2. `GET /api/favorites`：只回傳**自己的**收藏（含書籍資料）。
3. `DELETE /api/favorites/{id}`：只能刪自己的，不存在或不是自己的**一律回 404**。
4. 這 3 支 API 都由步驟 4 的 LoginInterceptor 把關，未登入回 401。

後端到這一步全部完成。

### 名詞先解釋
- **201 Created**：「已建立」。新增資料成功時用它，比 200 更精確。
- **為什麼刪別人的收藏回 404，而不是 403？** 回 403 等於告訴對方「這筆收藏存在，只是不是你的」，等於洩漏了資訊。一律回 404「找不到此收藏」，對方就無從判斷。BDD 允許 403 或 404，計畫階段已確定用 404。
- **「不相信前端」原則**：加入收藏的請求內容只有 `isbn`，**沒有** `userId`。就算有人在 JSON 裡偷塞 `"userId": 2`，後端也完全不看，收藏一律記在 Session 裡的登入者名下。測試 `ignoreUserIdFromClient` 專門驗證這件事。

### 建立或修改的檔案
```
backend/src/main/java/com/wabisabi/library/
├── repository/FavoriteRepository.java          修改：加上 3 個查詢方法
├── dto/AddFavoriteRequest.java                 新增：{"isbn": "..."}
├── dto/FavoriteResponse.java                   新增：收藏清單的一筆
├── service/BookService.java                    修改：抽出 normalizeIsbn() 給收藏共用
├── service/FavoriteService.java                新增：收藏規則
├── controller/FavoriteController.java          新增：3 支收藏 API
└── exception/GlobalExceptionHandler.java       修改：網址參數型態錯誤改回 400
backend/src/test/java/com/wabisabi/library/
└── FavoriteApiTest.java                        新增：13 個測試
```

### 5-1 Repository：FavoriteRepository.java（修改後全文）

**`backend/src/main/java/com/wabisabi/library/repository/FavoriteRepository.java`**

```java
package com.wabisabi.library.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wabisabi.library.entity.Favorite;

/**
 * 收藏的資料庫操作。
 * 方法名稱裡的 UserId 指的是「favorite.user.id」，BookIsbn 指的是「favorite.book.isbn」，
 * Spring 會沿著 @ManyToOne 的關係自動找到對應的欄位（user_id、isbn）。
 */
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

	/** 某位會員的所有收藏，依收藏順序（id 由小到大）排列 */
	List<Favorite> findByUserIdOrderByIdAsc(Long userId);

	/** 這位會員是不是已經收藏過這本書 */
	boolean existsByUserIdAndBookIsbn(Long userId, String isbn);

	/** 找「這個 id、而且屬於這位會員」的收藏；不是他的就找不到 */
	Optional<Favorite> findByIdAndUserId(Long id, Long userId);
}
```

**白話解釋**
- Favorite 裡沒有 `userId` 欄位，只有 `user`（整個 User 物件）。方法名稱寫 `UserId` 時，Spring 會理解成「`user` 的 `id`」，自動產生 `WHERE user_id = ?`。同理，`BookIsbn` 就是 `book.isbn`。
- `findByUserIdOrderByIdAsc`：`OrderByIdAsc` 代表「依 id 由小到大排序」，也就是先收藏的排前面。（`Desc` 則是由大到小。）
- `findByIdAndUserId`：**兩個條件都要符合**才找得到。拿別人的收藏 id 來查，因為 `user_id` 對不上，結果就是「找不到」。用一個查詢同時完成「找資料」和「檢查擁有者」。

### 5-2 DTO

**`backend/src/main/java/com/wabisabi/library/dto/AddFavoriteRequest.java`**

```java
package com.wabisabi.library.dto;

/**
 * 加入收藏時前端送來的資料：{"isbn": "9789861343722"}
 * 刻意沒有 userId 欄位：「是誰收藏的」一律從 Session 取得。
 */
public class AddFavoriteRequest {

	private String isbn;

	public AddFavoriteRequest() {
	}

	public AddFavoriteRequest(String isbn) {
		this.isbn = isbn;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/dto/FavoriteResponse.java`**

```java
package com.wabisabi.library.dto;

import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.Favorite;

/**
 * 收藏清單中的一筆（含書籍資料）：
 * {"id": 5, "isbn": "9789861343722", "title": "...", "author": "...", "publishDate": "2020-05-01"}
 * id 是「收藏」的編號，前端按「刪除」時用它呼叫 DELETE /api/favorites/{id}。
 */
public class FavoriteResponse {

	private Long id;
	private String isbn;
	private String title;
	private String author;
	private String publishDate;

	public FavoriteResponse() {
	}

	public FavoriteResponse(Favorite favorite) {
		Book book = favorite.getBook();
		this.id = favorite.getId();
		this.isbn = book.getIsbn();
		this.title = book.getTitle();
		this.author = book.getAuthor();
		this.publishDate = book.getPublishDate();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getPublishDate() {
		return publishDate;
	}

	public void setPublishDate(String publishDate) {
		this.publishDate = publishDate;
	}
}
```

**白話解釋**
- `FavoriteResponse` 把「收藏」和「書」的資料**攤平**成一層，前端用起來比較直覺：`item.title`，而不是 `item.book.title`。
- 這裡的 `id` 是**收藏的編號**（favorites.id），不是書的 ISBN。前端按「刪除」時要用它。

### 5-3 BookService.java（修改後全文）

加入收藏也要檢查 ISBN 格式。為了不把同樣的規則寫兩次，把檢查抽成 `normalizeIsbn()`：

**`backend/src/main/java/com/wabisabi/library/service/BookService.java`**

```java
package com.wabisabi.library.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.GoogleBooksUnavailableException;
import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.BookResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;

/**
 * 書籍查詢的規則都在這裡。
 */
@Service
public class BookService {

	private final BookRepository bookRepository;
	private final GoogleBooksClient googleBooksClient;

	public BookService(BookRepository bookRepository, GoogleBooksClient googleBooksClient) {
		this.bookRepository = bookRepository;
		this.googleBooksClient = googleBooksClient;
	}

	/**
	 * 用 ISBN 查書。順序：
	 * 1. 去除前後空白，檢查是不是空的、是不是 13 碼數字
	 * 2. 先查本機 books 表，有就直接回傳
	 * 3. 本機沒有 → 問 Google Books；查到就存回本機再回傳
	 */
	public BookResponse findByIsbn(String rawIsbn) {
		// 1. 格式檢查（正常情況前端已經擋掉空白，這裡是第二道防線）
		String isbn = normalizeIsbn(rawIsbn);

		// 2. 先查本機
		Optional<Book> localBook = bookRepository.findById(isbn);
		if (localBook.isPresent()) {
			return new BookResponse(localBook.get());
		}

		// 3. 本機沒有，問 Google Books
		Optional<Book> googleBook;
		try {
			googleBook = googleBooksClient.findByIsbn(isbn);
		} catch (GoogleBooksUnavailableException e) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Messages.BOOK_LOOKUP_FAILED);
		}
		if (googleBook.isEmpty()) {
			throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);
		}

		// 查到了：存回本機，下次就不用再問 Google
		Book saved = bookRepository.save(googleBook.get());
		return new BookResponse(saved);
	}

	/**
	 * ISBN 格式規則（查書與加入收藏共用）：去除前後空白後，必須是 13 碼數字。
	 *
	 * @return 去除空白後的 ISBN
	 * @throws ApiException 空白或格式錯誤時（400）
	 */
	public static String normalizeIsbn(String rawIsbn) {
		String isbn = (rawIsbn == null) ? "" : rawIsbn.trim();
		if (isbn.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_REQUIRED);
		}
		if (!isbn.matches("[0-9]{13}")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_INVALID);
		}
		return isbn;
	}
}
```

**白話解釋**
- `public static`：不用建立 BookService 物件就能呼叫，寫法是 `BookService.normalizeIsbn(...)`。它只是一條「規則」，不需要用到 Repository。
- 規則只寫在一個地方，以後要改（例如改成也接受 10 碼 ISBN）只要改這裡。

### 5-4 收藏規則：FavoriteService.java

**`backend/src/main/java/com/wabisabi/library/service/FavoriteService.java`**

```java
package com.wabisabi.library.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.FavoriteResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.Favorite;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;
import com.wabisabi.library.repository.FavoriteRepository;
import com.wabisabi.library.repository.UserRepository;

/**
 * 收藏的規則。每個方法的第一個參數 userId 都來自 Session（Controller 傳進來），不是前端給的。
 */
@Service
public class FavoriteService {

	private final FavoriteRepository favoriteRepository;
	private final BookRepository bookRepository;
	private final UserRepository userRepository;

	public FavoriteService(FavoriteRepository favoriteRepository, BookRepository bookRepository,
			UserRepository userRepository) {
		this.favoriteRepository = favoriteRepository;
		this.bookRepository = bookRepository;
		this.userRepository = userRepository;
	}

	/**
	 * 加入收藏。順序：ISBN 格式 → 書存在嗎 → 已經收藏過嗎 → 新增。
	 */
	public void add(Long userId, String rawIsbn) {
		String isbn = BookService.normalizeIsbn(rawIsbn);

		// 書一定要先在本機 books 表（使用者是先查詢、再按加入收藏，查詢時就已經存進來了）
		Book book = bookRepository.findById(isbn)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND));

		// Session 裡的會員已經不在資料庫：當作未登入
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, Messages.LOGIN_REQUIRED));

		if (favoriteRepository.existsByUserIdAndBookIsbn(userId, isbn)) {
			throw new ApiException(HttpStatus.CONFLICT, Messages.FAVORITE_DUPLICATE);
		}

		try {
			// saveAndFlush：立刻寫進資料庫，若違反唯一鍵會馬上在這裡丟出例外
			favoriteRepository.saveAndFlush(new Favorite(user, book));
		} catch (DataIntegrityViolationException e) {
			// 極少見：同一時間按了兩次，兩個請求都通過上面的檢查，資料庫的唯一鍵擋下第二筆
			throw new ApiException(HttpStatus.CONFLICT, Messages.FAVORITE_DUPLICATE);
		}
	}

	/** 取得這位會員自己的收藏清單 */
	public List<FavoriteResponse> list(Long userId) {
		List<FavoriteResponse> result = new ArrayList<>();
		for (Favorite favorite : favoriteRepository.findByUserIdOrderByIdAsc(userId)) {
			result.add(new FavoriteResponse(favorite));
		}
		return result;
	}

	/**
	 * 刪除收藏：只能刪自己的。
	 * 收藏不存在、或不是自己的，一律回 404（不透露「這筆收藏存在但屬於別人」）。
	 */
	public void remove(Long userId, Long favoriteId) {
		Favorite favorite = favoriteRepository.findByIdAndUserId(favoriteId, userId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Messages.FAVORITE_NOT_FOUND));
		favoriteRepository.delete(favorite);
	}
}
```

**白話解釋**
- `.orElseThrow(() -> new ApiException(...))`：從 `Optional` 盒子拿東西，盒子是空的就丟出指定的例外。比寫 `if (box.isEmpty()) throw ...; Book book = box.get();` 簡潔。
  - `() -> new ApiException(...)` 叫做 **Lambda（匿名函式）**，可以讀成「需要的時候，就執行箭頭右邊這件事」。
- **加入收藏的檢查順序**：ISBN 格式 → 書在本機嗎 → 會員還在嗎 → 收藏過了嗎 → 新增。
- **兩道防線防重複**：
  1. `existsByUserIdAndBookIsbn`：先問一次，有就回 409 和友善的提示。
  2. 資料庫的唯一鍵 `(user_id, isbn)`：萬一使用者快速連按兩次，兩個請求可能同時通過第 1 道檢查。這時資料庫會擋下第二筆並丟出 `DataIntegrityViolationException`，我們接住它，一樣回 409。
- `saveAndFlush`：`save` 有時會晚一點才真的寫進資料庫；`saveAndFlush` 會**立刻寫入**，所以違反唯一鍵時，例外會在 `try` 裡面發生，才接得到。
- 為什麼加入收藏時**不去問 Google**？使用者一定是先查詢、再按「加入收藏」，查詢時書就已經存進本機了。所以這裡找不到書，代表請求不正常，直接回 404。

### 5-5 收藏 API：FavoriteController.java

**`backend/src/main/java/com/wabisabi/library/controller/FavoriteController.java`**

```java
package com.wabisabi.library.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.common.SessionKeys;
import com.wabisabi.library.dto.AddFavoriteRequest;
import com.wabisabi.library.dto.FavoriteResponse;
import com.wabisabi.library.dto.MessageResponse;
import com.wabisabi.library.service.FavoriteService;

import jakarta.servlet.http.HttpSession;

/**
 * 收藏 API：全部需要登入（LoginInterceptor 已經在門口檢查過）。
 * 「是誰」一律從 Session 取得，不相信前端傳來的任何 user_id。
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

	private final FavoriteService favoriteService;

	public FavoriteController(FavoriteService favoriteService) {
		this.favoriteService = favoriteService;
	}

	/** GET /api/favorites：自己的收藏清單 */
	@GetMapping
	public List<FavoriteResponse> list(HttpSession session) {
		return favoriteService.list(loginUserId(session));
	}

	/**
	 * POST /api/favorites/add，內容：{"isbn": "9789861343722"}
	 * 成功 201；書不存在 404；重複收藏 409。
	 */
	@PostMapping("/add")
	public ResponseEntity<MessageResponse> add(@RequestBody AddFavoriteRequest request, HttpSession session) {
		favoriteService.add(loginUserId(session), request.getIsbn());
		return ResponseEntity.status(HttpStatus.CREATED).body(new MessageResponse(Messages.FAVORITE_ADDED));
	}

	/** DELETE /api/favorites/5：刪除自己的一筆收藏；不存在或不是自己的回 404 */
	@DeleteMapping("/{id}")
	public MessageResponse remove(@PathVariable Long id, HttpSession session) {
		favoriteService.remove(loginUserId(session), id);
		return new MessageResponse(Messages.FAVORITE_REMOVED);
	}

	/** 從 Session 取出登入者 id */
	private Long loginUserId(HttpSession session) {
		return (Long) session.getAttribute(SessionKeys.USER_ID);
	}
}
```

**白話解釋**
- `@GetMapping`（沒寫路徑）：對應 `@RequestMapping` 的 `/api/favorites` 本身。
- `@DeleteMapping("/{id}")` ＋ `@PathVariable Long id`：網址 `/api/favorites/5` 的 `5` 會自動轉成 `Long`。
- `ResponseEntity.status(HttpStatus.CREATED)`：要回 201 而不是預設的 200，就得用 `ResponseEntity` 指定狀態碼。
- `loginUserId(session)`：3 支 API 都從 Session 取 id，寫成一個小方法共用。能走到這裡，代表攔截器已經確認過有登入，所以一定拿得到。

### 5-6 GlobalExceptionHandler.java（修改後全文）

用 curl 實測時發現：`DELETE /api/favorites/abc`（id 不是數字）會回 **500「系統發生錯誤」**。這不對，錯的是請求，不是伺服器。
原因：Spring 把 `abc` 轉成 `Long` 失敗時，丟出的 `MethodArgumentTypeMismatchException` 沒有帶狀態碼，所以掉進了「其他所有例外」，被當成 500。
修正方式：把它和「JSON 格式錯誤」放在同一個處理方法，回 400。

**`backend/src/main/java/com/wabisabi/library/exception/GlobalExceptionHandler.java`**

```java
package com.wabisabi.library.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.MessageResponse;

/**
 * 全域例外處理：所有 Controller 丟出來、沒人接住的例外，最後都會來到這裡，
 * 統一轉成 {"message": "..."} 的 JSON 回傳。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** 1. 我們自己丟的「預料中的錯誤」：狀態碼和訊息照它帶來的回傳 */
	@ExceptionHandler(ApiException.class)
	public ResponseEntity<MessageResponse> handleApiException(ApiException e) {
		return ResponseEntity.status(e.getStatus()).body(new MessageResponse(e.getMessage()));
	}

	/**
	 * 2. 請求內容看不懂：
	 * - HttpMessageNotReadableException：送來的不是正確的 JSON（例如少了括號）
	 * - MethodArgumentTypeMismatchException：網址參數型態不對（例如 DELETE /api/favorites/abc，id 應該是數字）
	 */
	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	public ResponseEntity<MessageResponse> handleBadRequest(Exception e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new MessageResponse(Messages.REQUEST_FAILED));
	}

	/** 3. 其他所有例外 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<MessageResponse> handleOther(Exception e) {
		// Spring 自己擋下的請求（網址不存在 404、HTTP 方法不對 405 等）會帶著狀態碼，照用
		if (e instanceof ErrorResponse errorResponse) {
			HttpStatusCode status = errorResponse.getStatusCode();
			return ResponseEntity.status(status).body(new MessageResponse(Messages.REQUEST_FAILED));
		}
		// 真正沒預料到的錯誤：把完整錯誤印在後端主控台方便除錯，前端只看到通用訊息
		log.error("未預期的錯誤", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new MessageResponse(Messages.SERVER_ERROR));
	}
}
```

**白話解釋**
- `@ExceptionHandler({ A.class, B.class })`：大括號裡可以列好幾種例外，這幾種都交給同一個方法處理。
- **這就是全域例外處理的好處**：修一個地方，全站所有 API 遇到同樣問題都會一起變正確。

### 5-7 測試：FavoriteApiTest.java

**`backend/src/test/java/com/wabisabi/library/FavoriteApiTest.java`**

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.wabisabi.library.entity.Favorite;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.repository.FavoriteRepository;
import com.wabisabi.library.repository.UserRepository;

import tools.jackson.databind.json.JsonMapper;

/**
 * 需求 2、3、4、8：加入收藏、收藏清單、刪除收藏、未登入的權限控管。
 */
@SpringBootTest
@AutoConfigureMockMvc
class FavoriteApiTest {

	private static final String SEED_MOBILE = "0900123456";
	private static final String WABI_SABI_ISBN = "9789861343722";
	private static final String QUESTION_ISBN = "9789863980315";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private FavoriteRepository favoriteRepository;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@BeforeEach
	void setUp() {
		// 每個測試都從「只有種子會員 Cooqle、沒有任何收藏」的狀態開始
		favoriteRepository.deleteAll();
		for (User user : userRepository.findAll()) {
			if (!user.getMobile().equals(SEED_MOBILE)) {
				userRepository.delete(user);
			}
		}
	}

	// ===== 小工具 =====

	/** 登入（或註冊）並取得 Session */
	private MockHttpSession login(String nickname, String mobile) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("nickname", nickname, "mobile", mobile));
		return (MockHttpSession) mockMvc
				.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	/** 加入收藏 */
	private ResultActions addFavorite(MockHttpSession session, String isbn) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("isbn", isbn));
		return mockMvc.perform(post("/api/favorites/add")
				.session(session).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private long favoriteCountOf(String mobile) {
		Long userId = userRepository.findByMobile(mobile).orElseThrow().getId();
		return favoriteRepository.findByUserIdOrderByIdAsc(userId).size();
	}

	// ===== 需求 2：加入收藏 =====

	@Test
	@DisplayName("Scenario: 已登入會員成功將書籍加入個人收藏")
	void addFavoriteSuccess() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, WABI_SABI_ISBN)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.message").value("已成功加入收藏"));

		Long cooqleId = userRepository.findByMobile(SEED_MOBILE).orElseThrow().getId();
		assertThat(favoriteRepository.existsByUserIdAndBookIsbn(cooqleId, WABI_SABI_ISBN)).isTrue();
	}

	@Test
	@DisplayName("Scenario: 已登入會員重複收藏書籍時跳出提示")
	void addFavoriteDuplicate() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		addFavorite(cooqle, WABI_SABI_ISBN)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("此書籍已在收藏清單中，請勿重複收藏"));

		assertThat(favoriteCountOf(SEED_MOBILE)).isEqualTo(1); // 數量沒有增加
	}

	@Test
	@DisplayName("規則：加入本機沒有的書 → 404 找不到此書籍")
	void addFavoriteBookNotFound() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, "9780000000000")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此書籍"));
	}

	@Test
	@DisplayName("規則：加入收藏時 ISBN 格式錯誤 → 400")
	void addFavoriteInvalidIsbn() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, "INVALID_ISBN")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"));
	}

	@Test
	@DisplayName("規則：不相信前端傳來的 user_id，收藏一律記在登入者名下")
	void ignoreUserIdFromClient() throws Exception {
		login("Reader_B", "0911222333"); // 先註冊 Reader_B
		Long readerBId = userRepository.findByMobile("0911222333").orElseThrow().getId();
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		// Cooqle 登入中，卻在內容裡偷塞 Reader_B 的 id
		String json = jsonMapper.writeValueAsString(Map.of("isbn", WABI_SABI_ISBN, "userId", readerBId));
		mockMvc.perform(post("/api/favorites/add").session(cooqle).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated());

		assertThat(favoriteCountOf(SEED_MOBILE)).isEqualTo(1);
		assertThat(favoriteCountOf("0911222333")).isZero();
	}

	// ===== 需求 3：收藏清單 =====

	@Test
	@DisplayName("Scenario: 已登入會員在收藏頁面檢視自己的收藏清單")
	void listOwnFavorites() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		addFavorite(cooqle, QUESTION_ISBN).andExpect(status().isCreated());

		// 別的會員的收藏不應該出現在 Cooqle 的清單
		MockHttpSession readerB = login("Reader_B", "0911222333");
		addFavorite(readerB, QUESTION_ISBN).andExpect(status().isCreated());

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].isbn").value(WABI_SABI_ISBN))
				.andExpect(jsonPath("$[0].title").value("侘寂：尋找日常中的不完美之美"))
				.andExpect(jsonPath("$[0].author").value("雷納·克魯克"))
				.andExpect(jsonPath("$[0].id").isNumber()) // 「刪除」按鈕要用的收藏編號
				.andExpect(jsonPath("$[1].isbn").value(QUESTION_ISBN))
				.andExpect(jsonPath("$[1].title").value("提問的設計"));
	}

	@Test
	@DisplayName("規則：還沒有收藏時回傳空陣列")
	void listEmpty() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	// ===== 需求 8：未登入的權限控管 =====

	@Test
	@DisplayName("Scenario: 未登入直接呼叫收藏相關 API 被拒絕 (查詢、新增、刪除都回 401)")
	void favoritesRequireLogin() throws Exception {
		// 先讓 Cooqle 有一筆收藏，確認未登入的回應裡不會洩漏它
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteRepository.findAll().get(0).getId();

		mockMvc.perform(get("/api/favorites"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"))
				.andExpect(content().string(not(containsString("侘寂"))));

		mockMvc.perform(post("/api/favorites/add").contentType(MediaType.APPLICATION_JSON)
				.content("{\"isbn\":\"" + QUESTION_ISBN + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));

		mockMvc.perform(delete("/api/favorites/{id}", favoriteId))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));

		assertThat(favoriteRepository.count()).isEqualTo(1); // 什麼都沒被改到
	}

	@Test
	@DisplayName("Scenario: 在個人頁面登出後無法再查看收藏內容")
	void cannotSeeFavoritesAfterLogout() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/logout").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已成功登出"));

		// 帶著登出前的 Session 再來查收藏
		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isUnauthorized())
				.andExpect(content().string(not(containsString("侘寂"))));
	}

	// ===== 需求 4：刪除收藏 =====

	@Test
	@DisplayName("Scenario: 會員從收藏頁面成功刪除書籍")
	void removeFavoriteSuccess() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteRepository.findAll().get(0).getId();

		mockMvc.perform(delete("/api/favorites/{id}", favoriteId).session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已移除收藏"));

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	@DisplayName("Scenario: 會員無法刪除其他會員的收藏（回 404）")
	void cannotRemoveOthersFavorite() throws Exception {
		MockHttpSession readerB = login("Reader_B", "0911222333");
		addFavorite(readerB, QUESTION_ISBN).andExpect(status().isCreated());
		Favorite readerBFavorite = favoriteRepository.findAll().get(0);

		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		mockMvc.perform(delete("/api/favorites/{id}", readerBFavorite.getId()).session(cooqle))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));

		// Reader_B 的收藏清單維持不變
		assertThat(favoriteRepository.existsById(readerBFavorite.getId())).isTrue();
		assertThat(favoriteCountOf("0911222333")).isEqualTo(1);
	}

	@Test
	@DisplayName("規則：刪除時 id 不是數字 → 400（不是 500）")
	void removeWithNonNumericId() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(delete("/api/favorites/{id}", "abc").session(cooqle))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("無法處理此請求"));
	}

	@Test
	@DisplayName("規則：刪除不存在的收藏 → 404")
	void removeNonExisting() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(delete("/api/favorites/{id}", 999999).session(cooqle))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));
	}
}
```

**白話解釋**
- `jsonPath("$.length()")`：回應是陣列時，取得它有幾個元素。
- `jsonPath("$[0].title")`：陣列第 1 個元素的 `title`（從 0 開始數）。
- `content().string(not(containsString("侘寂")))`：整個回應內容**不包含**「侘寂」這兩個字。對應 BDD 的「回應內容不應包含任何收藏資料」和「無法看到任何先前收藏的書籍內容」。
- `listOwnFavorites` 刻意讓 Reader_B 也收藏一本書，再確認 Cooqle 的清單只有 2 本：證明「只回傳自己的收藏」。
- `cannotRemoveOthersFavorite` 完全照 BDD 的 Given：Reader_B（0911222333）收藏了「提問的設計」，Cooqle 嘗試刪除它。

### 對應的 Scenario

| BDD Scenario | 狀態 | 測試方法 |
|---|---|---|
| 已登入會員成功將書籍加入個人收藏 | ✅ 後端通過 | `addFavoriteSuccess` |
| 已登入會員重複收藏書籍時跳出提示 | ✅ 後端通過 | `addFavoriteDuplicate` |
| 已登入會員在收藏頁面檢視自己的收藏清單 | ✅ 後端通過 | `listOwnFavorites` |
| 未登入直接呼叫收藏相關 API 被拒絕 | ✅ 後端通過（查詢、新增、刪除都測） | `favoritesRequireLogin` |
| 會員從收藏頁面成功刪除書籍 | ✅ 後端通過（確認視窗在前端，步驟 9） | `removeFavoriteSuccess` |
| 會員無法刪除其他會員的收藏 | ✅ 後端通過（404） | `cannotRemoveOthersFavorite` |
| 在個人頁面登出後無法再查看收藏內容 | ✅ 後端通過（補上步驟 4 缺的「看不到收藏」） | `cannotSeeFavoritesAfterLogout` |

**後端 Scenario 總覽（步驟 1～5 完成後）**

| 需求 | Scenario 數 | 後端 API 測試 |
|---|---|---|
| Background | — | ✅ |
| 需求 1：查詢書籍 | 4（Outline 展開為 7 組） | ✅ 全部（空白 ISBN 主要由前端處理） |
| 需求 5、6：登入/註冊 | 7（Outline 展開為 13 組） | ✅ 全部 |
| 需求 2：加入收藏 | 2 | ✅ 全部 |
| 需求 3、8：收藏頁與權限 | 3 | ✅ API 部分（路由守衛在前端） |
| 需求 4：刪除收藏 | 2 | ✅ 全部 |
| 需求 7、8：個人頁與登出 | 3 | ✅ API 部分（路由守衛在前端） |

「未登入點加入收藏」「未登入訪問收藏頁／個人頁」這 3 個 Scenario 是純前端行為（提示＋導向），會在步驟 6～10 完成，並列入手動測試清單。

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-16）：共 **49** 個測試全部通過。
```
Tests run: 13, Failures: 0, Errors: 0 -- in FavoriteApiTest
Tests run: 19, Failures: 0, Errors: 0 -- in AuthApiTest
Tests run: 8,  Failures: 0, Errors: 0 -- in BookApiTest
Tests run: 5,  Failures: 0, Errors: 0 -- in GoogleBooksClientTest
Tests run: 3,  Failures: 0, Errors: 0 -- in DataSeederTest
Tests run: 1,  Failures: 0, Errors: 0 -- in LibraryApplicationTests
```

**驗證 2：用 curl 實測（連 MySQL）**
```bash
# 登入
curl -c cookies.txt -b cookies.txt -X POST -H "Content-Type: application/json" \
     -d '{"nickname":"Cooqle","mobile":"0900123456"}' http://localhost:8080/api/auth/login
# 加入收藏
curl -c cookies.txt -b cookies.txt -X POST -H "Content-Type: application/json" \
     -d '{"isbn":"9789861343722"}' http://localhost:8080/api/favorites/add
# 收藏清單
curl -c cookies.txt -b cookies.txt http://localhost:8080/api/favorites
# 刪除（把 1 換成清單裡的 id）
curl -c cookies.txt -b cookies.txt -X DELETE http://localhost:8080/api/favorites/1
```

實測結果（2026-10-16）：

| # | 請求 | 回應 |
|---|---|---|
| 1 | 未登入 `GET /api/favorites` | 401 `{"message":"請先註冊/登入"}` |
| 2 | 未登入 `POST /api/favorites/add` | 401 `{"message":"請先註冊/登入"}` |
| 3 | 未登入 `DELETE /api/favorites/1` | 401 `{"message":"請先註冊/登入"}` |
| 4 | 登入 Cooqle | 200 `登入成功` |
| 5 | 加入 9789861343722 | 201 `{"message":"已成功加入收藏"}` |
| 6 | 再加一次 | 409 `{"message":"此書籍已在收藏清單中，請勿重複收藏"}` |
| 7 | 加入 9789863980315 | 201 `已成功加入收藏` |
| 8 | 加入 9780000000000（本機沒有） | 404 `{"message":"找不到此書籍"}` |
| 9 | `GET /api/favorites` | 200 `[{"author":"雷納·克魯克","id":1,"isbn":"9789861343722",...},{"author":"安齋勇樹","id":2,...}]` |
| 10 | `DELETE /api/favorites/999999` | 404 `{"message":"找不到此收藏"}` |
| 11 | `DELETE /api/favorites/abc` | 修正前 500 ❌ → 修正後 400 `{"message":"無法處理此請求"}` ✅ |
| 12 | 刪除 id 1、2 | 200 `{"message":"已移除收藏"}` |
| 13 | 刪除後 `GET /api/favorites` | 200 `[]` |
| 14 | 登出 | 200 `已成功登出` |
| 15 | 登出後 `GET /api/favorites` | 401 `{"message":"請先註冊/登入"}` |

> 實測時加入的 2 筆收藏已在第 12 步刪除，MySQL 回到只有種子資料的狀態。

---

## 步驟 6：建立前端專案、共用元件與路由守衛

### 目標
1. 用 create-vue 建立 Vue 3 專案，設定 Vite proxy，把 `/api` 轉給後端。
2. 依 DESIGN.md 第 2 節寫好 CSS 變數，依 3.1 節寫好 RWD 斷點。
3. 寫好全站共用的小工具：提示訊息、呼叫 API、登入狀態、Toast。
4. 做出可重用元件：導覽列、標題、卡片、輸入框、按鈕、錯誤框、空狀態框、Toast。
5. 設定 4 個路由與**路由守衛**：未登入進 `/favorites`、`/profile` 時提示並導向 `/login`。

這一步的 4 個頁面先放「只有標題」的暫時版本，步驟 7～10 再一頁一頁完成。

### 版本資訊（2026-10-16 建立時）
| 套件 | 版本 | 說明 |
|---|---|---|
| create-vue | 3.24.0 | 建立專案的工具 |
| Vue | 3.5 | |
| Vue Router | **5.3** | ⚠️ 網路教學多為 4.x。本專案用到的寫法（`createRouter`、`createWebHistory`、`beforeEach`、`RouterLink`、`RouterView`）在 5.x 都一樣。舊教學的守衛常寫 `next()`，新版建議改成**直接 return**（見 6-7） |
| Vite | 8 | 開發伺服器與打包工具 |
| Node.js | 24（需 22.18 以上或 24.12 以上） | |

### 名詞先解釋
- **Vue**：用「元件」組網頁的框架。一個 `.vue` 檔就是一個元件，裡面有三塊：`<script setup>`（程式）、`<template>`（HTML）、`<style scoped>`（CSS，只影響這個元件）。
- **元件（Component）**：網頁的「樂高積木」。按鈕寫一次，每一頁都能拿來用；要改樣式只改一個地方。
- **Props**：父元件傳給子元件的設定。例如 `<BaseButton variant="danger">` 的 `variant`。
- **Slot（插槽）**：元件裡預留的「空位」，父元件把內容塞進去。例如 `<BaseButton>刪除</BaseButton>` 的「刪除」兩個字。
- **reactive**：把普通物件變成「有變化就會通知畫面更新」的物件。比喻：**公布欄**，誰改了上面的內容，所有看著公布欄的人（元件）都會馬上看到。
- **路由（Router）**：決定「哪個網址顯示哪一頁」。網址從 `/` 變 `/login` 時，不會重新載入整個網頁，只換掉中間的內容。
- **路由守衛（Navigation Guard）**：每次換頁「之前」都會執行的檢查，就像前端的門口警衛。
- **Vite proxy（轉接）**：見 6-2。
- **CORS**：瀏覽器的安全規則，網頁（`localhost:5173`）預設不能隨便呼叫另一個網址（`localhost:8080`）的 API。用 proxy 讓兩者看起來是同一個網址，就不用處理這個問題。

### 6-1 用 create-vue 建立專案

在專案根目錄執行：
```bash
npx create-vue@3.24.0 --router --bare frontend
```
```bash
cd frontend
npm install
```
- `--router`：加入 Vue Router。沒有加的 `--ts`、`--jsx`、`--pinia`、`--vitest`、`--cypress`、`--playwright`、`--eslint` 就是不選（照提示詞的要求）。
- `--bare`：不要範例程式（HelloWorld 那些），省得事後一個一個刪。
- 建好後刪掉 `frontend/.gitignore`（根目錄已經有一份）和 `frontend/README.md`。
- `frontend/.vscode/` 是 create-vue 附的 VS Code 建議設定，已被根目錄 `.gitignore` 排除，留著不影響。

**根目錄 `.gitignore` 補上兩行**（Vite 暫存檔與個人環境變數檔）：
```gitignore
# Vite 偶爾產生的暫存檔、個人環境變數檔
frontend/*.timestamp-*.mjs
frontend/.env.local
```

**前端資料夾結構（這一步完成後）**
```
frontend/
├── index.html                網頁入口
├── vite.config.js            Vite 設定（含 proxy）
├── package.json              套件清單
└── src/
    ├── main.js               程式進入點
    ├── App.vue               整個網站的外框
    ├── messages.js           提示訊息
    ├── api.js                呼叫 API
    ├── auth.js               登入狀態
    ├── toast.js              Toast 狀態
    ├── styles/base.css       CSS 變數與全域樣式
    ├── router/index.js       路由與守衛
    ├── components/           可重用元件（8 個）
    └── views/                4 個頁面
```

### 6-2 Vite 設定：vite.config.js

**`frontend/vite.config.js`**

```js
import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      // 在 import 路徑寫 @ 代表 src 資料夾，例如 import AppToast from '@/components/AppToast.vue'
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    // 開發時的「轉接」：瀏覽器打 http://localhost:5173/api/...，Vite 幫忙轉給後端 http://localhost:8080/api/...
    // 對瀏覽器來說網頁和 API 是同一個網址，所以不用處理 CORS，Session Cookie 也能正常運作
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
```

**白話解釋**
- **proxy 比喻：總機轉接。** 瀏覽器只認識一個電話號碼 `localhost:5173`。打 `/api/...` 開頭的分機時，Vite 總機會幫你轉到後端 `localhost:8080`；其他號碼（網頁本身）就由 Vite 自己接。
  ```
  瀏覽器 ── GET localhost:5173/api/books/978... ──▶ Vite ── 轉接 ──▶ Spring Boot localhost:8080/api/books/978...
  ```
- 對瀏覽器來說，網頁和 API 都來自 `localhost:5173`，所以：
  1. 不會碰到 CORS 限制。
  2. 後端發的 Session Cookie（`JSESSIONID`）會記在 `localhost:5173` 底下，之後呼叫 API 時瀏覽器自動帶上，登入狀態才能維持。
- 這個轉接**只在開發時**（`npm run dev`）有效。正式上線要另外設定，不在這次作業範圍。
- `vueDevTools()`：create-vue 預設附的開發工具，畫面下方會出現一個小圖示，可以查看元件狀態。只在開發時出現。

### 6-3 網頁入口：index.html

**`frontend/index.html`**

```html
<!DOCTYPE html>
<html lang="zh-Hant">
  <head>
    <meta charset="UTF-8">
    <link rel="icon" href="/favicon.ico">
    <!-- RWD 必備：讓手機用實際螢幕寬度顯示，而不是縮小的桌機版 -->
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Library_WabiSabi</title>
  </head>
  <body>
    <div id="app"></div>
    <script type="module" src="/src/main.js"></script>
  </body>
</html>
```

**白話解釋**
- `lang="zh-Hant"`：告訴瀏覽器這是繁體中文網頁（影響字型選擇與螢幕報讀軟體）。
- `<meta name="viewport" ...>`：**RWD 必備**。沒有這行，手機會把網頁當成 980px 寬的桌機版再縮小顯示，字小到看不清楚。create-vue 預設就有，這裡確認後保留。
- `<div id="app">`：Vue 會把整個網站「掛」在這個 div 裡。

### 6-4 CSS 變數與全域樣式：styles/base.css

**`frontend/src/styles/base.css`**

```css
/*
 * 全域樣式：顏色、尺寸的 CSS 變數（依 DESIGN.md 第 2 節），以及所有頁面共用的基本設定。
 *
 * RWD 斷點（DESIGN.md 3.1 節）：先寫桌機版，再用 @media (max-width: ...) 覆寫較窄的螢幕。
 *   桌機：≥ 1024px（不用寫 @media，就是預設樣式）
 *   平板：768px ～ 1023px  → @media (max-width: 1023px)
 *   手機：< 768px          → @media (max-width: 767px)
 *   極窄：< 360px          → @media (max-width: 359px)（只有個人頁資訊用到）
 * 注意：CSS 變數不能用在 @media 的條件裡，所以斷點直接寫數字。
 */

:root {
  /* ===== 顏色：規範指定色 ===== */
  --color-bg: #F9F8F6;            /* 米白：頁面背景 */
  --color-surface: #EAE6DF;       /* 暖灰：頂部導覽列、卡片背景 */
  --color-text: #4A4643;          /* 炭灰：文字、主要按鈕背景 */
  --color-border: #D3C9BF;        /* 大地淺棕：邊框、分隔線、虛線框 */

  /* ===== 顏色：依線稿估算（約） ===== */
  --color-text-muted: #7A7066;    /* 次要文字：標籤、作者與 ISBN 行 */
  --color-btn-secondary: #8E8475; /* 次要按鈕：「+ 加入收藏」 */
  --color-danger: #A96B6B;        /* 危險按鈕：「刪除」「登出帳號」 */
  --color-danger-bg: #E8D7D7;     /* 錯誤/警示框背景 */
  --color-danger-border: #C39A9A; /* 錯誤/警示框邊框 */
  --color-danger-text: #7A2E2E;   /* 錯誤/警示框文字 */
  --color-input-bg: #FFFFFF;      /* 輸入框背景 */

  /* ===== 線條與圓角 ===== */
  --line: 1.5px;
  --radius-card: 12px;
  --radius-input: 8px;
  --radius-btn: 6px;

  /* ===== 尺寸（會隨螢幕寬度在下方 @media 調整） ===== */
  --page-gutter: 32px;            /* 頁面左右外距 */
  --card-padding: 48px;           /* 卡片內距 */
  --title-size: 32px;             /* 頁面標題字級 */
  --title-underline: 220px;       /* 標題底線寬度 */
  --text-size: 18px;              /* 內文字級 */
  --wide-max: 1200px;             /* 寬容器（首頁、收藏頁）最大寬度 */
  --narrow-max: 720px;            /* 窄卡片（登入、個人頁）最大寬度 */
  --tap-min: 44px;                /* 可點擊區域最小高度 */

  --font-family: "Noto Sans TC", "PingFang TC", "Microsoft JhengHei", sans-serif;
}

/* 平板 */
@media (max-width: 1023px) {
  :root {
    --page-gutter: 24px;
    --card-padding: 32px;
    --title-size: 28px;
    --title-underline: 180px;
  }
}

/* 手機 */
@media (max-width: 767px) {
  :root {
    --page-gutter: 16px;
    --card-padding: 24px;
    --title-size: 24px;
    --title-underline: 120px;
    --text-size: 16px;
  }
}

/* ===== 基本設定 ===== */

/* 讓 width 包含 padding 與 border，計算寬度比較直覺 */
*,
*::before,
*::after {
  box-sizing: border-box;
}

html,
body {
  margin: 0;
  overflow-x: hidden; /* 任何寬度都不出現水平捲軸 */
}

body {
  min-width: 320px; /* 最小支援寬度 */
  background: var(--color-bg);
  color: var(--color-text);
  font-family: var(--font-family);
  font-size: var(--text-size);
  line-height: 1.6;
}

/* 長書名、長暱稱自動換行，不撐破版面 */
h1,
h2,
h3,
p,
span,
div {
  overflow-wrap: anywhere;
}

button,
input {
  font-family: inherit;
  font-size: inherit;
  color: inherit;
}

a {
  color: inherit;
  text-decoration: none;
}

/* ===== 版面容器 ===== */

/* 每一頁的外框：置中、左右留外距 */
.page {
  width: 100%;
  margin: 0 auto;
  padding: 48px var(--page-gutter) 64px;
}

/* 寬容器：首頁、收藏頁 */
.page--wide {
  max-width: calc(var(--wide-max) + var(--page-gutter) * 2);
}

/* 窄容器：登入、個人頁 */
.page--narrow {
  max-width: calc(var(--narrow-max) + var(--page-gutter) * 2);
}

@media (max-width: 767px) {
  .page {
    padding-top: 32px;
    padding-bottom: 48px;
  }
}
```

**白話解釋**
- **CSS 變數**：`--color-text: #4A4643;` 先取名字，之後用 `var(--color-text)` 引用。比喻：**調色盤上的格子**，元件只說「用 3 號格的顏色」，要換顏色時只改調色盤，所有元件一起變。所以元件裡**不會出現任何色碼**。
- `:root`：整份網頁的最上層，定義在這裡的變數全站都能用。
- **RWD 的寫法：在 `@media` 裡改變數的值**。例如手機版把 `--card-padding` 從 48px 改成 24px，所有用到 `var(--card-padding)` 的卡片就會自動跟著縮小，不用每個元件各寫一次 `@media`。
- **為什麼斷點寫數字，不寫成變數？** CSS 規定 `@media (max-width: var(--xxx))` 是無效的，所以斷點直接寫 1023px、767px，並在檔案頂部用註解列出。
- `box-sizing: border-box`：讓 `width: 100%` 包含內距和邊框，不會因為加了 padding 就超出畫面。這是 RWD 最常用的基本設定。
- `overflow-x: hidden` ＋ `min-width: 320px`：任何寬度都不出現水平捲軸，最小支援 320px。
- `overflow-wrap: anywhere`：超長的英文書名或暱稱會自動換行，不會撐破卡片。
- `.page`、`.page--wide`、`.page--narrow`：每一頁最外層的容器。寬的最大 1200px（首頁、收藏頁），窄的最大 720px（登入、個人頁），左右一律保留外距。

### 6-5 提示訊息：messages.js

**`frontend/src/messages.js`**

```js
// 前端用到的提示訊息（文字來自 BDD.md），集中在這裡管理。
// API 的結果訊息（登入成功、已成功加入收藏…）由後端回傳，前端直接顯示 response 的 message，不寫在這裡。
// 這裡只放「前端自己判斷、自己顯示」的訊息；前端欄位驗證的文字與後端 Messages.java 相同。

export const MESSAGES = {
  // ===== 書籍查詢（前端驗證） =====
  ISBN_REQUIRED: '請輸入 ISBN 碼',
  ISBN_INVALID: 'ISBN 碼格式錯誤或無效',

  // ===== 登入 / 註冊（前端驗證） =====
  NICKNAME_REQUIRED: '請輸入暱稱',
  MOBILE_REQUIRED: '請輸入手機號碼',
  NICKNAME_INVALID: '暱稱僅限英文、數字、- 與 _',
  NICKNAME_TOO_LONG: '暱稱長度不可超過 20 個字元',
  MOBILE_INVALID: '請輸入有效的手機號碼格式 (10碼)',

  // ===== 未登入的提示 =====
  /** 未登入點「加入收藏」 */
  FAVORITE_LOGIN_REQUIRED: '請先登入或註冊會員以使用收藏功能',
  /** 未登入進入收藏頁 /favorites */
  FAVORITES_PAGE_LOGIN_REQUIRED: '請先登入後再檢視收藏內容',
  /** 未登入進入個人頁 /profile */
  PROFILE_PAGE_LOGIN_REQUIRED: '請先註冊/登入',

  // ===== 收藏 =====
  /** 刪除前的確認視窗文字（DESIGN.md 4.9） */
  DELETE_CONFIRM: '確定要移除這本書的收藏嗎？',

  // ===== 通用 =====
  /** 連不上後端、或後端回應看不懂時（與後端的 SERVER_ERROR 相同） */
  SERVER_ERROR: '系統發生錯誤，請稍後再試',
}
```

**白話解釋**
- 跟後端的 `Messages.java` 一樣，前端的提示文字都集中在這裡，用法是 `MESSAGES.ISBN_REQUIRED`。
- **分工（計畫階段 Q3 確認）**：
  - API 的結果訊息（「登入成功」「此暱稱已被使用」「已成功加入收藏」…）由後端回傳，前端直接顯示 `result.data.message`，**不寫在這裡**。
  - 這裡只放前端自己判斷的訊息：路由守衛、ISBN 空白、前端欄位驗證、刪除確認文字。
  - 前端欄位驗證的文字和後端一模一樣（因為前後端都要驗證），這是唯一重複的地方，改的時候兩邊都要改。
- `export const`：匯出，其他檔案才能 `import { MESSAGES } from '@/messages'` 拿來用。

### 6-6 呼叫 API：api.js

**`frontend/src/api.js`**

```js
// 呼叫後端 API 的小工具：用瀏覽器內建的 fetch，不用另外安裝 axios。
//
// 每次呼叫都回傳同樣格式的物件，頁面用起來很單純：
//   { ok: true/false, status: HTTP 狀態碼, data: 後端回傳的 JSON }
// 失敗時 data.message 一定有文字，可以直接拿去顯示。
//
// 用法：
//   const result = await api.get('/api/books/9789861343722')
//   if (result.ok) { ...result.data.title... } else { showToast(result.data.message, 'error') }

import { MESSAGES } from '@/messages'

async function request(method, url, body) {
  const options = { method, headers: {} }
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json'
    options.body = JSON.stringify(body)
  }

  let response
  try {
    // 網頁和 API 同一個網址（Vite proxy），fetch 預設就會帶上 Session Cookie
    response = await fetch(url, options)
  } catch {
    // 連不上（例如後端沒啟動、網路斷線）
    return { ok: false, status: 0, data: { message: MESSAGES.SERVER_ERROR } }
  }

  // 讀取回應的 JSON；沒有內容或不是 JSON 時當作 null
  let data = null
  try {
    data = await response.json()
  } catch {
    data = null
  }

  // 失敗卻沒有 message（例如 Vite 轉接時後端沒開）：補上通用訊息
  if (!response.ok && !(data && data.message)) {
    data = { message: MESSAGES.SERVER_ERROR }
  }

  return { ok: response.ok, status: response.status, data }
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, body) => request('POST', url, body),
  delete: (url) => request('DELETE', url),
}
```

**白話解釋**
- `fetch(url, options)`：瀏覽器內建的「送請求」功能，不用安裝 axios。
- `async` / `await`：送請求要等網路回應，`await` 的意思是「在這裡等結果回來，再往下執行」，寫起來像一般的順序程式。
- `JSON.stringify(body)`：把 JavaScript 物件轉成 JSON 字串送出；`response.json()` 則是把回應的 JSON 轉回物件。
- **統一回傳 `{ ok, status, data }`**：每一頁都用同樣的方式判斷成功或失敗。
- **三種失敗都整理成「`data.message` 一定有字」**：
  1. 後端回錯誤（400/404/409…）：用後端的 message。
  2. 連不上後端（`fetch` 本身丟出錯誤）：用「系統發生錯誤，請稍後再試」。
  3. 回應沒有 JSON（例如 Vite 轉接時後端沒開）：也用通用訊息。
- fetch 預設的 `credentials: 'same-origin'`：同一個網址時自動帶上 Cookie，所以不用額外設定就能維持登入。

### 6-7 登入狀態：auth.js

**`frontend/src/auth.js`**

```js
// 登入狀態：全站共用的一個變數（不使用 Pinia）。
// reactive 讓它變成「會通知畫面更新」的物件：auth.user 一改，導覽列就會自動跟著變。

import { reactive } from 'vue'
import { api } from '@/api'

export const auth = reactive({
  /** 目前登入的會員 { nickname, mobile }；未登入是 null */
  user: null,
  /** 是否已經問過後端「現在有沒有登入」 */
  ready: false,
})

let loadingPromise = null

/**
 * 打開網頁時呼叫一次 GET /api/auth/me，取得登入狀態。
 * 重新整理頁面後，瀏覽器還留著 Session Cookie，後端就會回傳會員資料，畫面不會被誤判成未登入。
 * 重複呼叫只會真的問後端一次（第二次起直接回傳同一個 Promise）。
 */
export function loadCurrentUser() {
  if (!loadingPromise) {
    loadingPromise = api.get('/api/auth/me').then((result) => {
      auth.user = result.ok ? result.data : null
      auth.ready = true
    })
  }
  return loadingPromise
}

/** 登入成功後呼叫 */
export function setLoggedIn(user) {
  auth.user = { nickname: user.nickname, mobile: user.mobile }
}

/** 登出、或發現 Session 已失效（API 回 401）時呼叫 */
export function setLoggedOut() {
  auth.user = null
}
```

**白話解釋**
- `auth` 是全站共用的「公布欄」：導覽列看著 `auth.user` 決定顯示「登入 / 註冊」還是「Cooqle (個人頁)」；登入頁登入成功後改它，導覽列就自動更新。這就是提示詞說的「登入狀態用簡單的共用變數」，不需要 Pinia。
- **`loadCurrentUser()`（設計決策 13）**：
  - 問題：重新整理頁面時，JavaScript 的變數全部歸零，`auth.user` 會變回 `null`，看起來像沒登入。但其實瀏覽器還留著 Session Cookie，後端仍然記得你。
  - 解法：打開網頁時先呼叫 `GET /api/auth/me` 問後端，路由守衛**等這個答案回來**才決定要不要放行。
- **Promise**：「一張還沒兌現的取貨單」。第一次呼叫時發出請求並記住這張單；之後再呼叫，直接回傳同一張單，不會重複問後端。
- `auth.ready`：還沒問完之前，導覽列先不顯示第三個項目，避免已登入的人看到「登入 / 註冊」閃一下又變成暱稱。
- 未登入時打開網頁，瀏覽器的開發者工具會出現一行紅色的 `401 (Unauthorized)`，那是 `/api/auth/me` 的正常回應（代表「你沒登入」），**不是錯誤**。

### 6-8 Toast 狀態：toast.js

**`frontend/src/toast.js`**

```js
// Toast 提示的狀態：任何頁面呼叫 showToast()，畫面上方就會出現提示，3 秒後自動消失。
// 同一時間只顯示一則，新的會直接取代舊的。

import { reactive } from 'vue'

export const toast = reactive({
  message: '',
  /** 'success'（成功／一般）、'warning'（警告）、'error'（錯誤） */
  type: 'success',
  visible: false,
})

let hideTimer = null

export function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  toast.visible = true

  // 重新計時：前一則還沒消失就被新的取代時，從頭算 3 秒
  clearTimeout(hideTimer)
  hideTimer = setTimeout(() => {
    toast.visible = false
  }, 3000)
}
```

**白話解釋**
- 任何頁面只要 `showToast('登入成功')` 就會跳出提示；第二個參數決定樣式：`'success'`（預設）、`'warning'`、`'error'`。
- `setTimeout(..., 3000)`：3 秒後執行，把 `visible` 改成 `false`，Toast 就消失。
- `clearTimeout(hideTimer)`：新提示出現時，取消舊的倒數計時，所以新提示一定會完整顯示 3 秒，而且同時只會有一則。

### 6-9 可重用元件

#### PageTitle.vue：頁面標題

**`frontend/src/components/PageTitle.vue`**

```vue
<!-- 頁面標題：置中粗體＋下方短底線（DESIGN.md 4.2） -->
<script setup>
defineProps({
  title: { type: String, required: true },
})
</script>

<template>
  <h1 class="page-title">{{ title }}</h1>
</template>

<style scoped>
.page-title {
  margin: 0 0 40px;
  font-size: var(--title-size);
  font-weight: 700;
  text-align: center;
  line-height: 1.4;
}

/* 標題下方的短底線 */
.page-title::after {
  content: '';
  display: block;
  width: var(--title-underline);
  max-width: 100%;
  height: var(--line);
  margin: 12px auto 0;
  background: var(--color-text);
}

@media (max-width: 767px) {
  .page-title {
    margin-bottom: 28px;
  }
}
</style>
```

- `defineProps`：宣告這個元件接受哪些設定。`required: true` 代表一定要給。
- `::after`：在標題後面用 CSS「畫」出那條短底線，不用多寫一個 HTML 元素。寬度用 `var(--title-underline)`，所以桌機 220px、平板 180px、手機 120px 會自動切換。

#### BaseCard.vue：卡片

**`frontend/src/components/BaseCard.vue`**

```vue
<!-- 卡片：暖灰背景、細邊框、圓角（DESIGN.md 4.3）。內容用 <slot /> 放進來 -->
<template>
  <div class="card">
    <slot />
  </div>
</template>

<style scoped>
.card {
  background: var(--color-surface);
  border: var(--line) solid var(--color-border);
  border-radius: var(--radius-card);
  padding: var(--card-padding);
}
</style>
```

- `<slot />`：卡片裡要放什麼由使用的人決定。比喻：卡片是**相框**，slot 是放照片的位置。

#### BaseInput.vue：輸入框

**`frontend/src/components/BaseInput.vue`**

```vue
<!--
  輸入框：上方標籤＋白色輸入框（DESIGN.md 4.4）。
  用法：<BaseInput v-model="isbn" label="ISBN 查詢" placeholder="請輸入 13 位數 ISBN 碼..." />
-->
<script setup>
import { useId } from 'vue'

defineProps({
  label: { type: String, required: true },
  placeholder: { type: String, default: '' },
  type: { type: String, default: 'text' },
  /** 手機鍵盤類型，例如 'numeric' 會跳出數字鍵盤 */
  inputmode: { type: String, default: undefined },
  autocomplete: { type: String, default: 'off' },
})

// defineModel：讓父元件可以用 v-model 綁定這個輸入框的值
const model = defineModel({ type: String, default: '' })

// 產生不重複的 id，讓 <label for> 對到 <input id>（點標籤就能聚焦輸入框）
const inputId = useId()
</script>

<template>
  <div class="field">
    <label class="field__label" :for="inputId">{{ label }}</label>
    <input
      :id="inputId"
      v-model="model"
      class="field__input"
      :type="type"
      :placeholder="placeholder"
      :inputmode="inputmode"
      :autocomplete="autocomplete"
    />
  </div>
</template>

<style scoped>
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.field__label {
  color: var(--color-text-muted);
  font-size: 0.95em;
  padding-left: 4px;
}

.field__input {
  width: 100%;
  min-height: 56px;
  padding: 0 24px;
  background: var(--color-input-bg);
  border: var(--line) solid var(--color-border);
  border-radius: var(--radius-input);
  outline: none;
}

.field__input::placeholder {
  color: #A59C92;
}

/* 聚焦時邊框變深，讓使用者知道正在輸入哪一格 */
.field__input:focus {
  border-color: var(--color-text-muted);
}

@media (max-width: 767px) {
  .field__input {
    min-height: 48px;
    padding: 0 16px;
  }
}
</style>
```

- **`defineModel()`**（Vue 3.4 起）：讓元件支援 `v-model`。父元件寫 `<BaseInput v-model="isbn" />`，使用者打字時 `isbn` 會自動更新，反過來改 `isbn` 輸入框也會跟著變。這叫**雙向綁定**。
- `useId()`（Vue 3.5 起）：自動產生不重複的 id。`<label for>` 對到 `<input id>` 之後，點標籤文字就能聚焦輸入框，螢幕報讀軟體也能正確念出欄位名稱。
- `inputmode="numeric"`：手機上會跳出數字鍵盤（輸入 ISBN、手機號碼時好用）。

#### BaseButton.vue：按鈕

**`frontend/src/components/BaseButton.vue`**

```vue
<!--
  按鈕（DESIGN.md 4.5）。
  用法：<BaseButton variant="danger" block @click="logout">登出帳號</BaseButton>
    variant：primary（炭灰，預設）／secondary（棕灰）／danger（紅）
    block：滿版寬度
    spaced：文字加字距（例如「登 入 / 註 冊」）
-->
<script setup>
defineProps({
  variant: { type: String, default: 'primary' },
  type: { type: String, default: 'button' },
  block: { type: Boolean, default: false },
  spaced: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
})
</script>

<template>
  <button
    :type="type"
    :disabled="disabled"
    :class="['btn', `btn--${variant}`, { 'btn--block': block, 'btn--spaced': spaced }]"
  >
    <slot />
  </button>
</template>

<style scoped>
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 56px;
  padding: 0 28px;
  border: none;
  border-radius: var(--radius-btn);
  color: var(--color-bg);
  font-weight: 500;
  cursor: pointer;
}

.btn--primary {
  background: var(--color-text);
}

.btn--secondary {
  background: var(--color-btn-secondary);
}

.btn--danger {
  background: var(--color-danger);
}

.btn--block {
  width: 100%;
}

.btn--spaced {
  letter-spacing: 0.1em;
  font-weight: 700;
}

.btn:hover:not(:disabled) {
  opacity: 0.88;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 767px) {
  .btn {
    min-height: 48px; /* 仍大於 44px，手指好點 */
  }
}
</style>
```

- ``:class="['btn', `btn--${variant}`, {...}]"``：依 props 組出 class。`variant="danger"` 就會有 `btn--danger`，背景變紅。
  - 前面的冒號 `:` 代表「後面是 JavaScript，不是普通文字」。
  - `{ 'btn--block': block }`：`block` 是 true 才加上這個 class。
- `type="button"` 是預設值：放在 `<form>` 裡的按鈕預設是 `submit`，按了會送出表單。要送出的按鈕再明確寫 `type="submit"`。
- 高度 56px（手機 48px），都大於 44px 的最小點擊區域。

#### ErrorBox.vue、EmptyBox.vue：錯誤框與空狀態框

**`frontend/src/components/ErrorBox.vue`**

```vue
<!--
  錯誤／警示框：淡紅底、紅框、深紅粗體字（DESIGN.md 4.6）。
  用法：<ErrorBox>⚠ 錯誤提示：找不到此書籍</ErrorBox>
    center：文字置中（收藏頁的未登入提示用）
-->
<script setup>
defineProps({
  center: { type: Boolean, default: false },
})
</script>

<template>
  <div :class="['error-box', { 'error-box--center': center }]" role="alert">
    <slot />
  </div>
</template>

<style scoped>
.error-box {
  padding: 32px 48px;
  background: var(--color-danger-bg);
  border: var(--line) solid var(--color-danger-border);
  border-radius: var(--radius-input);
  color: var(--color-danger-text);
  font-weight: 700;
}

.error-box--center {
  text-align: center;
}

@media (max-width: 767px) {
  .error-box {
    padding: 24px;
  }
}
</style>
```

**`frontend/src/components/EmptyBox.vue`**

```vue
<!-- 空狀態框：虛線邊框、置中次要色文字（DESIGN.md 4.7） -->
<template>
  <div class="empty-box">
    <slot />
  </div>
</template>

<style scoped>
.empty-box {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  padding: 24px;
  border: var(--line) dashed var(--color-border);
  border-radius: var(--radius-card);
  color: var(--color-text-muted);
  text-align: center;
}
</style>
```

- `role="alert"`：錯誤框出現時，螢幕報讀軟體會主動念出來。

#### AppToast.vue：Toast

**`frontend/src/components/AppToast.vue`**

```vue
<!--
  Toast 提示（DESIGN.md 4.8）：畫面上方置中、3 秒後自動消失、同時只顯示一則。
  只要在 App.vue 放一個；各頁面呼叫 toast.js 的 showToast() 就會出現。
-->
<script setup>
import { toast } from '@/toast'
</script>

<template>
  <!-- Transition：出現與消失時套用淡入淡出（唯一允許的動畫） -->
  <Transition name="toast-fade">
    <div v-if="toast.visible" :class="['toast', `toast--${toast.type}`]" role="status" aria-live="polite">
      {{ toast.message }}
    </div>
  </Transition>
</template>

<style scoped>
.toast {
  position: fixed;
  top: 24px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  width: max-content;
  max-width: min(560px, 90vw); /* 手機上最多為螢幕寬度的 90% */
  padding: 14px 28px;
  border: var(--line) solid transparent;
  border-radius: var(--radius-input);
  text-align: center;
  font-weight: 500;
}

/* 成功／一般提示 */
.toast--success {
  background: var(--color-text);
  border-color: var(--color-text);
  color: var(--color-bg);
}

/* 警告 */
.toast--warning {
  background: var(--color-border);
  border-color: var(--color-text-muted);
  color: var(--color-text);
}

/* 錯誤：沿用錯誤框的紅色系 */
.toast--error {
  background: var(--color-danger-bg);
  border-color: var(--color-danger-border);
  color: var(--color-danger-text);
  font-weight: 700;
}

/* 淡入淡出 */
.toast-fade-enter-active,
.toast-fade-leave-active {
  transition: opacity 0.3s;
}

.toast-fade-enter-from,
.toast-fade-leave-to {
  opacity: 0;
}
</style>
```

- 整個網站只放**一個** AppToast（在 App.vue），它看著 `toast.js` 的公布欄：`visible` 變 true 就出現。
- `<Transition name="toast-fade">`：Vue 內建的動畫外框。元件出現或消失時，自動套上 `toast-fade-enter-active` 等 class，搭配 CSS 做出 0.3 秒的淡入淡出（DESIGN.md 唯一允許的動畫）。
- `position: fixed` ＋ `left: 50%` ＋ `transform: translateX(-50%)`：固定在畫面上方正中間，捲動頁面也不會跑掉。
- `max-width: min(560px, 90vw)`：最寬 560px，手機上不超過螢幕寬度的 90%（`vw` = 螢幕寬度的 1%）。

#### AppNavbar.vue：頂部導覽列

**`frontend/src/components/AppNavbar.vue`**

```vue
<!--
  頂部導覽列（DESIGN.md 4.1）：所有頁面共用。
  左：Library_WabiSabi（回首頁）；右：首頁 ｜ 我的收藏 ｜ 登入 / 註冊（或「暱稱 (個人頁)」）
-->
<script setup>
import { useRoute } from 'vue-router'
import { auth } from '@/auth'

// 目前所在的網址，用來把「目前頁面」的項目加粗
const route = useRoute()
</script>

<template>
  <header class="navbar">
    <RouterLink to="/" class="navbar__logo"><strong>Library_WabiSabi</strong></RouterLink>

    <nav class="navbar__menu">
      <RouterLink to="/" :class="['navbar__item', { 'is-active': route.path === '/' }]">首頁</RouterLink>

      <!-- 未登入點這裡時，路由守衛會提示並導向登入頁（見 router/index.js） -->
      <RouterLink
        to="/favorites"
        :class="['navbar__item', 'navbar__item--divider', { 'is-active': route.path === '/favorites' }]"
      >
        我的收藏
      </RouterLink>

      <!-- 還沒問完後端「有沒有登入」之前先不顯示，避免畫面閃一下「登入 / 註冊」 -->
      <template v-if="auth.ready">
        <RouterLink
          v-if="auth.user"
          to="/profile"
          :class="['navbar__item', 'navbar__item--divider', { 'is-active': route.path === '/profile' }]"
        >
          {{ auth.user.nickname }} (個人頁)
        </RouterLink>
        <RouterLink
          v-else
          to="/login"
          :class="['navbar__item', 'navbar__item--divider', 'navbar__item--muted', { 'is-active': route.path === '/login' }]"
        >
          登入 / 註冊
        </RouterLink>
      </template>
    </nav>
  </header>
</template>

<style scoped>
.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  min-height: 104px;
  padding: 16px max(var(--page-gutter), calc((100% - 1440px) / 2));
  background: var(--color-surface);
}

.navbar__logo {
  font-size: 30px;
  white-space: nowrap;
}

.navbar__logo strong {
  font-weight: 700;
}

.navbar__menu {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 40px;
}

.navbar__item {
  display: inline-flex;
  align-items: center;
  min-height: var(--tap-min); /* 至少 44px 高，方便手指點擊 */
  font-size: 20px;
}

/* 「我的收藏」與第三項前面的細直線 */
.navbar__item--divider::before {
  content: '';
  display: inline-block;
  width: 1px;
  height: 1em;
  margin-right: 14px;
  background: var(--color-text);
}

/* 「登入 / 註冊」平常是較淺的灰色 */
.navbar__item--muted {
  color: var(--color-text-muted);
}

/* 目前所在頁面：加粗 */
.navbar__item.is-active {
  font-weight: 700;
}

/* 平板：字小一點 */
@media (max-width: 1023px) {
  .navbar__logo {
    font-size: 24px;
  }

  .navbar__menu {
    gap: 8px 24px;
  }

  .navbar__item {
    font-size: 18px;
  }
}

/* 手機：logo 一列置中；三個項目在下一列置中（不使用漢堡選單） */
@media (max-width: 767px) {
  .navbar {
    flex-direction: column;
    gap: 4px;
    min-height: auto;
    padding: 16px var(--page-gutter) 8px;
  }

  .navbar__logo {
    font-size: 22px;
  }

  .navbar__menu {
    justify-content: center;
    gap: 0 16px;
  }

  .navbar__item {
    font-size: 16px;
  }

  .navbar__item--divider::before {
    margin-right: 10px;
  }
}
</style>
```

- `RouterLink`：Vue Router 的連結。跟 `<a href>` 很像，但點了不會重新載入整個網頁，只換中間的內容。
- `useRoute()`：取得目前的網址，`route.path === '/favorites'` 就把「我的收藏」加粗。
- `v-if` / `v-else`：已登入顯示「暱稱 (個人頁)」，否則顯示「登入 / 註冊」。暱稱用註冊時的原樣（例如 `Cooqle`）。
- 「我的收藏」**不管有沒有登入都連到 `/favorites`**。未登入時由路由守衛擋下並提示，規則只寫在一個地方。
- **手機版**：`flex-direction: column` 讓 logo 和選單上下排列，選單 `justify-content: center` 置中，不使用漢堡選單。
- `padding: 16px max(var(--page-gutter), calc((100% - 1440px) / 2))`：超寬螢幕時，導覽列內容不會貼到最左右兩邊。

### 6-10 路由與守衛：router/index.js

**`frontend/src/router/index.js`**

```js
// 路由：決定「哪個網址顯示哪一頁」，以及未登入時能不能進去（路由守衛）。

import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import FavoritesView from '@/views/FavoritesView.vue'
import ProfileView from '@/views/ProfileView.vue'
import { auth, loadCurrentUser } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', component: HomeView },
    { path: '/login', component: LoginView },
    {
      path: '/favorites',
      component: FavoritesView,
      // meta：自己加的備註。requiresAuth = 需要登入；loginMessage = 未登入時的提示
      meta: { requiresAuth: true, loginMessage: MESSAGES.FAVORITES_PAGE_LOGIN_REQUIRED },
    },
    {
      path: '/profile',
      component: ProfileView,
      meta: { requiresAuth: true, loginMessage: MESSAGES.PROFILE_PAGE_LOGIN_REQUIRED },
    },
    // 打錯網址：回首頁
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

// 路由守衛：每次換頁「之前」都會執行
router.beforeEach(async (to) => {
  // 先等後端回答「現在有沒有登入」（只有打開網頁的第一次需要真的等）
  await loadCurrentUser()

  if (to.meta.requiresAuth && !auth.user) {
    showToast(to.meta.loginMessage, 'warning')
    return '/login' // 回傳網址 = 改去這一頁
  }
  // 不回傳任何東西 = 放行
})

export default router
```

**白話解釋**
- `routes`：網址與頁面的對照表。
- `meta`：我們自己在路由上加的「備註」。`requiresAuth: true` 代表需要登入，`loginMessage` 是未登入時要顯示的提示。守衛只要看備註，不用寫死「如果是 /favorites 就…」。
- **守衛的流程**：
  ```
  使用者要去 /favorites
     │
     ▼
  await loadCurrentUser()     ← 第一次打開網頁時，等後端回答有沒有登入
     │
     ├─ 需要登入，但 auth.user 是 null → 跳 Toast「請先登入後再檢視收藏內容」→ return '/login'（改去登入頁）
     └─ 其他情況 → 不 return（放行）
  ```
- **新舊寫法**：舊教學（Vue Router 3、4）常寫 `beforeEach((to, from, next) => { ... next('/login') })`，忘了呼叫 `next()` 畫面就會卡住。新寫法直接 `return` 目標網址，不 return 就是放行，比較不會出錯。Vue Router 5 建議用新寫法。
- `/:pathMatch(.*)*`：「其他所有網址」，打錯網址就導回首頁。

### 6-11 網站外框與進入點：App.vue、main.js

**`frontend/src/App.vue`**

```vue
<!-- 整個網站的外框：導覽列＋目前頁面＋Toast -->
<script setup>
import AppNavbar from '@/components/AppNavbar.vue'
import AppToast from '@/components/AppToast.vue'
</script>

<template>
  <AppNavbar />
  <main>
    <!-- 依網址顯示對應的頁面（router/index.js 決定） -->
    <RouterView />
  </main>
  <AppToast />
</template>
```

**`frontend/src/main.js`**

```js
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
// 全域樣式（CSS 變數、基本設定）：只在這裡載入一次，所有元件都能用
import './styles/base.css'

const app = createApp(App)

app.use(router)

app.mount('#app')
```

- `<RouterView />`：「頁面放這裡」。網址是 `/login` 時，這裡就顯示 LoginView。
- `import './styles/base.css'`：全域樣式在進入點載入一次，所有元件都吃得到 CSS 變數。

### 6-12 暫時的頁面

4 個頁面先只放標題，例如：

**`frontend/src/views/FavoritesView.vue`**（暫時版本）

```vue
<!-- 暫時的頁面：步驟 9 完成 -->
<script setup>
import PageTitle from '@/components/PageTitle.vue'
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="我的收藏 — 書籍清單" />
  </div>
</template>
```

其他三頁（`HomeView.vue`、`LoginView.vue`、`ProfileView.vue`）結構相同，只有標題和寬窄不同：首頁 `page--wide`「首頁 — 書籍查詢」；登入 `page--narrow`「會員 登入 / 註冊」；個人頁 `page--narrow`「個人資訊」。

### 對應的 Scenario

| BDD Scenario | 狀態 | 由誰實作 |
|---|---|---|
| 未登入使用者嘗試訪問收藏頁面被拒絕 | ✅ 前端通過（提示＋導向 /login） | `router/index.js` 守衛 |
| 未登入使用者嘗試訪問個人頁面被拒絕 | ✅ 前端通過（提示「請先註冊/登入」＋導向 /login） | `router/index.js` 守衛 |
| 重新整理後仍維持登入（設計決策 13） | ✅ 通過 | `auth.js` 的 `loadCurrentUser` |

### 怎麼驗證成功

**啟動方式（之後每一步都一樣，要開兩個終端機視窗）**
```bash
cd backend
./mvnw spring-boot:run
```
```bash
cd frontend
npm run dev
```
用瀏覽器打開 <http://localhost:5173>。

**驗證 1：能編譯**
```bash
cd frontend
npm run build
```
預期看到 `✓ built in ...ms`，沒有錯誤。（產生的 `dist/` 資料夾可以刪掉，它已被 `.gitignore` 排除。）

**驗證 2：proxy 有效**
```bash
curl http://localhost:5173/api/books/9789861343722
```
打的是 Vite 的 5173，卻拿到後端的書籍 JSON，代表轉接成功。

**驗證 3：瀏覽器實測（2026-10-16）**

| # | 操作 | 結果 |
|---|---|---|
| 1 | 未登入打開首頁 | 導覽列：「首頁」粗體｜我的收藏｜登入 / 註冊（淺灰） ✅ |
| 2 | 未登入點「我的收藏」 | 網址變 `/login`，上方出現警告 Toast「請先登入後再檢視收藏內容」，3 秒後淡出 ✅ |
| 3 | 未登入直接在網址列輸入 `/profile` | 導向 `/login`，Toast「請先註冊/登入」 ✅ |
| 4 | 登入 Cooqle 後重新整理 `/profile` | 停留在個人頁，導覽列顯示「Cooqle (個人頁)」且為粗體，**沒有**被誤判成未登入 ✅ |
| 5 | 登出後再點「我的收藏」 | 再次被擋下並導向 `/login` ✅ |

> 第 4 步的登入，這一步是在瀏覽器開發者工具的 Console 執行下面這行（步驟 8 做完登入頁後就不用了）：
> ```js
> await fetch('/api/auth/login', {method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify({nickname:'Cooqle', mobile:'0900123456'})})
> ```

**驗證 4：RWD（瀏覽器開發者工具的「裝置模式」）**

| 寬度 | 結果 |
|---|---|
| 1280px（桌機） | logo 在左、三個項目在右，同一列 ✅ |
| 768px（平板） | 同桌機，字級略小 ✅ |
| 375px（手機） | logo 一列置中，三個項目在下一列置中；每個項目高 44px ✅ |
| 320px（最小） | 沒有水平捲軸（頁面寬度 = 320px） ✅ |

開啟方式：Chrome 按 `F12`（Mac 是 `Cmd + Option + I`）→ 點左上角的手機平板圖示 → 上方輸入寬度。

---

## 步驟 7：首頁（查詢、錯誤提示、加入收藏）

### 目標
完成首頁 `/` 的三種狀態（DESIGN.md 5.1）與「加入收藏」：
- (a) 初始：虛線空狀態框
- (b) 查詢成功：結果卡片＋「+ 加入收藏」
- (c) 查詢錯誤：紅色錯誤框「⚠ 錯誤提示：{訊息}」
- 查詢中：按鈕顯示「查詢中...」並暫時停用
- 加入收藏：未登入 → 提示並導向登入頁；已登入 → 成功／重複提示

### 名詞先解釋
- **`ref`**：Vue 的「會通知畫面的變數」，適合放單一值（字串、數字、物件）。讀寫時要加 `.value`（`book.value = ...`），但在 `<template>` 裡直接寫 `book` 就好。
  - 和 `reactive` 的差別：`reactive` 用在「一整個物件」（像 `auth`、`toast`），`ref` 用在「單一變數」。
- **`v-if` / `v-else-if` / `v-else`**：條件顯示。像一串 if-else，只會顯示**第一個**成立的區塊。首頁就靠它在三種狀態之間切換。
- **`@submit.prevent`**：表單送出時（按按鈕或按 Enter）執行函式，`.prevent` 阻止瀏覽器預設的「重新整理網頁」。
- **`encodeURIComponent`**：把字串轉成可以安全放進網址的格式（例如空白變 `%20`）。

### 建立或修改的檔案
```
frontend/src/
├── validators.js         新增：前端欄位驗證（這一步先放 ISBN）
└── views/HomeView.vue    修改：完成首頁
```

### 7-1 前端驗證：validators.js

**`frontend/src/validators.js`**

```js
// 前端欄位驗證：規則與後端相同（後端仍會再驗證一次，前端驗證只是讓使用者更快看到提示）。
// 每個函式回傳「錯誤訊息」；沒有錯誤時回傳空字串 ''。

import { MESSAGES } from '@/messages'

/** ISBN：去除前後空白後，必須是 13 碼數字 */
export function validateIsbn(isbn) {
  if (isbn === '') {
    return MESSAGES.ISBN_REQUIRED
  }
  if (!/^[0-9]{13}$/.test(isbn)) {
    return MESSAGES.ISBN_INVALID
  }
  return ''
}
```

**白話解釋**
- `/^[0-9]{13}$/` 是 JavaScript 的正規表示式寫法（前後用斜線包起來），規則和後端的 `[0-9]{13}` 一樣。`.test(isbn)` 回傳 true 或 false。
- **為什麼前後端都要驗證？**
  - 前端驗證：使用者馬上看到提示，不用等網路來回（體驗好）。
  - 後端驗證：前端的程式碼使用者看得到也改得到，有人可以跳過畫面直接呼叫 API（安全）。
  - 所以**後端驗證是必須的，前端驗證是加分**。
- **空白 ISBN 為什麼只能由前端處理？**（設計決策 10）API 網址是 `/api/books/{isbn}`，ISBN 空白時網址變成 `/api/books/`，根本對不到這支 API。所以由前端直接顯示「請輸入 ISBN 碼」，不呼叫 API。
- 之後的登入頁（步驟 8）也會在這個檔案加上暱稱、手機的驗證。

### 7-2 首頁：HomeView.vue

**`frontend/src/views/HomeView.vue`**

```vue
<!--
  首頁 /：用 ISBN 查詢書籍（DESIGN.md 5.1）。
  三種狀態：初始（虛線空狀態框）、查詢成功（結果卡片）、查詢錯誤（紅色錯誤框）。
-->
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseButton from '@/components/BaseButton.vue'
import BaseCard from '@/components/BaseCard.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'
import { validateIsbn } from '@/validators'

const router = useRouter()

// ===== 畫面狀態（ref：值一改，畫面就自動更新） =====
const isbnInput = ref('') // 輸入框的內容（保留使用者輸入的原樣）
const book = ref(null) // 查到的書；null = 沒有結果
const errorMessage = ref('') // 錯誤訊息；'' = 沒有錯誤
const searching = ref(false) // 是否正在查詢（按鈕顯示「查詢中...」）
const adding = ref(false) // 是否正在加入收藏（避免連按）

/** 按下「查詢」 */
async function search() {
  const isbn = isbnInput.value.trim()

  // 每次查詢前先清掉上一次的結果與錯誤
  book.value = null
  errorMessage.value = ''

  // 前端先驗證：空白、格式錯誤都不呼叫 API（設計決策 10）
  const invalid = validateIsbn(isbn)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  searching.value = true
  const result = await api.get(`/api/books/${encodeURIComponent(isbn)}`)
  searching.value = false

  if (result.ok) {
    book.value = result.data
  } else {
    // 404 找不到此書籍、503 查詢失敗，請稍後再試…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 按下「+ 加入收藏」 */
async function addFavorite() {
  // 未登入：提示並導向登入/註冊頁
  if (!auth.user) {
    goLogin()
    return
  }

  adding.value = true
  const result = await api.post('/api/favorites/add', { isbn: book.value.isbn })
  adding.value = false

  if (result.ok) {
    showToast(result.data.message) // 已成功加入收藏
  } else if (result.status === 409) {
    showToast(result.data.message, 'warning') // 此書籍已在收藏清單中，請勿重複收藏
  } else if (result.status === 401) {
    // 畫面以為有登入，但 Session 已經失效：當作未登入處理
    setLoggedOut()
    goLogin()
  } else {
    showToast(result.data.message, 'error')
  }
}

function goLogin() {
  showToast(MESSAGES.FAVORITE_LOGIN_REQUIRED, 'warning')
  router.push('/login')
}

/** 欄位沒有資料時顯示「—」 */
function orDash(value) {
  return value ? value : '—'
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="首頁 — 書籍查詢" />

    <!-- form + @submit.prevent：按 Enter 也能查詢，而且不會重新整理網頁 -->
    <form class="search" @submit.prevent="search">
      <BaseInput
        v-model="isbnInput"
        class="search__input"
        label="ISBN 查詢"
        placeholder="請輸入 13 位數 ISBN 碼..."
        inputmode="numeric"
      />
      <BaseButton type="submit" class="search__button" spaced :disabled="searching">
        {{ searching ? '查詢中...' : '查詢' }}
      </BaseButton>
    </form>

    <!-- 狀態 (c)：查詢錯誤 -->
    <ErrorBox v-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- 狀態 (b)：查詢成功 -->
    <BaseCard v-else-if="book">
      <p class="result__caption"><strong>查詢結果</strong> (Search Result)</p>
      <h2 class="result__title">書名：{{ book.title }}</h2>
      <p class="result__line">作者：{{ orDash(book.author) }}</p>
      <p class="result__line">出版日期：{{ orDash(book.publishDate) }}</p>
      <p class="result__isbn">ISBN：{{ book.isbn }}</p>
      <BaseButton variant="secondary" class="result__add" :disabled="adding" @click="addFavorite">
        + 加入收藏
      </BaseButton>
    </BaseCard>

    <!-- 狀態 (a)：初始（查詢中不顯示） -->
    <EmptyBox v-else-if="!searching">
      請在上方輸入 ISBN 碼並點擊「查詢」以檢視書籍詳細資訊
    </EmptyBox>
  </div>
</template>

<style scoped>
/* ===== 查詢列：輸入框約 70%＋按鈕約 30%，同一列 ===== */
.search {
  display: flex;
  align-items: flex-end; /* 按鈕對齊輸入框底部（輸入框上方有標籤） */
  gap: 32px;
  margin-bottom: 48px;
}

.search__input {
  flex: 7;
}

.search__button {
  flex: 3;
}

/* ===== 結果卡片 ===== */
.result__caption {
  margin: 0 0 24px;
  color: var(--color-text-muted);
}

.result__title {
  margin: 0 0 20px;
  font-size: 1.3em;
  font-weight: 700;
}

.result__line {
  margin: 0 0 16px;
}

.result__isbn {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.9em;
}

/* 「+ 加入收藏」：靠左、約卡片寬 35%；與 ISBN 行至少隔 16px（DESIGN.md 5.1-b） */
.result__add {
  width: 35%;
  margin-top: 24px;
}

/* 平板：按鈕約卡片寬 50% */
@media (max-width: 1023px) {
  .search {
    gap: 24px;
  }

  .result__add {
    width: 50%;
  }
}

/* 手機：輸入框與按鈕上下排列、各自滿寬；加入收藏按鈕滿寬 */
@media (max-width: 767px) {
  .search {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
    margin-bottom: 32px;
  }

  .result__add {
    width: 100%;
  }
}
</style>
```

**白話解釋**

**畫面狀態**：整個首頁只靠 5 個 `ref` 決定要顯示什麼。
| 變數 | 意思 | 影響畫面 |
|---|---|---|
| `isbnInput` | 輸入框內容 | 保留使用者輸入的原樣（DESIGN 規定錯誤時輸入框要保留） |
| `book` | 查到的書 | 有值 → 顯示結果卡片 |
| `errorMessage` | 錯誤訊息 | 有值 → 顯示錯誤框 |
| `searching` | 查詢中 | 按鈕變「查詢中...」並停用；不顯示空狀態框 |
| `adding` | 加入收藏中 | 按鈕停用，避免連按送出兩次 |

**三種狀態的切換**（`<template>` 裡的 `v-if` 鏈）：
```
errorMessage 有值？ → 錯誤框 (c)
否則 book 有值？    → 結果卡片 (b)
否則不在查詢中？    → 空狀態框 (a)
（查詢中：三個都不顯示）
```

**`search()` 的流程**
1. `trim()` 去除前後空白。
2. 清掉上一次的結果與錯誤，避免新舊畫面混在一起。
3. 前端驗證：不合格就顯示錯誤，`return` 結束，**不呼叫 API**。
4. `searching = true`，按鈕變「查詢中...」。
5. `await api.get(...)` 等後端回應。
6. 成功 → `book` 放資料；失敗 → `errorMessage` 放後端回傳的訊息（找不到此書籍、查詢失敗，請稍後再試…）。

**`addFavorite()` 的流程**
| 情況 | 處理 | 對應 |
|---|---|---|
| 畫面上是未登入（`auth.user` 是 null） | 警告 Toast「請先登入或註冊會員以使用收藏功能」＋ `router.push('/login')` | BDD Scenario |
| 201 成功 | 成功 Toast，顯示後端的「已成功加入收藏」 | BDD Scenario |
| 409 重複 | 警告 Toast，顯示後端的「此書籍已在收藏清單中，請勿重複收藏」 | BDD Scenario（BDD 寫的是「警告訊息」，所以用 warning 樣式） |
| 401 | 畫面以為有登入，其實 Session 已失效：`setLoggedOut()` 後，跟未登入一樣處理 | 計畫階段的預設決定 |
| 其他錯誤 | 錯誤 Toast | — |

- `router.push('/login')`：用程式換頁，效果和點 `RouterLink` 一樣。
- `orDash()`：Google Books 偶爾沒有作者或出版日期，這時顯示「—」，不會只留一個冒號。

**樣式重點**
- 查詢列用 `display: flex`，輸入框 `flex: 7`、按鈕 `flex: 3`，比例約 70%：30%。
- `align-items: flex-end`：輸入框上方有標籤，按鈕對齊輸入框的**底部**才會跟輸入框同高。
- 「+ 加入收藏」寬度：桌機 35%、平板 50%、手機 100%（DESIGN.md 3.1）。
- `.result__add` 的 `margin-top: 24px`：線稿中 ISBN 行和按鈕太近，DESIGN.md 要求至少 16px。
- 手機版：`flex-direction: column` 讓輸入框和按鈕上下排列，`align-items: stretch` 讓兩者都滿寬。

### 對應的 Scenario

| BDD Scenario | 狀態 | 說明 |
|---|---|---|
| 成功查詢到存在的書籍資訊 | ✅ 前後端通過 | 顯示書名、作者、出版日期與「加入收藏」按鈕 |
| 本機沒有但 Google Books 有收錄的書籍 | 🔸 後端以 Mock 通過；畫面沿用同一個結果卡片 | 實測當天 Google 回 429，無法用真實資料測 |
| 本機沒有且 Google Books 無法連線時顯示錯誤 | ✅ 前後端通過 | 不帶金鑰時 Google 回 429，剛好就是真實的「無法使用」情境，畫面顯示「查詢失敗，請稍後再試」 |
| 無效或不存在的 ISBN：9780000000000 | 🔸 後端以 Mock 通過 | 真實環境下 Google 回 429，所以畫面顯示的是「查詢失敗，請稍後再試」；Google 恢復後應顯示「找不到此書籍」 |
| 無效或不存在的 ISBN：INVALID_ISBN | ✅ 前後端通過 | 前端直接擋下，沒有呼叫 API |
| 無效或不存在的 ISBN：978986134372 | ✅ 前後端通過 | 同上 |
| 無效或不存在的 ISBN：空白 | ✅ 前端通過 | 前端直接顯示「請輸入 ISBN 碼」 |
| 未登入狀態下點擊「加入收藏」需引導至登入/註冊 | ✅ 前端通過 | Toast＋導向 /login |
| 已登入會員成功將書籍加入個人收藏 | ✅ 前後端通過 | Toast「已成功加入收藏」 |
| 已登入會員重複收藏書籍時跳出提示 | ✅ 前後端通過 | 警告 Toast，收藏數量維持 1 |

### 怎麼驗證成功

啟動後端和前端（見步驟 6），打開 <http://localhost:5173>。

**瀏覽器實測（2026-10-16，桌機 1280px）**

| # | 操作 | 結果 |
|---|---|---|
| 1 | 打開首頁 | 虛線框「請在上方輸入 ISBN 碼並點擊「查詢」以檢視書籍詳細資訊」 ✅ |
| 2 | 輸入 `9789861343722` 按 Enter | 結果卡片：書名（粗體）、作者、出版日期、ISBN（淺色）、「+ 加入收藏」；ISBN 行和按鈕相距 24px ✅ |
| 3 | 輸入 `INVALID_ISBN` 查詢 | 錯誤框「⚠ 錯誤提示：ISBN 碼格式錯誤或無效」，輸入框保留原文 ✅ |
| 4 | 輸入 `978986134372` 查詢 | 同上 ✅ |
| 5 | 只輸入空白查詢 | 「⚠ 錯誤提示：請輸入 ISBN 碼」 ✅ |
| 6 | 第 3～5 步的網路紀錄 | 開發者工具 Network 分頁**沒有**出現 `/api/books` 請求（前端擋下） ✅ |
| 7 | 輸入本機沒有的 `9780306406157` | 等待 Google 時按鈕顯示「查詢中...」且無法點擊；之後顯示「查詢失敗，請稍後再試」（Google 回 429） ✅ |
| 8 | 未登入，查詢後點「+ 加入收藏」 | 警告 Toast「請先登入或註冊會員以使用收藏功能」，導向 `/login` ✅ |
| 9 | 登入 Cooqle，查詢後點「+ 加入收藏」 | Toast「已成功加入收藏」 ✅ |
| 10 | 再點一次 | 警告 Toast「此書籍已在收藏清單中，請勿重複收藏」，收藏數量仍是 1 ✅ |
| 11 | 頁面停留期間 Session 失效，再點「+ 加入收藏」 | Toast「請先登入或註冊會員以使用收藏功能」，導向 `/login`，導覽列變回「登入 / 註冊」 ✅ |

> 第 9 步的登入，在登入頁完成前（步驟 8）用 Console 執行步驟 6 提供的 fetch 指令。實測加入的收藏已刪除。

**RWD 檢查**

| 寬度 | 結果 |
|---|---|
| 1280px | 輸入框約 70%＋按鈕約 30% 同一列；加入收藏按鈕約卡片 35%；卡片內距 48px ✅ |
| 768px | 同一列；加入收藏按鈕 = 卡片內容寬 50%；卡片內距 32px ✅ |
| 375px | 輸入框與「查詢」上下排列且都滿寬；加入收藏按鈕滿寬；長書名自動換行；內文 16px、標題 24px；沒有水平捲軸 ✅ |

---

## 步驟 8：登入 / 註冊頁

### 目標
完成 `/login`（DESIGN.md 5.2）：
- 窄卡片裡放「暱稱」「手機號碼」兩個輸入框，以及滿版的「登入 / 註冊」按鈕。
- 前端先驗證（規則和順序都和後端相同），錯誤用 Toast（錯誤樣式）顯示。
- 成功：更新登入狀態 → Toast「登入成功」→ 跳轉首頁。

### 建立或修改的檔案
```
frontend/src/
├── validators.js        修改：加上 validateLogin
└── views/LoginView.vue  修改：完成登入頁
```

### 8-1 validators.js（修改後全文）

**`frontend/src/validators.js`**

```js
// 前端欄位驗證：規則與後端相同（後端仍會再驗證一次，前端驗證只是讓使用者更快看到提示）。
// 每個函式回傳「錯誤訊息」；沒有錯誤時回傳空字串 ''。

import { MESSAGES } from '@/messages'

/** ISBN：去除前後空白後，必須是 13 碼數字 */
export function validateIsbn(isbn) {
  if (isbn === '') {
    return MESSAGES.ISBN_REQUIRED
  }
  if (!/^[0-9]{13}$/.test(isbn)) {
    return MESSAGES.ISBN_INVALID
  }
  return ''
}

/**
 * 登入/註冊（傳入已去除前後空白的值）。
 * 檢查順序與後端相同：暱稱空白 → 手機空白 → 暱稱格式 → 暱稱長度 → 手機格式
 */
export function validateLogin(nickname, mobile) {
  if (nickname === '') {
    return MESSAGES.NICKNAME_REQUIRED
  }
  if (mobile === '') {
    return MESSAGES.MOBILE_REQUIRED
  }
  if (!/^[A-Za-z0-9_-]+$/.test(nickname)) {
    return MESSAGES.NICKNAME_INVALID
  }
  if (nickname.length > 20) {
    return MESSAGES.NICKNAME_TOO_LONG
  }
  if (!/^[0-9]{10}$/.test(mobile)) {
    return MESSAGES.MOBILE_INVALID
  }
  return ''
}
```

**白話解釋**
- 檢查順序和後端 `UserService.validate()` **完全一樣**：暱稱空白 → 手機空白 → 暱稱格式 → 暱稱長度 → 手機格式。前後端順序一致，同樣的輸入不管被哪一邊擋下，看到的都是同一則訊息。
- 傳進來的值已經在頁面裡 `trim()` 過，所以這裡直接判斷 `=== ''`。
- `/^[A-Za-z0-9_-]+$/`：和後端 `NICKNAME_PATTERN` 相同（說明見步驟 4-4）。
- 「暱稱與手機號碼不符」「此暱稱已被使用」需要查資料庫，前端沒辦法判斷，只能由後端回傳。

### 8-2 登入頁：LoginView.vue

**`frontend/src/views/LoginView.vue`**

```vue
<!--
  登入 / 註冊 /login（DESIGN.md 5.2）：登入與註冊合一，只要暱稱＋手機。
  錯誤訊息一律用 Toast（錯誤樣式）顯示。
-->
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseButton from '@/components/BaseButton.vue'
import { api } from '@/api'
import { setLoggedIn } from '@/auth'
import { showToast } from '@/toast'
import { validateLogin } from '@/validators'

const router = useRouter()

const nickname = ref('')
const mobile = ref('')
const submitting = ref(false) // 送出中：按鈕暫時停用，避免連按

/** 按下「登入 / 註冊」 */
async function submit() {
  const trimmedNickname = nickname.value.trim()
  const trimmedMobile = mobile.value.trim()

  // 前端先驗證（規則與後端相同）
  const invalid = validateLogin(trimmedNickname, trimmedMobile)
  if (invalid) {
    showToast(invalid, 'error')
    return
  }

  submitting.value = true
  const result = await api.post('/api/auth/login', { nickname: trimmedNickname, mobile: trimmedMobile })
  submitting.value = false

  if (result.ok) {
    setLoggedIn(result.data) // 導覽列馬上變成「暱稱 (個人頁)」
    showToast(result.data.message) // 登入成功（新註冊也是這句）
    router.push('/')
  } else {
    // 暱稱與手機號碼不符、此暱稱已被使用…都顯示後端的訊息
    showToast(result.data.message, 'error')
  }
}
</script>

<template>
  <div class="page page--narrow">
    <PageTitle title="會員 登入 / 註冊" />

    <BaseCard>
      <form class="login-form" @submit.prevent="submit">
        <BaseInput v-model="nickname" label="暱稱 (Nickname)" placeholder="例如：Cooqle" autocomplete="nickname" />
        <BaseInput
          v-model="mobile"
          label="手機號碼 (Mobile)"
          placeholder="例如：0900123456"
          type="tel"
          inputmode="numeric"
          autocomplete="tel"
        />
        <BaseButton type="submit" class="login-form__submit" block spaced :disabled="submitting">
          登入 / 註冊
        </BaseButton>
      </form>
    </BaseCard>
  </div>
</template>

<style scoped>
.login-form {
  display: flex;
  flex-direction: column;
  gap: 32px;
  padding: 8px 40px;
}

.login-form__submit {
  margin-top: 16px;
}

/* 平板以下：卡片本身的內距已經變小，表單不再額外內縮 */
@media (max-width: 1023px) {
  .login-form {
    padding: 0;
  }
}

@media (max-width: 767px) {
  .login-form {
    gap: 24px;
  }

  .login-form__submit {
    margin-top: 8px;
  }
}
</style>
```

**白話解釋**
- **`submit()` 的流程**
  1. `trim()` 去除前後空白（計畫階段 Q4）。
  2. 前端驗證，有錯就跳錯誤 Toast，`return` 結束，不呼叫 API。
  3. 呼叫 `POST /api/auth/login`。送出的是 trim 過的值。
  4. 成功：
     - `setLoggedIn(result.data)`：更新全站共用的 `auth.user`，導覽列**立刻**變成「Cooqle (個人頁)」，不用重新整理。
     - Toast 顯示後端的「登入成功」。全新暱稱自動註冊時，後端回的也是同一句（設計決策 11）。
     - `router.push('/')` 跳轉首頁。
  5. 失敗：錯誤 Toast 顯示後端的訊息。
- **`type="tel"` ＋ `inputmode="numeric"`**：手機號碼欄位在手機上會跳出數字鍵盤。用 `tel` 而不是 `number`，因為 `number` 會把開頭的 0 吃掉，還會出現上下調整的小箭頭。
- **`autocomplete`**：讓瀏覽器可以記住、自動填入暱稱和手機。
- **刻意沒有設定 `maxlength="20"`**：設了的話，使用者根本打不出第 21 個字，就看不到 BDD 規定的「暱稱長度不可超過 20 個字元」提示。
- **樣式**：`.login-form` 用 `flex-direction: column` ＋ `gap` 讓欄位上下排列、間距一致。桌機時表單左右再內縮 40px，看起來比較接近線稿（輸入框比卡片窄一圈）。

### 對應的 Scenario

| BDD Scenario | 狀態 | 說明 |
|---|---|---|
| 使用暱稱與手機號碼成功登入 | ✅ 前後端通過 | Toast「登入成功」→ 跳轉首頁 |
| 暱稱大小寫視為相同，可登入同一個帳號 | ✅ 前後端通過 | 輸入 `cooqle`，導覽列顯示原樣 `Cooqle` |
| 使用全新暱稱與手機號碼自動完成註冊並登入 | ✅ 後端通過；🔸 畫面流程與登入完全相同 | 實測時為了不在你的 MySQL 留下測試帳號，沒有在畫面上實際註冊；列入手動測試清單 |
| 登入/註冊時輸入無效資料（7 組） | ✅ 前後端通過 | 7 組都由前端擋下並顯示正確訊息，沒有呼叫 API |
| 手機號碼已註冊但暱稱不同 | ✅ 前後端通過 | 錯誤 Toast「暱稱與手機號碼不符」，維持未登入 |
| 手機號碼是新的但暱稱已被使用 | ✅ 前後端通過 | 錯誤 Toast「此暱稱已被使用」，維持未登入 |

### 怎麼驗證成功

**瀏覽器實測（2026-10-16）**

| # | 輸入（暱稱 / 手機） | 結果 |
|---|---|---|
| 1 | （空白） / 0900123456 | 錯誤 Toast「請輸入暱稱」，停在 `/login` ✅ |
| 2 | Cooqle / （空白） | 「請輸入手機號碼」 ✅ |
| 3 | Cooqle / 12345 | 「請輸入有效的手機號碼格式 (10碼)」 ✅ |
| 4 | 小明 / 0900123456 | 「暱稱僅限英文、數字、- 與 _」 ✅ |
| 5 | Coo qle / 0900123456 | 「暱稱僅限英文、數字、- 與 _」 ✅ |
| 6 | Cooqle! / 0900123456 | 「暱稱僅限英文、數字、- 與 _」 ✅ |
| 7 | ThisNicknameIsWayTooLong123 / 0900123456 | 「暱稱長度不可超過 20 個字元」 ✅ |
| — | 第 1～7 步的網路紀錄 | 沒有任何 `/api/auth/login` 請求（全部由前端擋下） ✅ |
| 8 | Another_One / 0900123456 | 錯誤 Toast「暱稱與手機號碼不符」（後端回 409），`/api/auth/me` 仍是 401 ✅ |
| 9 | COOQLE / 0955000111 | 錯誤 Toast「此暱稱已被使用」（後端回 409） ✅ |
| 10 | cooqle / 0900123456 | 成功 Toast「登入成功」→ 跳到首頁，導覽列「Cooqle (個人頁)」 ✅ |

**RWD 檢查**

| 寬度 | 結果 |
|---|---|
| 1280px | 卡片寬 720px 置中，與線稿 `login.png` 一致 ✅ |
| 768px | 卡片寬 720px（左右各留 24px），卡片內距 32px ✅ |
| 375px | 卡片滿寬（左右各留 16px），內距 24px；輸入框與按鈕高 48px；沒有水平捲軸 ✅ |

> 從這一步開始就可以直接用登入頁登入，不需要再用 Console 的 fetch 指令。

---

## 步驟 9：收藏頁（清單、刪除、Session 失效備用畫面）

### 目標
完成 `/favorites`（DESIGN.md 5.3）：
- (a) 已登入：副標「會員「{暱稱}」的私人藏書 (共 N 本)」＋每本書一張卡片，右側「刪除」。
- 收藏為 0 本：虛線空狀態框「目前還沒有收藏的書籍」。
- 刪除：`window.confirm()` 確認 → Toast「已移除收藏」→ 卡片消失、「共 N 本」更新。
- (b) 未登入提示畫面：**只在停留在本頁時 Session 失效（API 回 401）才顯示**。一般未登入的人在進來之前就會被路由守衛擋下（步驟 6）。

### 名詞先解釋
- **`onMounted`**：Vue 的「生命週期」函式，在頁面**顯示到畫面上之後**執行一次。適合在這裡載入資料。
- **`v-for`**：清單有幾筆就重複畫幾次。`v-for="item in favorites"` 的意思是：每一筆叫做 `item`，各畫一張卡片。
- **`:key`**：給每一筆一個不重複的身分證（這裡用收藏 id）。刪掉其中一筆時，Vue 才知道要移除**哪一張**卡片，不會搞混。
- **`filter`**：JavaScript 陣列的「篩選」。`favorites.filter((f) => f.id !== item.id)` 會留下「id 不是要刪的那一筆」的所有項目，也就是把那一筆拿掉。
- **`window.confirm(訊息)`**：瀏覽器內建的確認視窗，按「確定」回傳 `true`、按「取消」回傳 `false`。不用安裝任何套件（DESIGN.md 4.9）。

### 建立或修改的檔案
```
frontend/src/views/FavoritesView.vue   修改：完成收藏頁
```

### 9-1 收藏頁：FavoritesView.vue

**`frontend/src/views/FavoritesView.vue`**

```vue
<!--
  收藏頁 /favorites（DESIGN.md 5.3）：需要登入（路由守衛把關）。
  (a) 已登入：收藏清單，每本書旁邊有「刪除」；沒有收藏時顯示空狀態框。
  (b) 未登入提示畫面：只在「停留在本頁時 Session 失效（API 回 401）」時顯示（備用）。
-->
<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BaseButton from '@/components/BaseButton.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'

const router = useRouter()

const favorites = ref([]) // 收藏清單
const loading = ref(true) // 第一次載入中
const sessionExpired = ref(false) // Session 失效 → 顯示未登入提示畫面
const errorMessage = ref('') // 其他錯誤（例如連不上後端）
const deletingId = ref(null) // 正在刪除哪一筆（按鈕暫時停用）

// onMounted：頁面顯示出來之後執行一次
onMounted(loadFavorites)

async function loadFavorites() {
  loading.value = true
  const result = await api.get('/api/favorites')
  loading.value = false

  if (result.ok) {
    favorites.value = result.data
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    errorMessage.value = result.data.message
  }
}

/** 按下某本書的「刪除」 */
async function removeFavorite(item) {
  // 瀏覽器內建的確認視窗：按「取消」就什麼都不做（DESIGN.md 4.9）
  if (!window.confirm(MESSAGES.DELETE_CONFIRM)) {
    return
  }

  deletingId.value = item.id
  const result = await api.delete(`/api/favorites/${item.id}`)
  deletingId.value = null

  if (result.ok) {
    showToast(result.data.message) // 已移除收藏
    // 從畫面上的清單拿掉這一筆（「共 N 本」會自動跟著更新）
    favorites.value = favorites.value.filter((f) => f.id !== item.id)
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 例如另一個分頁已經刪掉了（404 找不到此收藏）：提示後重新載入清單
    showToast(result.data.message, 'error')
    loadFavorites()
  }
}

function handleSessionExpired() {
  setLoggedOut() // 導覽列變回「登入 / 註冊」
  favorites.value = [] // 不再顯示任何收藏內容
  sessionExpired.value = true
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="我的收藏 — 書籍清單" />

    <!-- (b) 未登入提示畫面（Session 失效時的備用） -->
    <template v-if="sessionExpired">
      <ErrorBox center class="guest">
        <p class="guest__title">您目前為未登入狀態</p>
        <p class="guest__text">請先登入或註冊會員後，即可檢視與管理您的個人藏書</p>
      </ErrorBox>
      <div class="guest__action">
        <BaseButton class="guest__button" @click="router.push('/login')">前往登入 / 註冊</BaseButton>
      </div>
    </template>

    <!-- 其他錯誤 -->
    <ErrorBox v-else-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- (a) 已登入：清單（載入中先不顯示，避免閃一下「目前還沒有收藏」） -->
    <template v-else-if="!loading">
      <h2 class="summary">會員「{{ auth.user?.nickname }}」的私人藏書 (共 {{ favorites.length }} 本)</h2>

      <EmptyBox v-if="favorites.length === 0">目前還沒有收藏的書籍</EmptyBox>

      <ul v-else class="list">
        <!-- v-for：清單有幾筆就畫幾張卡片；:key 讓 Vue 分辨每一筆 -->
        <li v-for="item in favorites" :key="item.id">
          <BaseCard class="item">
            <div class="item__info">
              <h3 class="item__title">{{ item.title }}</h3>
              <p class="item__meta">作者：{{ item.author || '—' }} | ISBN: {{ item.isbn }}</p>
            </div>
            <BaseButton
              variant="danger"
              class="item__delete"
              :disabled="deletingId === item.id"
              @click="removeFavorite(item)"
            >
              刪除
            </BaseButton>
          </BaseCard>
        </li>
      </ul>
    </template>
  </div>
</template>

<style scoped>
/* 左對齊粗體副標：會員「Cooqle」的私人藏書 (共 2 本) */
.summary {
  margin: 0 0 24px;
  padding-left: 16px;
  font-size: 1.1em;
  font-weight: 700;
}

/* ===== 收藏清單 ===== */
.list {
  display: flex;
  flex-direction: column;
  gap: 24px; /* 卡片間距約 24px */
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 左：書名與資訊；右：「刪除」垂直置中 */
.item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding-top: 40px;
  padding-bottom: 40px;
}

.item__info {
  min-width: 0; /* 讓長書名可以換行，不會把按鈕擠出去 */
}

.item__title {
  margin: 0 0 16px;
  font-size: 1.1em;
  font-weight: 700;
}

.item__meta {
  margin: 0;
  color: var(--color-text-muted);
}

.item__delete {
  flex-shrink: 0;
  width: 220px;
}

/* ===== 未登入提示畫面 ===== */
.guest {
  margin-top: 48px;
}

.guest__title {
  margin: 0 0 8px;
  font-size: 1.15em;
}

.guest__text {
  margin: 0;
  font-weight: 400;
}

.guest__action {
  display: flex;
  justify-content: center;
  margin-top: 56px;
}

.guest__button {
  width: 340px;
  max-width: 100%;
}

/* 平板：按鈕窄一點 */
@media (max-width: 1023px) {
  .item {
    padding-top: 32px;
    padding-bottom: 32px;
  }

  .item__delete {
    width: 160px;
  }
}

/* 手機：書名與資訊在上，「刪除」在下並滿寬 */
@media (max-width: 767px) {
  .summary {
    padding-left: 0;
  }

  .item {
    flex-direction: column;
    align-items: stretch;
    gap: 20px;
    padding-top: 24px;
    padding-bottom: 24px;
  }

  .item__delete {
    width: 100%;
  }

  .guest {
    margin-top: 24px;
  }

  .guest__action {
    margin-top: 32px;
  }
}
</style>
```

**白話解釋**

**畫面狀態**
| 變數 | 意思 |
|---|---|
| `favorites` | 收藏清單（陣列）。長度就是「共 N 本」 |
| `loading` | 第一次載入中：先什麼都不顯示，避免閃一下「目前還沒有收藏的書籍」 |
| `sessionExpired` | Session 失效 → 顯示未登入提示畫面 |
| `errorMessage` | 其他錯誤（例如後端沒開） |
| `deletingId` | 正在刪除哪一筆：那顆按鈕暫時停用，避免連按 |

**畫面切換（`v-if` 鏈）**
```
sessionExpired？  → 未登入提示畫面 (b)
否則 errorMessage？ → 錯誤框
否則載入完成？      → 副標＋（0 本 → 空狀態框；否則 → 清單） (a)
```

**刪除的流程**
1. `window.confirm(...)`：按「取消」就 `return`，什麼都不做。
2. 呼叫 `DELETE /api/favorites/{id}`。
3. 成功 → Toast「已移除收藏」，用 `filter` 從清單拿掉那一筆。「共 N 本」用的是 `favorites.length`，會**自動**跟著變。
4. 401 → `handleSessionExpired()`：清掉登入狀態與清單，改顯示未登入提示畫面。
5. 其他錯誤（例如另一個分頁已經刪掉，後端回 404「找不到此收藏」）→ 錯誤 Toast，並重新載入清單，讓畫面和資料庫一致。

**為什麼未登入提示畫面只是「備用」？**（DESIGN.md 第 7 節已確認）
BDD 規定未登入進入收藏頁時，要「跳出提示並自動導向登入頁」，這由路由守衛完成，一般不會看到這個畫面。只有在使用者**已經在收藏頁上**、而 Session 剛好失效（例如閒置太久、在別的分頁登出）時，按下刪除收到 401，才會切換成這個畫面。這時清單會被清空，所以 BDD 的「無法看到任何先前收藏的書籍內容」也成立。

**樣式重點**
- 卡片內 `display: flex` ＋ `justify-content: space-between` ＋ `align-items: center`：左邊資訊、右邊按鈕，按鈕垂直置中。
- `.item__info { min-width: 0 }`：flex 子元素預設不會比內容窄。加上這行，長書名才會換行，不會把按鈕擠出卡片。
- `.item__delete { flex-shrink: 0 }`：按鈕寬度固定，不會被壓扁。
- 手機版 `flex-direction: column`：資訊在上、按鈕在下並滿寬（DESIGN.md 3.1）。
- `<ul>` / `<li>`：清單用 HTML 的清單標籤，螢幕報讀軟體會念出「清單，共 2 項」。`list-style: none` 拿掉前面的圓點。
- `auth.user?.nickname`：`?.` 是「安全取值」。萬一 `auth.user` 是 null，不會出錯，只會得到 undefined。

### 對應的 Scenario

| BDD Scenario | 狀態 | 說明 |
|---|---|---|
| 已登入會員在收藏頁面檢視自己的收藏清單 | ✅ 前後端通過 | 顯示 2 本書，每本旁邊有「刪除」 |
| 會員從收藏頁面成功刪除書籍 | ✅ 前後端通過 | 確認視窗 → 「已移除收藏」→ 卡片消失 |
| 未登入使用者嘗試訪問收藏頁面被拒絕 | ✅（步驟 6 的路由守衛） | |
| 在個人頁面登出後無法再查看收藏內容 | 🔸 收藏頁部分已完成；「從個人頁登出」在步驟 10 | 登出後進收藏頁會被守衛擋下；停留在收藏頁時 Session 失效會顯示備用畫面且不顯示任何收藏 |

### 怎麼驗證成功

**瀏覽器實測（2026-10-16）**

| # | 操作 | 結果 |
|---|---|---|
| 1 | 登入 Cooqle（沒有收藏）→ 點「我的收藏」 | 「會員「Cooqle」的私人藏書 (共 0 本)」＋虛線框「目前還沒有收藏的書籍」 ✅ |
| 2 | 收藏 2 本書後重新進入 | 「(共 2 本)」，兩張卡片：書名粗體、下一行「作者：雷納·克魯克 \| ISBN: 9789861343722」；「刪除」垂直置中（與卡片中心相差 0px），與線稿 `favorites-list.png` 一致 ✅ |
| 3 | 點「刪除」→ 確認視窗按「取消」 | 確認視窗文字「確定要移除這本書的收藏嗎？」；清單維持 2 本 ✅ |
| 4 | 點「刪除」→ 按「確定」 | Toast「已移除收藏」；該卡片消失；副標變「(共 1 本)」；重新向後端查詢，也只剩 1 本 ✅ |
| 5 | 停留在收藏頁時讓 Session 失效（在 Console 呼叫登出 API），再點「刪除」 | 切換成未登入提示畫面「您目前為未登入狀態」＋「前往登入 / 註冊」按鈕；清單消失；導覽列變回「登入 / 註冊」；與線稿 `favorites-guest.png` 一致 ✅ |
| 6 | 點「前往登入 / 註冊」 | 跳到 `/login` ✅ |

> 第 3、4 步的確認視窗：自動化測試工具無法點擊瀏覽器原生的確認視窗，所以實測時暫時把 `window.confirm` 換成會記錄文字並自動回答的版本。**真正的確認視窗請在手動測試時確認**（列入步驟 11 的手動測試清單）。
> 實測用的收藏已全部刪除，Cooqle 回到 0 本。

**RWD 檢查**

| 寬度 | 結果 |
|---|---|
| 1280px | 左側書名與資訊、右側「刪除」（寬 220px）垂直置中 ✅ |
| 768px | 同一列，「刪除」寬 160px ✅ |
| 375px | 書名與資訊在上、「刪除」在下並滿寬（高 48px）；ISBN 過長時自動換行；未登入提示畫面的文字與按鈕也正常；沒有水平捲軸 ✅ |

---

## 步驟 10：個人頁與登出

### 目標
完成 `/profile`（DESIGN.md 5.4）：
- 窄卡片：置中粗體「會員基本資料」＋分隔線，兩欄顯示「會員暱稱：」「手機號碼：」。
- 全寬危險按鈕「登出帳號」：清除 Session → Toast「已成功登出」→ 回首頁。
- 寬度 < 360px 時，標籤與內容改成上下排列（DESIGN.md 3.1）。

### 名詞先解釋
- **`<dl>` / `<dt>` / `<dd>`**：HTML 的「描述清單」。`dt` 是名稱（會員暱稱：），`dd` 是內容（Cooqle）。這種「標籤：內容」的資料用它最合適，螢幕報讀軟體也會念出兩者的對應關係。
- **CSS Grid（格線排版）**：把區塊切成欄與列的排版方式。`grid-template-columns: max-content 1fr` 代表兩欄：左欄寬度剛好容納最長的標籤，右欄佔滿剩下的空間。

### 建立或修改的檔案
```
frontend/src/
├── messages.js            修改：加上 LOGOUT_SUCCESS
└── views/ProfileView.vue  修改：完成個人頁
```

### 10-1 messages.js（修改後全文）

**`frontend/src/messages.js`**

```js
// 前端用到的提示訊息（文字來自 BDD.md），集中在這裡管理。
// API 的結果訊息（登入成功、已成功加入收藏…）由後端回傳，前端直接顯示 response 的 message，不寫在這裡。
// 這裡只放「前端自己判斷、自己顯示」的訊息；前端欄位驗證的文字與後端 Messages.java 相同。

export const MESSAGES = {
  // ===== 書籍查詢（前端驗證） =====
  ISBN_REQUIRED: '請輸入 ISBN 碼',
  ISBN_INVALID: 'ISBN 碼格式錯誤或無效',

  // ===== 登入 / 註冊（前端驗證） =====
  NICKNAME_REQUIRED: '請輸入暱稱',
  MOBILE_REQUIRED: '請輸入手機號碼',
  NICKNAME_INVALID: '暱稱僅限英文、數字、- 與 _',
  NICKNAME_TOO_LONG: '暱稱長度不可超過 20 個字元',
  MOBILE_INVALID: '請輸入有效的手機號碼格式 (10碼)',

  // ===== 未登入的提示 =====
  /** 未登入點「加入收藏」 */
  FAVORITE_LOGIN_REQUIRED: '請先登入或註冊會員以使用收藏功能',
  /** 未登入進入收藏頁 /favorites */
  FAVORITES_PAGE_LOGIN_REQUIRED: '請先登入後再檢視收藏內容',
  /** 未登入進入個人頁 /profile */
  PROFILE_PAGE_LOGIN_REQUIRED: '請先註冊/登入',

  // ===== 登出 =====
  /** 登出時 Session 早已失效（API 回 401），前端仍當作登出成功（與後端 LOGOUT_SUCCESS 相同） */
  LOGOUT_SUCCESS: '已成功登出',

  // ===== 收藏 =====
  /** 刪除前的確認視窗文字（DESIGN.md 4.9） */
  DELETE_CONFIRM: '確定要移除這本書的收藏嗎？',

  // ===== 通用 =====
  /** 連不上後端、或後端回應看不懂時（與後端的 SERVER_ERROR 相同） */
  SERVER_ERROR: '系統發生錯誤，請稍後再試',
}
```

**白話解釋**
- 新增的 `LOGOUT_SUCCESS` 是唯一一則「API 結果訊息」也放在前端的例外：登出時如果 Session 早已失效，後端回 401，不會給「已成功登出」這句。但對使用者來說他確實已經登出了，所以前端自己顯示這句（計畫階段的預設決定）。

### 10-2 個人頁：ProfileView.vue

**`frontend/src/views/ProfileView.vue`**

```vue
<!--
  個人頁 /profile（DESIGN.md 5.4）：需要登入（路由守衛把關）。
  顯示會員暱稱、手機號碼，以及「登出帳號」按鈕。
-->
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BaseButton from '@/components/BaseButton.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'

const router = useRouter()
const loggingOut = ref(false)

/** 按下「登出帳號」 */
async function logout() {
  loggingOut.value = true
  const result = await api.post('/api/auth/logout')
  loggingOut.value = false

  // 成功（200）或 Session 早就失效（401），對使用者來說結果都一樣：已經登出了
  if (result.ok || result.status === 401) {
    setLoggedOut() // 導覽列變回「登入 / 註冊」
    showToast(result.ok ? result.data.message : MESSAGES.LOGOUT_SUCCESS) // 已成功登出
    router.push('/')
  } else {
    showToast(result.data.message, 'error')
  }
}
</script>

<template>
  <div class="page page--narrow">
    <PageTitle title="個人資訊" />

    <!-- 路由守衛保證進得來就一定有 auth.user；v-if 是多一層保險 -->
    <BaseCard v-if="auth.user">
      <h2 class="profile__heading">會員基本資料</h2>

      <!-- dl / dt / dd：HTML 的「名稱—內容」清單，剛好對應「標籤：內容」兩欄 -->
      <dl class="profile__info">
        <dt>會員暱稱：</dt>
        <dd class="profile__nickname">{{ auth.user.nickname }}</dd>
        <dt>手機號碼：</dt>
        <dd>{{ auth.user.mobile }}</dd>
      </dl>

      <BaseButton variant="danger" block spaced :disabled="loggingOut" @click="logout">登出帳號</BaseButton>
    </BaseCard>
  </div>
</template>

<style scoped>
/* 置中粗體「會員基本資料」，下方一條分隔線 */
.profile__heading {
  margin: 0 0 32px;
  padding-bottom: 28px;
  border-bottom: var(--line) solid var(--color-border);
  font-size: 1.15em;
  font-weight: 700;
  text-align: center;
}

/* 兩欄：左邊標籤（次要色）、右邊內容 */
.profile__info {
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 32px 72px;
  margin: 0 0 40px;
  padding: 0 48px;
}

.profile__info dt {
  color: var(--color-text-muted);
}

.profile__info dd {
  margin: 0;
  min-width: 0; /* 長暱稱可以換行 */
}

.profile__nickname {
  font-weight: 700;
}

@media (max-width: 1023px) {
  .profile__info {
    gap: 24px 40px;
    padding: 0 16px;
  }
}

@media (max-width: 767px) {
  .profile__heading {
    margin-bottom: 24px;
    padding-bottom: 20px;
  }

  .profile__info {
    gap: 20px 24px;
    margin-bottom: 32px;
    padding: 0;
  }
}

/* 極窄螢幕（< 360px）：標籤與內容改成上下排列 */
@media (max-width: 359px) {
  .profile__info {
    grid-template-columns: 1fr;
    gap: 4px;
  }

  .profile__info dd {
    margin-bottom: 16px;
  }
}
</style>
```

**白話解釋**
- **資料從哪來？** 直接用 `auth.user`。打開網頁時 `GET /api/auth/me`（步驟 6）或登入成功時（步驟 8）就已經拿到暱稱和手機了，不用再呼叫一次 API。
- **為什麼還要 `v-if="auth.user"`？** 路由守衛保證沒登入進不來。但按下登出後，`auth.user` 會先變成 null，接著才換頁。這一瞬間如果沒有 `v-if`，畫面會嘗試讀 `null.nickname` 而出錯。
- **`logout()` 的流程**
  1. 呼叫 `POST /api/auth/logout`，後端執行 `session.invalidate()`。
  2. 成功（200）或 Session 早已失效（401）都當作登出成功：
     - `setLoggedOut()`：導覽列變回「登入 / 註冊」。
     - Toast「已成功登出」：200 時用後端回傳的訊息，401 時用前端的 `MESSAGES.LOGOUT_SUCCESS`。
     - `router.push('/')` 回首頁。
  3. 其他錯誤（例如後端沒開）：錯誤 Toast，留在個人頁，維持登入狀態。
- **登出後還能看到收藏嗎？** 不能。後端的 Session 已作廢，前端的 `auth.user` 也清空了，再點「我的收藏」會被路由守衛擋下；就算直接呼叫 API，攔截器也會回 401。
- **樣式重點**
  - `.profile__heading` 的 `border-bottom`：「會員基本資料」下方的 1.5px 分隔線。
  - `gap: 32px 72px`：列與列之間 32px、欄與欄之間 72px。
  - `@media (max-width: 359px)`：改成 `grid-template-columns: 1fr`（只剩一欄），標籤和內容就變成上下排列。

### 對應的 Scenario

| BDD Scenario | 狀態 | 說明 |
|---|---|---|
| 在個人頁面檢視個人資訊 | ✅ 前後端通過 | 會員暱稱 Cooqle、手機號碼 0900123456，以及「登出帳號」按鈕 |
| 未登入使用者嘗試訪問個人頁面被拒絕 | ✅（步驟 6 的路由守衛） | |
| 在個人頁面登出後無法再查看收藏內容 | ✅ 前後端通過 | 登出 → 「已成功登出」→ 回首頁 → 點「我的收藏」被導向登入頁，看不到任何收藏 |

**到這一步，BDD.md 所有 Scenario 都已實作完成。** 步驟 11 會整理手動測試清單，並寫「如何快速上手」。

### 怎麼驗證成功

**瀏覽器實測（2026-10-16）**

| # | 操作 | 結果 |
|---|---|---|
| 1 | 登入 Cooqle → 點導覽列「Cooqle (個人頁)」 | 顯示「會員基本資料」、會員暱稱 **Cooqle**、手機號碼 0900123456、「登出帳號」；導覽列第三項為粗體；與線稿 `profile.png` 一致 ✅ |
| 2 | 點「登出帳號」 | 成功 Toast「已成功登出」→ 回首頁；導覽列變回「登入 / 註冊」；`/api/auth/me` 回 401（Session 已清除） ✅ |
| 3 | 接著點「我的收藏」 | 被導向 `/login`，Toast「請先登入後再檢視收藏內容」，看不到任何收藏 ✅ |
| 4 | 登入後進個人頁，讓 Session 先失效，再點「登出帳號」 | 依然顯示「已成功登出」並回首頁 ✅ |

**RWD 檢查**

| 寬度 | 結果 |
|---|---|
| 1280px | 窄卡片 720px 置中，兩欄排列 ✅ |
| 768px | 兩欄排列 ✅ |
| 375px | 兩欄排列；「登出帳號」高 48px；沒有水平捲軸 ✅ |
| 340px（< 360px） | 標籤與內容上下排列；沒有水平捲軸 ✅ |

---

## 步驟 11：總驗收與手動測試清單

### 目標
1. 最後跑一次全部的後端測試和前端打包，確認整個專案在最終狀態下都正常。
2. 整理一份**對照 BDD.md 的前端手動測試清單**，讓你（或助教）可以照著在瀏覽器裡一項一項驗收。
3. 列出所有 Scenario 的完成狀態與已知限制。

### 11-1 最終檢查（2026-10-16）

```bash
cd backend
./mvnw test
```
```
Tests run: 3,  Failures: 0, Errors: 0 -- in DataSeederTest
Tests run: 8,  Failures: 0, Errors: 0 -- in BookApiTest
Tests run: 1,  Failures: 0, Errors: 0 -- in LibraryApplicationTests
Tests run: 19, Failures: 0, Errors: 0 -- in AuthApiTest
Tests run: 5,  Failures: 0, Errors: 0 -- in GoogleBooksClientTest
Tests run: 13, Failures: 0, Errors: 0 -- in FavoriteApiTest
合計 49 個測試，全部通過
```
```bash
cd frontend
npm run build
```
```
✓ built in 339ms
```

### 11-2 前端手動測試清單（對照 BDD.md）

**準備**
1. 開兩個終端機視窗，分別啟動後端（`cd backend` → `./mvnw spring-boot:run`）和前端（`cd frontend` → `npm run dev`）。
2. 用 Chrome 打開 <http://localhost:5173>。
3. 每一組測試前，先確認登入狀態符合「前提」。要登出時，到個人頁按「登出帳號」。
4. 有 ☐ 的地方，通過就打勾。

#### 需求 1：首頁查詢書籍

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 成功查詢到存在的書籍資訊 | 任意 | 首頁輸入 `9789861343722` → 按「查詢」 | 卡片顯示「書名：侘寂：尋找日常中的不完美之美」「作者：雷納·克魯克」「出版日期：2020-05-01」，下方有「+ 加入收藏」 |
| ☐ | 本機沒有但 Google Books 有收錄 | 已設定 Google Books API 金鑰（步驟 12） | 輸入一本本機沒有的真實 ISBN，例如 `9780134685991` → 查詢 | 顯示 Google 的書籍資料；**再查一次**時速度明顯變快（已存回本機）；用 MySQL Workbench 查 `SELECT * FROM books;` 應多出這本書 |
| ☐ | Google Books 無法連線 | 拔掉網路線或關閉 Wi-Fi（後端要能連 MySQL） | 輸入本機沒有的 `9780000000001` → 查詢 | 紅框「⚠ 錯誤提示：查詢失敗，請稍後再試」，沒有書籍資料 |
| ☐ | 無效 ISBN：不存在 | 已設定 API 金鑰 | 輸入 `9780000000000` → 查詢 | 紅框「⚠ 錯誤提示：找不到此書籍」 |
| ☐ | 無效 ISBN：英文 | 任意 | 輸入 `INVALID_ISBN` → 查詢 | 紅框「⚠ 錯誤提示：ISBN 碼格式錯誤或無效」 |
| ☐ | 無效 ISBN：12 碼 | 任意 | 輸入 `978986134372` → 查詢 | 紅框「⚠ 錯誤提示：ISBN 碼格式錯誤或無效」 |
| ☐ | 無效 ISBN：空白 | 任意 | 輸入框留空 → 查詢 | 紅框「⚠ 錯誤提示：請輸入 ISBN 碼」 |
| ☐ | （補充）查詢中 | 任意 | 查一本本機沒有的書，注意按鈕 | 等待期間按鈕顯示「查詢中...」且不能再按 |

> **Google Books API 金鑰**：Google 給不帶金鑰的呼叫的每日上限是 0（詳見步驟 3 的更正與步驟 12）。沒有在 `application-local.properties` 填好 `google.books.api-key` 的話，「Google 有收錄」和「找不到此書籍」這兩項一定會顯示「查詢失敗，請稍後再試」。

#### 需求 5、6：登入 / 註冊

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 未登入點「加入收藏」 | 未登入 | 首頁查 `9789861343722` → 點「+ 加入收藏」 | 提示「請先登入或註冊會員以使用收藏功能」，自動跳到登入頁 |
| ☐ | 成功登入 | 未登入 | 登入頁輸入 `Cooqle` / `0900123456` → 「登入 / 註冊」 | 提示「登入成功」→ 跳到首頁，導覽列顯示「Cooqle (個人頁)」 |
| ☐ | 暱稱大小寫視為相同 | 未登入 | 輸入 `cooqle` / `0900123456` | 「登入成功」，導覽列顯示的是原樣「Cooqle」 |
| ☐ | 全新暱稱自動註冊 | 未登入 | 輸入 `Wabi_Sabi` / `0987654321` | 「登入成功」→ 首頁，導覽列「Wabi_Sabi (個人頁)」；個人頁顯示這組暱稱與手機 |
| ☐ | 無效資料：暱稱空白 | 未登入 | （空白） / `0900123456` | 錯誤提示「請輸入暱稱」，仍在登入頁 |
| ☐ | 無效資料：手機空白 | 未登入 | `Cooqle` / （空白） | 「請輸入手機號碼」 |
| ☐ | 無效資料：手機 5 碼 | 未登入 | `Cooqle` / `12345` | 「請輸入有效的手機號碼格式 (10碼)」 |
| ☐ | 無效資料：中文暱稱 | 未登入 | `小明` / `0900123456` | 「暱稱僅限英文、數字、- 與 _」 |
| ☐ | 無效資料：暱稱有空白 | 未登入 | `Coo qle` / `0900123456` | 「暱稱僅限英文、數字、- 與 _」 |
| ☐ | 無效資料：暱稱有符號 | 未登入 | `Cooqle!` / `0900123456` | 「暱稱僅限英文、數字、- 與 _」 |
| ☐ | 無效資料：暱稱太長 | 未登入 | `ThisNicknameIsWayTooLong123` / `0900123456` | 「暱稱長度不可超過 20 個字元」 |
| ☐ | 手機已註冊但暱稱不同 | 未登入 | `Another_One` / `0900123456` | 「暱稱與手機號碼不符」，仍未登入 |
| ☐ | 新手機但暱稱已被使用 | 未登入 | `COOQLE` / `0955000111` | 「此暱稱已被使用」，仍未登入 |

> 「全新暱稱自動註冊」會在你的 MySQL 留下 Wabi_Sabi 這個會員。之後想重測這一項，可以在 MySQL Workbench 刪掉它（有收藏的話要先刪收藏，因為有外鍵）：
> ```sql
> DELETE FROM favorites WHERE user_id = (SELECT id FROM users WHERE mobile = '0987654321');
> DELETE FROM users WHERE mobile = '0987654321';
> ```

#### 需求 2：加入收藏

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 成功加入收藏 | 以 Cooqle 登入，且沒有收藏這本書 | 查 `9789861343722` → 「+ 加入收藏」 | 提示「已成功加入收藏」；到「我的收藏」可以看到這本書 |
| ☐ | 重複收藏 | 承上 | 再按一次「+ 加入收藏」 | 警告提示「此書籍已在收藏清單中，請勿重複收藏」；收藏頁的本數沒有增加 |

#### 需求 3、8：收藏頁與權限

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 檢視自己的收藏清單 | Cooqle 已收藏 `9789861343722` 和 `9789863980315` | 點導覽列「我的收藏」 | 「會員「Cooqle」的私人藏書 (共 2 本)」，兩本書各一張卡片，右側都有「刪除」 |
| ☐ | 未登入訪問收藏頁 | 未登入 | 點「我的收藏」，或在網址列輸入 `localhost:5173/favorites` | 提示「請先登入後再檢視收藏內容」，自動跳到登入頁 |
| ☐ | 未登入直接呼叫收藏 API | 未登入 | 瀏覽器直接打開 `http://localhost:8080/api/favorites` | 顯示 `{"message":"請先註冊/登入"}`；開發者工具 Network 分頁的狀態碼是 401；看不到任何書籍資料 |
| ☐ | （補充）沒有收藏 | 以沒有收藏的帳號登入 | 進「我的收藏」 | 「(共 0 本)」與虛線框「目前還沒有收藏的書籍」 |
| ☐ | （補充）Session 失效備用畫面 | 在收藏頁、已登入 | 開第二個分頁，在第二個分頁的個人頁登出 → 回第一個分頁按「刪除」→「確定」 | 畫面變成「您目前為未登入狀態」＋「前往登入 / 註冊」按鈕，看不到任何收藏 |

#### 需求 4：刪除收藏

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 成功刪除 | 收藏頁有 `9789861343722` | 點這本書的「刪除」 | 跳出瀏覽器確認視窗「確定要移除這本書的收藏嗎？」 |
| ☐ | （補充）取消刪除 | 承上 | 確認視窗按「取消」 | 什麼都沒變 |
| ☐ | 成功刪除（續） | 承上 | 再點「刪除」，按「確定」 | 提示「已移除收藏」；這本書從清單消失；「共 N 本」減 1 |
| ☐ | 無法刪除別人的收藏 | — | 由後端測試 `FavoriteApiTest.cannotRemoveOthersFavorite` 保證（畫面上本來就只看得到自己的收藏，沒有按鈕可以刪別人的） | 回 404，對方的收藏不變 |

#### 需求 7、8：個人頁與登出

| ☐ | Scenario | 前提 | 操作 | 預期結果 |
|---|---|---|---|---|
| ☐ | 檢視個人資訊 | 以 Cooqle 登入 | 點導覽列「Cooqle (個人頁)」 | 「會員暱稱：Cooqle」「手機號碼：0900123456」，以及「登出帳號」按鈕 |
| ☐ | 未登入訪問個人頁 | 未登入 | 網址列輸入 `localhost:5173/profile` | 提示「請先註冊/登入」，自動跳到登入頁 |
| ☐ | 登出後無法再查看收藏 | 以 Cooqle 登入，在個人頁 | 點「登出帳號」→ 再點「我的收藏」 | 提示「已成功登出」→ 回首頁；點「我的收藏」時被擋下並跳到登入頁，看不到任何收藏 |
| ☐ | （補充）重新整理仍維持登入 | 已登入 | 在任一頁按 F5 重新整理 | 仍是登入狀態，導覽列顯示暱稱 |

#### RWD 檢查

用 Chrome 開發者工具的裝置模式（`F12` → 左上角手機平板圖示），每一頁都檢查下面這些寬度：

| ☐ | 頁面 | 1280px | 768px | 375px |
|---|---|---|---|---|
| ☐ | 首頁（初始、成功、錯誤） | 輸入框與按鈕同一列；加入收藏約 35% | 同一列；加入收藏約 50% | 上下排列；加入收藏滿寬 |
| ☐ | 登入頁 | 窄卡片置中 | 窄卡片置中 | 卡片滿寬（左右留 16px） |
| ☐ | 收藏頁（清單、空、未登入） | 「刪除」在右側垂直置中 | 同桌機 | 「刪除」在下方並滿寬 |
| ☐ | 個人頁 | 兩欄 | 兩欄 | 兩欄；再縮到 340px 時改上下排列 |
| ☐ | 全部頁面 | — | — | 縮到 320px 都沒有水平捲軸；導覽列 logo 一列、三個項目下一列置中 |

### 11-3 BDD Scenario 完成總覽

| BDD Scenario | 後端自動測試 | 前端（開發時實測） |
|---|---|---|
| Background | ✅ `DataSeederTest` | — |
| 成功查詢到存在的書籍資訊 | ✅ | ✅ |
| 本機沒有但 Google Books 有收錄的書籍 | ✅（Mock） | 🔸 待設定 API 金鑰後手動測試（步驟 12） |
| 本機沒有且 Google Books 無法連線時顯示錯誤 | ✅（Mock） | ✅（真實的 429） |
| 輸入無效或不存在的 ISBN 碼（4 組） | ✅ | ✅（「找不到此書籍」那組待設定 API 金鑰後再確認畫面） |
| 未登入狀態下點擊「加入收藏」需引導至登入/註冊 | — | ✅ |
| 使用暱稱與手機號碼成功登入 | ✅ | ✅ |
| 暱稱大小寫視為相同 | ✅ | ✅ |
| 使用全新暱稱與手機號碼自動完成註冊並登入 | ✅ | 🔸 為了不在 MySQL 留下測試帳號，待手動測試 |
| 登入/註冊時輸入無效資料（7 組） | ✅ | ✅ |
| 手機號碼已註冊但暱稱不同 | ✅ | ✅ |
| 手機號碼是新的但暱稱已被使用 | ✅ | ✅ |
| 已登入會員成功將書籍加入個人收藏 | ✅ | ✅ |
| 已登入會員重複收藏書籍時跳出提示 | ✅ | ✅ |
| 已登入會員在收藏頁面檢視自己的收藏清單 | ✅ | ✅ |
| 未登入使用者嘗試訪問收藏頁面被拒絕 | — | ✅ |
| 未登入直接呼叫收藏相關 API 被拒絕 | ✅ | — |
| 會員從收藏頁面成功刪除書籍 | ✅ | ✅（原生確認視窗待手動測試） |
| 會員無法刪除其他會員的收藏 | ✅ | — |
| 在個人頁面檢視個人資訊 | ✅ | ✅ |
| 未登入使用者嘗試訪問個人頁面被拒絕 | ✅（API 401） | ✅ |
| 在個人頁面登出後無法再查看收藏內容 | ✅ | ✅ |

🔸 標記的 4 項是開發時無法在瀏覽器實際驗證的部分，已全部列入 11-2 的手動測試清單。

### 11-4 已知限制（練習用設計，正式上線前需要補強）

| 限制 | 說明 | 正式上線的做法 |
|---|---|---|
| 沒有密碼 | 知道暱稱和手機就能登入別人的帳號 | 加上密碼（雜湊後儲存）或簡訊驗證碼 |
| 沒有 CSRF 防護 | 壞網站可能趁你登入時冒用你的身分送請求 | 改用 Spring Security，或設定 Cookie `SameSite` 並加上 CSRF Token |
| `ddl-auto=update` | 程式自動改資料表，無法追蹤每次變更 | 改用 Flyway 等工具管理資料表版本 |
| Google Books API 金鑰 | 不帶金鑰時上限為 0（一律 429）；金鑰本身有每日額度限制 | 已支援金鑰（步驟 12）；正式上線可再限制金鑰的使用來源，或加上快取減少呼叫次數 |
| Vite proxy 只在開發時有效 | `npm run build` 的成品沒有轉接功能 | 部署時用 Nginx 等反向代理，或讓 Spring Boot 直接提供前端檔案 |
| Session 存在記憶體 | 後端重新啟動，所有人都會被登出 | 用 Spring Session ＋ Redis 等外部儲存 |

---

## 步驟 12：Google Books API 金鑰

### 為什麼需要這一步
原本的設計決策 12 是「呼叫 Google Books 時不使用 API 金鑰」。但連續幾天實測，Google 一律回 429，而且回應的詳細內容裡有這一行：
```
"quota_limit_value": "0"
```
意思是 **Google 給不帶金鑰的呼叫的每日上限就是 0**。這不是「今天用完了」，而是根本不給用，所以等再久都沒用（步驟 3 原本「隔天會重置」的說法是錯的，已在步驟 3 更正）。
解法：申請一把**免費的 API 金鑰**，讓呼叫算在你自己專案的額度裡。

> 這一步改變了提示詞的設計決策 12（從「不使用金鑰」變成「可設定金鑰，金鑰不進 git」）。PROMPT.md 由你自己維護，記得自己更新版本紀錄。

### 目標
1. 金鑰放在 `application-local.properties`（**不進 git**，和資料庫密碼一樣）。
2. `GoogleBooksClient`：有設定金鑰就在網址加上 `&key=...`；沒設定就維持原本行為，所以沒有金鑰的人照樣能啟動、能跑測試。
3. 錯誤紀錄裡如果出現網址，先把金鑰遮成 `***`，避免金鑰出現在紀錄檔裡。
4. 逾時設定從 Java 程式搬到 `application.properties`，比較好調整，也讓測試能接上「假的 Google」。

### 名詞先解釋
- **API 金鑰（API Key）**：一串像密碼的文字，告訴 Google「這次呼叫是哪個專案發出的」，Google 就用那個專案的額度計算。它本質上就是**密碼**，不能公開。
- **`@Value("${google.books.api-key:}")`**：從設定檔讀出 `google.books.api-key` 的值，放進參數。冒號 `:` 後面是「找不到這個設定時的預設值」，這裡什麼都沒寫，代表預設是空字串。
- **MockRestServiceServer**：Spring 內建的「假的外部網站」。測試時把它接在 RestClient 上，就能檢查程式**實際送出了什麼網址**，也能決定假 Google 要回什麼（成功、查無資料、429）。整個過程不會連網。

### 建立或修改的檔案
```
backend/src/main/java/com/wabisabi/library/client/GoogleBooksClient.java      修改：讀取金鑰、遮罩金鑰、逾時改由設定檔決定
backend/src/main/resources/application.properties                               修改：逾時設定、金鑰的空白預設值
backend/src/main/resources/application-local.properties.example                 修改：加上 google.books.api-key 欄位
backend/src/test/java/com/wabisabi/library/client/GoogleBooksClientHttpTest.java 新增：5 個測試
```
你自己的 `application-local.properties` 不會被程式修改，金鑰要由你親手填進去（見 12-5）。

### 12-1 application.properties（修改後全文）

**`backend/src/main/resources/application.properties`**

```properties
# ===== 基本設定 =====
spring.application.name=library
# 後端埠號（Vite 開發伺服器會把 /api 轉到這裡）
server.port=8080

# 啟用 local 設定檔：Spring Boot 會額外讀取 application-local.properties
# （資料庫網址、帳號、密碼放在那裡，不進 git）
spring.profiles.active=local

# ===== JPA 設定 =====
# update：啟動時依照 Entity 類別自動建立／補上資料表欄位。
# 注意：僅限練習使用！正式專案應改用 Flyway 等工具管理資料表變更。
spring.jpa.hibernate.ddl-auto=update
# 關閉 open-in-view：資料庫連線只在 Service 裡使用，避免新手踩到隱藏的效能問題
spring.jpa.open-in-view=false
# 想看 JPA 實際執行的 SQL 時，把下面改成 true
spring.jpa.show-sql=false

# ===== 呼叫外部網站（Google Books）的逾時設定 =====
# 連不上時最多等 3 秒、連上後最多等 5 秒，就放棄並回「查詢失敗，請稍後再試」
spring.http.clients.connect-timeout=3s
spring.http.clients.read-timeout=5s

# Google Books API 金鑰：真正的值放在 application-local.properties（不進 git），這裡只留空白預設值
google.books.api-key=
```

**白話解釋**
- `spring.http.clients.connect-timeout` / `read-timeout`：Spring Boot 4 提供的設定，會自動套用到 Spring 準備的 `RestClient.Builder`。效果和步驟 3 在程式裡寫的 3 秒、5 秒一樣，只是改成用設定檔調整。（實測時暫時把 read-timeout 改成 1ms，查詢在 0.6 秒內就失敗了，證明這個設定真的有作用。）
- `google.books.api-key=`：留空白的預設值。真正的金鑰寫在 `application-local.properties`，那個檔案的設定會**蓋過**這裡的值。

### 12-2 application-local.properties.example（修改後全文）

**`backend/src/main/resources/application-local.properties.example`**

```
# 使用方式：
# 1. 複製這個檔案，改名為 application-local.properties（放在同一個資料夾）
# 2. 填入你自己的資料庫連線資訊與 Google Books API 金鑰
# 3. application-local.properties 已列在 .gitignore，不會被提交到 git
#
# 網址範例：jdbc:mysql://localhost:3306/library?serverTimezone=Asia/Taipei
spring.datasource.url=
spring.datasource.username=
spring.datasource.password=

# Google Books API 金鑰（申請方式見 documents/STEPS.md 步驟 12）
# 留空也能啟動，但查詢本機沒有的書時，Google 會回 429，畫面顯示「查詢失敗，請稍後再試」
google.books.api-key=
```

### 12-3 GoogleBooksClient.java（修改後全文）

**`backend/src/main/java/com/wabisabi/library/client/GoogleBooksClient.java`**

```java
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

import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;

/**
 * 呼叫 Google Books API，用 ISBN 查書。
 *
 * API 金鑰放在 application-local.properties 的 google.books.api-key（不進 git）：
 * - 有填：網址加上 &key=...，使用自己專案的額度
 * - 沒填：不帶金鑰呼叫（Google 給匿名呼叫的額度上限是 0，所以一定會回 429，畫面顯示「查詢失敗，請稍後再試」）
 *
 * 呼叫的網址：https://www.googleapis.com/books/v1/volumes?q=isbn:9789861343722&key=你的金鑰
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
	 * @throws GoogleBooksUnavailableException Google 無法使用時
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
			throw new GoogleBooksUnavailableException(e);
		}
		return toBook(isbn, root);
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
	 *                       "authors": ["作者甲", "作者乙"], "publishedDate": "2020-05" } }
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

		JsonNode info = items.path(0).path("volumeInfo");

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
		return Optional.of(new Book(isbn, limit(title, 255), limit(String.join("、", authors), 255),
				limit(publishDate, 20)));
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
```

**和步驟 3 比，改了哪些地方**
| 地方 | 步驟 3 | 步驟 12 |
|---|---|---|
| 建構子 | 只接 `RestClient.Builder`，自己建立 `SimpleClientHttpRequestFactory` 設定逾時 | 多接一個 `@Value` 讀進來的 `apiKey`；逾時交給設定檔 |
| 送出請求 | 固定 `/volumes?q=isbn:{isbn}` | 有金鑰時是 `/volumes?q=isbn:{isbn}&key={key}` |
| 錯誤紀錄 | 直接印 `e.getMessage()` | 先用 `maskKey()` 把金鑰換成 `***` 再印 |

**白話解釋**
- **為什麼要遮罩金鑰？** 連線失敗時，錯誤訊息長得像 `I/O error on GET request for "https://...&key=你的金鑰"`，會把完整網址連同金鑰一起印出來。紀錄檔常常被複製、貼到網路上問問題，金鑰就可能這樣外流。
- `RestClient.RequestHeadersSpec<?> request = 條件 ? A : B;`：**三元運算子**，「條件成立用 A，否則用 B」。這裡用來決定網址要不要帶金鑰。
- `{key}` 一樣用佔位符號，RestClient 會自動處理特殊字元，不用自己把金鑰接到字串裡。
- 為什麼逾時要搬到設定檔？除了好調整，還有一個原因：步驟 3 的寫法在建構子裡呼叫 `builder.requestFactory(...)`，會把測試接上的「假 Google」覆蓋掉，測試就會真的連到網路上。

### 12-4 測試：GoogleBooksClientHttpTest.java

**`backend/src/test/java/com/wabisabi/library/client/GoogleBooksClientHttpTest.java`**

```java
package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.wabisabi.library.entity.Book;

/**
 * 單元測試：GoogleBooksClient 實際送出的請求（網址、金鑰）與錯誤處理。
 * MockRestServiceServer 是「假的 Google」：不連網，由測試決定它要回什麼。
 */
class GoogleBooksClientHttpTest {

	private static final String ISBN = "9780306406157";
	private static final String BASE = "https://www.googleapis.com/books/v1/volumes?q=isbn:" + ISBN;
	private static final String ONE_BOOK_JSON = """
			{"totalItems": 1, "items": [{"volumeInfo": {"title": "測試書", "authors": ["某人"], "publishedDate": "2004"}}]}
			""";

	/** 建立一個「接到假 Google」的 GoogleBooksClient */
	private record Setup(GoogleBooksClient client, MockRestServiceServer server) {
	}

	private Setup setup(String apiKey) {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		return new Setup(new GoogleBooksClient(builder, apiKey), server);
	}

	@Test
	@DisplayName("有設定金鑰時，網址會加上 &key=金鑰")
	void sendsApiKeyWhenConfigured() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(BASE + "&key=TEST_KEY"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess(ONE_BOOK_JSON, MediaType.APPLICATION_JSON));

		Optional<Book> book = s.client().findByIsbn(ISBN);

		assertThat(book).isPresent();
		assertThat(book.get().getTitle()).isEqualTo("測試書");
		s.server().verify(); // 確認真的送出了上面預期的請求
	}

	@Test
	@DisplayName("沒有設定金鑰時，網址不帶 key 參數")
	void noApiKeyWhenBlank() {
		Setup s = setup("   ");
		s.server().expect(requestTo(BASE))
				.andRespond(withSuccess(ONE_BOOK_JSON, MediaType.APPLICATION_JSON));

		assertThat(s.client().findByIsbn(ISBN)).isPresent();
		s.server().verify();
	}

	@Test
	@DisplayName("Google 查無資料（totalItems 0）→ 回傳空的 Optional")
	void googleHasNoSuchBook() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(BASE + "&key=TEST_KEY"))
				.andRespond(withSuccess("{\"totalItems\": 0}", MediaType.APPLICATION_JSON));

		assertThat(s.client().findByIsbn(ISBN)).isEmpty();
	}

	@Test
	@DisplayName("Google 回 429（額度用完）→ 丟出 GoogleBooksUnavailableException")
	void quotaExceeded() {
		Setup s = setup("TEST_KEY");
		s.server().expect(requestTo(BASE + "&key=TEST_KEY"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

		assertThatThrownBy(() -> s.client().findByIsbn(ISBN))
				.isInstanceOf(GoogleBooksUnavailableException.class);
	}

	@Test
	@DisplayName("紀錄錯誤時會把金鑰遮成 ***")
	void maskKeyHidesSecret() {
		String message = "I/O error on GET request for \"https://www.googleapis.com/books/v1/volumes?q=isbn:1&key=SECRET123\"";

		assertThat(GoogleBooksClient.maskKey(message, "SECRET123"))
				.doesNotContain("SECRET123")
				.contains("key=***");
		// 沒有金鑰時原樣回傳
		assertThat(GoogleBooksClient.maskKey(message, "")).isEqualTo(message);
	}
}
```

**白話解釋**
- `MockRestServiceServer.bindTo(builder).build()`：把假 Google 接在 builder 上。之後用這個 builder 建出來的 client，送出的請求都會被假 Google 接住。
- `expect(requestTo(網址))`：「我預期程式會送出這個網址」。網址不一樣（例如少了 `&key=TEST_KEY`），測試就會失敗。
- `andRespond(withSuccess(...))` / `withStatus(429)`：假 Google 要回的內容。
- `server.verify()`：確認預期的請求**真的有送出**。
- `record Setup(...)`：Java 16 起的「紀錄類別」，一行就能定義一個只裝資料的小類別，這裡用來把 client 和 server 一起回傳。
- 這裡用的 `TEST_KEY`、`SECRET123` 都是假的文字，不是真的金鑰。

### 12-5 申請金鑰並設定（你自己操作）

> Google Cloud 的畫面偶爾會改版，按鈕名稱可能和下面略有不同，照意思找就可以。

1. 打開 <https://console.cloud.google.com/>，用你的 Google 帳號登入。第一次使用會要你同意服務條款，請自己閱讀後決定。
2. **建立專案**：畫面左上角的專案選單 →「新增專案」→ 名稱填 `library-wabisabi` →「建立」→ 建好後切換到這個專案。
3. **啟用 Books API**：左側選單「API 和服務」→「程式庫」→ 搜尋 `Books API` → 點進去 →「啟用」。
4. **建立金鑰**：「API 和服務」→「憑證」→「建立憑證」→「API 金鑰」→ 畫面會顯示一串金鑰，先複製起來。
5. **限制金鑰（建議）**：在憑證列表點剛建立的金鑰 →「API 限制」選「限制金鑰」→ 只勾選 `Books API` →「儲存」。這樣就算金鑰外流，別人也只能拿它查書。「應用程式限制」先選「無」，因為是你電腦上的後端在呼叫。
6. **填進設定檔**：打開 `backend/src/main/resources/application-local.properties`，在最後加一行（等號後面直接接金鑰，不要加引號或空白）：
   ```properties
   google.books.api-key=你的金鑰
   ```
7. **重新啟動後端**：設定檔只在啟動時讀取，改完一定要重開。

> Books API 一般不需要綁定信用卡就能使用預設額度。如果畫面要求你「啟用帳單」或輸入付款資訊，請先停下來，不需要為這個作業付費。

**金鑰的安全守則**
- 只放在 `application-local.properties`，這個檔案已被 `.gitignore` 排除。
- 不要貼到聊天室、截圖、報告簡報或程式碼裡。
- 如果懷疑金鑰外流：回到「憑證」頁面把它刪掉，再建立一把新的。

### 對應的 Scenario
| BDD Scenario | 狀態 |
|---|---|
| 本機沒有但 Google Books 有收錄的書籍，可查詢並存回本機 | ✅ 後端 Mock 測試；🔸 設定金鑰後，照 MANUAL_TEST.md 3.2 手動測試 |
| 輸入無效或不存在的 ISBN 碼：9780000000000 → 找不到此書籍 | ✅ 後端 Mock 測試；🔸 設定金鑰後，照 MANUAL_TEST.md 3.3 手動測試 |
| 本機沒有且 Google Books 無法連線時顯示錯誤 | ✅ 後端測試（`GoogleBooksClientHttpTest.quotaExceeded`、`BookApiTest.googleUnavailable`） |

### 怎麼驗證成功

**驗證 1：跑測試（不需要金鑰）**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-19）：共 **54** 個測試全部通過（新增 `GoogleBooksClientHttpTest` 5 個）。

**驗證 2：沒有金鑰時行為不變**（2026-10-19 實測）
- 查本機的 `9789861343722`：200，正常顯示。
- 查本機沒有的 `9780134685991`：503「查詢失敗，請稍後再試」，後端主控台印出 `429 Too Many Requests`，和設定金鑰之前一樣。

**驗證 3：設定金鑰後（你自己測）**
1. 先單獨確認金鑰可用（把 `你的金鑰` 換掉；這行指令會留在終端機歷史紀錄裡，不要截圖分享）：
   ```bash
   curl "https://www.googleapis.com/books/v1/volumes?q=isbn:9780134685991&key=你的金鑰"
   ```
   回傳一大段 JSON、裡面有 `"title"` 就是成功。
2. 重新啟動後端，照 `MANUAL_TEST.md` 的 3.2、3.3 測試：
   - `9780134685991`：顯示 Google 的書籍資料；用 MySQL Workbench 查 `SELECT * FROM books;` 會多出這本書。
   - `9780000000000`：紅框「⚠ 錯誤提示：找不到此書籍」。

**實測結果（2026-10-19，設定金鑰後）**
| 測試 | 結果 |
|---|---|
| 金鑰是否有效 | ✅ Google 不再回 429；用書名查詢（`q=intitle:clean code`）可以查到 Clean Code |
| 我們的請求網址 | ✅ 實際送出 `.../volumes?q=isbn:9780132350884&key=***`，`isbn:` 沒有被編碼 |
| `isbn:` 查詢 | ⚠️ 測試的 8 本書（Clean Code、Harry Potter、Effective Java、本專案的種子書…），ISBN-13 與 ISBN-10 都回 `{"totalItems":0}`；加上 `country=TW` 也一樣 |
| 改用純數字查詢再比對 ISBN | ⚠️ 回傳的都是不相關的書，沒有任何一本 ISBN 完全相符 |
| 畫面結果 | 本機沒有的書一律顯示「找不到此書籍」（404），程式行為正確 |

結論：**金鑰與程式都正常，是 Google Books 的 `isbn:` 搜尋本身查不到資料**，無法從我們這邊修正。可能是 Google 端暫時性的問題，也可能和地區有關，目前沒有找到官方說明。之後可以定期用下面的指令重測（把 `你的金鑰` 換掉）：
```bash
curl "https://www.googleapis.com/books/v1/volumes?q=isbn:9780134685991&key=你的金鑰"
```
回傳的 JSON 裡有 `"title"` 就代表 Google 恢復了；仍是 `"totalItems": 0` 就是還沒。

**常見錯誤**
| 症狀 | 原因與處理 |
|---|---|
| curl 回 `400`，訊息有 `API key not valid` | 金鑰複製錯了，或前後多了空白 |
| curl 回 `403`，訊息有 `Books API has not been used in project ... or it is disabled` | 步驟 3 的「啟用 Books API」還沒做；剛啟用的話等幾分鐘再試 |
| curl 正常，但網站還是「查詢失敗，請稍後再試」，主控台有 `429` | 後端沒有讀到金鑰：確認設定名稱拼對（`google.books.api-key`）、檔案已存檔，而且有**重新啟動**後端 |
| 主控台有 `403` | 金鑰的「API 限制」沒有勾選 Books API |

---

## 步驟 13：Open Library 備援資料來源（BDD v1.2.0）

### 為什麼需要這一步
步驟 12 設定好 API 金鑰後發現，Google Books 的 `isbn:` 搜尋對測試的每一本書都回 0 筆（金鑰本身沒問題，是 Google 那邊查不到）。為了讓網站真的查得到書，加入 **Open Library**（免費、不需要金鑰）當作備援來源。

這也是第一次照「**先改規格、再開分支、最後寫程式**」的流程新增功能：

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 開分支 `feature/open-library-fallback` | — |
| 2 | 修改 `BDD.md` 為 v1.2.0（先把規則寫清楚，當作驗收標準） | `4fb9415` |
| 3 | 後端程式＋測試 | `049379b` |
| 4 | 實測（MySQL＋瀏覽器） | — |
| 5 | 文件（本節與 MANUAL_TEST.md） | 本次 |

> 這一步改變了提示詞的設計決策 1（書籍來源）。PROMPT.md 由你自己維護，記得更新版本紀錄。

### 名詞先解釋
- **分支（branch）**：把專案「複製一條平行的時間線」。在分支上怎麼改都不會影響 `main`，確認沒問題再合併回去。比喻：在草稿紙上試算，算對了才抄到考卷上。
  ```bash
  git switch -c feature/open-library-fallback   # 建立並切換到新分支
  git branch --show-current                      # 確認現在在哪個分支
  ```
- **備援（fallback）**：主要的方法失敗時，改用的備用方法。像手機沒訊號時改連 Wi-Fi。
- **User-Agent**：每個 HTTP 請求都會帶的「自我介紹」標頭，告訴對方「我是誰」。瀏覽器會寫 `Mozilla/5.0 ...`；Open Library 希望程式呼叫時寫上自己的名字，方便他們辨識流量。

### BDD v1.2.0 的規則（重點）
```
本機 books 表 → Google Books → Open Library
  - 任一來源查到：顯示並存回本機，之後的來源不再查詢
  - 所有外部來源都明確查無：「找不到此書籍」（404）
  - 任一外部來源無法使用、且都沒查到：「查詢失敗，請稍後再試」（503）
```
為什麼「一個查無、一個連不上」要回「查詢失敗」？因為連不上的那個來源**可能有這本書**，直接說「找不到」不夠準確。

### Open Library 實測觀察（2026-10-19）
| ISBN | Open Library 回傳 | 說明 |
|---|---|---|
| 9780132350884 | Clean Code / Robert C. Martin / `July 2008` | Google 查不到的西文書，它查得到 |
| 9780439708180 | Harry Potter and the sorcerer's stone / J. K. Rowling / `1999` | |
| 9789861343722（種子書） | 查無 | 中文書收錄得少 |
| 9789863980315（種子書） | 「The Recess Queen (Chinese Edition)」 | **資料是錯的**；種子書在本機就查得到，所以不受影響 |
| 9780000000000 | 「Bertrand Barère」 | 原本 BDD 的「找不到」範例，所以 v1.2.0 改用 `9789999999999` |

- 出版日期是英文的自由格式（`July 2008`、`December 27, 2017`），照原樣存放與顯示（與 Google 的規則一致）。
- 回應時間 0.7～4.7 秒，所以讀取逾時從 5 秒調成 10 秒。

### 建立或修改的檔案
```
documents/BDD.md                                                    修改：v1.2.0
backend/src/main/java/com/wabisabi/library/client/
├── GoogleBooksUnavailableException.java → BookSourceUnavailableException.java   改名：兩個來源共用
├── OpenLibraryClient.java                                                         新增
└── GoogleBooksClient.java                                                         修改：改用新的例外名稱
backend/src/main/java/com/wabisabi/library/service/BookService.java  修改：本機 → Google → Open Library
backend/src/main/resources/application.properties                    修改：讀取逾時 10 秒
backend/src/test/java/com/wabisabi/library/
├── BookApiTest.java                                                 修改：模擬 Open Library、新增 4 個 Scenario 測試
└── client/
    ├── GoogleBooksClientHttpTest.java                               修改：改用新的例外名稱
    ├── OpenLibraryClientTest.java                                   新增：6 個測試
    └── OpenLibraryClientHttpTest.java                               新增：3 個測試
```

### 13-1 共用的例外：BookSourceUnavailableException.java

**`backend/src/main/java/com/wabisabi/library/client/BookSourceUnavailableException.java`**

```java
package com.wabisabi.library.client;

/**
 * 外部書籍來源（Google Books、Open Library）無法使用：
 * 連不上、逾時、回傳錯誤狀態碼（例如 429 查詢太頻繁）或回傳內容看不懂。
 * BookService 接到它之後，會改查下一個來源；所有來源都沒查到時，回給前端「查詢失敗，請稍後再試」（503）。
 */
public class BookSourceUnavailableException extends RuntimeException {

	/**
	 * @param source 來源名稱，例如 "Google Books"、"Open Library"
	 * @param cause  原本的錯誤
	 */
	public BookSourceUnavailableException(String source, Throwable cause) {
		super(source + " 無法使用", cause);
	}
}
```

**白話解釋**
- 原本叫 `GoogleBooksUnavailableException`，現在有兩個外部來源，改成通用的名字，並多一個 `source` 參數記錄是哪個來源出問題。
- 改名用 `git mv`，git 會記得這是「同一個檔案改名」，歷史紀錄不會斷掉：
  ```bash
  git mv 舊檔名.java 新檔名.java
  ```
- `GoogleBooksClient` 只改了一行：`throw new BookSourceUnavailableException("Google Books", e);`（其餘和步驟 12 相同）。

### 13-2 Open Library 客戶端：OpenLibraryClient.java

**`backend/src/main/java/com/wabisabi/library/client/OpenLibraryClient.java`**

```java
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

import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;

/**
 * 呼叫 Open Library API，用 ISBN 查書（Google Books 查不到或無法使用時的備援來源）。
 * 免費、不需要 API 金鑰。
 *
 * 呼叫的網址：https://openlibrary.org/api/books?bibkeys=ISBN:9780132350884&format=json&jscmd=data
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

	/**
	 * 把 Open Library 回傳的 JSON 轉成 Book。（package 層級可見，方便單元測試直接呼叫）
	 *
	 * 查到時的 JSON 大概長這樣（只列出我們用到的部分）；查不到時是空的 {}：
	 * {
	 *   "ISBN:9780132350884": {
	 *     "title": "Clean Code",
	 *     "subtitle": "A Handbook of Agile Software Craftsmanship",
	 *     "authors": [ { "name": "Robert C. Martin" } ],
	 *     "publish_date": "July 2008"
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

		// 長度不超過資料表欄位上限，避免存檔失敗
		return Optional.of(new Book(isbn, limit(title, 255), limit(String.join("、", authors), 255),
				limit(publishDate, 20)));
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
```

**白話解釋**
- 結構和 `GoogleBooksClient` 幾乎一樣：`findByIsbn` 負責連線、`toBook` 負責把 JSON 轉成 `Book`。看懂其中一個，另一個就懂了。
- `.defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)`：之後用這個 `restClient` 送出的每個請求，都會自動帶上這個標頭。這裡只寫程式名稱，**不放個人的 email**。
- `root.path("ISBN:" + isbn)`：Open Library 回傳的 JSON 最外層，是用我們送出的 `ISBN:xxxx` 當欄位名稱。查不到時整個回應是空的 `{}`，`path` 會拿到「空節點」，所以判斷成查無。
- 作者的格式是 `[{ "name": "..." }]`，每個作者是一個物件，所以要多走一層 `author.path("name")`。Google 的作者則是字串陣列 `["..."]`。
- 為什麼 `text()`、`limit()` 這兩個小方法和 `GoogleBooksClient` 重複？刻意的：各 3～5 行，讓每個類別自己完整好讀，不用跳到別的檔案看。

### 13-3 查書規則：BookService.java（修改後全文）

**`backend/src/main/java/com/wabisabi/library/service/BookService.java`**

```java
package com.wabisabi.library.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.client.BookSourceUnavailableException;
import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.OpenLibraryClient;
import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.BookResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;

/**
 * 書籍查詢的規則都在這裡。
 */
@Service
public class BookService {

	private final BookRepository bookRepository;
	private final GoogleBooksClient googleBooksClient;
	private final OpenLibraryClient openLibraryClient;

	public BookService(BookRepository bookRepository, GoogleBooksClient googleBooksClient,
			OpenLibraryClient openLibraryClient) {
		this.bookRepository = bookRepository;
		this.googleBooksClient = googleBooksClient;
		this.openLibraryClient = openLibraryClient;
	}

	/**
	 * 用 ISBN 查書。順序（BDD v1.2.0）：
	 * 1. 去除前後空白，檢查是不是空的、是不是 13 碼數字
	 * 2. 先查本機 books 表，有就直接回傳
	 * 3. 本機沒有 → 問 Google Books；查到就存回本機再回傳
	 * 4. Google 查無或無法使用 → 問 Open Library；查到就存回本機再回傳
	 * 5. 都沒查到：
	 *    - 兩個來源都明確回答「查無」→ 404 找不到此書籍
	 *    - 有任一來源無法使用 → 503 查詢失敗，請稍後再試（無法使用的那個來源可能有這本書）
	 */
	public BookResponse findByIsbn(String rawIsbn) {
		// 1. 格式檢查（正常情況前端已經擋掉空白，這裡是第二道防線）
		String isbn = normalizeIsbn(rawIsbn);

		// 2. 先查本機
		Optional<Book> localBook = bookRepository.findById(isbn);
		if (localBook.isPresent()) {
			return new BookResponse(localBook.get());
		}

		// 記錄「有沒有哪個外部來源無法使用」，決定最後要回 404 還是 503
		boolean anySourceUnavailable = false;

		// 3. 問 Google Books
		try {
			Optional<Book> googleBook = googleBooksClient.findByIsbn(isbn);
			if (googleBook.isPresent()) {
				return saveAndRespond(googleBook.get()); // 查到了就不用再問 Open Library
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true; // 連不上沒關係，繼續問下一個來源
		}

		// 4. 問 Open Library
		try {
			Optional<Book> openLibraryBook = openLibraryClient.findByIsbn(isbn);
			if (openLibraryBook.isPresent()) {
				return saveAndRespond(openLibraryBook.get());
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true;
		}

		// 5. 都沒查到
		if (anySourceUnavailable) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Messages.BOOK_LOOKUP_FAILED);
		}
		throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);
	}

	/** 存回本機（下次就不用再問外部來源），再轉成回應 */
	private BookResponse saveAndRespond(Book book) {
		Book saved = bookRepository.save(book);
		return new BookResponse(saved);
	}

	/**
	 * ISBN 格式規則（查書與加入收藏共用）：去除前後空白後，必須是 13 碼數字。
	 *
	 * @return 去除空白後的 ISBN
	 * @throws ApiException 空白或格式錯誤時（400）
	 */
	public static String normalizeIsbn(String rawIsbn) {
		String isbn = (rawIsbn == null) ? "" : rawIsbn.trim();
		if (isbn.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_REQUIRED);
		}
		if (!isbn.matches("[0-9]{13}")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_INVALID);
		}
		return isbn;
	}
}
```

**白話解釋**
- **`anySourceUnavailable` 旗標**：一張「有沒有人沒接電話」的小紙條。哪個來源連不上，就在紙條上打勾；最後都沒查到時，看紙條決定回 503（有人沒接）還是 404（大家都說沒有）。
- **兩段 try 是分開的**：Google 丟出例外時，只會跳到 Google 那段的 `catch`，程式會繼續往下問 Open Library。如果把兩個來源包在同一個 try 裡，Google 一出錯就直接跳過 Open Library 了。
- **查到就 `return`**：`return` 會立刻結束整個方法，所以 Google 查到時，下面問 Open Library 的程式根本不會執行，符合 BDD「系統不需再查詢 Open Library」。
- `saveAndRespond()`：「存回本機再回傳」原本在一個地方，現在兩個來源都要用，抽成一個小方法。

### 13-4 逾時設定：application.properties（修改後全文）

**`backend/src/main/resources/application.properties`**

```properties
# ===== 基本設定 =====
spring.application.name=library
# 後端埠號（Vite 開發伺服器會把 /api 轉到這裡）
server.port=8080

# 啟用 local 設定檔：Spring Boot 會額外讀取 application-local.properties
# （資料庫網址、帳號、密碼放在那裡，不進 git）
spring.profiles.active=local

# ===== JPA 設定 =====
# update：啟動時依照 Entity 類別自動建立／補上資料表欄位。
# 注意：僅限練習使用！正式專案應改用 Flyway 等工具管理資料表變更。
spring.jpa.hibernate.ddl-auto=update
# 關閉 open-in-view：資料庫連線只在 Service 裡使用，避免新手踩到隱藏的效能問題
spring.jpa.open-in-view=false
# 想看 JPA 實際執行的 SQL 時，把下面改成 true
spring.jpa.show-sql=false

# ===== 呼叫外部網站（Google Books、Open Library）的逾時設定 =====
# 連不上時最多等 3 秒、連上後最多等 10 秒，就放棄並改查下一個來源
# （Open Library 實測有時要 4～5 秒才回應，所以讀取逾時設 10 秒）
spring.http.clients.connect-timeout=3s
spring.http.clients.read-timeout=10s

# Google Books API 金鑰：真正的值放在 application-local.properties（不進 git），這裡只留空白預設值
google.books.api-key=
```

- `spring.http.clients.read-timeout=10s`：兩個 Client 都是用 Spring 準備的 `RestClient.Builder` 建立，所以這個設定對兩者都有效。

### 13-5 測試：BookApiTest.java（修改後全文）

**`backend/src/test/java/com/wabisabi/library/BookApiTest.java`**

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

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
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.repository.BookRepository;

/**
 * 需求 1：首頁查詢書籍（GET /api/books/{isbn}）。
 * Google Books 與 Open Library 都用 Mockito 模擬（@MockitoBean），測試時不會真的連網。
 * 沒有特別設定時，模擬物件的 findByIsbn 會回傳空的 Optional（也就是「查無」）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookApiTest {

	/** Google Books 有收錄、但本機沒有的測試用 ISBN */
	private static final String GOOGLE_ONLY_ISBN = "9780306406157";

	/** 只有 Open Library 有收錄（本機與 Google 都沒有）的測試用 ISBN */
	private static final String OPEN_LIBRARY_ONLY_ISBN = "9780132350884";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BookRepository bookRepository;

	/** 用假的 GoogleBooksClient 取代真的，可以自由決定它要回傳什麼 */
	@MockitoBean
	private GoogleBooksClient googleBooksClient;

	/** 用假的 OpenLibraryClient 取代真的（BDD v1.2.0 的備援來源） */
	@MockitoBean
	private OpenLibraryClient openLibraryClient;

	@BeforeEach
	void setUp() {
		// 每個測試開始前，確保這些書不在本機（避免被上一個測試影響）
		bookRepository.deleteById(GOOGLE_ONLY_ISBN);
		bookRepository.deleteById(OPEN_LIBRARY_ONLY_ISBN);
	}

	@Test
	@DisplayName("Scenario: 成功查詢到存在的書籍資訊")
	void findExistingBook() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "9789861343722"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isbn").value("9789861343722"))
				.andExpect(jsonPath("$.title").value("侘寂：尋找日常中的不完美之美"))
				.andExpect(jsonPath("$.author").value("雷納·克魯克"))
				.andExpect(jsonPath("$.publishDate").value("2020-05-01"));

		// 本機就有，不應該去問任何外部來源
		verify(googleBooksClient, never()).findByIsbn(anyString());
		verify(openLibraryClient, never()).findByIsbn(anyString());
	}

	@Test
	@DisplayName("Scenario: 本機沒有但 Google Books 有收錄的書籍，可查詢並存回本機（出版日期只有年，照原樣顯示）")
	void findBookFromGoogleAndSave() throws Exception {
		when(googleBooksClient.findByIsbn(GOOGLE_ONLY_ISBN))
				.thenReturn(Optional.of(new Book(GOOGLE_ONLY_ISBN, "Google 測試書", "作者甲、作者乙", "2004")));

		mockMvc.perform(get("/api/books/{isbn}", GOOGLE_ONLY_ISBN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Google 測試書"))
				.andExpect(jsonPath("$.author").value("作者甲、作者乙"))
				.andExpect(jsonPath("$.publishDate").value("2004"));

		// 應該已經存進本機 books 表
		Book saved = bookRepository.findById(GOOGLE_ONLY_ISBN).orElseThrow();
		assertThat(saved.getTitle()).isEqualTo("Google 測試書");
		assertThat(saved.getPublishDate()).isEqualTo("2004");

		// Google 查到了，系統不需再查詢 Open Library
		verify(openLibraryClient, never()).findByIsbn(anyString());
	}

	@Test
	@DisplayName("Scenario: 本機與 Google Books 都沒有、但 Open Library 有收錄的書籍，可查詢並存回本機（出版日期照原樣）")
	void findBookFromOpenLibraryAndSave() throws Exception {
		when(googleBooksClient.findByIsbn(OPEN_LIBRARY_ONLY_ISBN)).thenReturn(Optional.empty());
		when(openLibraryClient.findByIsbn(OPEN_LIBRARY_ONLY_ISBN))
				.thenReturn(Optional.of(new Book(OPEN_LIBRARY_ONLY_ISBN, "Clean Code", "Robert C. Martin", "July 2008")));

		mockMvc.perform(get("/api/books/{isbn}", OPEN_LIBRARY_ONLY_ISBN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Clean Code"))
				.andExpect(jsonPath("$.author").value("Robert C. Martin"))
				.andExpect(jsonPath("$.publishDate").value("July 2008"));

		Book saved = bookRepository.findById(OPEN_LIBRARY_ONLY_ISBN).orElseThrow();
		assertThat(saved.getTitle()).isEqualTo("Clean Code");
		assertThat(saved.getPublishDate()).isEqualTo("July 2008");
	}

	@Test
	@DisplayName("Scenario: Google Books 無法連線但 Open Library 有收錄，仍可查詢")
	void googleUnavailableButOpenLibraryHasBook() throws Exception {
		when(googleBooksClient.findByIsbn(OPEN_LIBRARY_ONLY_ISBN))
				.thenThrow(new BookSourceUnavailableException("Google Books", new RuntimeException("模擬連線失敗")));
		when(openLibraryClient.findByIsbn(OPEN_LIBRARY_ONLY_ISBN))
				.thenReturn(Optional.of(new Book(OPEN_LIBRARY_ONLY_ISBN, "Clean Code", "Robert C. Martin", "July 2008")));

		mockMvc.perform(get("/api/books/{isbn}", OPEN_LIBRARY_ONLY_ISBN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Clean Code"));

		assertThat(bookRepository.existsById(OPEN_LIBRARY_ONLY_ISBN)).isTrue();
	}

	@Test
	@DisplayName("Scenario Outline: 本機沒有且外部來源無法確認時顯示錯誤 | Google 無法連線、Open Library 無法連線")
	void bothSourcesUnavailable() throws Exception {
		when(googleBooksClient.findByIsbn("9780000000001"))
				.thenThrow(new BookSourceUnavailableException("Google Books", new RuntimeException("模擬連線失敗")));
		when(openLibraryClient.findByIsbn("9780000000001"))
				.thenThrow(new BookSourceUnavailableException("Open Library", new RuntimeException("模擬連線失敗")));

		mockMvc.perform(get("/api/books/{isbn}", "9780000000001"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("查詢失敗，請稍後再試"))
				.andExpect(jsonPath("$.title").doesNotExist());

		assertThat(bookRepository.existsById("9780000000001")).isFalse();
	}

	@Test
	@DisplayName("Scenario Outline: 本機沒有且外部來源無法確認時顯示錯誤 | Google 查無、Open Library 無法連線")
	void googleNotFoundOpenLibraryUnavailable() throws Exception {
		when(googleBooksClient.findByIsbn("9780000000001")).thenReturn(Optional.empty());
		when(openLibraryClient.findByIsbn("9780000000001"))
				.thenThrow(new BookSourceUnavailableException("Open Library", new RuntimeException("模擬連線失敗")));

		mockMvc.perform(get("/api/books/{isbn}", "9780000000001"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("查詢失敗，請稍後再試"))
				.andExpect(jsonPath("$.title").doesNotExist());
	}

	@Test
	@DisplayName("Scenario Outline: 本機沒有且外部來源無法確認時顯示錯誤 | Google 無法連線、Open Library 查無")
	void googleUnavailableOpenLibraryNotFound() throws Exception {
		when(googleBooksClient.findByIsbn("9780000000001"))
				.thenThrow(new BookSourceUnavailableException("Google Books", new RuntimeException("模擬連線失敗")));
		when(openLibraryClient.findByIsbn("9780000000001")).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/books/{isbn}", "9780000000001"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("查詢失敗，請稍後再試"))
				.andExpect(jsonPath("$.title").doesNotExist());
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 9789999999999 → 找不到此書籍（兩個來源都查無）")
	void bookNotFound() throws Exception {
		when(googleBooksClient.findByIsbn("9789999999999")).thenReturn(Optional.empty());
		when(openLibraryClient.findByIsbn("9789999999999")).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/books/{isbn}", "9789999999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此書籍"))
				.andExpect(jsonPath("$.title").doesNotExist());
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | INVALID_ISBN → ISBN 碼格式錯誤或無效")
	void invalidIsbnLetters() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "INVALID_ISBN"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"))
				.andExpect(jsonPath("$.title").doesNotExist());

		// 格式錯誤就不該去問 Google
		verify(googleBooksClient, never()).findByIsbn(anyString());
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 978986134372（12 碼）→ ISBN 碼格式錯誤或無效")
	void invalidIsbnTwelveDigits() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "978986134372"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"));
	}

	@Test
	@DisplayName("Scenario Outline: 輸入無效或不存在的 ISBN 碼 | 空白 → 請輸入 ISBN 碼（後端第二道防線，正常由前端擋下）")
	void blankIsbn() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("請輸入 ISBN 碼"));
	}

	@Test
	@DisplayName("規則：ISBN 前後空白會先去除")
	void isbnIsTrimmed() throws Exception {
		mockMvc.perform(get("/api/books/{isbn}", "  9789861343722  "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isbn").value("9789861343722"));
	}
}
```

**白話解釋**
- 多了一個 `@MockitoBean private OpenLibraryClient openLibraryClient;`。**這行很重要**：沒有它的話，測試會真的連到 Open Library，網路一斷測試就失敗，而且每跑一次測試都在打擾對方的伺服器。
- Mockito 的替身遇到沒寫劇本的情況時，回傳型態是 `Optional` 的方法會自動回 `Optional.empty()`，也就是「查無」。但測試裡還是明確寫出 `thenReturn(Optional.empty())`，讀測試的人一看就懂。
- `verify(openLibraryClient, never()).findByIsbn(anyString())`：證明「Google 查到時，不會再問 Open Library」。
- BDD 的 Scenario Outline 有 3 組範例，所以對應 3 個測試方法（`bothSourcesUnavailable`、`googleNotFoundOpenLibraryUnavailable`、`googleUnavailableOpenLibraryNotFound`），每一組一個。

### 13-6 測試：OpenLibraryClientTest.java

**`backend/src/test/java/com/wabisabi/library/client/OpenLibraryClientTest.java`**

```java
package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.wabisabi.library.entity.Book;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 單元測試：檢查「Open Library 回傳的 JSON → Book」的轉換規則。
 * 不啟動 Spring、不連網，直接餵假的 JSON 字串給 toBook。
 */
class OpenLibraryClientTest {

	private static final String ISBN = "9780132350884";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private Optional<Book> parse(String json) {
		JsonNode root = jsonMapper.readTree(json);
		return OpenLibraryClient.toBook(ISBN, root);
	}

	@Test
	@DisplayName("書名只取 title（不含 subtitle），多位作者用「、」連接，出版日期照原樣")
	void mapsFields() {
		Optional<Book> book = parse("""
				{"ISBN:9780132350884": {
				  "title": "Clean Code",
				  "subtitle": "A Handbook of Agile Software Craftsmanship",
				  "authors": [{"name": "Robert C. Martin"}, {"name": "某位共同作者"}],
				  "publish_date": "July 2008"
				}}
				""");

		assertThat(book).isPresent();
		assertThat(book.get().getIsbn()).isEqualTo(ISBN);
		assertThat(book.get().getTitle()).isEqualTo("Clean Code");
		assertThat(book.get().getAuthor()).isEqualTo("Robert C. Martin、某位共同作者");
		assertThat(book.get().getPublishDate()).isEqualTo("July 2008");
	}

	@Test
	@DisplayName("Open Library 查無資料（回傳空的 {}）→ 查不到")
	void emptyObject() {
		assertThat(parse("{}")).isEmpty();
	}

	@Test
	@DisplayName("回傳的是別的 ISBN（欄位名稱對不上）→ 查不到")
	void differentIsbnKey() {
		assertThat(parse("""
				{"ISBN:9999999999999": {"title": "別本書"}}
				""")).isEmpty();
	}

	@Test
	@DisplayName("沒有書名 → 當作查不到")
	void missingTitle() {
		assertThat(parse("""
				{"ISBN:9780132350884": {"authors": [{"name": "某人"}]}}
				""")).isEmpty();
	}

	@Test
	@DisplayName("沒有作者或出版日期時存空字串")
	void missingAuthorAndDate() {
		Optional<Book> book = parse("""
				{"ISBN:9780132350884": {"title": "只有書名"}}
				""");
		assertThat(book.get().getAuthor()).isEmpty();
		assertThat(book.get().getPublishDate()).isEmpty();
	}

	@Test
	@DisplayName("出版日期超過 20 字元時截斷，避免存檔失敗")
	void longPublishDateIsTruncated() {
		Optional<Book> book = parse("""
				{"ISBN:9780132350884": {"title": "書", "publish_date": "Wednesday, September 30, 2015"}}
				""");
		assertThat(book.get().getPublishDate()).hasSize(20);
	}
}
```

- 跟 `GoogleBooksClientTest` 一樣是不啟動 Spring 的單元測試，直接餵假 JSON 給 `toBook`。
- `differentIsbnKey`：回應裡的欄位名稱和我們查的 ISBN 對不上時，不可以把別本書當成結果。

### 13-7 測試：OpenLibraryClientHttpTest.java

**`backend/src/test/java/com/wabisabi/library/client/OpenLibraryClientHttpTest.java`**

```java
package com.wabisabi.library.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.wabisabi.library.entity.Book;

/**
 * 單元測試：OpenLibraryClient 實際送出的請求（網址、User-Agent）與錯誤處理。
 * MockRestServiceServer 是「假的 Open Library」：不連網，由測試決定它要回什麼。
 */
class OpenLibraryClientHttpTest {

	private static final String ISBN = "9780132350884";
	private static final String URL = "https://openlibrary.org/api/books?bibkeys=ISBN:" + ISBN + "&format=json&jscmd=data";

	/** 建立一個「接到假 Open Library」的 OpenLibraryClient */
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
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.USER_AGENT, OpenLibraryClient.USER_AGENT))
				.andRespond(withSuccess("""
						{"ISBN:9780132350884": {"title": "Clean Code", "authors": [{"name": "Robert C. Martin"}], "publish_date": "July 2008"}}
						""", MediaType.APPLICATION_JSON));

		Optional<Book> book = s.client().findByIsbn(ISBN);

		assertThat(book).isPresent();
		assertThat(book.get().getTitle()).isEqualTo("Clean Code");
		s.server().verify(); // 確認真的送出了上面預期的請求
	}

	@Test
	@DisplayName("Open Library 查無資料（{}）→ 回傳空的 Optional")
	void notFound() {
		Setup s = setup();
		s.server().expect(requestTo(URL))
				.andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

		assertThat(s.client().findByIsbn(ISBN)).isEmpty();
	}

	@Test
	@DisplayName("Open Library 回 500（伺服器錯誤）→ 丟出 BookSourceUnavailableException")
	void serverError() {
		Setup s = setup();
		s.server().expect(requestTo(URL))
				.andRespond(withServerError());

		assertThatThrownBy(() -> s.client().findByIsbn(ISBN))
				.isInstanceOf(BookSourceUnavailableException.class)
				.hasMessageContaining("Open Library");
	}
}
```

- `header(HttpHeaders.USER_AGENT, OpenLibraryClient.USER_AGENT)`：檢查請求**真的**帶了 User-Agent。
- `withServerError()`：假的 Open Library 回 500，確認我們會丟出 `BookSourceUnavailableException`，而且訊息裡有「Open Library」。

### 對應的 Scenario（BDD v1.2.0）

| BDD Scenario | 後端測試 | 實測 |
|---|---|---|
| 本機沒有但 Google Books 有收錄（不再查 Open Library） | ✅ `findBookFromGoogleAndSave` | 🔸 Google `isbn:` 目前查不到資料，待 Google 恢復 |
| 本機與 Google 都沒有、但 Open Library 有收錄 | ✅ `findBookFromOpenLibraryAndSave` | ✅ Clean Code、Harry Potter |
| Google 無法連線但 Open Library 有收錄 | ✅ `googleUnavailableButOpenLibraryHasBook` | — |
| 外部來源無法確認（3 組範例） | ✅ 3 個測試 | — |
| 找不到此書籍（`9789999999999`） | ✅ `bookNotFound` | ✅ |

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-20）：共 **67** 個測試全部通過（新增 13 個：`BookApiTest` 4 個、`OpenLibraryClientTest` 6 個、`OpenLibraryClientHttpTest` 3 個）。

**驗證 2：用 curl 實測（連 MySQL，2026-10-20）**

| # | 請求 | 結果 |
|---|---|---|
| 1 | `/api/books/9789861343722`（種子書） | 200，0.2 秒，直接從本機讀 |
| 2 | `/api/books/9780132350884`（第 1 次） | 200 `{"author":"Robert C. Martin","publishDate":"July 2008","title":"Clean Code",...}`，2.4 秒（Google 查無 → Open Library 查到 → 存回本機） |
| 3 | 同上（第 2 次） | 200，**0.006 秒**（已經在本機） |
| 4 | `/api/books/9789999999999` | 404 `{"message":"找不到此書籍"}`，兩個來源都沒有錯誤紀錄 |

**驗證 3：瀏覽器（2026-10-20）**
- 1280px：查 `9780439708180`，結果卡片顯示「Harry Potter and the sorcerer's stone」「J. K. Rowling」「1999」，版面與其他書相同。
- 375px：長英文書名自動換行、沒有水平捲軸；查 `9789999999999` 顯示紅框「⚠ 錯誤提示：找不到此書籍」。

> 實測後，Clean Code 與 Harry Potter 已存進 MySQL 的 `books` 表。想重測「第一次從 Open Library 查到」的流程，可以刪掉它們（如果已經收藏，要先刪收藏）：
> ```sql
> DELETE FROM books WHERE isbn IN ('9780132350884', '9780439708180');
> ```

**常見問題**
| 症狀 | 原因與處理 |
|---|---|
| 查到的書名或作者怪怪的 | Open Library 是社群維護的資料庫，偶爾有錯（例如上表的 9789863980315）。資料已存回本機，可以用 MySQL Workbench 直接修正 `books` 表 |
| 中文書常常「找不到此書籍」 | 兩個來源的中文書收錄都不多，屬於資料來源的限制 |
| 「查詢失敗，請稍後再試」 | 至少有一個來源連不上；看後端主控台的 `Google Books 查詢失敗` 或 `Open Library 查詢失敗` 那一行，就知道是哪一個 |

---

## 步驟 14：書籍封面（BDD v1.3.0、DESIGN v1.2.0）

### 目標
查詢結果與收藏清單顯示書籍封面；沒有封面時顯示同尺寸的空白框，不顯示錯誤。
這是「收藏頁新功能」規劃的**第 1 階段**（之後依序是：種類＋搜尋、Dashboard）。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/book-covers` | — |
| 2 | BDD.md → v1.3.0（新增 3 個 Scenario）、DESIGN.md → v1.2.0（新增 4.10 封面規格） | `b261c90` |
| 3 | 新增 `BookCover.vue`，放進首頁與收藏頁 | `7c7b034` |
| 4 | 瀏覽器實測（375／768／1280） | — |
| 5 | 文件（本節與 MANUAL_TEST.md） | 本次 |

**這一步完全不用改後端與資料庫**：前端直接用 ISBN 組出封面網址，讓瀏覽器自己去載圖。

### 名詞先解釋
- **封面服務**：Open Library 另外提供的圖片網址，用 ISBN 就能拿到封面，不用先查書：
  ```
  https://covers.openlibrary.org/b/isbn/9780132350884-M.jpg?default=false
  ```
  - `-M`：中尺寸（寬 180px）。另有 `-S`（寬約 40px，太小，放大會糊）和 `-L`（大圖）。
  - `?default=false`：沒有封面時回 **404**，而不是回一張空白圖。這樣瀏覽器才會觸發錯誤事件，我們才知道要改顯示空白框。
- **`@load` / `@error`**：`<img>` 的兩個事件。圖片載入成功觸發 `load`，失敗（例如 404）觸發 `error`。
- **`aspect-ratio: 2 / 3`**：CSS 的「長寬比」。只要設定寬度，高度就會自動算成寬度的 1.5 倍，例如寬 120px → 高 180px。
- **`object-fit: cover`**：圖片比例和外框不同時，等比例放大到「填滿外框」，多出來的部分裁掉。（另一個選項 `contain` 是「完整顯示」，可能留白。）
- **`loading="lazy"`**：延遲載入。圖片要捲動到畫面附近才開始下載，收藏很多書時，頁面一打開不會同時下載幾十張圖。

### 實測觀察（2026-10-21）
| ISBN | 封面 | 載入時間 |
|---|---|---|
| 9780132350884 Clean Code | ✅ 180×238 | 約 0.8 秒 |
| 9780439708180 Harry Potter | ✅ 180×261 | 約 2.5 秒 |
| 9780393356250 The Odyssey | ✅ 180×261 | 約 2 秒 |
| 9789861343722、9789863980315（種子書） | ❌ 404 → 空白框 | — |
| 9786263106659（台灣新書） | ❌ 404 → 空白框 | — |

西文書大多有封面；中文書常常沒有，會顯示空白框（DESIGN.md 第 7 節已確認這樣沒關係）。

### 建立或修改的檔案
```
documents/BDD.md                               修改：v1.3.0
documents/DESIGN.md                            修改：v1.2.0（3.1、4.10、5.1-b、5.3-a、第 6、7 節）
frontend/src/components/BookCover.vue          新增：書籍封面元件
frontend/src/views/HomeView.vue                修改：結果卡片「左封面、右資訊」
frontend/src/views/FavoritesView.vue           修改：收藏卡片加入封面縮圖
```

### 14-1 封面元件：BookCover.vue

**`frontend/src/components/BookCover.vue`**

```vue
<!--
  書籍封面（DESIGN.md 4.10）：用 ISBN 向 Open Library 封面服務取得圖片。
  載入中、沒有封面、載入失敗：都只顯示空白外框（不放圖示、不放文字、不顯示錯誤）。
  用法：<BookCover :isbn="book.isbn" :title="book.title" size="lg" />
    size：lg（首頁結果卡片 120×180，手機 100×150）／sm（收藏卡片 64×96，手機 56×84）
    lazy：捲動到附近才載入（收藏頁使用）
-->
<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  isbn: { type: String, required: true },
  title: { type: String, default: '' },
  size: { type: String, default: 'lg' },
  lazy: { type: Boolean, default: false },
})

// default=false：沒有封面時 Open Library 回 404，瀏覽器就會觸發 @error
const src = computed(() => `https://covers.openlibrary.org/b/isbn/${props.isbn}-M.jpg?default=false`)

const loaded = ref(false) // 圖片已經載入完成
const failed = ref(false) // 沒有封面或載入失敗

// 換了一本書（例如在首頁重新查詢）時，狀態要重新開始
watch(
  () => props.isbn,
  () => {
    loaded.value = false
    failed.value = false
  },
)
</script>

<template>
  <!-- 外框本身就是空白封面框；圖片載入成功才會蓋在上面 -->
  <div :class="['cover', `cover--${size}`]" :aria-hidden="failed ? 'true' : undefined">
    <img
      v-if="!failed"
      :src="src"
      :alt="`《${title}》封面`"
      :loading="lazy ? 'lazy' : 'eager'"
      :class="['cover__img', { 'is-loaded': loaded }]"
      @load="loaded = true"
      @error="failed = true"
    />
  </div>
</template>

<style scoped>
/* 2:3 的直式外框；沒有圖片時看到的就是這個空白框 */
.cover {
  flex-shrink: 0; /* 放在 flex 排版裡時，不會被擠扁 */
  aspect-ratio: 2 / 3;
  overflow: hidden;
  background: var(--color-bg);
  border: var(--line) solid var(--color-border);
  border-radius: 4px;
}

.cover--lg {
  width: 120px;
}

.cover--sm {
  width: 64px;
}

/* 圖片填滿外框（比例略有不同時，上下會被裁掉一點點） */
.cover__img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  visibility: hidden; /* 還沒載入完成前先藏起來，避免看到破圖的小圖示 */
}

.cover__img.is-loaded {
  visibility: visible;
}

/* 手機：尺寸縮小（DESIGN.md 3.1） */
@media (max-width: 767px) {
  .cover--lg {
    width: 100px;
  }

  .cover--sm {
    width: 56px;
  }
}
</style>
```

**白話解釋**
- **外框就是空白框**：`<div class="cover">` 本身有米白底和細邊框。圖片載入成功才會蓋在上面；沒有圖片時看到的就是外框本身。所以「載入中」、「沒有封面」、「載入失敗」三種情況不用分別處理，畫面自然就是空白框。
- **為什麼要 `visibility: hidden` 直到 `@load`？** 圖片還沒下載完、或下載失敗的那一瞬間，瀏覽器會顯示一個「破圖」小圖示。先藏起來，等確定載入成功才顯示，畫面就不會閃一下怪東西。
- **`@error="failed = true"` → `v-if="!failed"`**：失敗時直接把 `<img>` 從畫面上拿掉，只留外框。
- **`watch(() => props.isbn, ...)`**：首頁可以連續查好幾本書，元件會一直被重複使用。換了 ISBN 就把 `loaded`、`failed` 重設，否則查完一本沒封面的書，下一本有封面的書也會一直顯示空白。
- **`computed`**：「由別的資料算出來的值」。`src` 由 `isbn` 組成，`isbn` 一變，`src` 就自動跟著變。
- `:aria-hidden="failed ? 'true' : undefined"`：沒有圖片時，空白框對螢幕報讀軟體沒有意義，就讓它跳過。
- `flex-shrink: 0`：放在 flex 排版裡時，即使空間不夠也不會被擠扁。

### 14-2 首頁：HomeView.vue（修改後全文）

**`frontend/src/views/HomeView.vue`**

```vue
<!--
  首頁 /：用 ISBN 查詢書籍（DESIGN.md 5.1）。
  三種狀態：初始（虛線空狀態框）、查詢成功（結果卡片）、查詢錯誤（紅色錯誤框）。
-->
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseButton from '@/components/BaseButton.vue'
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'
import { validateIsbn } from '@/validators'

const router = useRouter()

// ===== 畫面狀態（ref：值一改，畫面就自動更新） =====
const isbnInput = ref('') // 輸入框的內容（保留使用者輸入的原樣）
const book = ref(null) // 查到的書；null = 沒有結果
const errorMessage = ref('') // 錯誤訊息；'' = 沒有錯誤
const searching = ref(false) // 是否正在查詢（按鈕顯示「查詢中...」）
const adding = ref(false) // 是否正在加入收藏（避免連按）

/** 按下「查詢」 */
async function search() {
  const isbn = isbnInput.value.trim()

  // 每次查詢前先清掉上一次的結果與錯誤
  book.value = null
  errorMessage.value = ''

  // 前端先驗證：空白、格式錯誤都不呼叫 API（設計決策 10）
  const invalid = validateIsbn(isbn)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  searching.value = true
  const result = await api.get(`/api/books/${encodeURIComponent(isbn)}`)
  searching.value = false

  if (result.ok) {
    book.value = result.data
  } else {
    // 404 找不到此書籍、503 查詢失敗，請稍後再試…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 按下「+ 加入收藏」 */
async function addFavorite() {
  // 未登入：提示並導向登入/註冊頁
  if (!auth.user) {
    goLogin()
    return
  }

  adding.value = true
  const result = await api.post('/api/favorites/add', { isbn: book.value.isbn })
  adding.value = false

  if (result.ok) {
    showToast(result.data.message) // 已成功加入收藏
  } else if (result.status === 409) {
    showToast(result.data.message, 'warning') // 此書籍已在收藏清單中，請勿重複收藏
  } else if (result.status === 401) {
    // 畫面以為有登入，但 Session 已經失效：當作未登入處理
    setLoggedOut()
    goLogin()
  } else {
    showToast(result.data.message, 'error')
  }
}

function goLogin() {
  showToast(MESSAGES.FAVORITE_LOGIN_REQUIRED, 'warning')
  router.push('/login')
}

/** 欄位沒有資料時顯示「—」 */
function orDash(value) {
  return value ? value : '—'
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="首頁 — 書籍查詢" />

    <!-- form + @submit.prevent：按 Enter 也能查詢，而且不會重新整理網頁 -->
    <form class="search" @submit.prevent="search">
      <BaseInput
        v-model="isbnInput"
        class="search__input"
        label="ISBN 查詢"
        placeholder="請輸入 13 位數 ISBN 碼..."
        inputmode="numeric"
      />
      <BaseButton type="submit" class="search__button" spaced :disabled="searching">
        {{ searching ? '查詢中...' : '查詢' }}
      </BaseButton>
    </form>

    <!-- 狀態 (c)：查詢錯誤 -->
    <ErrorBox v-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- 狀態 (b)：查詢成功 -->
    <BaseCard v-else-if="book">
      <!-- 左封面、右資訊（手機版改成上下排列，見下方 CSS） -->
      <div class="result">
        <BookCover :isbn="book.isbn" :title="book.title" size="lg" class="result__cover" />
        <div class="result__info">
          <p class="result__caption"><strong>查詢結果</strong> (Search Result)</p>
          <h2 class="result__title">書名：{{ book.title }}</h2>
          <p class="result__line">作者：{{ orDash(book.author) }}</p>
          <p class="result__line">出版日期：{{ orDash(book.publishDate) }}</p>
          <p class="result__isbn">ISBN：{{ book.isbn }}</p>
          <BaseButton variant="secondary" class="result__add" :disabled="adding" @click="addFavorite">
            + 加入收藏
          </BaseButton>
        </div>
      </div>
    </BaseCard>

    <!-- 狀態 (a)：初始（查詢中不顯示） -->
    <EmptyBox v-else-if="!searching">
      請在上方輸入 ISBN 碼並點擊「查詢」以檢視書籍詳細資訊
    </EmptyBox>
  </div>
</template>

<style scoped>
/* ===== 查詢列：輸入框約 70%＋按鈕約 30%，同一列 ===== */
.search {
  display: flex;
  align-items: flex-end; /* 按鈕對齊輸入框底部（輸入框上方有標籤） */
  gap: 32px;
  margin-bottom: 48px;
}

.search__input {
  flex: 7;
}

.search__button {
  flex: 3;
}

/* ===== 結果卡片：左封面（120×180）、右資訊（DESIGN.md 5.1-b、4.10） ===== */
.result {
  display: flex;
  align-items: flex-start;
  gap: 32px;
}

.result__info {
  flex: 1;
  min-width: 0; /* 讓長書名可以換行 */
}

.result__caption {
  margin: 0 0 24px;
  color: var(--color-text-muted);
}

.result__title {
  margin: 0 0 20px;
  font-size: 1.3em;
  font-weight: 700;
}

.result__line {
  margin: 0 0 16px;
}

.result__isbn {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.9em;
}

/* 「+ 加入收藏」：靠左、約卡片寬 35%；與 ISBN 行至少隔 16px（DESIGN.md 5.1-b）
   按鈕現在放在封面右側的資訊欄裡，資訊欄比整張卡片窄，所以用 40% 換算回來約等於卡片寬的 35% */
.result__add {
  width: 40%;
  margin-top: 24px;
}

/* 平板：按鈕約卡片寬 50% */
@media (max-width: 1023px) {
  .search {
    gap: 24px;
  }

  /* 平板：約卡片寬 50%（資訊欄較窄，換算成 65%） */
  .result__add {
    width: 65%;
  }
}

/* 手機：輸入框與按鈕上下排列、各自滿寬；加入收藏按鈕滿寬 */
@media (max-width: 767px) {
  .search {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
    margin-bottom: 32px;
  }

  /* 封面置中放在上方，資訊在下方 */
  .result {
    flex-direction: column;
    align-items: stretch;
    gap: 24px;
  }

  .result__cover {
    align-self: center;
  }

  .result__add {
    width: 100%;
  }
}
</style>
```

**和步驟 7 比，改了哪些地方**
- `import BookCover`。
- 結果卡片裡多包一層 `<div class="result">`：左邊是 `<BookCover size="lg">`，右邊 `<div class="result__info">` 放原本的所有內容。
- `.result { display: flex; gap: 32px; }`：左右排列；`.result__info { flex: 1; min-width: 0; }`：資訊欄吃掉剩下的寬度，長書名可以換行。
- **「+ 加入收藏」寬度 35% → 40%（平板 50% → 65%）**：按鈕現在放在資訊欄裡，資訊欄比整張卡片窄（少了封面＋間距約 152px）。百分比是「相對於資訊欄」算的，所以要放大一點，換算回來才會約等於卡片寬的 35%、50%。實測 1280px 剛好 35%、768px 剛好 50%。
- 手機版 `.result { flex-direction: column; }` 改成上下排列，`.result__cover { align-self: center; }` 讓封面置中。

### 14-3 收藏頁：FavoritesView.vue（修改後全文）

**`frontend/src/views/FavoritesView.vue`**

```vue
<!--
  收藏頁 /favorites（DESIGN.md 5.3）：需要登入（路由守衛把關）。
  (a) 已登入：收藏清單，每本書旁邊有「刪除」；沒有收藏時顯示空狀態框。
  (b) 未登入提示畫面：只在「停留在本頁時 Session 失效（API 回 401）」時顯示（備用）。
-->
<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'
import BaseButton from '@/components/BaseButton.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'

const router = useRouter()

const favorites = ref([]) // 收藏清單
const loading = ref(true) // 第一次載入中
const sessionExpired = ref(false) // Session 失效 → 顯示未登入提示畫面
const errorMessage = ref('') // 其他錯誤（例如連不上後端）
const deletingId = ref(null) // 正在刪除哪一筆（按鈕暫時停用）

// onMounted：頁面顯示出來之後執行一次
onMounted(loadFavorites)

async function loadFavorites() {
  loading.value = true
  const result = await api.get('/api/favorites')
  loading.value = false

  if (result.ok) {
    favorites.value = result.data
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    errorMessage.value = result.data.message
  }
}

/** 按下某本書的「刪除」 */
async function removeFavorite(item) {
  // 瀏覽器內建的確認視窗：按「取消」就什麼都不做（DESIGN.md 4.9）
  if (!window.confirm(MESSAGES.DELETE_CONFIRM)) {
    return
  }

  deletingId.value = item.id
  const result = await api.delete(`/api/favorites/${item.id}`)
  deletingId.value = null

  if (result.ok) {
    showToast(result.data.message) // 已移除收藏
    // 從畫面上的清單拿掉這一筆（「共 N 本」會自動跟著更新）
    favorites.value = favorites.value.filter((f) => f.id !== item.id)
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 例如另一個分頁已經刪掉了（404 找不到此收藏）：提示後重新載入清單
    showToast(result.data.message, 'error')
    loadFavorites()
  }
}

function handleSessionExpired() {
  setLoggedOut() // 導覽列變回「登入 / 註冊」
  favorites.value = [] // 不再顯示任何收藏內容
  sessionExpired.value = true
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="我的收藏 — 書籍清單" />

    <!-- (b) 未登入提示畫面（Session 失效時的備用） -->
    <template v-if="sessionExpired">
      <ErrorBox center class="guest">
        <p class="guest__title">您目前為未登入狀態</p>
        <p class="guest__text">請先登入或註冊會員後，即可檢視與管理您的個人藏書</p>
      </ErrorBox>
      <div class="guest__action">
        <BaseButton class="guest__button" @click="router.push('/login')">前往登入 / 註冊</BaseButton>
      </div>
    </template>

    <!-- 其他錯誤 -->
    <ErrorBox v-else-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- (a) 已登入：清單（載入中先不顯示，避免閃一下「目前還沒有收藏」） -->
    <template v-else-if="!loading">
      <h2 class="summary">會員「{{ auth.user?.nickname }}」的私人藏書 (共 {{ favorites.length }} 本)</h2>

      <EmptyBox v-if="favorites.length === 0">目前還沒有收藏的書籍</EmptyBox>

      <ul v-else class="list">
        <!-- v-for：清單有幾筆就畫幾張卡片；:key 讓 Vue 分辨每一筆 -->
        <li v-for="item in favorites" :key="item.id">
          <BaseCard class="item">
            <!-- 左邊：封面縮圖＋書名與資訊（手機版這兩個仍在同一列） -->
            <div class="item__main">
              <BookCover :isbn="item.isbn" :title="item.title" size="sm" lazy />
              <div class="item__info">
                <h3 class="item__title">{{ item.title }}</h3>
                <p class="item__meta">作者：{{ item.author || '—' }} | ISBN: {{ item.isbn }}</p>
              </div>
            </div>
            <BaseButton
              variant="danger"
              class="item__delete"
              :disabled="deletingId === item.id"
              @click="removeFavorite(item)"
            >
              刪除
            </BaseButton>
          </BaseCard>
        </li>
      </ul>
    </template>
  </div>
</template>

<style scoped>
/* 左對齊粗體副標：會員「Cooqle」的私人藏書 (共 2 本) */
.summary {
  margin: 0 0 24px;
  padding-left: 16px;
  font-size: 1.1em;
  font-weight: 700;
}

/* ===== 收藏清單 ===== */
.list {
  display: flex;
  flex-direction: column;
  gap: 24px; /* 卡片間距約 24px */
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 左：書名與資訊；右：「刪除」垂直置中 */
.item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding-top: 40px;
  padding-bottom: 40px;
}

/* 封面縮圖（64×96）與書名資訊排成一列 */
.item__main {
  display: flex;
  align-items: center;
  gap: 24px;
  min-width: 0;
}

.item__info {
  min-width: 0; /* 讓長書名可以換行，不會把按鈕擠出去 */
}

.item__title {
  margin: 0 0 16px;
  font-size: 1.1em;
  font-weight: 700;
}

.item__meta {
  margin: 0;
  color: var(--color-text-muted);
}

.item__delete {
  flex-shrink: 0;
  width: 220px;
}

/* ===== 未登入提示畫面 ===== */
.guest {
  margin-top: 48px;
}

.guest__title {
  margin: 0 0 8px;
  font-size: 1.15em;
}

.guest__text {
  margin: 0;
  font-weight: 400;
}

.guest__action {
  display: flex;
  justify-content: center;
  margin-top: 56px;
}

.guest__button {
  width: 340px;
  max-width: 100%;
}

/* 平板：按鈕窄一點 */
@media (max-width: 1023px) {
  .item {
    padding-top: 32px;
    padding-bottom: 32px;
  }

  .item__delete {
    width: 160px;
  }
}

/* 手機：書名與資訊在上，「刪除」在下並滿寬 */
@media (max-width: 767px) {
  .summary {
    padding-left: 0;
  }

  .item {
    flex-direction: column;
    align-items: stretch;
    gap: 20px;
    padding-top: 24px;
    padding-bottom: 24px;
  }

  .item__main {
    gap: 16px;
  }

  .item__delete {
    width: 100%;
  }

  .guest {
    margin-top: 24px;
  }

  .guest__action {
    margin-top: 32px;
  }
}
</style>
```

**和步驟 9 比，改了哪些地方**
- `import BookCover`。
- 卡片裡新增 `<div class="item__main">`，把封面縮圖和書名資訊包在一起：
  ```
  桌機：[ 縮圖 | 書名／作者 | ISBN ] ………………… [ 刪除 ]
  手機：[ 縮圖 | 書名／作者 | ISBN ]
        [            刪除            ]
  ```
  手機版只有外層 `.item` 改成上下排列，`.item__main` 仍然是左右排列，所以縮圖會和書名留在同一列。
- `<BookCover size="sm" lazy />`：收藏可能很多，用延遲載入。

### 對應的 Scenario（BDD v1.3.0）

| BDD Scenario | 驗證方式 | 結果 |
|---|---|---|
| 查詢結果顯示書籍封面 | 瀏覽器實測（Clean Code） | ✅ |
| 沒有封面的書籍顯示空白封面框 | 瀏覽器實測（侘寂） | ✅ 沒有錯誤框、沒有 Toast |
| 收藏清單的每本書顯示封面 | 瀏覽器實測（Clean Code＋侘寂＋提問的設計） | ✅ |

封面只改前端，後端的 67 個自動測試不受影響。前端沒有自動測試（建立專案時沒選 Vitest），所以封面的驗收靠瀏覽器實測與 MANUAL_TEST.md 的手動測試項目。

### 怎麼驗證成功

**驗證 1：能編譯**
```bash
cd frontend
npm run build
```
實測結果（2026-10-21）：`✓ 54 modules transformed`、`✓ built`。
> 小提醒：Vite 只會編譯「有被 import 的檔案」。`BookCover.vue` 剛建立、還沒被頁面使用時 build 一定成功，但那其實沒有檢查到它；放進頁面後模組數從 37 變成 54，才是真的編譯到了。

**驗證 2：瀏覽器實測（2026-10-21）**

首頁：
| 寬度 | 書籍 | 結果 |
|---|---|---|
| 1280 | Clean Code | 左封面 120×180（圖片 180×238）、右資訊；alt「《Clean Code》封面」；加入收藏按鈕 = 卡片寬 35% |
| 1280 | 侘寂 | 只剩 120×180 空白框（米白底、1.5px 淺棕邊框），沒有錯誤框與 Toast |
| 1280 | 侘寂 → Clean Code | 封面重新載入（換書會重設狀態） |
| 768 | Clean Code | 左封面右資訊；加入收藏按鈕 = 卡片寬 50% |
| 375 | Clean Code | 封面 100×150 置中在上方、資訊在下；按鈕滿寬；沒有水平捲軸 |

收藏頁（提問的設計、Clean Code、侘寂）：
| 寬度 | 結果 |
|---|---|
| 1280 | 縮圖 64×96 在最左邊；Clean Code 有封面、另外兩本空白框；「刪除」在右側；`loading="lazy"` |
| 768 | 同桌機 |
| 375 | 縮圖 56×84 與書名同一列；「刪除」在下方滿寬；沒有水平捲軸 |

> 實測時加入的 2 本收藏已刪除。

**常見問題**
| 症狀 | 原因與處理 |
|---|---|
| 封面一直是空白框 | 這本書在 Open Library 沒有封面（中文書很常見），屬於正常行為。可以直接在瀏覽器打開 `https://covers.openlibrary.org/b/isbn/{ISBN}-M.jpg?default=false` 確認：顯示 404 就是真的沒有 |
| 封面要等一兩秒才出現 | 圖片是從 Open Library 下載的，速度取決於對方伺服器；載入前先顯示空白框 |
| 換書後封面沒更新 | 檢查 `BookCover.vue` 的 `watch` 是否還在 |

---

## 步驟 15：收藏書籍種類與搜尋（BDD v1.4.0、DESIGN v1.3.0）

### 目標
收藏頁新功能規劃的**第 2 階段**：
1. **設定種類**：每張收藏卡片有一個「種類」下拉選單，選完立刻存檔。新加入的收藏預設「未分類」。
2. **依種類檢視**：清單上方一排種類按鈕，例如 `全部 (4)` `散文 (1)` `心理勵志 (2)`，點了只顯示那一類。
3. **搜尋**：用書名、作者或 ISBN 的任一部分搜尋，邊打字邊篩選，可以和種類同時使用。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/favorite-category-search` | — |
| 2 | PROMPT.md v1.4.0（同步之前的變更） | `a109787` |
| 3 | BDD.md v1.4.0、DESIGN.md v1.3.0、PROMPT.md v1.5.0 | `0d6598b` |
| 4 | 後端：種類清單、資料欄位、2 支 API、8 個測試 | `551cb03` |
| 5 | 前端：下拉選單、種類按鈕列、搜尋框 | `d5de88a` |
| 6 | 實測（MySQL＋瀏覽器）、文件（本節與 MANUAL_TEST.md） | 本次 |
| 7 | 在本機把分支合併進 `main`（保留合併 commit）、push、刪除分支 | 合併 commit |

> 從這個階段開始**不再開 Pull Request**：文件寫完後，直接在本機用 `git merge --no-ff` 合併進 `main` 再 push（見本節最後）。

### 名詞先解釋
- **`computed`（計算屬性）**：由其他資料「算出來」的值。例如「目前要顯示哪些書」是由「全部收藏＋選中的種類＋搜尋關鍵字」算出來的；任何一個來源改變，Vue 都會自動重算，畫面跟著更新。比喻：Excel 的公式格，改了 A1，用到 A1 的格子就會自動變。
- **`watch`（監看）**：「某個值改變時，順便做一件事」。這裡用來在「選中的種類變成 0 本」時，自動切回「全部」。
- **PUT**：HTTP 方法之一，意思是「把這個東西更新成我給的內容」。修改種類用 `PUT /api/favorites/5/category`。
- **`List.of(...)`**：Java 建立「不能被修改的清單」的寫法。種類清單是固定的，用它可以防止程式不小心把清單改掉。
- **`--no-ff`（no fast-forward）**：合併分支時，一定產生一個「合併 commit」，歷史紀錄看得出「這幾個 commit 是一起從某個分支合併進來的」。和 GitHub 的「Create a merge commit」效果一樣。

### 種類清單（只在後端定義一份）
`未分類`、`小說`、`散文`、`詩`、`人文歷史`、`心理勵志`、`商業理財`、`科學`、`電腦資訊`、`藝術設計`、`其他`

為什麼種類記在「收藏」上而不是「書」上？同一本書，Cooqle 可以歸「小說」，別的會員可以歸「文學」，每個人整理自己的書櫃。

### 建立或修改的檔案
```
documents/BDD.md、DESIGN.md、PROMPT.md                                     修改
backend/src/main/java/com/wabisabi/library/
├── common/Categories.java                 新增：種類清單（全專案只有這一份）
├── common/Messages.java                   修改：已更新書籍種類、書籍種類不正確
├── entity/Favorite.java                   修改：category 欄位
├── dto/FavoriteResponse.java              修改：回傳 category（空值 → 未分類）
├── dto/UpdateCategoryRequest.java         新增：{"category": "..."}
├── service/FavoriteService.java           修改：updateCategory
├── controller/FavoriteController.java     修改：PUT /api/favorites/{id}/category
└── controller/CategoryController.java     新增：GET /api/categories
backend/src/test/java/com/wabisabi/library/
├── FavoriteApiTest.java                   修改：新增 7 個種類測試、401 測試補上 PUT
└── CategoryApiTest.java                   新增
frontend/src/
├── api.js                                 修改：新增 put
├── messages.js                            修改：沒有符合條件的收藏
├── components/BaseSelect.vue              新增：下拉選單
├── components/CategoryChips.vue           新增：種類按鈕列
└── views/FavoritesView.vue                修改：搜尋框、種類按鈕列、卡片下拉選單
```

### 15-1 種類清單：Categories.java

**`backend/src/main/java/com/wabisabi/library/common/Categories.java`**

```java
package com.wabisabi.library.common;

import java.util.List;

/**
 * 收藏書籍的種類清單（BDD v1.4.0 需求 9）。
 * 整個專案只在這裡定義一份：前端透過 GET /api/categories 取得，後端修改種類時也用它檢查。
 * 要增減種類，只改這個檔案。
 */
public final class Categories {

	private Categories() {
		// 只放常數，不需要建立物件
	}

	/** 預設種類：新加入的收藏、以及資料庫裡種類是空值的收藏，都顯示成它 */
	public static final String DEFAULT = "未分類";

	/** 全部種類，依畫面上顯示的順序排列（List.of 建立的清單不能被修改） */
	public static final List<String> ALL = List.of(
			DEFAULT, "小說", "散文", "詩", "人文歷史", "心理勵志",
			"商業理財", "科學", "電腦資訊", "藝術設計", "其他");

	/** 是不是清單裡的種類 */
	public static boolean isValid(String category) {
		return category != null && ALL.contains(category);
	}

	/** 資料庫的空值轉成「未分類」，其他照原樣 */
	public static String orDefault(String category) {
		return (category == null || category.isBlank()) ? DEFAULT : category;
	}
}
```

**白話解釋**
- 和 `Messages.java` 一樣只放常數。種類清單**只寫在這裡**：前端透過 API 取得，後端驗證也用它。要增減種類只改這一個檔案。
- `orDefault`：資料庫裡的空值（`null`）一律當作「未分類」。這個欄位是後來才加的，舊的收藏都是空值。

### 15-2 收藏多一個欄位：Favorite.java、FavoriteResponse.java

**`backend/src/main/java/com/wabisabi/library/entity/Favorite.java`**（修改後全文）

```java
package com.wabisabi.library.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 收藏：對應資料表 favorites，記錄「哪位會員收藏了哪本書」。
 * 同一位會員不能重複收藏同一本書：(user_id, isbn) 設為唯一鍵。
 */
@Entity
@Table(name = "favorites",
		uniqueConstraints = @UniqueConstraint(name = "uk_favorites_user_isbn", columnNames = { "user_id", "isbn" }))
public class Favorite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 多筆收藏 → 屬於一位會員。資料表裡存的是 user_id 欄位（外鍵，指向 users.id） */
	@ManyToOne(optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	/** 多筆收藏 → 指向一本書。資料表裡存的是 isbn 欄位（外鍵，指向 books.isbn） */
	@ManyToOne(optional = false)
	@JoinColumn(name = "isbn", nullable = false)
	private Book book;

	/**
	 * 書籍種類（BDD v1.4.0 需求 9），例如「小說」。
	 * 可以是空值：這個欄位是後來才加的，舊的收藏沒有值，畫面上一律顯示成「未分類」。
	 */
	@Column(name = "category", length = 20)
	private String category;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	public Favorite() {
	}

	/** 新增收藏時用：自動填好建立時間 */
	public Favorite(User user, Book book) {
		this.user = user;
		this.book = book;
		this.createdAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Book getBook() {
		return book;
	}

	public void setBook(Book book) {
		this.book = book;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/dto/FavoriteResponse.java`**（修改後全文）

```java
package com.wabisabi.library.dto;

import com.wabisabi.library.common.Categories;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.Favorite;

/**
 * 收藏清單中的一筆（含書籍資料）：
 * {"id": 5, "isbn": "9789861343722", "title": "...", "author": "...", "publishDate": "2020-05-01", "category": "散文"}
 * id 是「收藏」的編號，前端按「刪除」時用它呼叫 DELETE /api/favorites/{id}。
 */
public class FavoriteResponse {

	private Long id;
	private String isbn;
	private String title;
	private String author;
	private String publishDate;
	/** 書籍種類；資料庫是空值時回傳「未分類」 */
	private String category;

	public FavoriteResponse() {
	}

	public FavoriteResponse(Favorite favorite) {
		Book book = favorite.getBook();
		this.id = favorite.getId();
		this.isbn = book.getIsbn();
		this.title = book.getTitle();
		this.author = book.getAuthor();
		this.publishDate = book.getPublishDate();
		this.category = Categories.orDefault(favorite.getCategory());
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getPublishDate() {
		return publishDate;
	}

	public void setPublishDate(String publishDate) {
		this.publishDate = publishDate;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}
}
```

**白話解釋**
- `@Column(name = "category", length = 20)` **沒有寫 `nullable = false`**：MySQL 裡已經有收藏了，如果新欄位規定不能是空值，那些舊資料就不知道要填什麼。允許空值、讀出來時再轉成「未分類」最單純。
- `ddl-auto=update` 啟動時會自動執行：
  ```sql
  alter table favorites add column category varchar(20)
  ```
  （2026-10-23 實測：連你的 MySQL 啟動時，紀錄裡出現了這一行。）

### 15-3 API：CategoryController、UpdateCategoryRequest、FavoriteService、FavoriteController

**`backend/src/main/java/com/wabisabi/library/controller/CategoryController.java`**

```java
package com.wabisabi.library.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wabisabi.library.common.Categories;

/**
 * 書籍種類清單 API（公開，不需要登入）。
 * 前端的下拉選單與種類按鈕都從這裡取得清單，種類只在後端定義一份。
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

	/** GET /api/categories → ["未分類", "小說", "散文", ...] */
	@GetMapping
	public List<String> list() {
		return Categories.ALL;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/dto/UpdateCategoryRequest.java`**

```java
package com.wabisabi.library.dto;

/**
 * 修改收藏種類時前端送來的資料：{"category": "散文"}
 */
public class UpdateCategoryRequest {

	private String category;

	public UpdateCategoryRequest() {
	}

	public UpdateCategoryRequest(String category) {
		this.category = category;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}
}
```

**`backend/src/main/java/com/wabisabi/library/service/FavoriteService.java`**（修改後全文）

```java
package com.wabisabi.library.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.common.Categories;
import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.FavoriteResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.Favorite;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;
import com.wabisabi.library.repository.FavoriteRepository;
import com.wabisabi.library.repository.UserRepository;

/**
 * 收藏的規則。每個方法的第一個參數 userId 都來自 Session（Controller 傳進來），不是前端給的。
 */
@Service
public class FavoriteService {

	private final FavoriteRepository favoriteRepository;
	private final BookRepository bookRepository;
	private final UserRepository userRepository;

	public FavoriteService(FavoriteRepository favoriteRepository, BookRepository bookRepository,
			UserRepository userRepository) {
		this.favoriteRepository = favoriteRepository;
		this.bookRepository = bookRepository;
		this.userRepository = userRepository;
	}

	/**
	 * 加入收藏。順序：ISBN 格式 → 書存在嗎 → 已經收藏過嗎 → 新增。
	 */
	public void add(Long userId, String rawIsbn) {
		String isbn = BookService.normalizeIsbn(rawIsbn);

		// 書一定要先在本機 books 表（使用者是先查詢、再按加入收藏，查詢時就已經存進來了）
		Book book = bookRepository.findById(isbn)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND));

		// Session 裡的會員已經不在資料庫：當作未登入
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, Messages.LOGIN_REQUIRED));

		if (favoriteRepository.existsByUserIdAndBookIsbn(userId, isbn)) {
			throw new ApiException(HttpStatus.CONFLICT, Messages.FAVORITE_DUPLICATE);
		}

		try {
			// saveAndFlush：立刻寫進資料庫，若違反唯一鍵會馬上在這裡丟出例外
			favoriteRepository.saveAndFlush(new Favorite(user, book));
		} catch (DataIntegrityViolationException e) {
			// 極少見：同一時間按了兩次，兩個請求都通過上面的檢查，資料庫的唯一鍵擋下第二筆
			throw new ApiException(HttpStatus.CONFLICT, Messages.FAVORITE_DUPLICATE);
		}
	}

	/** 取得這位會員自己的收藏清單 */
	public List<FavoriteResponse> list(Long userId) {
		List<FavoriteResponse> result = new ArrayList<>();
		for (Favorite favorite : favoriteRepository.findByUserIdOrderByIdAsc(userId)) {
			result.add(new FavoriteResponse(favorite));
		}
		return result;
	}

	/**
	 * 刪除收藏：只能刪自己的。
	 * 收藏不存在、或不是自己的，一律回 404（不透露「這筆收藏存在但屬於別人」）。
	 */
	public void remove(Long userId, Long favoriteId) {
		Favorite favorite = favoriteRepository.findByIdAndUserId(favoriteId, userId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Messages.FAVORITE_NOT_FOUND));
		favoriteRepository.delete(favorite);
	}

	/**
	 * 修改收藏的種類（BDD v1.4.0 需求 9）。順序：種類是否在清單中 → 收藏是不是自己的 → 存檔。
	 * 收藏不存在、或不是自己的，一律回 404（和刪除的規則相同）。
	 */
	public void updateCategory(Long userId, Long favoriteId, String rawCategory) {
		String category = (rawCategory == null) ? "" : rawCategory.trim();
		if (!Categories.isValid(category)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.CATEGORY_INVALID);
		}

		Favorite favorite = favoriteRepository.findByIdAndUserId(favoriteId, userId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Messages.FAVORITE_NOT_FOUND));

		favorite.setCategory(category);
		favoriteRepository.save(favorite);
	}
}
```

**`backend/src/main/java/com/wabisabi/library/controller/FavoriteController.java`**（修改後全文）

```java
package com.wabisabi.library.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wabisabi.library.common.Messages;
import com.wabisabi.library.common.SessionKeys;
import com.wabisabi.library.dto.AddFavoriteRequest;
import com.wabisabi.library.dto.FavoriteResponse;
import com.wabisabi.library.dto.MessageResponse;
import com.wabisabi.library.dto.UpdateCategoryRequest;
import com.wabisabi.library.service.FavoriteService;

import jakarta.servlet.http.HttpSession;

/**
 * 收藏 API：全部需要登入（LoginInterceptor 已經在門口檢查過）。
 * 「是誰」一律從 Session 取得，不相信前端傳來的任何 user_id。
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

	private final FavoriteService favoriteService;

	public FavoriteController(FavoriteService favoriteService) {
		this.favoriteService = favoriteService;
	}

	/** GET /api/favorites：自己的收藏清單 */
	@GetMapping
	public List<FavoriteResponse> list(HttpSession session) {
		return favoriteService.list(loginUserId(session));
	}

	/**
	 * POST /api/favorites/add，內容：{"isbn": "9789861343722"}
	 * 成功 201；書不存在 404；重複收藏 409。
	 */
	@PostMapping("/add")
	public ResponseEntity<MessageResponse> add(@RequestBody AddFavoriteRequest request, HttpSession session) {
		favoriteService.add(loginUserId(session), request.getIsbn());
		return ResponseEntity.status(HttpStatus.CREATED).body(new MessageResponse(Messages.FAVORITE_ADDED));
	}

	/** DELETE /api/favorites/5：刪除自己的一筆收藏；不存在或不是自己的回 404 */
	@DeleteMapping("/{id}")
	public MessageResponse remove(@PathVariable Long id, HttpSession session) {
		favoriteService.remove(loginUserId(session), id);
		return new MessageResponse(Messages.FAVORITE_REMOVED);
	}

	/**
	 * PUT /api/favorites/5/category，內容：{"category": "散文"}
	 * 成功 200；種類不在清單中 400；收藏不存在或不是自己的 404。
	 * 網址符合 /api/favorites/**，所以 LoginInterceptor 會自動保護，未登入回 401。
	 */
	@PutMapping("/{id}/category")
	public MessageResponse updateCategory(@PathVariable Long id, @RequestBody UpdateCategoryRequest request,
			HttpSession session) {
		favoriteService.updateCategory(loginUserId(session), id, request.getCategory());
		return new MessageResponse(Messages.CATEGORY_UPDATED);
	}

	/** 從 Session 取出登入者 id */
	private Long loginUserId(HttpSession session) {
		return (Long) session.getAttribute(SessionKeys.USER_ID);
	}
}
```

**`backend/src/main/java/com/wabisabi/library/common/Messages.java`**（修改後全文）

```java
package com.wabisabi.library.common;

/**
 * 所有提示訊息集中在這裡（文字來自 BDD.md）。
 * 要改文字只改這一個檔案，其他類別一律寫 Messages.XXX，不要直接寫中文字串。
 */
public final class Messages {

	private Messages() {
		// 只放常數，不需要建立物件
	}

	// ===== 書籍查詢 =====
	public static final String ISBN_REQUIRED = "請輸入 ISBN 碼";
	public static final String ISBN_INVALID = "ISBN 碼格式錯誤或無效";
	public static final String BOOK_NOT_FOUND = "找不到此書籍";
	public static final String BOOK_LOOKUP_FAILED = "查詢失敗，請稍後再試";

	// ===== 登入 / 註冊 =====
	public static final String NICKNAME_REQUIRED = "請輸入暱稱";
	public static final String MOBILE_REQUIRED = "請輸入手機號碼";
	public static final String NICKNAME_INVALID = "暱稱僅限英文、數字、- 與 _";
	public static final String NICKNAME_TOO_LONG = "暱稱長度不可超過 20 個字元";
	public static final String MOBILE_INVALID = "請輸入有效的手機號碼格式 (10碼)";
	public static final String NICKNAME_MOBILE_MISMATCH = "暱稱與手機號碼不符";
	public static final String NICKNAME_TAKEN = "此暱稱已被使用";
	public static final String LOGIN_SUCCESS = "登入成功";
	public static final String LOGOUT_SUCCESS = "已成功登出";
	/** 未登入呼叫需要登入的 API（401） */
	public static final String LOGIN_REQUIRED = "請先註冊/登入";

	// ===== 收藏 =====
	public static final String FAVORITE_ADDED = "已成功加入收藏";
	public static final String FAVORITE_DUPLICATE = "此書籍已在收藏清單中，請勿重複收藏";
	public static final String FAVORITE_REMOVED = "已移除收藏";
	/** 刪除時找不到收藏，或收藏不是自己的（BDD 未定義，計畫階段補充） */
	public static final String FAVORITE_NOT_FOUND = "找不到此收藏";

	// ===== 收藏書籍種類（BDD v1.4.0 需求 9） =====
	public static final String CATEGORY_UPDATED = "已更新書籍種類";
	public static final String CATEGORY_INVALID = "書籍種類不正確";

	// ===== 通用（BDD 未定義，計畫階段補充） =====
	/** 程式沒預料到的錯誤（500） */
	public static final String SERVER_ERROR = "系統發生錯誤，請稍後再試";
	/** 網址不存在、HTTP 方法不對、JSON 格式壞掉等 Spring 自己擋下的請求 */
	public static final String REQUEST_FAILED = "無法處理此請求";
}
```

**白話解釋**
- `GET /api/categories` 直接回傳 `Categories.ALL`，Jackson 會把 `List<String>` 轉成 JSON 陣列。它沒有被攔截器保護，所以**未登入也能取得**（種類清單不是個人資料）。
- `updateCategory` 的檢查順序：**種類合不合法 → 收藏是不是自己的 → 存檔**。和「加入收藏先檢查 ISBN 格式、再找書」一樣，先檢查請求內容，再查資料庫。
- `findByIdAndUserId`（步驟 5 就有了）一次做完「找資料＋檢查擁有者」：別人的收藏一律找不到，回 404。
- **攔截器不用改**：`PUT /api/favorites/{id}/category` 符合 `WebConfig` 裡既有的 `/api/favorites/**`，自動受保護。這就是步驟 4 用「萬用字元」設定路徑的好處。

### 15-4 後端測試

**`backend/src/test/java/com/wabisabi/library/CategoryApiTest.java`**

```java
package com.wabisabi.library;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 需求 9：書籍種類清單（GET /api/categories）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class CategoryApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("規則：種類清單公開，不需要登入，依固定順序回傳 11 種（第一個是「未分類」）")
	void listCategories() throws Exception {
		mockMvc.perform(get("/api/categories")) // 沒有帶 Session = 未登入
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(11))
				.andExpect(jsonPath("$[0]").value("未分類"))
				.andExpect(jsonPath("$[1]").value("小說"))
				.andExpect(jsonPath("$[2]").value("散文"))
				.andExpect(jsonPath("$[3]").value("詩"))
				.andExpect(jsonPath("$[4]").value("人文歷史"))
				.andExpect(jsonPath("$[5]").value("心理勵志"))
				.andExpect(jsonPath("$[6]").value("商業理財"))
				.andExpect(jsonPath("$[7]").value("科學"))
				.andExpect(jsonPath("$[8]").value("電腦資訊"))
				.andExpect(jsonPath("$[9]").value("藝術設計"))
				.andExpect(jsonPath("$[10]").value("其他"));
	}
}
```

**`backend/src/test/java/com/wabisabi/library/FavoriteApiTest.java`**（修改後全文）

```java
package com.wabisabi.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.wabisabi.library.entity.Favorite;
import com.wabisabi.library.entity.User;
import com.wabisabi.library.repository.FavoriteRepository;
import com.wabisabi.library.repository.UserRepository;

import tools.jackson.databind.json.JsonMapper;

/**
 * 需求 2、3、4、8：加入收藏、收藏清單、刪除收藏、未登入的權限控管。
 */
@SpringBootTest
@AutoConfigureMockMvc
class FavoriteApiTest {

	private static final String SEED_MOBILE = "0900123456";
	private static final String WABI_SABI_ISBN = "9789861343722";
	private static final String QUESTION_ISBN = "9789863980315";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private FavoriteRepository favoriteRepository;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@BeforeEach
	void setUp() {
		// 每個測試都從「只有種子會員 Cooqle、沒有任何收藏」的狀態開始
		favoriteRepository.deleteAll();
		for (User user : userRepository.findAll()) {
			if (!user.getMobile().equals(SEED_MOBILE)) {
				userRepository.delete(user);
			}
		}
	}

	// ===== 小工具 =====

	/** 登入（或註冊）並取得 Session */
	private MockHttpSession login(String nickname, String mobile) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("nickname", nickname, "mobile", mobile));
		return (MockHttpSession) mockMvc
				.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	/** 加入收藏 */
	private ResultActions addFavorite(MockHttpSession session, String isbn) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("isbn", isbn));
		return mockMvc.perform(post("/api/favorites/add")
				.session(session).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** 修改收藏種類（BDD v1.4.0 需求 9） */
	private ResultActions updateCategory(MockHttpSession session, Long favoriteId, String category) throws Exception {
		String json = jsonMapper.writeValueAsString(Map.of("category", category));
		return mockMvc.perform(put("/api/favorites/{id}/category", favoriteId)
				.session(session).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** 找出某位會員收藏某本書的那一筆 */
	private Favorite favoriteOf(String mobile, String isbn) {
		Long userId = userRepository.findByMobile(mobile).orElseThrow().getId();
		return favoriteRepository.findByUserIdOrderByIdAsc(userId).stream()
				.filter(f -> f.getBook().getIsbn().equals(isbn))
				.findFirst().orElseThrow();
	}

	private long favoriteCountOf(String mobile) {
		Long userId = userRepository.findByMobile(mobile).orElseThrow().getId();
		return favoriteRepository.findByUserIdOrderByIdAsc(userId).size();
	}

	// ===== 需求 2：加入收藏 =====

	@Test
	@DisplayName("Scenario: 已登入會員成功將書籍加入個人收藏")
	void addFavoriteSuccess() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, WABI_SABI_ISBN)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.message").value("已成功加入收藏"));

		Long cooqleId = userRepository.findByMobile(SEED_MOBILE).orElseThrow().getId();
		assertThat(favoriteRepository.existsByUserIdAndBookIsbn(cooqleId, WABI_SABI_ISBN)).isTrue();
	}

	@Test
	@DisplayName("Scenario: 已登入會員重複收藏書籍時跳出提示")
	void addFavoriteDuplicate() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		addFavorite(cooqle, WABI_SABI_ISBN)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("此書籍已在收藏清單中，請勿重複收藏"));

		assertThat(favoriteCountOf(SEED_MOBILE)).isEqualTo(1); // 數量沒有增加
	}

	@Test
	@DisplayName("規則：加入本機沒有的書 → 404 找不到此書籍")
	void addFavoriteBookNotFound() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, "9780000000000")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此書籍"));
	}

	@Test
	@DisplayName("規則：加入收藏時 ISBN 格式錯誤 → 400")
	void addFavoriteInvalidIsbn() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		addFavorite(cooqle, "INVALID_ISBN")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("ISBN 碼格式錯誤或無效"));
	}

	@Test
	@DisplayName("規則：不相信前端傳來的 user_id，收藏一律記在登入者名下")
	void ignoreUserIdFromClient() throws Exception {
		login("Reader_B", "0911222333"); // 先註冊 Reader_B
		Long readerBId = userRepository.findByMobile("0911222333").orElseThrow().getId();
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		// Cooqle 登入中，卻在內容裡偷塞 Reader_B 的 id
		String json = jsonMapper.writeValueAsString(Map.of("isbn", WABI_SABI_ISBN, "userId", readerBId));
		mockMvc.perform(post("/api/favorites/add").session(cooqle).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated());

		assertThat(favoriteCountOf(SEED_MOBILE)).isEqualTo(1);
		assertThat(favoriteCountOf("0911222333")).isZero();
	}

	// ===== 需求 3：收藏清單 =====

	@Test
	@DisplayName("Scenario: 已登入會員在收藏頁面檢視自己的收藏清單")
	void listOwnFavorites() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		addFavorite(cooqle, QUESTION_ISBN).andExpect(status().isCreated());

		// 別的會員的收藏不應該出現在 Cooqle 的清單
		MockHttpSession readerB = login("Reader_B", "0911222333");
		addFavorite(readerB, QUESTION_ISBN).andExpect(status().isCreated());

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].isbn").value(WABI_SABI_ISBN))
				.andExpect(jsonPath("$[0].title").value("侘寂：尋找日常中的不完美之美"))
				.andExpect(jsonPath("$[0].author").value("雷納·克魯克"))
				.andExpect(jsonPath("$[0].id").isNumber()) // 「刪除」按鈕要用的收藏編號
				.andExpect(jsonPath("$[1].isbn").value(QUESTION_ISBN))
				.andExpect(jsonPath("$[1].title").value("提問的設計"));
	}

	@Test
	@DisplayName("規則：還沒有收藏時回傳空陣列")
	void listEmpty() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	// ===== 需求 8：未登入的權限控管 =====

	@Test
	@DisplayName("Scenario: 未登入直接呼叫收藏相關 API 被拒絕 (查詢、新增、刪除、修改種類都回 401)")
	void favoritesRequireLogin() throws Exception {
		// 先讓 Cooqle 有一筆收藏，確認未登入的回應裡不會洩漏它
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteRepository.findAll().get(0).getId();

		mockMvc.perform(get("/api/favorites"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"))
				.andExpect(content().string(not(containsString("侘寂"))));

		mockMvc.perform(post("/api/favorites/add").contentType(MediaType.APPLICATION_JSON)
				.content("{\"isbn\":\"" + QUESTION_ISBN + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));

		mockMvc.perform(delete("/api/favorites/{id}", favoriteId))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));

		// v1.4.0：修改種類也要登入
		mockMvc.perform(put("/api/favorites/{id}/category", favoriteId)
				.contentType(MediaType.APPLICATION_JSON).content("{\"category\":\"散文\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先註冊/登入"));

		assertThat(favoriteRepository.count()).isEqualTo(1); // 什麼都沒被改到
		assertThat(favoriteRepository.findAll().get(0).getCategory()).isNull(); // 種類也沒被改
	}

	@Test
	@DisplayName("Scenario: 在個人頁面登出後無法再查看收藏內容")
	void cannotSeeFavoritesAfterLogout() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/logout").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已成功登出"));

		// 帶著登出前的 Session 再來查收藏
		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isUnauthorized())
				.andExpect(content().string(not(containsString("侘寂"))));
	}

	// ===== 需求 4：刪除收藏 =====

	@Test
	@DisplayName("Scenario: 會員從收藏頁面成功刪除書籍")
	void removeFavoriteSuccess() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteRepository.findAll().get(0).getId();

		mockMvc.perform(delete("/api/favorites/{id}", favoriteId).session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已移除收藏"));

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	@DisplayName("Scenario: 會員無法刪除其他會員的收藏（回 404）")
	void cannotRemoveOthersFavorite() throws Exception {
		MockHttpSession readerB = login("Reader_B", "0911222333");
		addFavorite(readerB, QUESTION_ISBN).andExpect(status().isCreated());
		Favorite readerBFavorite = favoriteRepository.findAll().get(0);

		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		mockMvc.perform(delete("/api/favorites/{id}", readerBFavorite.getId()).session(cooqle))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));

		// Reader_B 的收藏清單維持不變
		assertThat(favoriteRepository.existsById(readerBFavorite.getId())).isTrue();
		assertThat(favoriteCountOf("0911222333")).isEqualTo(1);
	}

	@Test
	@DisplayName("規則：刪除時 id 不是數字 → 400（不是 500）")
	void removeWithNonNumericId() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(delete("/api/favorites/{id}", "abc").session(cooqle))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("無法處理此請求"));
	}

	@Test
	@DisplayName("規則：刪除不存在的收藏 → 404")
	void removeNonExisting() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		mockMvc.perform(delete("/api/favorites/{id}", 999999).session(cooqle))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));
	}

	// ===== 需求 9：收藏書籍種類（BDD v1.4.0） =====

	@Test
	@DisplayName("Scenario: 新加入的收藏預設為「未分類」")
	void newFavoriteIsUncategorized() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].category").value("未分類"));
	}

	@Test
	@DisplayName("Scenario: 會員為收藏的書籍設定種類（重新查詢後仍保留）")
	void updateCategorySuccess() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getId();

		updateCategory(cooqle, favoriteId, "散文")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("已更新書籍種類"));

		// 「重新整理頁面」＝再查一次清單：種類應該已經存進資料庫
		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(jsonPath("$[0].category").value("散文"));
		assertThat(favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getCategory()).isEqualTo("散文");
	}

	@Test
	@DisplayName("Scenario: 依種類檢視收藏（清單回傳每本書的種類，供前端篩選與計算本數）")
	void listReturnsEachCategory() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		addFavorite(cooqle, QUESTION_ISBN).andExpect(status().isCreated());
		updateCategory(cooqle, favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getId(), "散文").andExpect(status().isOk());
		updateCategory(cooqle, favoriteOf(SEED_MOBILE, QUESTION_ISBN).getId(), "心理勵志").andExpect(status().isOk());

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].isbn").value(WABI_SABI_ISBN))
				.andExpect(jsonPath("$[0].category").value("散文"))
				.andExpect(jsonPath("$[1].isbn").value(QUESTION_ISBN))
				.andExpect(jsonPath("$[1].category").value("心理勵志"));
	}

	@Test
	@DisplayName("Scenario: 種類只能從清單中選擇（武俠 → 400 書籍種類不正確）")
	void updateCategoryRejectsUnknown() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());
		Long favoriteId = favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getId();

		updateCategory(cooqle, favoriteId, "武俠")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("書籍種類不正確"));

		assertThat(favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getCategory()).isNull(); // 維持不變
	}

	@Test
	@DisplayName("規則：種類空白 → 400 書籍種類不正確")
	void updateCategoryRejectsBlank() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		updateCategory(cooqle, favoriteOf(SEED_MOBILE, WABI_SABI_ISBN).getId(), "   ")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("書籍種類不正確"));
	}

	@Test
	@DisplayName("Scenario: 會員無法修改其他會員收藏的種類（回 404）")
	void cannotUpdateOthersCategory() throws Exception {
		MockHttpSession readerB = login("Reader_B", "0911222333");
		addFavorite(readerB, QUESTION_ISBN).andExpect(status().isCreated());
		Long readerBFavoriteId = favoriteOf("0911222333", QUESTION_ISBN).getId();

		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		updateCategory(cooqle, readerBFavoriteId, "散文")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));

		assertThat(favoriteOf("0911222333", QUESTION_ISBN).getCategory()).isNull(); // Reader_B 的維持不變
	}

	@Test
	@DisplayName("規則：修改不存在的收藏種類 → 404")
	void updateCategoryOfNonExisting() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);

		updateCategory(cooqle, 999999L, "散文")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("找不到此收藏"));
	}
}
```

**白話解釋**
- 新增的小工具 `updateCategory(...)` 送出 PUT；`favoriteOf(手機, ISBN)` 找出某位會員收藏某本書的那一筆，方便檢查資料庫裡的種類有沒有被改。
- `updateCategorySuccess` 檢查兩件事：API 回「已更新書籍種類」，以及**再查一次清單**種類還在（等於「重新整理頁面後仍保留」）。
- `updateCategoryRejectsUnknown`、`cannotUpdateOthersCategory` 最後都用 `isNull()` 確認種類**沒有被改到**。錯誤時不只回對訊息，資料也不能動。

### 15-5 前端：下拉選單 BaseSelect.vue、種類按鈕 CategoryChips.vue

**`frontend/src/components/BaseSelect.vue`**

```vue
<!--
  下拉選單（DESIGN.md 4.12）：前面一行次要色標籤＋白色下拉選單，標籤與選單在同一列。
  用法：<BaseSelect v-model="category" label="種類：" :options="['未分類', '小說']" />
    想在使用者「選了之後」做事（例如存檔），可以聽 @update:model-value
-->
<script setup>
import { useId } from 'vue'

defineProps({
  label: { type: String, required: true },
  /** 選項清單（字串陣列），顯示文字與值相同 */
  options: { type: Array, default: () => [] },
  disabled: { type: Boolean, default: false },
})

const model = defineModel({ type: String, default: '' })

// <label for> 對到 <select id>，點標籤就能聚焦選單
const selectId = useId()
</script>

<template>
  <div class="select-field">
    <label class="select-field__label" :for="selectId">{{ label }}</label>
    <select :id="selectId" v-model="model" class="select-field__select" :disabled="disabled">
      <!-- 目前的值不在清單裡時（例如清單還沒載入），仍然要顯示得出來 -->
      <option v-if="model && !options.includes(model)" :value="model">{{ model }}</option>
      <option v-for="option in options" :key="option" :value="option">{{ option }}</option>
    </select>
  </div>
</template>

<style scoped>
.select-field {
  display: flex;
  align-items: center;
  gap: 8px;
}

.select-field__label {
  flex-shrink: 0;
  color: var(--color-text-muted);
  font-size: 0.95em;
}

.select-field__select {
  width: 160px;
  min-height: var(--tap-min); /* 至少 44px，方便手指點 */
  padding: 0 12px;
  background: var(--color-input-bg);
  border: var(--line) solid var(--color-border);
  border-radius: var(--radius-input);
  font: inherit;
  color: var(--color-text);
  cursor: pointer;
}

.select-field__select:focus {
  outline: none;
  border-color: var(--color-text-muted);
}

.select-field__select:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 手機：選單滿寬（DESIGN.md 3.1） */
@media (max-width: 767px) {
  .select-field__select {
    flex: 1;
    width: auto;
    min-width: 0;
  }
}
</style>
```

**`frontend/src/components/CategoryChips.vue`**

```vue
<!--
  種類按鈕列（DESIGN.md 4.11）：膠囊形狀的按鈕，點了就切換篩選的種類。
  用法：<CategoryChips v-model="selected" :total="5" :chips="[{ name: '散文', count: 1 }]" />
    v-model：目前選中的種類；空字串 '' 代表「全部」
    total：全部的本數（第一個按鈕「全部 (N)」）
    chips：要顯示的種類與本數（只傳有書的種類，順序由呼叫的人決定）
-->
<script setup>
defineProps({
  total: { type: Number, required: true },
  chips: { type: Array, default: () => [] },
})

const selected = defineModel({ type: String, default: '' })
</script>

<template>
  <div class="chips" role="group" aria-label="依種類篩選">
    <button
      type="button"
      :class="['chip', { 'is-selected': selected === '' }]"
      :aria-pressed="selected === ''"
      @click="selected = ''"
    >
      全部 ({{ total }})
    </button>
    <button
      v-for="chip in chips"
      :key="chip.name"
      type="button"
      :class="['chip', { 'is-selected': selected === chip.name }]"
      :aria-pressed="selected === chip.name"
      @click="selected = chip.name"
    >
      {{ chip.name }} ({{ chip.count }})
    </button>
  </div>
</template>

<style scoped>
.chips {
  display: flex;
  flex-wrap: wrap; /* 按鈕太多時自動換行 */
  gap: 12px;
}

/* 膠囊形狀的按鈕 */
.chip {
  min-height: var(--tap-min); /* 至少 44px，方便手指點 */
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

/* 選中的按鈕：和主要按鈕同色系 */
.chip.is-selected {
  background: var(--color-text);
  border-color: var(--color-text);
  color: var(--color-bg);
}

@media (max-width: 767px) {
  .chips {
    gap: 8px;
  }

  .chip {
    padding: 0 16px;
    font-size: 15px;
  }
}
</style>
```

**白話解釋**
- 兩個元件都用 `defineModel()`，父元件可以寫 `v-model`（和 `BaseInput` 一樣）。
- `BaseSelect` 的 `<option v-if="model && !options.includes(model)">`：種類清單還沒從 API 載入（或載入失敗）時，下拉選單至少還能顯示目前的種類，不會變成空白。
- `CategoryChips` 用空字串 `''` 代表「全部」，`aria-pressed` 告訴螢幕報讀軟體「這顆按鈕目前是按下的」。
- `border-radius: 999px`：圓角設得比按鈕高度還大，兩端就會變成半圓，也就是「膠囊」形狀。

### 15-6 收藏頁：FavoritesView.vue（修改後全文）

**`frontend/src/views/FavoritesView.vue`**

```vue
<!--
  收藏頁 /favorites（DESIGN.md 5.3）：需要登入（路由守衛把關）。
  (a) 已登入：收藏清單，每本書旁邊有「刪除」；沒有收藏時顯示空狀態框。
      v1.4.0：搜尋框、種類按鈕列、卡片內的種類下拉選單（BDD 需求 9、10）。
  (b) 未登入提示畫面：只在「停留在本頁時 Session 失效（API 回 401）」時顯示（備用）。
-->
<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseSelect from '@/components/BaseSelect.vue'
import BookCover from '@/components/BookCover.vue'
import BaseButton from '@/components/BaseButton.vue'
import CategoryChips from '@/components/CategoryChips.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'

const router = useRouter()

const favorites = ref([]) // 收藏清單
const categories = ref([]) // 種類清單（從後端 GET /api/categories 取得）
const loading = ref(true) // 第一次載入中
const sessionExpired = ref(false) // Session 失效 → 顯示未登入提示畫面
const errorMessage = ref('') // 其他錯誤（例如連不上後端）
const deletingId = ref(null) // 正在刪除哪一筆（按鈕暫時停用）
const savingCategoryId = ref(null) // 正在儲存哪一筆的種類（下拉選單暫時停用）

// ===== 篩選條件（BDD v1.4.0 需求 9、10） =====
const keyword = ref('') // 搜尋框的內容
const selectedCategory = ref('') // 選中的種類；'' 代表「全部」

// onMounted：頁面顯示出來之後執行一次；收藏與種類清單同時載入
onMounted(() => {
  loadFavorites()
  loadCategories()
})

async function loadFavorites() {
  loading.value = true
  const result = await api.get('/api/favorites')
  loading.value = false

  if (result.ok) {
    favorites.value = result.data
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    errorMessage.value = result.data.message
  }
}

async function loadCategories() {
  const result = await api.get('/api/categories')
  if (result.ok) {
    categories.value = result.data
  }
  // 失敗時清單維持空的：下拉選單仍會顯示每本書目前的種類，只是暫時不能改成別的
}

// ===== computed：由其他資料「算出來」的值，來源一變就自動重算 =====

/** 種類按鈕：只列出有書的種類，依後端種類清單的順序排列 */
const chips = computed(() => {
  const counts = {}
  for (const item of favorites.value) {
    counts[item.category] = (counts[item.category] || 0) + 1
  }
  // 依種類清單排序；萬一有清單以外的種類（理論上不會），排在最後
  const ordered = [...categories.value, ...Object.keys(counts).filter((c) => !categories.value.includes(c))]
  return ordered.filter((name) => counts[name] > 0).map((name) => ({ name, count: counts[name] }))
})

/** 套用種類與搜尋後，要顯示的收藏 */
const visibleFavorites = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  return favorites.value.filter((item) => {
    // 條件 1：種類（「全部」就不過濾）
    if (selectedCategory.value !== '' && item.category !== selectedCategory.value) {
      return false
    }
    // 條件 2：關鍵字（書名、作者、ISBN 任一包含就算符合，不分大小寫）
    if (word === '') {
      return true
    }
    const text = `${item.title} ${item.author || ''} ${item.isbn}`.toLowerCase()
    return text.includes(word)
  })
})

/** 是否正在篩選（有選種類或有輸入關鍵字）：決定要不要顯示「顯示 X 本」 */
const isFiltering = computed(() => selectedCategory.value !== '' || keyword.value.trim() !== '')

// 選中的種類變成 0 本時（改了種類或刪除之後），自動切回「全部」（DESIGN.md 4.11）
watch(chips, (list) => {
  if (selectedCategory.value !== '' && !list.some((chip) => chip.name === selectedCategory.value)) {
    selectedCategory.value = ''
  }
})

/** 在下拉選單選了新的種類：立刻存檔 */
async function changeCategory(item, newCategory) {
  if (newCategory === item.category) {
    return
  }

  savingCategoryId.value = item.id
  const result = await api.put(`/api/favorites/${item.id}/category`, { category: newCategory })
  savingCategoryId.value = null

  if (result.ok) {
    item.category = newCategory // 存檔成功才更新畫面；種類按鈕的本數會自動重算
    showToast(result.data.message) // 已更新書籍種類
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 失敗時 item.category 沒變，下拉選單會自動回到原本的種類
    showToast(result.data.message, 'error')
  }
}

/** 按下某本書的「刪除」 */
async function removeFavorite(item) {
  // 瀏覽器內建的確認視窗：按「取消」就什麼都不做（DESIGN.md 4.9）
  if (!window.confirm(MESSAGES.DELETE_CONFIRM)) {
    return
  }

  deletingId.value = item.id
  const result = await api.delete(`/api/favorites/${item.id}`)
  deletingId.value = null

  if (result.ok) {
    showToast(result.data.message) // 已移除收藏
    // 從畫面上的清單拿掉這一筆（「共 N 本」與種類按鈕的本數會自動跟著更新）
    favorites.value = favorites.value.filter((f) => f.id !== item.id)
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 例如另一個分頁已經刪掉了（404 找不到此收藏）：提示後重新載入清單
    showToast(result.data.message, 'error')
    loadFavorites()
  }
}

function handleSessionExpired() {
  setLoggedOut() // 導覽列變回「登入 / 註冊」
  favorites.value = [] // 不再顯示任何收藏內容
  sessionExpired.value = true
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="我的收藏 — 書籍清單" />

    <!-- (b) 未登入提示畫面（Session 失效時的備用） -->
    <template v-if="sessionExpired">
      <ErrorBox center class="guest">
        <p class="guest__title">您目前為未登入狀態</p>
        <p class="guest__text">請先登入或註冊會員後，即可檢視與管理您的個人藏書</p>
      </ErrorBox>
      <div class="guest__action">
        <BaseButton class="guest__button" @click="router.push('/login')">前往登入 / 註冊</BaseButton>
      </div>
    </template>

    <!-- 其他錯誤 -->
    <ErrorBox v-else-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- (a) 已登入：清單（載入中先不顯示，避免閃一下「目前還沒有收藏」） -->
    <template v-else-if="!loading">
      <h2 class="summary">會員「{{ auth.user?.nickname }}」的私人藏書 (共 {{ favorites.length }} 本)</h2>

      <EmptyBox v-if="favorites.length === 0">目前還沒有收藏的書籍</EmptyBox>

      <template v-else>
        <!-- 搜尋框＋種類按鈕列（DESIGN.md 5.3-a） -->
        <div class="filters">
          <BaseInput
            v-model="keyword"
            class="filters__search"
            label="搜尋收藏"
            placeholder="輸入書名、作者或 ISBN..."
            type="search"
          />
          <CategoryChips v-model="selectedCategory" :total="favorites.length" :chips="chips" />
          <p v-if="isFiltering" class="filters__count">顯示 {{ visibleFavorites.length }} 本</p>
        </div>

        <EmptyBox v-if="visibleFavorites.length === 0">{{ MESSAGES.FAVORITES_NO_MATCH }}</EmptyBox>

        <ul v-else class="list">
          <!-- v-for：清單有幾筆就畫幾張卡片；:key 讓 Vue 分辨每一筆 -->
          <li v-for="item in visibleFavorites" :key="item.id">
            <BaseCard class="item">
              <!-- 左邊：封面縮圖＋書名與資訊（手機版這兩個仍在同一列） -->
              <div class="item__main">
                <BookCover :isbn="item.isbn" :title="item.title" size="sm" lazy />
                <div class="item__info">
                  <h3 class="item__title">{{ item.title }}</h3>
                  <p class="item__meta">作者：{{ item.author || '—' }} | ISBN: {{ item.isbn }}</p>
                  <!-- 種類下拉選單：選完立即存檔（DESIGN.md 4.12） -->
                  <BaseSelect
                    class="item__category"
                    label="種類："
                    :model-value="item.category"
                    :options="categories"
                    :disabled="savingCategoryId === item.id"
                    @update:model-value="(value) => changeCategory(item, value)"
                  />
                </div>
              </div>
              <BaseButton
                variant="danger"
                class="item__delete"
                :disabled="deletingId === item.id"
                @click="removeFavorite(item)"
              >
                刪除
              </BaseButton>
            </BaseCard>
          </li>
        </ul>
      </template>
    </template>
  </div>
</template>

<style scoped>
/* 左對齊粗體副標：會員「Cooqle」的私人藏書 (共 2 本) */
.summary {
  margin: 0 0 24px;
  padding-left: 16px;
  font-size: 1.1em;
  font-weight: 700;
}

/* ===== 搜尋框＋種類按鈕列 ===== */
.filters {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 32px;
}

.filters__search {
  width: 50%; /* 桌機約 50%（DESIGN.md 3.1） */
}

.filters__count {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.95em;
}

/* ===== 收藏清單 ===== */
.list {
  display: flex;
  flex-direction: column;
  gap: 24px; /* 卡片間距約 24px */
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 左：書名與資訊；右：「刪除」垂直置中 */
.item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding-top: 40px;
  padding-bottom: 40px;
}

/* 封面縮圖（64×96）與書名資訊排成一列 */
.item__main {
  display: flex;
  align-items: center;
  gap: 24px;
  min-width: 0;
}

.item__info {
  min-width: 0; /* 讓長書名可以換行，不會把按鈕擠出去 */
}

.item__title {
  margin: 0 0 16px;
  font-size: 1.1em;
  font-weight: 700;
}

.item__meta {
  margin: 0;
  color: var(--color-text-muted);
}

/* 種類下拉選單：在作者行下方 */
.item__category {
  margin-top: 12px;
}

.item__delete {
  flex-shrink: 0;
  width: 220px;
}

/* ===== 未登入提示畫面 ===== */
.guest {
  margin-top: 48px;
}

.guest__title {
  margin: 0 0 8px;
  font-size: 1.15em;
}

.guest__text {
  margin: 0;
  font-weight: 400;
}

.guest__action {
  display: flex;
  justify-content: center;
  margin-top: 56px;
}

.guest__button {
  width: 340px;
  max-width: 100%;
}

/* 平板：按鈕窄一點；搜尋框約 70% */
@media (max-width: 1023px) {
  .filters__search {
    width: 70%;
  }

  .item {
    padding-top: 32px;
    padding-bottom: 32px;
  }

  .item__delete {
    width: 160px;
  }
}

/* 手機：書名與資訊在上，「刪除」在下並滿寬；搜尋框滿寬 */
@media (max-width: 767px) {
  .summary {
    padding-left: 0;
  }

  .filters {
    gap: 16px;
    margin-bottom: 24px;
  }

  .filters__search {
    width: 100%;
  }

  .item {
    flex-direction: column;
    align-items: stretch;
    gap: 20px;
    padding-top: 24px;
    padding-bottom: 24px;
  }

  .item__main {
    gap: 16px;
  }

  .item__info {
    flex: 1; /* 讓手機版的下拉選單可以撐滿資訊欄 */
  }

  .item__delete {
    width: 100%;
  }

  .guest {
    margin-top: 24px;
  }

  .guest__action {
    margin-top: 32px;
  }
}
</style>
```

另外 `frontend/src/api.js` 新增一行 `put: (url, body) => request('PUT', url, body),`；`frontend/src/messages.js` 新增 `FAVORITES_NO_MATCH: '沒有符合條件的收藏'`。

**白話解釋**
- **三個 `computed` 是這一頁的核心**：
  | computed | 由什麼算出來 | 用在哪裡 |
  |---|---|---|
  | `chips` | 收藏清單＋種類清單 | 種類按鈕：每個種類有幾本，只留有書的、依清單順序 |
  | `visibleFavorites` | 收藏清單＋選中的種類＋搜尋關鍵字 | 畫面上真正畫出來的卡片 |
  | `isFiltering` | 選中的種類＋搜尋關鍵字 | 要不要顯示「顯示 X 本」 |
  改了某本書的種類、刪了一本書、打了一個字，這三個都會自動重算，**不用自己寫「更新畫面」的程式**。
- **搜尋怎麼做到不分大小寫**：把書名、作者、ISBN 接成一串文字，和關鍵字都轉成小寫（`toLowerCase()`）再用 `includes` 比對。
- **`watch(chips, ...)`**：例如正在看「電腦資訊」，把唯一一本改成「心理勵志」之後，「電腦資訊」按鈕就消失了；這時自動切回「全部」，畫面才不會變成空的。
- **改種類「存檔成功才更新畫面」**：下拉選單用 `:model-value="item.category"` 單向綁定，選了之後交給 `changeCategory` 去存檔；成功才 `item.category = newCategory`。失敗時 `item.category` 沒變，下拉選單會自動跳回原本的種類。
- `onMounted` 同時載入收藏和種類清單，兩個請求一起發出，不用一個等一個。

### 對應的 Scenario（BDD v1.4.0）

| BDD Scenario | 後端測試 | 瀏覽器實測 |
|---|---|---|
| 新加入的收藏預設為「未分類」 | ✅ `newFavoriteIsUncategorized` | ✅ |
| 會員為收藏的書籍設定種類 | ✅ `updateCategorySuccess` | ✅（Toast、重新整理後仍保留） |
| 依種類檢視收藏 | ✅ `listReturnsEachCategory`（回傳種類） | ✅（按鈕本數、篩選、切回全部） |
| 種類只能從清單中選擇 | ✅ `updateCategoryRejectsUnknown` | — |
| 會員無法修改其他會員收藏的種類 | ✅ `cannotUpdateOthersCategory` | — |
| 未登入直接呼叫收藏相關 API 被拒絕（含修改種類） | ✅ `favoritesRequireLogin` | — |
| 依關鍵字搜尋收藏（4 組） | 純前端 | ✅ |
| 搜尋與種類同時使用 | 純前端 | ✅ |
| 沒有符合條件的收藏 | 純前端 | ✅ |

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
./mvnw test
```
實測結果（2026-10-23）：共 **75** 個測試全部通過（`FavoriteApiTest` 13 → 20 個、新增 `CategoryApiTest` 1 個）。

**驗證 2：連 MySQL 用 curl 實測（2026-10-23）**
| 請求 | 結果 |
|---|---|
| `GET /api/categories` | 200，11 種依固定順序 |
| 加入收藏後 `GET /api/favorites` | 新的那筆 `"category":"未分類"` |
| `PUT /api/favorites/{id}/category` `{"category":"散文"}` | 200 `已更新書籍種類`；再查一次仍是散文 |
| 同上 `{"category":"武俠"}` | 400 `書籍種類不正確` |
| 不存在的收藏 | 404 `找不到此收藏` |
| 未登入 | 401 `請先註冊/登入` |

**驗證 3：瀏覽器實測（2026-10-23）**
| 情境 | 結果 |
|---|---|
| 種類按鈕 | 「全部 (4)」「未分類 (1)」「小說 (1)」「散文 (1)」「電腦資訊 (1)」 |
| 點「散文」 | 只剩侘寂，顯示「顯示 1 本」 |
| 搜尋 侘寂／clean／CLEAN／安齋／9789863980315／前後有空白的 clean | 各只剩對應的一本 |
| 搜尋「不存在的書名」 | 「沒有符合條件的收藏」；清空後恢復 |
| 下拉選單改種類 | Toast「已更新書籍種類」，重新整理後仍保留 |
| 選中「電腦資訊」後把唯一一本改走 | 自動切回「全部」 |
| 「心理勵志 (2)」＋搜尋 clean | 只剩 Clean Code |
| RWD | 1280：搜尋框 50%、選單 160px；768：搜尋框 70%；375：搜尋框滿寬、按鈕換行、選單撐滿資訊欄；都沒有水平捲軸 |

> 實測方式：你的 Eclipse 後端（8080）還是舊程式，所以我另外在 **8081** 啟動新後端，並用一份放在 scratchpad 的暫時 Vite 設定在 **5174** 開前端（`/api` 轉到 8081），完全沒有動到你的 8080／5173。測試用的收藏已刪除。

**常見問題**
| 症狀 | 原因與處理 |
|---|---|
| 種類按鈕出現 `undefined (1)`、下拉選單是空的 | 後端還是舊程式（沒有 category 欄位與 `/api/categories`）。在 Eclipse 停止後重新 Run `LibraryApplication` |
| 改種類時跳「書籍種類不正確」 | 送出的種類不在 `Categories.ALL` 裡（例如前後端版本不一致）。重新整理頁面，讓前端重新取得種類清單 |
| 想新增一種種類 | 只改 `Categories.java` 的 `ALL`，前端會自動跟著變；別忘了更新 BDD 的種類清單 |

### 15-7 不開 PR：在本機合併進 main

文件 commit 之後，用下面的指令把分支合併進 `main`。和 GitHub 上「Create a merge commit」的結果一樣：
```bash
git switch main
```
```bash
git pull --ff-only
```
```bash
git merge --no-ff feature/favorite-category-search
```
```bash
git push origin main
```
```bash
git branch -d feature/favorite-category-search
```
```bash
git push origin --delete feature/favorite-category-search
```
- `git pull --ff-only`：先確認本機的 `main` 和 GitHub 一致；如果 GitHub 上有你電腦沒有的變更，它會停下來，不會亂合併。
- `git merge --no-ff`：一定產生合併 commit，`git log --graph` 會清楚畫出分支合併進來的形狀。
- 最後兩行分別刪除本機和 GitHub 上的分支。

---

## 步驟 16：收藏統計 Dashboard（BDD v1.5.0、DESIGN v1.4.0）

### 目標
收藏頁新功能規劃的**第 3 階段**：收藏頁多一個「統計」檢視，一眼看出自己的書櫃長什麼樣子。
1. **清單／統計切換**：副標右側兩顆按鈕，狀態記在網址（`/favorites?view=stats`），重新整理後還在。
2. **總覽數字**：收藏總數、本月新增、最多的種類。
3. **種類比例**：甜甜圈形狀的圓餅圖＋圖例（種類、本數、比例）。
4. **每月收藏趨勢**：最近 12 個月，每個月新增幾本的折線圖。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/favorite-dashboard` | — |
| 2 | BDD.md v1.5.0、DESIGN.md v1.4.0、PROMPT.md v1.6.0 | `684f0d9` |
| 3 | 後端：收藏清單回傳收藏日期 `createdAt`、1 個測試 | `567846a` |
| 4 | 前端：統計計算、4 個元件、收藏頁切換 | `98cab94` |
| 5 | 瀏覽器實測、文件（本節與 MANUAL_TEST.md） | 本次 |
| 6 | 在本機把分支合併進 `main`（保留合併 commit）、push、刪除分支 | 合併 commit |

**沒有安裝任何圖表套件**：圓餅圖用 CSS 的 `conic-gradient`，折線圖手寫 SVG。程式碼都看得到、改得動，也不會讓網站變大。

### 名詞先解釋
- **Dashboard（儀表板）**：把資料整理成數字和圖表的一頁，像汽車儀表板一樣「一眼就看懂」。
- **`conic-gradient`（圓錐漸層）**：CSS 的背景寫法，從圓心往外看，**順時針一段一段塗顏色**。例如 `conic-gradient(藍 0% 50%, 紅 50% 100%)` 就是右半邊藍、左半邊紅的圓。再蓋一個小圓在中間，就變成甜甜圈。
- **SVG**：用「座標＋形狀」描述圖片的格式，可以直接寫在 Vue 模板裡。`<polyline>` 是把一串點連起來的折線，`<circle>` 是圓點，`<text>` 是文字。
- **`viewBox`**：SVG 的「座標系統」。`viewBox="0 0 600 240"` 表示畫布寬 600、高 240 個單位，裡面的形狀都用這套座標擺放。
- **`ResizeObserver`**：瀏覽器內建的工具，「某個元素的大小改變時通知我」。這裡用來量折線圖外框的寬度。
- **純函式**：只根據傳進來的資料算出結果，不改畫面、不呼叫 API。同樣的輸入永遠得到同樣的輸出，最容易檢查對錯。
- **網址參數（query）**：網址 `?` 後面的部分，例如 `?view=stats`。Vue Router 用 `route.query.view` 讀取。

### 建立或修改的檔案
```
documents/BDD.md、DESIGN.md、PROMPT.md                         修改
backend/src/main/java/com/wabisabi/library/
└── dto/FavoriteResponse.java              修改：回傳 createdAt（收藏時間）
backend/src/test/java/com/wabisabi/library/
└── FavoriteApiTest.java                   修改：新增 1 個測試
frontend/src/
├── favoriteStats.js                       新增：統計計算（純函式）
├── styles/base.css                        修改：圖表色票 --chart-1 ～ --chart-10、--chart-uncategorized
├── components/ViewToggle.vue              新增：清單／統計切換
├── components/StatTiles.vue               新增：總覽數字卡
├── components/CategoryPieChart.vue        新增：種類比例圓餅圖＋圖例
├── components/MonthlyLineChart.vue        新增：每月收藏趨勢折線圖
└── views/FavoritesView.vue                修改：切換、統計檢視
```

### 16-1 規格：BDD v1.5.0、DESIGN v1.4.0
- BDD 新增「需求 11：收藏統計」共 6 個 Scenario（見下方對照表）。範例用「今天是 2026-10-23」，讓每個月份的數字都能寫死、可以驗證。
- DESIGN 新增 4.13～4.16（切換、數字卡、圓餅圖、折線圖）、5.3(c) 統計檢視版面、3.1 的 RWD 規則，以及第 2 節的圖表色票。
- **色票依種類清單順序固定**：「小說」永遠是 `--chart-1`、「散文」永遠是 `--chart-2`…，「未分類」固定淺灰。同一種類在任何時候都是同一個顏色，不會因為排序變了就換色。
- **同數時的排序**：依種類清單順序，但「未分類」排最後（BDD 範例：散文 1 本排在未分類 1 本前面）。「最多的種類」也照這個規則。

### 16-2 後端：收藏清單回傳收藏日期

**`backend/src/main/java/com/wabisabi/library/dto/FavoriteResponse.java`**（修改後全文）

```java
package com.wabisabi.library.dto;

import java.time.LocalDateTime;

import com.wabisabi.library.common.Categories;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.entity.Favorite;

/**
 * 收藏清單中的一筆（含書籍資料）：
 * {"id": 5, "isbn": "9789861343722", "title": "...", "author": "...", "publishDate": "2020-05-01",
 *  "category": "散文", "createdAt": "2026-10-24T10:15:30.123456"}
 * id 是「收藏」的編號，前端按「刪除」時用它呼叫 DELETE /api/favorites/{id}。
 */
public class FavoriteResponse {

	private Long id;
	private String isbn;
	private String title;
	private String author;
	private String publishDate;
	/** 書籍種類；資料庫是空值時回傳「未分類」 */
	private String category;
	/** 收藏時間（BDD v1.5.0）：Jackson 會轉成 ISO 格式字串，前端取前 7 個字（例如 2026-10）當月份 */
	private LocalDateTime createdAt;

	public FavoriteResponse() {
	}

	public FavoriteResponse(Favorite favorite) {
		Book book = favorite.getBook();
		this.id = favorite.getId();
		this.isbn = book.getIsbn();
		this.title = book.getTitle();
		this.author = book.getAuthor();
		this.publishDate = book.getPublishDate();
		this.category = Categories.orDefault(favorite.getCategory());
		this.createdAt = favorite.getCreatedAt();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getIsbn() {
		return isbn;
	}

	public void setIsbn(String isbn) {
		this.isbn = isbn;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(String author) {
		this.author = author;
	}

	public String getPublishDate() {
		return publishDate;
	}

	public void setPublishDate(String publishDate) {
		this.publishDate = publishDate;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
```

**`backend/src/test/java/com/wabisabi/library/FavoriteApiTest.java`**（新增的測試；另外 import 了 `LocalDate`、`matchesPattern`、`startsWith`）
```java
	@Test
	@DisplayName("Scenario: 收藏清單回傳收藏日期 (createdAt，ISO 格式，前 10 碼是今天)")
	void listIncludesCreatedAt() throws Exception {
		MockHttpSession cooqle = login("Cooqle", SEED_MOBILE);
		addFavorite(cooqle, WABI_SABI_ISBN).andExpect(status().isCreated());

		mockMvc.perform(get("/api/favorites").session(cooqle))
				.andExpect(status().isOk())
				// 例如 2026-10-24T10:15:30.123456：前端取前 7 個字（2026-10）當月份
				.andExpect(jsonPath("$[0].createdAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")))
				.andExpect(jsonPath("$[0].createdAt").value(startsWith(LocalDate.now().toString())));
	}
```

**白話解釋**
- `favorites.created_at` 這個欄位從步驟 2 就有了（加入收藏時自動填入），只是之前沒有回傳給前端。這次只是**多一個欄位**，資料表不用改。
- `LocalDateTime` 經過 Jackson 轉成 JSON 時，會變成 ISO 格式字串 `"2026-10-24T10:15:30.123456"`。前端只要取前 7 個字 `2026-10` 就知道是哪個月。
- **統計為什麼在前端算、不另外寫 API？** 統計用的資料就是收藏清單本身，收藏頁本來就已經載入了。一個人的收藏頂多幾百本，在瀏覽器裡算完全沒問題；也不用為了統計多寫一支 API 和一堆測試。
- 測試用 `matchesPattern` 檢查格式（`年-月-日T時:分:秒`），用 `startsWith(今天)` 檢查日期是今天。

### 16-3 統計計算：favoriteStats.js

**`frontend/src/favoriteStats.js`**

```js
// 收藏統計的計算（BDD v1.5.0 需求 11、DESIGN.md 4.14～4.16）。
// 這裡都是「純函式」：給收藏清單，回傳算好的數字，不碰畫面也不呼叫 API，方便閱讀與檢查。
//
// 每筆收藏長這樣（GET /api/favorites）：
//   { id, isbn, title, author, publishDate, category: '散文', createdAt: '2026-10-24T10:15:30.123456' }

const UNCATEGORIZED = '未分類'

/** 把日期轉成「年-月」字串，例如 2026-10（月份補 0，和 createdAt 的前 7 個字同格式） */
function monthKey(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  return `${date.getFullYear()}-${month}`
}

/**
 * 每個種類的顏色（DESIGN.md 第 2 節圖表色票）。
 * 種類清單第 0 個是「未分類」，所以「小說」是第 1 個 → --chart-1，依此類推。
 * 萬一出現清單以外的種類（理論上不會），用「其他」的顏色。
 */
export function categoryColor(name, categories) {
  if (name === UNCATEGORIZED) {
    return 'var(--chart-uncategorized)'
  }
  const index = categories.indexOf(name)
  return index > 0 ? `var(--chart-${index})` : 'var(--chart-10)'
}

/**
 * 同數時的排序：依種類清單順序，但「未分類」排最後（BDD v1.5.0 範例：散文 1 本排在未分類 1 本前面）。
 * 清單以外的種類（理論上不會）排在未分類前面。
 */
function orderOf(name, categories) {
  if (name === UNCATEGORIZED) {
    return categories.length + 1
  }
  const index = categories.indexOf(name)
  return index === -1 ? categories.length : index
}

/**
 * 種類比例（圓餅圖與圖例）：依本數由多到少，同數時依種類清單順序（未分類最後）。
 * 回傳 [{ name: '心理勵志', count: 2, percent: 50, color: 'var(--chart-5)' }, ...]
 */
export function categoryBreakdown(favorites, categories) {
  const counts = {}
  for (const item of favorites) {
    counts[item.category] = (counts[item.category] || 0) + 1
  }

  const total = favorites.length
  return Object.keys(counts)
    .map((name) => ({
      name,
      count: counts[name],
      percent: Math.round((counts[name] / total) * 100), // 四捨五入到整數
      color: categoryColor(name, categories),
    }))
    .sort((a, b) => b.count - a.count || orderOf(a.name, categories) - orderOf(b.name, categories))
}

/**
 * 總覽數字卡：收藏總數、本月新增、最多的種類。
 * today 可以傳入日期（方便說明與測試）；沒傳就用今天。
 */
export function summary(favorites, categories, today = new Date()) {
  const thisMonth = monthKey(today)
  const breakdown = categoryBreakdown(favorites, categories)
  return {
    total: favorites.length,
    addedThisMonth: favorites.filter((item) => item.createdAt.slice(0, 7) === thisMonth).length,
    // breakdown 已經依本數排好，第一個就是最多的種類（同數時是清單中較前面的）
    topCategory: breakdown.length > 0 ? breakdown[0].name : '—',
  }
}

/**
 * 最近 12 個月（含本月）每個月新增的收藏本數，由舊到新。
 * 回傳 [{ key: '2025-11', year: 2025, month: 11, count: 0 }, ..., { key: '2026-10', year: 2026, month: 10, count: 3 }]
 */
export function monthlyCounts(favorites, today = new Date()) {
  const months = []
  for (let i = 11; i >= 0; i--) {
    // new Date(年, 月 - i, 1)：月份小於 0 時 JavaScript 會自動往前一年，例如 10 月往前 11 個月是去年 11 月
    const date = new Date(today.getFullYear(), today.getMonth() - i, 1)
    months.push({ key: monthKey(date), year: date.getFullYear(), month: date.getMonth() + 1, count: 0 })
  }

  for (const item of favorites) {
    const month = months.find((m) => m.key === item.createdAt.slice(0, 7))
    if (month) {
      month.count++ // 12 個月以前的收藏找不到對應月份，就不算進來
    }
  }
  return months
}
```

**白話解釋**
- 4 個函式都是**純函式**：給收藏清單，回傳算好的結果。畫面元件只負責「畫」，計算全在這裡，要檢查數字對不對只看這一個檔案。
- `summary` 和 `monthlyCounts` 的最後一個參數 `today = new Date()`：平常不傳就用今天；說明或檢查時可以傳入 `new Date(2026, 9, 23)`，重現 BDD 範例的「今天是 2026-10-23」。（JavaScript 的月份從 0 開始，所以 10 月寫 `9`。）
- `monthlyCounts` 的 `new Date(年, 月 - i, 1)`：月份變成負數時，JavaScript 會**自動往前一年**。例如今天 2026 年 10 月，往前 11 個月 → 2025 年 11 月。不用自己處理跨年。
- `categoryBreakdown` 的 `sort`：`b.count - a.count` 讓本數多的排前面；本數相同（結果是 0）時，`||` 會改用 `orderOf` 比較種類清單順序。
- 比例用 `Math.round` 四捨五入到整數，所以 3 本各 1 本時會顯示 33%、33%、33%（加起來 99%），這是正常的。

### 16-4 圖表色票：base.css

**`frontend/src/styles/base.css`**（在 `:root` 裡、`--color-input-bg` 下方新增）
```css
  /* ===== 圖表色票（DESIGN.md v1.4.0，統計檢視用）：依種類清單順序固定對應 ===== */
  --chart-1: #8E8475;             /* 棕灰：小說 */
  --chart-2: #A96B6B;             /* 紅土：散文 */
  --chart-3: #7A8B6F;             /* 苔綠：詩 */
  --chart-4: #C2A878;             /* 麥黃：人文歷史 */
  --chart-5: #6F7F8C;             /* 灰藍：心理勵志 */
  --chart-6: #B08E73;             /* 陶土：商業理財 */
  --chart-7: #9C8AA5;             /* 藤紫：科學 */
  --chart-8: #5F6B5A;             /* 深苔：電腦資訊 */
  --chart-9: #D3B9A3;             /* 米褐：藝術設計 */
  --chart-10: #4A4643;            /* 炭灰：其他 */
  --chart-uncategorized: #CFC8BE; /* 淺灰：未分類（固定） */
```
- 全部是低彩度的大地色，和侘寂風的米白、暖灰放在一起不會太跳。
- `favoriteStats.js` 的 `categoryColor` 回傳的是 `'var(--chart-5)'` 這樣的字串，直接放進 `style` 就會用到這裡的顏色。以後要換色只改這裡。

### 16-5 元件：切換、數字卡、圓餅圖、折線圖

**`frontend/src/components/ViewToggle.vue`**

```vue
<!--
  清單／統計切換（DESIGN.md 4.13）：兩個膠囊按鈕，樣式和種類按鈕列（4.11）相同。
  用法：<ViewToggle v-model="view" />
    v-model：'list'（清單）或 'stats'（統計）
-->
<script setup>
const view = defineModel({ type: String, default: 'list' })

const options = [
  { value: 'list', label: '清單' },
  { value: 'stats', label: '統計' },
]
</script>

<template>
  <div class="toggle" role="group" aria-label="切換檢視方式">
    <button
      v-for="option in options"
      :key="option.value"
      type="button"
      :class="['chip', { 'is-selected': view === option.value }]"
      :aria-pressed="view === option.value"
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
```

**`frontend/src/components/StatTiles.vue`**

```vue
<!--
  總覽數字卡（DESIGN.md 4.14）：收藏總數、本月新增、最多的種類，3 張一列（手機 1 欄）。
  用法：<StatTiles :total="4" :added-this-month="3" top-category="心理勵志" />
-->
<script setup>
defineProps({
  total: { type: Number, required: true },
  addedThisMonth: { type: Number, required: true },
  topCategory: { type: String, required: true },
})
</script>

<template>
  <!-- dl：「標題／數值」成對的清單，螢幕報讀軟體會唸成「收藏總數，4 本」 -->
  <dl class="tiles">
    <div class="tile">
      <dt class="tile__label">收藏總數</dt>
      <dd class="tile__value">{{ total }} 本</dd>
    </div>
    <div class="tile">
      <dt class="tile__label">本月新增</dt>
      <dd class="tile__value">{{ addedThisMonth }} 本</dd>
    </div>
    <div class="tile">
      <dt class="tile__label">最多的種類</dt>
      <dd class="tile__value">{{ topCategory }}</dd>
    </div>
  </dl>
</template>

<style scoped>
.tiles {
  display: grid;
  grid-template-columns: repeat(3, 1fr); /* 3 張一樣寬 */
  gap: 24px;
  margin: 0;
}

/* 4.3 卡片的縮小版：內距 24px */
.tile {
  padding: 24px;
  background: var(--color-surface);
  border: var(--line) solid var(--color-border);
  border-radius: var(--radius-card);
}

.tile__label {
  margin-bottom: 8px;
  color: var(--color-text-muted);
  font-size: 0.9em;
}

.tile__value {
  margin: 0;
  font-size: 1.6em;
  font-weight: 700;
  overflow-wrap: anywhere;
}

@media (max-width: 767px) {
  .tiles {
    grid-template-columns: 1fr; /* 手機：上下排成 1 欄 */
    gap: 16px;
  }
}
</style>
```

**`frontend/src/components/CategoryPieChart.vue`**

```vue
<!--
  種類比例圓餅圖（DESIGN.md 4.15）：中間挖空的甜甜圈＋右側圖例（手機改成上下排列）。
  用法：<CategoryPieChart :total="4" :items="[{ name: '心理勵志', count: 2, percent: 50, color: 'var(--chart-5)' }]" />
    items：favoriteStats.js 的 categoryBreakdown() 算好的結果（已排序）
-->
<script setup>
import { computed } from 'vue'

const props = defineProps({
  total: { type: Number, required: true },
  items: { type: Array, required: true },
})

/**
 * conic-gradient：從 12 點鐘方向順時針，一段一段塗上顏色。
 * 例如 [心理勵志 50%、散文 25%、未分類 25%] 會變成
 *   conic-gradient(灰藍 0% 50%, 紅土 50% 75%, 淺灰 75% 100%)
 * 這裡用「本數 ÷ 總數」的精確比例，不用四捨五入後的 percent，才不會加起來不是 100%。
 */
const background = computed(() => {
  let start = 0
  const parts = props.items.map((item) => {
    const end = start + (item.count / props.total) * 100
    const part = `${item.color} ${start}% ${end}%`
    start = end
    return part
  })
  return `conic-gradient(${parts.join(', ')})`
})
</script>

<template>
  <div class="pie">
    <!-- 圖形本身對螢幕報讀軟體隱藏，資料由右側圖例文字提供 -->
    <div class="pie__donut" :style="{ background }" aria-hidden="true">
      <div class="pie__hole">{{ total }} 本</div>
    </div>

    <ul class="legend">
      <li v-for="item in items" :key="item.name" class="legend__row">
        <span class="legend__swatch" :style="{ background: item.color }" aria-hidden="true"></span>
        <span class="legend__name">{{ item.name }}</span>
        <span class="legend__count">{{ item.count }} 本</span>
        <span class="legend__percent">{{ item.percent }}%</span>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.pie {
  display: flex;
  align-items: center;
  gap: 48px;
}

/* 甜甜圈：直徑 200px 的圓 */
.pie__donut {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 200px;
  height: 200px;
  border-radius: 50%;
}

/* 中間挖空約 60%：用卡片底色的圓蓋在上面 */
.pie__hole {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60%;
  height: 60%;
  border-radius: 50%;
  background: var(--color-surface);
  font-weight: 700;
}

/* 圖例：■ 種類　本數　比例，對齊成三欄 */
.legend {
  display: grid;
  grid-template-columns: auto auto auto auto;
  gap: 12px 16px;
  align-items: center;
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 讓每個 li 的 4 個 span 直接參與外層的格線，欄位才會上下對齊 */
.legend__row {
  display: contents;
}

.legend__swatch {
  width: 14px;
  height: 14px;
  border-radius: 3px;
}

.legend__count,
.legend__percent {
  color: var(--color-text-muted);
  text-align: right;
}

@media (max-width: 767px) {
  .pie {
    flex-direction: column; /* 甜甜圈在上置中、圖例在下 */
    gap: 24px;
  }

  .pie__donut {
    width: 160px;
    height: 160px;
  }
}
</style>
```

**`frontend/src/components/MonthlyLineChart.vue`**

```vue
<!--
  每月收藏趨勢折線圖（DESIGN.md 4.16）：手寫 SVG，不用另外安裝圖表套件。
  用法：<MonthlyLineChart :months="[{ key: '2025-11', year: 2025, month: 11, count: 0 }, ...]" />
    months：favoriteStats.js 的 monthlyCounts() 算好的 12 個月（由舊到新）

  寬度：先量出外框實際有幾 px，再讓 SVG 的座標寬度等於它（1 個座標單位 = 1px），
  這樣不管卡片多寬，文字大小都固定，不會被放大或縮小。
-->
<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  months: { type: Array, required: true },
})

const HEIGHT = 240 // 整張圖的高度（px）
const PAD = { top: 32, right: 20, bottom: 56, left: 36 } // 四周留給數字與月份的空間
const NARROW = 480 // 圖寬小於這個值（手機）時，只標單數月份，避免文字重疊

const wrapper = ref(null)
const width = ref(600) // 量到實際寬度之前先用 600
let observer = null

onMounted(() => {
  // ResizeObserver：外框寬度一改變（例如轉動手機、縮放視窗）就重新量
  observer = new ResizeObserver((entries) => {
    width.value = Math.max(Math.round(entries[0].contentRect.width), 240)
  })
  observer.observe(wrapper.value)
})

onBeforeUnmount(() => {
  observer.disconnect() // 離開頁面時停止量測
})

/** 縱軸最大值：最多那個月的本數，至少為 1（全部都是 0 時線才不會擠在一起） */
const maxCount = computed(() => Math.max(1, ...props.months.map((m) => m.count)))

/** 每個月份點的座標，以及要不要標月份、年份 */
const points = computed(() => {
  const plotWidth = width.value - PAD.left - PAD.right
  const plotHeight = HEIGHT - PAD.top - PAD.bottom
  const step = plotWidth / (props.months.length - 1)
  const narrow = width.value < NARROW

  return props.months.map((m, index) => ({
    ...m,
    x: PAD.left + step * index,
    y: PAD.top + plotHeight * (1 - m.count / maxCount.value), // 本數越多越上面
    showMonth: !narrow || m.month % 2 === 1,
    showYear: index === 0 || m.month === 1, // 第一個月份與每年 1 月加註年份
  }))
})

/** 折線：把 12 個點用「x,y x,y ...」串起來給 <polyline> */
const linePoints = computed(() => points.value.map((p) => `${p.x},${p.y}`).join(' '))

/** 背景橫線（虛線）：0、中間、最大值；最大值是 1 時只畫 0 和 1 */
const gridLines = computed(() => {
  const plotHeight = HEIGHT - PAD.top - PAD.bottom
  const values = maxCount.value >= 2 ? [0, maxCount.value / 2, maxCount.value] : [0, maxCount.value]
  return values.map((value) => ({
    // 中間那條不是整數時（例如最大值 3 → 1.5），不標數字
    label: Number.isInteger(value) ? value : '',
    y: PAD.top + plotHeight * (1 - value / maxCount.value),
  }))
})
</script>

<template>
  <div ref="wrapper" class="chart">
    <svg
      :viewBox="`0 0 ${width} ${HEIGHT}`"
      :width="width"
      :height="HEIGHT"
      role="img"
      aria-label="最近 12 個月的收藏趨勢"
    >
      <!-- 背景橫線與左側刻度 -->
      <g v-for="line in gridLines" :key="line.y">
        <line class="grid" :x1="PAD.left" :x2="width - PAD.right" :y1="line.y" :y2="line.y" />
        <text class="axis" :x="PAD.left - 10" :y="line.y + 4" text-anchor="end">{{ line.label }}</text>
      </g>

      <!-- 折線 -->
      <polyline class="line" :points="linePoints" />

      <g v-for="point in points" :key="point.key">
        <!-- 資料點 -->
        <circle class="dot" :cx="point.x" :cy="point.y" r="4" />
        <!-- 數值不是 0 才在點的上方標數字 -->
        <text v-if="point.count > 0" class="value" :x="point.x" :y="point.y - 12" text-anchor="middle">
          {{ point.count }}
        </text>
        <!-- 橫軸：月份；年份在月份下方 -->
        <text v-if="point.showMonth" class="axis" :x="point.x" :y="HEIGHT - PAD.bottom + 24" text-anchor="middle">
          {{ point.month }}月
        </text>
        <text v-if="point.showYear" class="axis" :x="point.x" :y="HEIGHT - PAD.bottom + 44" text-anchor="middle">
          {{ point.year }}
        </text>
      </g>
    </svg>
  </div>
</template>

<style scoped>
.chart {
  width: 100%;
}

svg {
  display: block;
  max-width: 100%;
}

.grid {
  stroke: var(--color-border);
  stroke-width: 1;
  stroke-dasharray: 4 4; /* 虛線 */
}

.line {
  fill: none;
  stroke: var(--color-text);
  stroke-width: var(--line);
}

.dot {
  fill: var(--color-text);
}

.value {
  fill: var(--color-text);
  font-size: 14px;
  font-weight: 700;
}

.axis {
  fill: var(--color-text-muted);
  font-size: 13px;
}
</style>
```

**白話解釋**
- **ViewToggle**：和步驟 15 的 `CategoryChips` 同樣是膠囊按鈕、同樣用 `defineModel()` 支援 `v-model`，只是固定兩個選項。
- **StatTiles**：用 `<dl>`（定義清單）＋ `<dt>`（標題）＋ `<dd>`（數值）。外觀和一般 `div` 一樣，但螢幕報讀軟體會唸成「收藏總數，4 本」。`grid-template-columns: repeat(3, 1fr)` 是「3 欄一樣寬」，手機改成 `1fr`（1 欄）。
- **CategoryPieChart**：
  - `background` 這個 `computed` 一段一段組出 `conic-gradient(...)`，每一段的終點 = 起點＋這個種類佔的百分比。用**精確比例**（`count / total`）而不是四捨五入後的 `percent`，圓才會剛好塗滿 100%。
  - 中間的洞是一個用卡片底色（`--color-surface`）塗滿的小圓，寬高 60%，蓋在甜甜圈正中央。
  - 圖例用 `display: grid` 排成 4 欄，每個 `<li>` 設 `display: contents`（「我自己不佔位置，讓我的子元素直接參與外層格線」），種類名稱、本數、比例才會上下對齊。
- **MonthlyLineChart**：
  - **為什麼要量寬度？** SVG 設 `width: 100%` 會整張等比例縮放：卡片寬 1100px 時文字被放大 2 倍，手機上又被縮成很小。所以先用 `ResizeObserver` 量出外框實際幾 px，再讓 `viewBox` 的寬度等於它（1 個單位 = 1px），文字永遠是 13～14px。
  - 座標怎麼算：x 是「左邊留白＋第幾個月 × 每格寬度」；y 是「上方留白＋圖高 × (1 − 本數 ÷ 最大值)」。本數越多 `1 − …` 越小，點就越**上面**（SVG 的 y 軸是往下增加的）。
  - 縱軸最大值至少為 1：如果全部都是 0，`0 ÷ 0` 會算不出來，線也會擠在一起。
  - 圖寬小於 480px（手機）時，`showMonth` 只留單數月份，避免 12 個月份文字重疊（DESIGN 3.1）。
  - `onBeforeUnmount` 裡呼叫 `observer.disconnect()`：離開頁面時停止量測，養成「有開就要關」的習慣。

### 16-6 收藏頁：FavoritesView.vue（修改後全文）

**`frontend/src/views/FavoritesView.vue`**

```vue
<!--
  收藏頁 /favorites（DESIGN.md 5.3）：需要登入（路由守衛把關）。
  (a) 已登入：收藏清單，每本書旁邊有「刪除」；沒有收藏時顯示空狀態框。
      v1.4.0：搜尋框、種類按鈕列、卡片內的種類下拉選單（BDD 需求 9、10）。
  (c) v1.5.0 統計檢視 /favorites?view=stats：總覽數字、種類比例圓餅圖、每月收藏趨勢折線圖（BDD 需求 11）。
  (b) 未登入提示畫面：只在「停留在本頁時 Session 失效（API 回 401）」時顯示（備用）。
-->
<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseCard from '@/components/BaseCard.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseSelect from '@/components/BaseSelect.vue'
import BookCover from '@/components/BookCover.vue'
import BaseButton from '@/components/BaseButton.vue'
import CategoryChips from '@/components/CategoryChips.vue'
import ViewToggle from '@/components/ViewToggle.vue'
import StatTiles from '@/components/StatTiles.vue'
import CategoryPieChart from '@/components/CategoryPieChart.vue'
import MonthlyLineChart from '@/components/MonthlyLineChart.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'
import { summary, categoryBreakdown, monthlyCounts } from '@/favoriteStats'

const route = useRoute() // 目前的網址資訊（例如 ?view=stats）
const router = useRouter()

const favorites = ref([]) // 收藏清單
const categories = ref([]) // 種類清單（從後端 GET /api/categories 取得）
const loading = ref(true) // 第一次載入中
const sessionExpired = ref(false) // Session 失效 → 顯示未登入提示畫面
const errorMessage = ref('') // 其他錯誤（例如連不上後端）
const deletingId = ref(null) // 正在刪除哪一筆（按鈕暫時停用）
const savingCategoryId = ref(null) // 正在儲存哪一筆的種類（下拉選單暫時停用）

// ===== 篩選條件（BDD v1.4.0 需求 9、10） =====
const keyword = ref('') // 搜尋框的內容
const selectedCategory = ref('') // 選中的種類；'' 代表「全部」

// ===== 清單／統計切換（BDD v1.5.0 需求 11、DESIGN.md 4.13） =====
// 狀態記在網址：/favorites 是清單、/favorites?view=stats 是統計，所以重新整理後還會停在原本的檢視。
// computed 的 get / set：讀取時看網址，ViewToggle 改值時就換網址。
const view = computed({
  get: () => (route.query.view === 'stats' ? 'stats' : 'list'),
  set: (value) => router.push({ query: value === 'stats' ? { view: 'stats' } : {} }),
})

// 統計用的數字：一律以「全部收藏」計算（不受搜尋與種類篩選影響）
const stats = computed(() => summary(favorites.value, categories.value))
const breakdown = computed(() => categoryBreakdown(favorites.value, categories.value))
const months = computed(() => monthlyCounts(favorites.value))

// onMounted：頁面顯示出來之後執行一次；收藏與種類清單同時載入
onMounted(() => {
  loadFavorites()
  loadCategories()
})

async function loadFavorites() {
  loading.value = true
  const result = await api.get('/api/favorites')
  loading.value = false

  if (result.ok) {
    favorites.value = result.data
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    errorMessage.value = result.data.message
  }
}

async function loadCategories() {
  const result = await api.get('/api/categories')
  if (result.ok) {
    categories.value = result.data
  }
  // 失敗時清單維持空的：下拉選單仍會顯示每本書目前的種類，只是暫時不能改成別的
}

// ===== computed：由其他資料「算出來」的值，來源一變就自動重算 =====

/** 種類按鈕：只列出有書的種類，依後端種類清單的順序排列 */
const chips = computed(() => {
  const counts = {}
  for (const item of favorites.value) {
    counts[item.category] = (counts[item.category] || 0) + 1
  }
  // 依種類清單排序；萬一有清單以外的種類（理論上不會），排在最後
  const ordered = [...categories.value, ...Object.keys(counts).filter((c) => !categories.value.includes(c))]
  return ordered.filter((name) => counts[name] > 0).map((name) => ({ name, count: counts[name] }))
})

/** 套用種類與搜尋後，要顯示的收藏 */
const visibleFavorites = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  return favorites.value.filter((item) => {
    // 條件 1：種類（「全部」就不過濾）
    if (selectedCategory.value !== '' && item.category !== selectedCategory.value) {
      return false
    }
    // 條件 2：關鍵字（書名、作者、ISBN 任一包含就算符合，不分大小寫）
    if (word === '') {
      return true
    }
    const text = `${item.title} ${item.author || ''} ${item.isbn}`.toLowerCase()
    return text.includes(word)
  })
})

/** 是否正在篩選（有選種類或有輸入關鍵字）：決定要不要顯示「顯示 X 本」 */
const isFiltering = computed(() => selectedCategory.value !== '' || keyword.value.trim() !== '')

// 選中的種類變成 0 本時（改了種類或刪除之後），自動切回「全部」（DESIGN.md 4.11）
watch(chips, (list) => {
  if (selectedCategory.value !== '' && !list.some((chip) => chip.name === selectedCategory.value)) {
    selectedCategory.value = ''
  }
})

/** 在下拉選單選了新的種類：立刻存檔 */
async function changeCategory(item, newCategory) {
  if (newCategory === item.category) {
    return
  }

  savingCategoryId.value = item.id
  const result = await api.put(`/api/favorites/${item.id}/category`, { category: newCategory })
  savingCategoryId.value = null

  if (result.ok) {
    item.category = newCategory // 存檔成功才更新畫面；種類按鈕的本數會自動重算
    showToast(result.data.message) // 已更新書籍種類
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 失敗時 item.category 沒變，下拉選單會自動回到原本的種類
    showToast(result.data.message, 'error')
  }
}

/** 按下某本書的「刪除」 */
async function removeFavorite(item) {
  // 瀏覽器內建的確認視窗：按「取消」就什麼都不做（DESIGN.md 4.9）
  if (!window.confirm(MESSAGES.DELETE_CONFIRM)) {
    return
  }

  deletingId.value = item.id
  const result = await api.delete(`/api/favorites/${item.id}`)
  deletingId.value = null

  if (result.ok) {
    showToast(result.data.message) // 已移除收藏
    // 從畫面上的清單拿掉這一筆（「共 N 本」與種類按鈕的本數會自動跟著更新）
    favorites.value = favorites.value.filter((f) => f.id !== item.id)
  } else if (result.status === 401) {
    handleSessionExpired()
  } else {
    // 例如另一個分頁已經刪掉了（404 找不到此收藏）：提示後重新載入清單
    showToast(result.data.message, 'error')
    loadFavorites()
  }
}

function handleSessionExpired() {
  setLoggedOut() // 導覽列變回「登入 / 註冊」
  favorites.value = [] // 不再顯示任何收藏內容
  sessionExpired.value = true
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="我的收藏 — 書籍清單" />

    <!-- (b) 未登入提示畫面（Session 失效時的備用） -->
    <template v-if="sessionExpired">
      <ErrorBox center class="guest">
        <p class="guest__title">您目前為未登入狀態</p>
        <p class="guest__text">請先登入或註冊會員後，即可檢視與管理您的個人藏書</p>
      </ErrorBox>
      <div class="guest__action">
        <BaseButton class="guest__button" @click="router.push('/login')">前往登入 / 註冊</BaseButton>
      </div>
    </template>

    <!-- 其他錯誤 -->
    <ErrorBox v-else-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- (a) 已登入：清單（載入中先不顯示，避免閃一下「目前還沒有收藏」） -->
    <template v-else-if="!loading">
      <!-- 副標＋清單／統計切換（有收藏才顯示切換；手機版切換在副標下方） -->
      <div class="header">
        <h2 class="summary">會員「{{ auth.user?.nickname }}」的私人藏書 (共 {{ favorites.length }} 本)</h2>
        <ViewToggle v-if="favorites.length > 0" v-model="view" />
      </div>

      <EmptyBox v-if="favorites.length === 0">目前還沒有收藏的書籍</EmptyBox>

      <!-- (c) 統計檢視（DESIGN.md 5.3-c）：總覽數字 → 種類比例 → 每月收藏趨勢 -->
      <div v-else-if="view === 'stats'" class="stats">
        <StatTiles :total="stats.total" :added-this-month="stats.addedThisMonth" :top-category="stats.topCategory" />

        <BaseCard class="stats__card">
          <h3 class="stats__title">種類比例</h3>
          <CategoryPieChart :total="favorites.length" :items="breakdown" />
        </BaseCard>

        <BaseCard class="stats__card">
          <h3 class="stats__title">每月收藏趨勢（最近 12 個月）</h3>
          <MonthlyLineChart :months="months" />
        </BaseCard>
      </div>

      <template v-else>
        <!-- 搜尋框＋種類按鈕列（DESIGN.md 5.3-a） -->
        <div class="filters">
          <BaseInput
            v-model="keyword"
            class="filters__search"
            label="搜尋收藏"
            placeholder="輸入書名、作者或 ISBN..."
            type="search"
          />
          <CategoryChips v-model="selectedCategory" :total="favorites.length" :chips="chips" />
          <p v-if="isFiltering" class="filters__count">顯示 {{ visibleFavorites.length }} 本</p>
        </div>

        <EmptyBox v-if="visibleFavorites.length === 0">{{ MESSAGES.FAVORITES_NO_MATCH }}</EmptyBox>

        <ul v-else class="list">
          <!-- v-for：清單有幾筆就畫幾張卡片；:key 讓 Vue 分辨每一筆 -->
          <li v-for="item in visibleFavorites" :key="item.id">
            <BaseCard class="item">
              <!-- 左邊：封面縮圖＋書名與資訊（手機版這兩個仍在同一列） -->
              <div class="item__main">
                <BookCover :isbn="item.isbn" :title="item.title" size="sm" lazy />
                <div class="item__info">
                  <h3 class="item__title">{{ item.title }}</h3>
                  <p class="item__meta">作者：{{ item.author || '—' }} | ISBN: {{ item.isbn }}</p>
                  <!-- 種類下拉選單：選完立即存檔（DESIGN.md 4.12） -->
                  <BaseSelect
                    class="item__category"
                    label="種類："
                    :model-value="item.category"
                    :options="categories"
                    :disabled="savingCategoryId === item.id"
                    @update:model-value="(value) => changeCategory(item, value)"
                  />
                </div>
              </div>
              <BaseButton
                variant="danger"
                class="item__delete"
                :disabled="deletingId === item.id"
                @click="removeFavorite(item)"
              >
                刪除
              </BaseButton>
            </BaseCard>
          </li>
        </ul>
      </template>
    </template>
  </div>
</template>

<style scoped>
/* 副標在左、清單／統計切換在右 */
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

/* 左對齊粗體副標：會員「Cooqle」的私人藏書 (共 2 本) */
.summary {
  margin: 0;
  padding-left: 16px;
  font-size: 1.1em;
  font-weight: 700;
}

/* ===== 統計檢視 ===== */
.stats {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.stats__title {
  margin: 0 0 24px;
  font-size: 1.1em;
  font-weight: 700;
}

/* ===== 搜尋框＋種類按鈕列 ===== */
.filters {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 32px;
}

.filters__search {
  width: 50%; /* 桌機約 50%（DESIGN.md 3.1） */
}

.filters__count {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.95em;
}

/* ===== 收藏清單 ===== */
.list {
  display: flex;
  flex-direction: column;
  gap: 24px; /* 卡片間距約 24px */
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 左：書名與資訊；右：「刪除」垂直置中 */
.item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding-top: 40px;
  padding-bottom: 40px;
}

/* 封面縮圖（64×96）與書名資訊排成一列 */
.item__main {
  display: flex;
  align-items: center;
  gap: 24px;
  min-width: 0;
}

.item__info {
  min-width: 0; /* 讓長書名可以換行，不會把按鈕擠出去 */
}

.item__title {
  margin: 0 0 16px;
  font-size: 1.1em;
  font-weight: 700;
}

.item__meta {
  margin: 0;
  color: var(--color-text-muted);
}

/* 種類下拉選單：在作者行下方 */
.item__category {
  margin-top: 12px;
}

.item__delete {
  flex-shrink: 0;
  width: 220px;
}

/* ===== 未登入提示畫面 ===== */
.guest {
  margin-top: 48px;
}

.guest__title {
  margin: 0 0 8px;
  font-size: 1.15em;
}

.guest__text {
  margin: 0;
  font-weight: 400;
}

.guest__action {
  display: flex;
  justify-content: center;
  margin-top: 56px;
}

.guest__button {
  width: 340px;
  max-width: 100%;
}

/* 平板：按鈕窄一點；搜尋框約 70% */
@media (max-width: 1023px) {
  .filters__search {
    width: 70%;
  }

  .item {
    padding-top: 32px;
    padding-bottom: 32px;
  }

  .item__delete {
    width: 160px;
  }
}

/* 手機：書名與資訊在上，「刪除」在下並滿寬；搜尋框滿寬 */
@media (max-width: 767px) {
  .header {
    flex-direction: column; /* 切換按鈕移到副標下方、靠左 */
    align-items: flex-start;
  }

  .summary {
    padding-left: 0;
  }

  .stats {
    gap: 16px;
  }

  .filters {
    gap: 16px;
    margin-bottom: 24px;
  }

  .filters__search {
    width: 100%;
  }

  .item {
    flex-direction: column;
    align-items: stretch;
    gap: 20px;
    padding-top: 24px;
    padding-bottom: 24px;
  }

  .item__main {
    gap: 16px;
  }

  .item__info {
    flex: 1; /* 讓手機版的下拉選單可以撐滿資訊欄 */
  }

  .item__delete {
    width: 100%;
  }

  .guest {
    margin-top: 24px;
  }

  .guest__action {
    margin-top: 32px;
  }
}
</style>
```

**白話解釋**
- **`view` 是「可以寫入的 computed」**：
  - `get`：讀網址，`?view=stats` 就是 `'stats'`，其他都是 `'list'`。
  - `set`：`ViewToggle` 改值時，用 `router.push` 換網址。
  - 所以「目前是哪個檢視」**只存在網址裡**：重新整理、把網址傳給別人、按瀏覽器的「上一頁」，都會停在對的檢視。
- 統計用的 `stats`、`breakdown`、`months` 都用 `favorites.value`（全部收藏），**不受搜尋框和種類按鈕影響**（DESIGN 5.3-c）。統計檢視也不顯示搜尋框與種類按鈕。
- 切換按鈕只在有收藏時顯示；沒有收藏時不管哪個檢視都顯示「目前還沒有收藏的書籍」。
- 模板的判斷順序：`favorites.length === 0`（空狀態）→ `view === 'stats'`（統計）→ 其他（清單）。`v-if` / `v-else-if` / `v-else` 一次只會顯示其中一個。

### 對應的 Scenario（BDD v1.5.0）

| BDD Scenario | 後端測試 | 瀏覽器實測 |
|---|---|---|
| 切換到統計檢視 | 純前端 | ✅（網址、重新整理後保留、搜尋框與種類按鈕隱藏、切回清單） |
| 統計檢視的總覽數字 | 純前端 | ✅（4 本、本月 3 本、心理勵志） |
| 種類比例圓餅圖 | 純前端 | ✅（中央 4 本；心理勵志 2 本 50%、散文 1 本 25%、未分類 1 本 25%） |
| 每月收藏趨勢折線圖 | 純前端 | ✅（2025/11～2026/10；8 月 1、10 月 3，其餘 0） |
| 沒有收藏時的統計檢視 | 純前端 | ✅ |
| 收藏清單回傳收藏日期 | ✅ `listIncludesCreatedAt` | — |

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
```
```bash
./mvnw test
```
實測結果（2026-10-24）：共 **76** 個測試全部通過（`FavoriteApiTest` 20 → 21 個）。

**驗證 2：統計計算（BDD 範例資料，today = 2026-10-23）**
| 函式 | 結果 |
|---|---|
| `summary` | `{ total: 4, addedThisMonth: 3, topCategory: '心理勵志' }` |
| `categoryBreakdown` | 心理勵志 2 本 50% → 散文 1 本 25% → 未分類 1 本 25% |
| `monthlyCounts` | `2025-11:0 … 2026-07:0 2026-08:1 2026-09:0 2026-10:3` |
| `monthlyCounts`（today = 2026-01-31） | 2025-02 ～ 2026-01，跨年正確 |

**驗證 3：瀏覽器實測（2026-10-24）**
| 情境 | 結果 |
|---|---|
| 點「統計」 | 網址變成 `/favorites?view=stats`；「統計」按鈕 `aria-pressed="true"`；搜尋框與種類按鈕消失 |
| 你的真實收藏（3 本，本月加入） | 共 3 本、本月新增 3 本、最多的種類「詩」（三種各 1 本，取清單中最前面的）；圖例三種各 33% |
| BDD 範例資料（4 本） | 數字、圖例、折線圖都和 Scenario 一致（見上表） |
| 重新整理 | 仍在統計檢視 |
| 點「清單」 | 網址回到 `/favorites`，搜尋框與 3 本卡片重新出現 |
| 沒有收藏 | 「(共 0 本)」＋「目前還沒有收藏的書籍」，不顯示切換按鈕 |
| RWD | 1280：3 張數字卡一列、甜甜圈 200px 在左、每個月都有標籤；768：同桌機；375：切換按鈕在副標下方、數字卡 1 欄、甜甜圈 160px 在上、只標單數月份；320：沒有水平捲軸 |

> 實測方式：
> - 和步驟 15 一樣，在 **8081** 啟動新後端、**5174** 開前端，沒有動到你的 5173。
> - 「BDD 範例資料」和「沒有收藏」兩種情境**沒有改資料庫**：在瀏覽器裡暫時把 `/api/favorites` 的回應換成測試資料，重新整理就恢復。所以你的收藏完全沒被動到。

**驗證 4（可選）：讓折線圖有好幾個月的資料**

剛加入的收藏都是本月，折線圖只有最右邊一個點。想看到起伏，可以在 MySQL Workbench 把幾筆收藏的時間「往前改」（**只改時間，不影響其他功能**）：
```sql
UPDATE favorites
SET created_at = '2026-08-05 10:00:00'
WHERE isbn = '9789863980315'
  AND user_id = (SELECT id FROM users WHERE mobile = '0900123456');
```
- 把 `isbn` 換成你收藏的書、日期換成想要的月份，一筆一筆改。
- 改完回到收藏頁重新整理，就會看到 8 月出現一個點；「本月新增」也會少 1。
- Workbench 預設開啟「安全更新模式」，`WHERE` 沒有用到主鍵時可能會擋下來。遇到 `Error Code: 1175` 時，先執行 `SET SQL_SAFE_UPDATES = 0;` 再執行上面的 UPDATE。

**常見問題**
| 症狀 | 原因與處理 |
|---|---|
| 點「統計」後畫面空白，Console 出現 `Cannot read properties of undefined (reading 'slice')` | 後端還是舊程式，收藏清單沒有 `createdAt`。在 Eclipse 停止後重新 Run `LibraryApplication` |
| 折線圖只有最右邊一個點 | 正常：收藏都是這個月加入的。想看起伏請照「驗證 4」改時間 |
| 圖例比例加起來是 99% 或 101% | 正常：每一項分別四捨五入到整數 |
| 甜甜圈某個種類的顏色和預期不同 | 顏色依種類清單順序固定（DESIGN 第 2 節）；要換色改 `base.css` 的 `--chart-*` |

### 16-7 在本機合併進 main
和步驟 15-7 相同，把分支名稱換成 `feature/favorite-dashboard`：
```bash
git switch main
```
```bash
git pull --ff-only
```
```bash
git merge --no-ff feature/favorite-dashboard
```
```bash
git push origin main
```
```bash
git branch -d feature/favorite-dashboard
```
```bash
git push origin --delete feature/favorite-dashboard
```

---

## 步驟 17：出版社、頁數、備用封面與清除按鈕（BDD v1.6.0、DESIGN v1.5.0）

### 目標
首頁查詢結果更完整，查下一本也更順手：
1. **出版社、頁數**：結果卡片多兩行。以 Google Books 為準，Google 缺的欄位再向 Open Library 補。
2. **備用封面**：Open Library 沒有封面時，改用 Google Books 的封面（例如 `9781950539864`）。
3. **舊資料補一次**：加這些欄位之前就存在本機的書，查詢時向外部來源補一次出版社、頁數和封面。
4. **清除按鈕**：一鍵清空輸入框與結果，游標回到輸入框，直接貼上下一本。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/book-publisher-pages` | — |
| 2 | BDD.md v1.6.0、DESIGN.md v1.5.0、PROMPT.md v1.7.0 | `e76e6f6` |
| 3 | 後端：三個新欄位、補欄位、舊資料補一次、9 個測試 | `05ebb73` |
| 4 | 前端：出版社與頁數、備用封面、清除按鈕 | `3573a56` |
| 5 | 文件（本節與 MANUAL_TEST.md） | 本次 |
| 6 | 在本機把分支合併進 `main`（保留合併 commit）、push、刪除分支 | 合併 commit |

### 名詞先解釋
- **補欄位（fill missing）**：A 來源給的資料不完整時，只拿 B 來源的「缺的那幾格」填進去，其他格子不動。就像抄同學筆記時只抄自己漏掉的那幾題。
- **`NULL` 和空字串 `""` 的差別**：`NULL` 是「從來沒填過」，`""` 是「填過了，但真的沒有」。這一步就是靠這個差別，分辨一本書「還沒補過」還是「補過但兩邊都沒有」。
- **`defineExpose`**：Vue 元件預設把內部的東西藏起來，父元件拿不到。用 `defineExpose({ focus })` 把 `focus` 開放出去，父元件就能用 `ref` 呼叫它。
- **模板 ref**：在模板寫 `ref="isbnField"`，程式裡同名的 `const isbnField = ref(null)` 就會拿到那個元件（或 HTML 元素）。

### 建立或修改的檔案
```
documents/BDD.md、DESIGN.md、PROMPT.md                         修改
backend/src/main/java/com/wabisabi/library/
├── entity/Book.java                       修改：publisher、page_count、cover_url 三個欄位
├── client/GoogleBooksClient.java          修改：解析出版社、頁數、封面（改成 https）
├── client/OpenLibraryClient.java          修改：解析出版社、頁數
├── service/BookService.java               修改：Google 缺的欄位向 Open Library 補；舊資料補一次
├── config/DataSeeder.java                 修改：種子書籍標記成「補過了」
├── dto/BookResponse.java                  修改：回傳 publisher、pageCount、coverUrl
└── dto/FavoriteResponse.java              修改：同上（收藏頁的封面也用得到 coverUrl）
backend/src/test/java/com/wabisabi/library/
├── BookApiTest.java                       修改：新增 5 個測試
├── DataSeederTest.java                    修改：種子書籍的出版社是空字串
├── client/GoogleBooksClientTest.java      修改：新增 2 個測試
└── client/OpenLibraryClientTest.java      修改：新增 2 個測試
frontend/src/
├── components/BookCover.vue               修改：備用封面
├── components/BaseInput.vue               修改：開放 focus()
├── views/HomeView.vue                     修改：出版社、頁數、清除按鈕
└── views/FavoritesView.vue                修改：把 coverUrl 傳給 BookCover
```

### 17-1 規格：BDD v1.6.0、DESIGN v1.5.0
- BDD 需求 1 新增 9 個 Scenario（見下方對照表），並把「Google 查到就不再查 Open Library」改成「**Google 已提供出版社與頁數時**不再查」。
- **資料順序沒有改**：書的資料仍然以 Google 為準（Open Library 的中文書很少），封面仍然先用 Open Library。開發前實際查過兩個 API：

| 資訊 | Google Books | Open Library |
|---|---|---|
| 出版社 | `publisher` | `publishers[].name` |
| 頁數 | `pageCount`（沒有時常給 0） | `number_of_pages` |
| 封面 | `imageLinks.thumbnail`（`http://`） | 封面服務，用 ISBN 組網址 |

- 例子：`9781950539864` 的 Google 沒有出版社和頁數，但有封面；Open Library 有出版社（Dzanc Books），但沒有封面。兩邊互補，剛好說明為什麼要「補欄位」和「備用封面」。

### 17-2 後端：Book 新增三個欄位

**`backend/src/main/java/com/wabisabi/library/entity/Book.java`**（新增的欄位；getter／setter 照原本的寫法加上）

```java
	/** 出版社：多家出版社用「、」連接 */
	@Column(name = "publisher", length = 255)
	private String publisher;

	/** 頁數：來源沒有提供時是 null */
	@Column(name = "page_count")
	private Integer pageCount;

	/** Google Books 的封面網址；Open Library 沒有封面時，前端改用這張 */
	@Column(name = "cover_url", length = 500)
	private String coverUrl;
```

- `ddl-auto=update`：後端重新啟動時，JPA 會自動在 MySQL 的 `books` 表加上 `publisher`、`page_count`、`cover_url` 三欄，**不用手動改資料表**。舊資料這三欄都是 `NULL`。
- 頁數用 `Integer`（不是 `int`）：`int` 不能是 `null`，沒有頁數時會變成 0，畫面就會顯示「0 頁」。
- `BookResponse`、`FavoriteResponse` 各加上 `publisher`、`pageCount`、`coverUrl` 三個欄位與 getter／setter，建構子從 `Book` 複製過來。

### 17-3 後端：兩個 client 解析出版社與頁數

**`GoogleBooksClient.java`** 的 `toBook` 結尾（修改後）

```java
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
```

- 封面網址要改成 `https://`：網站用 https 時，瀏覽器會擋下 `http://` 的圖片（混合內容）。
- 頁數用 `asInt(0)`：欄位不存在時拿到 0，再統一把 0 當成 `null`。

**`OpenLibraryClient.java`** 的 `toBook` 結尾（修改後）

```java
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
```

### 17-4 後端：BookService（修改後全文）

**`backend/src/main/java/com/wabisabi/library/service/BookService.java`**

```java
package com.wabisabi.library.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.wabisabi.library.client.BookSourceUnavailableException;
import com.wabisabi.library.client.GoogleBooksClient;
import com.wabisabi.library.client.OpenLibraryClient;
import com.wabisabi.library.common.Messages;
import com.wabisabi.library.dto.BookResponse;
import com.wabisabi.library.entity.Book;
import com.wabisabi.library.exception.ApiException;
import com.wabisabi.library.repository.BookRepository;

/**
 * 書籍查詢的規則都在這裡。
 */
@Service
public class BookService {

	private final BookRepository bookRepository;
	private final GoogleBooksClient googleBooksClient;
	private final OpenLibraryClient openLibraryClient;

	public BookService(BookRepository bookRepository, GoogleBooksClient googleBooksClient,
			OpenLibraryClient openLibraryClient) {
		this.bookRepository = bookRepository;
		this.googleBooksClient = googleBooksClient;
		this.openLibraryClient = openLibraryClient;
	}

	/**
	 * 用 ISBN 查書。順序（BDD v1.2.0）：
	 * 1. 去除前後空白，檢查是不是空的、是不是 13 碼數字
	 * 2. 先查本機 books 表，有就直接回傳
	 *    （舊資料從沒補過出版社、頁數、封面時，先向外部來源補一次，見 fillDetailsOfLocalBook）
	 * 3. 本機沒有 → 問 Google Books；查到就存回本機再回傳
	 *    （Google 缺出版社或頁數時，先問 Open Library 補上缺的欄位再存）
	 * 4. Google 查無或無法使用 → 問 Open Library；查到就存回本機再回傳
	 * 5. 都沒查到：
	 *    - 兩個來源都明確回答「查無」→ 404 找不到此書籍
	 *    - 有任一來源無法使用 → 503 查詢失敗，請稍後再試（無法使用的那個來源可能有這本書）
	 */
	public BookResponse findByIsbn(String rawIsbn) {
		// 1. 格式檢查（正常情況前端已經擋掉空白，這裡是第二道防線）
		String isbn = normalizeIsbn(rawIsbn);

		// 2. 先查本機
		Optional<Book> localBook = bookRepository.findById(isbn);
		if (localBook.isPresent()) {
			Book book = localBook.get();
			if (book.getPublisher() == null) {
				fillDetailsOfLocalBook(book);
			}
			return new BookResponse(book);
		}

		// 記錄「有沒有哪個外部來源無法使用」，決定最後要回 404 還是 503
		boolean anySourceUnavailable = false;

		// 3. 問 Google Books
		try {
			Optional<Book> googleBook = googleBooksClient.findByIsbn(isbn);
			if (googleBook.isPresent()) {
				fillMissingFromOpenLibrary(googleBook.get());
				return saveAndRespond(googleBook.get());
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true; // 連不上沒關係，繼續問下一個來源
		}

		// 4. 問 Open Library
		try {
			Optional<Book> openLibraryBook = openLibraryClient.findByIsbn(isbn);
			if (openLibraryBook.isPresent()) {
				return saveAndRespond(openLibraryBook.get());
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true;
		}

		// 5. 都沒查到
		if (anySourceUnavailable) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Messages.BOOK_LOOKUP_FAILED);
		}
		throw new ApiException(HttpStatus.NOT_FOUND, Messages.BOOK_NOT_FOUND);
	}

	/**
	 * Google 查到的書缺出版社或頁數時，問 Open Library 補上（只補缺的欄位，其他欄位以 Google 為準）。
	 * Open Library 查無或無法使用都沒關係，就照 Google 的資料存。
	 */
	private void fillMissingFromOpenLibrary(Book book) {
		boolean missingPublisher = book.getPublisher() == null || book.getPublisher().isEmpty();
		boolean missingPageCount = book.getPageCount() == null;
		if (!missingPublisher && !missingPageCount) {
			return; // 都有了，不用多問一次
		}

		Optional<Book> openLibraryBook;
		try {
			openLibraryBook = openLibraryClient.findByIsbn(book.getIsbn());
		} catch (BookSourceUnavailableException e) {
			return;
		}
		if (openLibraryBook.isEmpty()) {
			return;
		}

		if (missingPublisher) {
			book.setPublisher(openLibraryBook.get().getPublisher());
		}
		if (missingPageCount) {
			book.setPageCount(openLibraryBook.get().getPageCount());
		}
	}

	/**
	 * 本機的舊資料（加入出版社、頁數、封面功能之前存的）這三個欄位都是 NULL，在這裡補一次。
	 * 只補這三個欄位，書名、作者、出版日期維持原樣（收藏過的書資料不會變成別的版本）。
	 *
	 * 怎麼分辨「補過了沒」：外部來源查到的書，出版社至少會是空字串 ""，只有舊資料才是 NULL。
	 * 補完後出版社一定不是 NULL，所以每本書只會補一次。
	 * 兩個來源都無法使用時不存檔，出版社維持 NULL，下次查詢再試。
	 */
	private void fillDetailsOfLocalBook(Book book) {
		boolean anySourceAnswered = false;

		// 1. 問 Google Books（順序與查新書相同：以 Google 為準）
		try {
			Optional<Book> googleBook = googleBooksClient.findByIsbn(book.getIsbn());
			anySourceAnswered = true;
			if (googleBook.isPresent()) {
				book.setPublisher(googleBook.get().getPublisher());
				book.setPageCount(googleBook.get().getPageCount());
				book.setCoverUrl(googleBook.get().getCoverUrl());
			}
		} catch (BookSourceUnavailableException e) {
			// 繼續問 Open Library
		}

		// 2. 出版社或頁數還缺 → 問 Open Library 補
		boolean missingPublisher = book.getPublisher() == null || book.getPublisher().isEmpty();
		if (missingPublisher || book.getPageCount() == null) {
			try {
				Optional<Book> openLibraryBook = openLibraryClient.findByIsbn(book.getIsbn());
				anySourceAnswered = true;
				if (openLibraryBook.isPresent()) {
					if (missingPublisher) {
						book.setPublisher(openLibraryBook.get().getPublisher());
					}
					if (book.getPageCount() == null) {
						book.setPageCount(openLibraryBook.get().getPageCount());
					}
				}
			} catch (BookSourceUnavailableException e) {
				// 沒關係，有拿到多少算多少
			}
		}

		if (!anySourceAnswered) {
			return; // 兩邊都連不上：不存檔，下次再補
		}
		if (book.getPublisher() == null) {
			book.setPublisher(""); // 兩邊都查無：標記成「補過了」，以後不再重複查
		}
		bookRepository.save(book);
	}

	/** 存回本機（下次就不用再問外部來源），再轉成回應 */
	private BookResponse saveAndRespond(Book book) {
		Book saved = bookRepository.save(book);
		return new BookResponse(saved);
	}

	/**
	 * ISBN 格式規則（查書與加入收藏共用）：去除前後空白後，必須是 13 碼數字。
	 *
	 * @return 去除空白後的 ISBN
	 * @throws ApiException 空白或格式錯誤時（400）
	 */
	public static String normalizeIsbn(String rawIsbn) {
		String isbn = (rawIsbn == null) ? "" : rawIsbn.trim();
		if (isbn.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_REQUIRED);
		}
		if (!isbn.matches("[0-9]{13}")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.ISBN_INVALID);
		}
		return isbn;
	}
}
```

白話解釋：
- **`fillMissingFromOpenLibrary`（查新書時）**：Google 查到書，但出版社是空的或頁數是 `null`，才多問一次 Open Library，**只補缺的那幾格**。Open Library 查無或連不上都沒關係，照 Google 的資料存。
- **`fillDetailsOfLocalBook`（查舊書時）**：本機已有這本書，但出版社是 `NULL`（代表是加欄位之前存的），就向外部來源補一次。
  - 只補出版社、頁數、封面。書名、作者、出版日期不動，所以收藏過的書不會突然變成別的版本。
  - 補完後出版社**一定不是 `NULL`**（兩邊都查無就存 `""`），下次查詢就不會再補，每本書只多花一次時間。
  - 兩邊都連不上（`anySourceAnswered` 還是 `false`）時**不存檔**，出版社維持 `NULL`，下次查詢再試，也不會跳錯誤。

### 17-5 後端：種子書籍不補資料

**`DataSeeder.java`**（修改的部分）

```java
	@Override
	public void run(String... args) {
		addBookIfMissing(seedBook("9789861343722", "侘寂：尋找日常中的不完美之美", "雷納·克魯克", "2020-05-01"));
		addBookIfMissing(seedBook("9789863980315", "提問的設計", "安齋勇樹", "2021-09-10"));
		addUserIfMissing("Cooqle", "0900123456");
	}

	/**
	 * 種子書籍是示範資料，不向外部來源補出版社、頁數、封面
	 * （例如 9789861343722 的檢查碼不正確，Google 會回傳另一本不相關的書）。
	 * 出版社設成空字串，BookService 就會當作「補過了」。
	 */
	private static Book seedBook(String isbn, String title, String author, String publishDate) {
		Book book = new Book(isbn, title, author, publishDate);
		book.setPublisher("");
		return book;
	}

	private void addBookIfMissing(Book book) {
		Book existing = bookRepository.findById(book.getIsbn()).orElse(null);
		if (existing != null) {
			// 加入出版社欄位之前就存在的種子書籍，出版社是 NULL：一樣標記成「補過了」
			if (existing.getPublisher() == null) {
				existing.setPublisher("");
				bookRepository.save(existing);
			}
			log.info("種子資料：書籍 {} 已存在，略過", book.getIsbn());
			return;
		}
		bookRepository.save(book);
		log.info("種子資料：新增書籍 {}（{}）", book.getIsbn(), book.getTitle());
	}
```

- 為什麼種子書籍不補？`9789861343722` 是示範資料，檢查碼不正確；拿去問 Google，會回傳另一本不相關的書（《Blind Spots》），補的話就會掛上別本書的封面。
- 你的 MySQL 裡已經有這兩本（出版社是 `NULL`），所以 `addBookIfMissing` 也會把已存在的種子書籍改成 `""`。後端重新啟動一次就好。

### 17-6 前端：備用封面

**`frontend/src/components/BookCover.vue`**（`<script>` 與 `<template>`，樣式沒有改）

```vue
<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  isbn: { type: String, required: true },
  title: { type: String, default: '' },
  coverUrl: { type: String, default: '' }, // 備用封面網址；沒有就是空字串或 null
  size: { type: String, default: 'lg' },
  lazy: { type: Boolean, default: false },
})

// default=false：沒有封面時 Open Library 回 404，瀏覽器就會觸發 @error
const openLibrarySrc = computed(() => `https://covers.openlibrary.org/b/isbn/${props.isbn}-M.jpg?default=false`)

const loaded = ref(false) // 圖片已經載入完成
const useFallback = ref(false) // Open Library 失敗，改用備用封面
const failed = ref(false) // 兩張都沒有或載入失敗

const src = computed(() => (useFallback.value ? props.coverUrl : openLibrarySrc.value))

/** 圖片載入失敗：還有備用封面就換它，沒有就顯示空白外框 */
function onError() {
  if (!useFallback.value && props.coverUrl) {
    useFallback.value = true
  } else {
    failed.value = true
  }
}

// 換了一本書（例如在首頁重新查詢）時，狀態要重新開始
watch(
  () => props.isbn,
  () => {
    loaded.value = false
    useFallback.value = false
    failed.value = false
  },
)
</script>

<template>
  <!-- 外框本身就是空白封面框；圖片載入成功才會蓋在上面 -->
  <div :class="['cover', `cover--${size}`]" :aria-hidden="failed ? 'true' : undefined">
    <img
      v-if="!failed"
      :src="src"
      :alt="`《${title}》封面`"
      :loading="lazy ? 'lazy' : 'eager'"
      :class="['cover__img', { 'is-loaded': loaded }]"
      @load="loaded = true"
      @error="onError"
    />
  </div>
</template>
```

- 圖片載入失敗會觸發 `@error`。第一次失敗（Open Library 沒有）時，如果有 `coverUrl`，就把 `src` 換成它；第二次失敗（或根本沒有 `coverUrl`）才顯示空白框。
- 首頁和收藏頁都改成多傳一個 `:cover-url="book.coverUrl"`（收藏頁是 `item.coverUrl`）。

### 17-7 前端：出版社、頁數與清除按鈕

**`frontend/src/components/BaseInput.vue`**（`<script>` 修改後）

```vue
<script setup>
import { ref, useId } from 'vue'

defineProps({
  label: { type: String, required: true },
  placeholder: { type: String, default: '' },
  type: { type: String, default: 'text' },
  /** 手機鍵盤類型，例如 'numeric' 會跳出數字鍵盤 */
  inputmode: { type: String, default: undefined },
  autocomplete: { type: String, default: 'off' },
})

// defineModel：讓父元件可以用 v-model 綁定這個輸入框的值
const model = defineModel({ type: String, default: '' })

// 產生不重複的 id，讓 <label for> 對到 <input id>（點標籤就能聚焦輸入框）
const inputId = useId()

// 讓父元件可以把游標移到輸入框（例如首頁按「清除」之後）
const inputEl = ref(null)
defineExpose({ focus: () => inputEl.value?.focus() })
</script>
```

**`frontend/src/views/HomeView.vue`**（修改的部分）

```js
// <script setup> 裡（import 那一行多加 computed）
const isbnField = ref(null) // ISBN 輸入框元件，清除後用來把游標移回去

// 輸入框、結果、錯誤都是空的時候，「清除」沒有東西可清，先停用
const nothingToClear = computed(() => !isbnInput.value && !book.value && !errorMessage.value)

/** 按下「查詢」 */
async function search() {
  const isbn = isbnInput.value.trim()

  // 每次查詢前先清掉上一次的結果與錯誤
  book.value = null
  errorMessage.value = ''

  // 前端先驗證：空白、格式錯誤都不呼叫 API（設計決策 10）
  const invalid = validateIsbn(isbn)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  searching.value = true
  const result = await api.get(`/api/books/${encodeURIComponent(isbn)}`)
  searching.value = false

  if (result.ok) {
    book.value = result.data
  } else {
    // 404 找不到此書籍、503 查詢失敗，請稍後再試…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 按下「清除」：清空輸入框、結果與錯誤，回到初始狀態，游標移回輸入框方便貼上下一本 */
function clearSearch() {
  isbnInput.value = ''
  book.value = null
  errorMessage.value = ''
  isbnField.value.focus()
}
```

```vue
<!-- 模板：查詢列 -->
    <form class="search" @submit.prevent="search">
      <BaseInput
        ref="isbnField"
        v-model="isbnInput"
        class="search__input"
        label="ISBN 查詢"
        placeholder="請輸入 13 位數 ISBN 碼..."
        inputmode="numeric"
      />
      <div class="search__actions">
        <BaseButton type="submit" class="search__button" spaced :disabled="searching">
          {{ searching ? '查詢中...' : '查詢' }}
        </BaseButton>
        <!-- 查詢中停用，避免清除後舊的查詢結果才回來 -->
        <BaseButton
          variant="secondary"
          class="search__button"
          spaced
          :disabled="searching || nothingToClear"
          @click="clearSearch"
        >
          清除
        </BaseButton>
      </div>
    </form>
```

```vue
<!-- 模板：結果卡片，「出版日期」下面多兩行 -->
          <p class="result__line">出版日期：{{ orDash(book.publishDate) }}</p>
          <p class="result__line">出版社：{{ orDash(book.publisher) }}</p>
          <p class="result__line">頁數：{{ book.pageCount ? `${book.pageCount} 頁` : '—' }}</p>
```

```css
/* ===== 查詢列：輸入框約 65%＋「查詢」「清除」兩個按鈕約 35%，同一列 ===== */
.search {
  display: flex;
  align-items: flex-end; /* 按鈕對齊輸入框底部（輸入框上方有標籤） */
  gap: 32px;
  margin-bottom: 48px;
}

.search__input {
  flex: 13;
}

.search__actions {
  flex: 7;
  display: flex;
  gap: 12px;
}

.search__button {
  flex: 1;
  padding: 0 12px; /* 兩個按鈕並排，左右內距縮小，避免文字被擠到換行 */
}
```

- `nothingToClear` 用 `computed`：輸入框、結果、錯誤任何一個有值，「清除」就能按。
- **查詢中停用「清除」**：如果查詢中先清掉，舊的查詢結果晚一點回來，又會把結果放回畫面。
- 清除按鈕的 `type` 沒寫，就是 `BaseButton` 預設的 `button`，按下去**不會送出表單**（只有「查詢」是 `type="submit"`）。
- 手機版沿用原本的 `.search { flex-direction: column; }`：輸入框在上，`search__actions` 那一列的兩個按鈕並排在下方。

### 對應的 Scenario（BDD v1.6.0）

| BDD Scenario | 後端測試 | 瀏覽器實測 |
|---|---|---|
| Open Library 沒有封面時改用 Google Books 的封面 | `GoogleBooksClientTest.mapsPublisherPageCountAndCover`（https） | ✅（`9781950539864`） |
| 查詢結果顯示出版社與頁數 | `BookApiTest.findBookFromGoogleAndSave` | ✅ |
| Google Books 缺出版社或頁數時，由 Open Library 補上 | `BookApiTest.fillMissingFieldsFromOpenLibrary` | ✅（`9781950539864` 出版社 Dzanc Books） |
| 外部來源都沒有出版社或頁數時顯示「—」（3 組） | `fillMissingFieldsButOpenLibraryUnavailable`、兩個 client 的 `missing...` 測試 | ✅（後兩本的頁數） |
| 本機舊資料補上出版社、頁數與封面 | `BookApiTest.fillDetailsOfOldLocalBook` | ✅（3 本舊資料） |
| 本機舊資料補資料時外部來源都無法連線 | `BookApiTest.oldLocalBookSourcesUnavailable` | — |
| 點擊「清除」清空查詢 | 純前端 | ✅ |
| 查詢錯誤後點擊「清除」 | 純前端 | ⬜ |
| 沒有可清除的內容時「清除」按鈕停用 | 純前端 | ⬜ |

### 怎麼驗證成功

**驗證 1：跑測試**
```bash
cd backend
```
```bash
./mvnw test
```
實測結果（2026-11-02）：共 **85** 個測試全部通過（`BookApiTest` 12 → 17、`GoogleBooksClientTest` 5 → 7、`OpenLibraryClientTest` 6 → 8）。

**驗證 2：直接問 API（後端重新啟動後）**
```bash
curl -s localhost:8080/api/books/9781950539864
```
回應要有 `"publisher":"Dzanc Books"`、`"coverUrl":"https://books.google.com/..."`；`pageCount` 是 `null`（兩個來源都沒有頁數）。

**驗證 3：瀏覽器實測（2026-11-02）**
| ISBN | 出版社 | 頁數 | 封面 |
|---|---|---|---|
| 9780393356250 | National Geographic Books | 592 頁 | 有 |
| 9781950539864 | Dzanc Books | — | 有（Google） |
| 9781988963655 | Universitas Press | — | 有（Google） |

這三本都是加欄位之前就存在本機的舊資料，第一次查詢時補上，之後再查不會重新問外部來源。
封面與出版社由使用者在瀏覽器確認；頁數欄是開發時用 curl 查兩個 API 得到的預期值。

**常見問題**
| 症狀 | 原因與處理 |
|---|---|
| 出版社、頁數一直是「—」，API 回應裡 `publisher` 是 `null` | 後端還是舊程式。在 Eclipse 停止後重新 Run `LibraryApplication` |
| 舊書一直沒補上 | 補資料時兩個外部來源都連不上，所以沒有存檔；網路恢復後再查一次就會補 |
| The Odyssey 的出版社和 Open Library 網站上不同 | 正常：以 Google 為準，Google 給的是 National Geographic Books |
| 想讓某本書重新補一次 | 在 MySQL 把那本書的 `publisher` 改回 `NULL`：`UPDATE books SET publisher = NULL WHERE isbn = '...';` |

### 17-8 在本機合併進 main
和步驟 15-7 相同，把分支名稱換成 `feature/book-publisher-pages`：
```bash
git switch main
```
```bash
git pull --ff-only
```
```bash
git merge --no-ff feature/book-publisher-pages
```
```bash
git push origin main
```
```bash
git branch -d feature/book-publisher-pages
```

---

## 步驟 18：網站名稱改為「侘寂藏書」（DESIGN v1.6.0）

### 目標
導覽列左上角的網站名稱，以及瀏覽器分頁上的標題，從 `Library_WabiSabi` 改成中文的「侘寂藏書」。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/site-name-zh` | — |
| 2 | 前端兩個檔案、DESIGN.md v1.6.0、本節 | 本次 |
| 3 | 在本機把分支合併進 `main`（保留合併 commit）、push、刪除分支 | 合併 commit |

### 建立或修改的檔案
```
frontend/src/components/AppNavbar.vue   修改：左上角文字與開頭註解
frontend/index.html                     修改：<title> 分頁標題
documents/DESIGN.md                     修改：v1.6.0，4.1 導覽列左側文字
```

### 程式碼
`frontend/src/components/AppNavbar.vue`（只改這兩行）
```vue
  左：侘寂藏書（回首頁）；右：首頁 ｜ 我的收藏 ｜ 登入 / 註冊（或「暱稱 (個人頁)」）
```
```vue
    <RouterLink to="/" class="navbar__logo"><strong>侘寂藏書</strong></RouterLink>
```

`frontend/index.html`（只改這一行）
```html
    <title>侘寂藏書</title>
```

### 白話說明
- 左上角的名稱寫在共用元件 `AppNavbar.vue` 裡，所有頁面共用同一個導覽列，所以改一處就全部頁面都會換。
- 分頁標題在 `index.html` 的 `<title>`，這是整個網站唯一的 HTML 頁面，改這裡就好。
- 沒有改的地方：資料夾名稱 `Library_WabiSabi`、`backend/pom.xml` 的描述、後端呼叫 Open Library 時用的 `USER_AGENT`、各文件標題裡的專案名稱。這些都是專案代號，不會出現在畫面上。

### 驗證
**驗證 1：前端建置**
```bash
cd ~/Projects/Library_WabiSabi/frontend
```
```bash
npm run build
```
出現 `✓ built` 就代表沒有語法錯誤。

**驗證 2：瀏覽器**
前端開發伺服器（`npm run dev`）會自動重新載入，不用重啟。打開 `http://localhost:5173/`：
- 左上角顯示「侘寂藏書」，點下去回首頁。
- 瀏覽器分頁標題顯示「侘寂藏書」。
- 切換到 375px、768px、1280px 寬度，名稱都完整顯示在同一行。

### 18-3 在本機合併進 main
和步驟 15-7 相同，把分支名稱換成 `feature/site-name-zh`：
```bash
git switch main
```
```bash
git pull --ff-only
```
```bash
git merge --no-ff feature/site-name-zh
```
```bash
git push origin main
```
```bash
git branch -d feature/site-name-zh
```

---

## 步驟 19：用書名或作者搜尋書籍（BDD v1.7.0、DESIGN v1.7.0）

### 目標
原本首頁只能輸入 13 碼 ISBN 查書。這一步加上「用書名或作者搜尋」：
1. 首頁還是**一個輸入框**，旁邊多了「ISBN／書名／作者」三個按鈕，選擇要用哪種方式查（預設 ISBN，原本的功能完全不變）。
2. 書名、作者會列出最多 10 本**候選書**（同名的書常常有好幾個版本，一位作者也有很多本書）。
3. 點選其中一本，就拿它的 ISBN 走原本的查詢流程：顯示詳細資料、存回本機、可以加入收藏。

| 順序 | 做什麼 | commit |
|---|---|---|
| 1 | 從 `main` 開分支 `feature/book-title-search` | — |
| 2 | BDD.md v1.7.0、DESIGN.md v1.7.0、PROMPT.md v1.8.0 | `15443a1` |
| 3 | 後端：兩個 client 的書名／作者搜尋、`GET /api/books/search`、27 個測試 | `00791c9` |
| 4 | 前端：查詢方式按鈕、候選書清單、回到搜尋結果 | `7bc3550` |
| 5 | 文件（本節、DESIGN.md 版面調整、MANUAL_TEST.md 第 8 輪） | 本次 |
| 6 | 在本機把分支合併進 `main`（保留合併 commit）、push、刪除分支 | 合併 commit |

> 規格討論過程：一開始是「ISBN／書名」兩個模式；之後考慮過「一個輸入框自動判斷」，但書名也可能是純數字（例如《1984》），容易判斷錯；最後決定**一個輸入框＋三個按鈕，由使用者選擇**。

### 名詞先解釋
- **候選書（candidate）**：搜尋結果清單裡的每一本書。它們只是「可能是你要找的那本」，所以**不存進資料庫**，等你點選了才存。就像在書店用電腦查書名，螢幕先列出幾本，你指定一本，店員才去拿那一本。
- **ISBN-10 與 ISBN-13**：同一本書的兩種編號格式。2007 年以前的書常常只有 10 碼，可以換算成 13 碼（前面加 978、重算最後一碼）。本專案的 `books` 表用 13 碼當主鍵，所以搜尋結果一律整理成 13 碼。
- **`@RequestParam`**：從網址問號後面拿參數。`/api/books/search?by=title&q=深度工作力` 裡的 `by`、`q` 就是 request parameter。和 `@PathVariable`（網址路徑裡的 `{isbn}`）是不同的東西。
- **`enum`（列舉）**：只有固定幾個值的型別，像紅綠燈只有紅、黃、綠。這裡的 `SearchType` 只有 `TITLE`、`AUTHOR` 兩個值，每個值帶著自己的 Google 語法、Open Library 參數和提示訊息。
- **`LinkedHashMap`**：會記住放入順序的 Map。這裡用它「去掉重複的 ISBN，又保留原本的排序」。

### 為什麼不直接「用書名取代 ISBN」？
`books` 表用 ISBN 當主鍵、收藏也是記 ISBN。書名和作者都不是唯一的，沒辦法拿來當鑰匙。所以書名／作者搜尋只負責「找到 ISBN」，後面全部沿用原本的 ISBN 流程，收藏、補資料、封面的程式都不用改。

```
[ISBN] [書名] [作者]  ← 三個按鈕擇一
   │      └──┬──┘
   │         ▼
   │   GET /api/books/search?by=title|author&q=… → 候選書清單（不存）
   │         │ 點選一本
   ▼         ▼
 原本的 GET /api/books/{isbn} → 存回本機 → 可收藏
```

### 建立或修改的檔案（19-1、19-2）
```
documents/BDD.md、DESIGN.md、PROMPT.md                         修改
backend/src/main/java/com/wabisabi/library/
├── common/Isbns.java                      新增：ISBN-10 → ISBN-13
├── common/SearchType.java                 新增：搜尋方式（書名、作者）
├── common/Messages.java                   修改：新增 5 則提示訊息
├── client/GoogleBooksClient.java          修改：search、toCandidates（與 ISBN 查詢共用 fromVolumeInfo）
├── client/OpenLibraryClient.java          修改：search、toCandidates
├── service/BookService.java               修改：search（Google → Open Library、去重複、最多 10 本）
└── controller/BookController.java         修改：GET /api/books/search
backend/src/test/java/com/wabisabi/library/
├── BookSearchApiTest.java                 新增：12 個測試
├── common/IsbnsTest.java                  新增：3 個測試
├── client/GoogleBooksClientSearchTest.java 新增：7 個測試
└── client/OpenLibraryClientSearchTest.java 新增：5 個測試
```

### 19-1 規格：BDD v1.7.0、DESIGN v1.7.0、PROMPT v1.8.0
- BDD 新增**需求 12**（11 個 Scenario／Scenario Outline）；DESIGN 新增 4.17 查詢方式切換、4.18 候選書清單、5.1-d 書名／作者查詢；PROMPT 新增設計決策 21 與新 API。
- 開發前實際查過兩個 API：

| | Google Books | Open Library |
|---|---|---|
| 書名 | `/volumes?q=intitle:書名` | `/search.json?title=書名` |
| 作者 | `/volumes?q=inauthor:作者` | `/search.json?author=作者` |
| 中文 | 書名、作者都查得到 | 「深度工作力」0 筆；「村上春樹」查得到，但多是日文、英文版 |
| 一筆代表 | 一個版本，附 ISBN_13／ISBN_10 | 一部作品，`isbn` 混著所有版本 |

  所以 Google 為主、Open Library 只當備援；Open Library 的候選書只取第一個 ISBN，也不顯示出版社（分不出版本）。

### 19-2 後端：書名／作者搜尋 API

**`common/Isbns.java`（新增，全文）**
```java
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
```

**`common/SearchType.java`（新增，全文）**
```java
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
```

**`common/Messages.java`（新增的部分）**
```java
	// ===== 用書名或作者搜尋（BDD v1.7.0 需求 12；來源無法使用時共用 BOOK_LOOKUP_FAILED） =====
	public static final String TITLE_REQUIRED = "請輸入書名";
	public static final String TITLE_NOT_FOUND = "找不到符合書名的書籍";
	public static final String AUTHOR_REQUIRED = "請輸入作者";
	public static final String AUTHOR_NOT_FOUND = "找不到符合作者的書籍";
	/** 網址的 by 不是 title 或 author（正常操作畫面不會發生，BDD 未定義） */
	public static final String SEARCH_TYPE_INVALID = "搜尋方式不正確";
```

**`client/GoogleBooksClient.java`（新增的方法）**
```java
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
```
原本 `toBook` 裡「把 volumeInfo 轉成 Book」的那一段，搬到新的 `private static Optional<Book> fromVolumeInfo(String isbn, JsonNode info)`，讓 ISBN 查詢和搜尋共用同一套欄位規則（書名不含副標題、作者用「、」連接、封面改 https）。`toBook` 現在只剩「取第一筆 item，交給 `fromVolumeInfo`」。

**`client/OpenLibraryClient.java`（新增的方法）**
```java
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
```

**`service/BookService.java`（新增的方法）**
```java
	/** 書名、作者搜尋最多回傳幾本候選書 */
	static final int MAX_SEARCH_RESULTS = 10;

	/**
	 * 用書名或作者搜尋候選書（BDD v1.7.0 需求 12）。順序：
	 * 0. 搜尋方式（by）必須是 title 或 author
	 * 1. 關鍵字去除前後空白，不可為空白（「請輸入書名」或「請輸入作者」）
	 * 2. 問 Google Books；有任何候選書就直接回傳，不再問 Open Library
	 * 3. Google 查無或無法使用 → 問 Open Library
	 * 4. 都沒有候選書：
	 *    - 兩個來源都明確回答「查無」→ 404 找不到符合書名（作者）的書籍
	 *    - 有任一來源無法使用 → 503 查詢失敗，請稍後再試
	 *
	 * 注意：搜尋結果「不存」進本機 books 表。使用者點選其中一本之後，
	 * 前端會再呼叫 findByIsbn，那時才照原本的規則查詳細資料、存回本機。
	 */
	public List<BookResponse> search(String by, String rawKeyword) {
		// 0. 搜尋方式
		SearchType type = SearchType.fromParam(by);
		if (type == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Messages.SEARCH_TYPE_INVALID);
		}

		// 1. 關鍵字檢查
		String keyword = (rawKeyword == null) ? "" : rawKeyword.trim();
		if (keyword.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, type.getRequiredMessage());
		}

		boolean anySourceUnavailable = false;

		// 2. 問 Google Books
		try {
			List<Book> googleBooks = googleBooksClient.search(type, keyword);
			if (!googleBooks.isEmpty()) {
				return toSearchResults(googleBooks);
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true;
		}

		// 3. 問 Open Library
		try {
			List<Book> openLibraryBooks = openLibraryClient.search(type, keyword);
			if (!openLibraryBooks.isEmpty()) {
				return toSearchResults(openLibraryBooks);
			}
		} catch (BookSourceUnavailableException e) {
			anySourceUnavailable = true;
		}

		// 4. 都沒有候選書
		if (anySourceUnavailable) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Messages.BOOK_LOOKUP_FAILED);
		}
		throw new ApiException(HttpStatus.NOT_FOUND, type.getNotFoundMessage());
	}

	/**
	 * 去掉重複的 ISBN（同一本書只留第一次出現的），最多取 MAX_SEARCH_RESULTS 本，再轉成回應。
	 * LinkedHashMap 會記住放進去的順序，所以結果仍然照來源給的順序排。
	 */
	private List<BookResponse> toSearchResults(List<Book> books) {
		Map<String, Book> byIsbn = new LinkedHashMap<>();
		for (Book book : books) {
			if (byIsbn.size() >= MAX_SEARCH_RESULTS) {
				break;
			}
			byIsbn.putIfAbsent(book.getIsbn(), book);
		}
		List<BookResponse> results = new ArrayList<>();
		for (Book book : byIsbn.values()) {
			results.add(new BookResponse(book));
		}
		return results;
	}
```

**`controller/BookController.java`（新增的方法）**
```java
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
```

### 白話說明（19-2）
- **書名和作者共用同一套程式**：兩者唯一的差別是「送給外部來源的寫法」和「提示訊息」，全部放進 `SearchType`。Service 和 client 只要問 `type.getGooglePrefix()`、`type.getNotFoundMessage()`，不用寫 `if (書名) … else (作者) …`。以後想加「出版社搜尋」，只要在 enum 多一行（再加訊息和測試）。
- **兩個 client 各多一個 `search`**：和原本的 `findByIsbn` 長得很像——送請求、連不上就丟 `BookSourceUnavailableException`、收到 JSON 交給一個 `static` 方法轉換。轉換方法設成 package 層級可見，測試可以直接餵假 JSON，不用連網。
- **為什麼向來源要 20 筆、最後只給 10 本？** 有些結果沒有 ISBN 會被略過，多要一些，才比較能湊滿 10 本。
- **Service 的判斷順序和 ISBN 查詢一樣**：Google 有結果就用 Google；沒有（或連不上）才問 Open Library；兩邊都明確說沒有才回 404，只要有一邊連不上就回 503（那邊可能其實有）。
- **`/search` 和 `/{isbn}` 不會打架**：Spring 比對網址時，寫死的路徑優先於變數路徑，所以 `/api/books/search` 不會被當成 ISBN「search」。
- **攔截器不用改**：`LoginInterceptor` 只保護收藏與 `/api/auth/me`、`/api/auth/logout`，搜尋和 ISBN 查詢一樣是公開的。

### 對應的 Scenario（BDD v1.7.0，後端部分）
| Scenario | 測試 |
|---|---|
| 用書名搜尋，列出候選書 | `BookSearchApiTest.listsCandidatesFromGoogle`、`GoogleBooksClientSearchTest.mapsCandidates` |
| 用作者搜尋，列出候選書 | `BookSearchApiTest.listsCandidatesByAuthor`、`GoogleBooksClientSearchTest.sendsAuthorRequest`、`OpenLibraryClientSearchTest.sendsAuthorRequest` |
| 沒有 ISBN 的結果不列為候選書 | `GoogleBooksClientSearchTest.skipsItemsWithoutIsbn`、`OpenLibraryClientSearchTest.isbnRules` |
| 只有 ISBN-10 的結果換算成 13 碼 | `IsbnsTest.convertsIsbn10`、`GoogleBooksClientSearchTest.convertsIsbn10` |
| Google Books 查無時改查 Open Library | `BookSearchApiTest.fallsBackToOpenLibrary`、`googleUnavailableStillAsksOpenLibrary` |
| 書名或作者搜尋顯示錯誤訊息（5 列） | `BookSearchApiTest.blankTitle`、`blankAuthor`、`notFound`、`authorNotFound`、`sourceUnavailable` |
| 規則：去除空白、去重複、最多 10 本、搜尋方式不正確 | `BookSearchApiTest.trimsTitle`、`dedupesAndLimits`、`invalidSearchType` |

查詢方式按鈕、點選候選書、回到搜尋結果是前端行為，在 19-3 驗證。

### 怎麼驗證成功（19-2）
**驗證 1：後端測試**（112 個全部通過，比步驟 18 多 27 個）
```bash
cd ~/Projects/Library_WabiSabi/backend
```
```bash
./mvnw test
```

**驗證 2：實際呼叫 API**（後端要先重新啟動，才會載入新程式）
```bash
curl -s -G http://localhost:8080/api/books/search --data-urlencode "by=author" --data-urlencode "q=村上春樹"
```
`--data-urlencode` 會把中文和空白編碼成網址能用的格式（`%E6%9D%91...`），不用自己轉。

2026-12-02 實際測試結果：

| 查詢 | 結果 |
|---|---|
| 書名 深度工作力 | 200，3 本（第一本 `9789571394961`） |
| 作者 村上春樹 | 200，10 本（第一本《人造衛星情人》`9789571330068`） |
| 作者 Robert C. Martin | 200，10 本（第一本 Clean Code `9780136083252`） |
| 作者 不存在的作者xyzqq | 404「找不到符合作者的書籍」 |
| 作者 空白 | 400「請輸入作者」 |
| `by=x` | 400「搜尋方式不正確」 |

### 19-3 前端：查詢方式按鈕、候選書清單、回到搜尋結果

**修改的檔案**
```
frontend/src/
├── components/ViewToggle.vue          修改：可以傳入自己的按鈕清單（options）、停用（disabled）
├── components/BookCandidateList.vue   新增：候選書清單（DESIGN.md 4.18）
├── messages.js                        修改：「請輸入書名」「請輸入作者」
└── views/HomeView.vue                 修改：三種查詢方式、候選書、回到搜尋結果
documents/DESIGN.md                    修改：切換按鈕放在輸入框上方、縮圖沿用收藏卡片尺寸（實作時調整）
```

**`components/ViewToggle.vue`（script 與 template）**
收藏頁的「清單／統計」已經有一個長得一模一樣的膠囊切換，所以不另外寫新元件，而是讓它可以接收不同的按鈕清單。沒傳 `options` 時維持「清單／統計」，收藏頁完全不用改。
```vue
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
```
CSS 只多了 `.chip:disabled`（半透明、滑鼠變成禁止符號）。

**`messages.js`（新增兩行）**
```js
  /** 書名、作者空白時由前端直接提示，不呼叫 API（與後端 Messages.java 相同，BDD v1.7.0 需求 12） */
  TITLE_REQUIRED: '請輸入書名',
  AUTHOR_REQUIRED: '請輸入作者',
```

**`components/BookCandidateList.vue`（新增，全文）**
```vue
<!--
  候選書清單（DESIGN.md 4.18，v1.7.0）：書名或作者搜尋的結果。
  每本一列：左封面縮圖、右書名／作者／出版社 · 年份；整列是一個按鈕，點了就通知父元件。
  用法：<BookCandidateList :books="candidates" @select="openBook" />
-->
<script setup>
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'

defineProps({
  books: { type: Array, required: true },
})

// emit：子元件「通知」父元件發生了什麼事，這裡是「使用者選了哪一本」
const emit = defineEmits(['select'])

/** 出版社 · 年份；沒有資料的部分省略（DESIGN.md 4.18：不顯示「—」） */
function metaLine(book) {
  const year = (book.publishDate || '').match(/\d{4}/) // "2021-11-05"、"July 2008" 都取出 4 位數年份
  return [book.publisher, year ? year[0] : ''].filter((part) => part).join(' · ')
}
</script>

<template>
  <BaseCard>
    <div class="head">
      <p class="head__caption"><strong>搜尋結果</strong> (Search Results)</p>
      <p class="head__count">找到 {{ books.length }} 本</p>
    </div>

    <ul class="list">
      <li v-for="book in books" :key="book.isbn">
        <!-- 用 <button>：滑鼠點、鍵盤 Tab＋Enter 都能選 -->
        <button type="button" class="item" @click="emit('select', book)">
          <BookCover :isbn="book.isbn" :title="book.title" :cover-url="book.coverUrl" size="sm" lazy />
          <span class="item__info">
            <span class="item__title">{{ book.title }}</span>
            <span v-if="book.author" class="item__line">{{ book.author }}</span>
            <span v-if="metaLine(book)" class="item__meta">{{ metaLine(book) }}</span>
          </span>
        </button>
      </li>
    </ul>
  </BaseCard>
</template>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 16px;
}

.head__caption,
.head__count {
  margin: 0;
  color: var(--color-text-muted);
}

.list {
  margin: 0;
  padding: 0;
  list-style: none;
}

/* 列與列之間的細分隔線 */
.list li + li {
  border-top: var(--line) solid var(--color-border);
}

.item {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  width: 100%;
  padding: 16px 8px;
  background: none;
  border: none;
  border-radius: var(--radius-btn);
  color: var(--color-text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

/* 滑鼠移上去或用鍵盤選到時，背景稍深 */
.item:hover,
.item:focus-visible {
  background: var(--color-bg);
}

.item__info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0; /* 讓長書名可以換行 */
  overflow-wrap: anywhere;
}

.item__title {
  font-weight: 700;
}

.item__meta {
  color: var(--color-text-muted);
  font-size: 0.9em;
}

@media (max-width: 767px) {
  .item {
    gap: 16px;
    padding: 12px 4px;
  }
}
</style>
```

**`views/HomeView.vue`（修改後全文）**
```vue
<!--
  首頁 /：查詢書籍（DESIGN.md 5.1）。
  一個輸入框，用「ISBN／書名／作者」三個按鈕選擇查詢方式（v1.7.0）。
  - ISBN：直接查詳細資料
  - 書名、作者：先列出候選書，點選一本後再用它的 ISBN 查詳細資料，可「← 回到搜尋結果」
  狀態：初始（虛線空狀態框）、候選書清單、查詢成功（結果卡片）、查詢錯誤（紅色錯誤框）。
-->
<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageTitle from '@/components/PageTitle.vue'
import BaseInput from '@/components/BaseInput.vue'
import BaseButton from '@/components/BaseButton.vue'
import BaseCard from '@/components/BaseCard.vue'
import BookCover from '@/components/BookCover.vue'
import BookCandidateList from '@/components/BookCandidateList.vue'
import ViewToggle from '@/components/ViewToggle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import EmptyBox from '@/components/EmptyBox.vue'
import { api } from '@/api'
import { auth, setLoggedOut } from '@/auth'
import { showToast } from '@/toast'
import { MESSAGES } from '@/messages'
import { validateIsbn } from '@/validators'

const router = useRouter()

// ===== 三種查詢方式各自的文字（DESIGN.md 5.1-a、5.1-d） =====
// 把「會因為查詢方式而不同的東西」集中放在一個物件，template 只要寫 currentMode.placeholder 就好
const MODES = {
  isbn: {
    label: 'ISBN 查詢',
    placeholder: '請輸入 13 位數 ISBN 碼...',
    inputmode: 'numeric', // 手機跳出數字鍵盤
    emptyText: '請在上方輸入 ISBN 碼並點擊「查詢」以檢視書籍詳細資訊',
  },
  title: {
    label: '書名查詢',
    placeholder: '請輸入書名關鍵字...',
    inputmode: undefined,
    emptyText: '請在上方輸入書名並點擊「查詢」以搜尋書籍',
    requiredMessage: MESSAGES.TITLE_REQUIRED,
  },
  author: {
    label: '作者查詢',
    placeholder: '請輸入作者姓名...',
    inputmode: undefined,
    emptyText: '請在上方輸入作者並點擊「查詢」以搜尋書籍',
    requiredMessage: MESSAGES.AUTHOR_REQUIRED,
  },
}

// 給 ViewToggle 的三個按鈕
const MODE_OPTIONS = [
  { value: 'isbn', label: 'ISBN' },
  { value: 'title', label: '書名' },
  { value: 'author', label: '作者' },
]

// ===== 畫面狀態（ref：值一改，畫面就自動更新） =====
const mode = ref('isbn') // 查詢方式：'isbn'、'title'、'author'（預設 ISBN）
const keyword = ref('') // 輸入框的內容（保留使用者輸入的原樣）
const book = ref(null) // 查到的書（詳細資料）；null = 沒有結果
const candidates = ref(null) // 書名／作者搜尋的候選書；null = 還沒搜尋
const detailOpen = ref(false) // 是否正在看某一本候選書的詳細資料（決定要不要顯示「← 回到搜尋結果」）
const errorMessage = ref('') // 錯誤訊息；'' = 沒有錯誤
const searching = ref(false) // 是否正在查詢（按鈕顯示「查詢中...」）
const adding = ref(false) // 是否正在加入收藏（避免連按）
const keywordField = ref(null) // 輸入框元件，清除或切換方式後用來把游標移回去

const currentMode = computed(() => MODES[mode.value])

// 什麼都沒有的時候，「清除」沒有東西可清，先停用
const nothingToClear = computed(
  () => !keyword.value && !book.value && !candidates.value && !errorMessage.value,
)

/** 清掉輸入框以外的所有結果 */
function resetResults() {
  book.value = null
  candidates.value = null
  detailOpen.value = false
  errorMessage.value = ''
}

// 切換查詢方式：清空輸入與結果，游標移到輸入框（BDD v1.7.0「切換查詢方式會清空輸入與結果」）
watch(mode, async () => {
  keyword.value = ''
  resetResults()
  await nextTick() // 等畫面更新完（placeholder 換好）再把游標移過去
  keywordField.value.focus()
})

/** 按下「查詢」：依照目前的查詢方式分兩條路 */
function search() {
  resetResults()
  if (mode.value === 'isbn') {
    searchByIsbn()
  } else {
    searchByKeyword()
  }
}

/** ISBN 查詢（原本的流程） */
async function searchByIsbn() {
  const isbn = keyword.value.trim()

  // 前端先驗證：空白、格式錯誤都不呼叫 API（設計決策 10）
  const invalid = validateIsbn(isbn)
  if (invalid) {
    errorMessage.value = invalid
    return
  }

  await loadBook(isbn)
}

/** 書名／作者搜尋：列出候選書（GET /api/books/search?by=title|author&q=…） */
async function searchByKeyword() {
  const q = keyword.value.trim()
  if (!q) {
    errorMessage.value = currentMode.value.requiredMessage // 空白時前端直接提示，不呼叫 API
    return
  }

  searching.value = true
  // encodeURIComponent：中文、空白、& 這些字元要先編碼，才能放進網址
  const result = await api.get(`/api/books/search?by=${mode.value}&q=${encodeURIComponent(q)}`)
  searching.value = false

  if (result.ok) {
    candidates.value = result.data
  } else {
    // 404 找不到符合書名（作者）的書籍、503 查詢失敗…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 用 ISBN 查詳細資料（ISBN 查詢、點選候選書共用） */
async function loadBook(isbn) {
  searching.value = true
  const result = await api.get(`/api/books/${encodeURIComponent(isbn)}`)
  searching.value = false

  if (result.ok) {
    book.value = result.data
  } else {
    // 404 找不到此書籍、503 查詢失敗，請稍後再試…都直接顯示後端的訊息
    errorMessage.value = result.data.message
  }
}

/** 點選一本候選書：用它的 ISBN 走原本的查詢流程（候選書清單留著，回去時不用重查） */
async function openCandidate(candidate) {
  detailOpen.value = true
  errorMessage.value = ''
  window.scrollTo({ top: 0 }) // 清單可能很長，回到頁面上方看詳細資料
  await loadBook(candidate.isbn)
}

/** 按下「← 回到搜尋結果」：用記憶體裡的候選書，不重新呼叫 API */
function backToCandidates() {
  book.value = null
  errorMessage.value = ''
  detailOpen.value = false
}

/** 按下「清除」：清空輸入框與所有結果，回到初始狀態，游標移回輸入框方便輸入下一本 */
function clearSearch() {
  keyword.value = ''
  resetResults()
  keywordField.value.focus()
}

/** 按下「+ 加入收藏」 */
async function addFavorite() {
  // 未登入：提示並導向登入/註冊頁
  if (!auth.user) {
    goLogin()
    return
  }

  adding.value = true
  const result = await api.post('/api/favorites/add', { isbn: book.value.isbn })
  adding.value = false

  if (result.ok) {
    showToast(result.data.message) // 已成功加入收藏
  } else if (result.status === 409) {
    showToast(result.data.message, 'warning') // 此書籍已在收藏清單中，請勿重複收藏
  } else if (result.status === 401) {
    // 畫面以為有登入，但 Session 已經失效：當作未登入處理
    setLoggedOut()
    goLogin()
  } else {
    showToast(result.data.message, 'error')
  }
}

function goLogin() {
  showToast(MESSAGES.FAVORITE_LOGIN_REQUIRED, 'warning')
  router.push('/login')
}

/** 欄位沒有資料時顯示「—」 */
function orDash(value) {
  return value ? value : '—'
}
</script>

<template>
  <div class="page page--wide">
    <PageTitle title="首頁 — 書籍查詢" />

    <!-- 查詢方式：ISBN／書名／作者（DESIGN.md 4.17）；查詢中停用，避免切換後舊的結果才回來 -->
    <ViewToggle
      v-model="mode"
      :options="MODE_OPTIONS"
      aria-label="選擇查詢方式"
      :disabled="searching"
      class="modes"
    />

    <!-- form + @submit.prevent：按 Enter 也能查詢，而且不會重新整理網頁 -->
    <form class="search" @submit.prevent="search">
      <BaseInput
        ref="keywordField"
        v-model="keyword"
        class="search__input"
        :label="currentMode.label"
        :placeholder="currentMode.placeholder"
        :inputmode="currentMode.inputmode"
      />
      <div class="search__actions">
        <BaseButton type="submit" class="search__button" spaced :disabled="searching">
          {{ searching ? '查詢中...' : '查詢' }}
        </BaseButton>
        <!-- 查詢中停用，避免清除後舊的查詢結果才回來 -->
        <BaseButton
          variant="secondary"
          class="search__button"
          spaced
          :disabled="searching || nothingToClear"
          @click="clearSearch"
        >
          清除
        </BaseButton>
      </div>
    </form>

    <!-- 從候選書點進來的：可以回到原本的清單（DESIGN.md 4.18） -->
    <button v-if="candidates && detailOpen && !searching" type="button" class="back" @click="backToCandidates">
      ← 回到搜尋結果
    </button>

    <!-- 狀態 (c)：查詢錯誤 -->
    <ErrorBox v-if="errorMessage">⚠ 錯誤提示：{{ errorMessage }}</ErrorBox>

    <!-- 狀態 (b)：查詢成功 -->
    <BaseCard v-else-if="book">
      <!-- 左封面、右資訊（手機版改成上下排列，見下方 CSS） -->
      <div class="result">
        <BookCover
          :isbn="book.isbn"
          :title="book.title"
          :cover-url="book.coverUrl"
          size="lg"
          class="result__cover"
        />
        <div class="result__info">
          <p class="result__caption"><strong>查詢結果</strong> (Search Result)</p>
          <h2 class="result__title">書名：{{ book.title }}</h2>
          <p class="result__line">作者：{{ orDash(book.author) }}</p>
          <p class="result__line">出版日期：{{ orDash(book.publishDate) }}</p>
          <p class="result__line">出版社：{{ orDash(book.publisher) }}</p>
          <p class="result__line">頁數：{{ book.pageCount ? `${book.pageCount} 頁` : '—' }}</p>
          <p class="result__isbn">ISBN：{{ book.isbn }}</p>
          <BaseButton variant="secondary" class="result__add" :disabled="adding" @click="addFavorite">
            + 加入收藏
          </BaseButton>
        </div>
      </div>
    </BaseCard>

    <!-- 狀態 (d)：書名／作者搜尋的候選書清單 -->
    <BookCandidateList v-else-if="candidates && !detailOpen" :books="candidates" @select="openCandidate" />

    <!-- 狀態 (a)：初始（查詢中、或正在載入候選書的詳細資料時不顯示） -->
    <EmptyBox v-else-if="!searching && !detailOpen">
      {{ currentMode.emptyText }}
    </EmptyBox>
  </div>
</template>

<style scoped>
/* ===== 查詢方式切換：在輸入框上方、靠左（DESIGN.md 4.17） ===== */
.modes {
  margin-bottom: 20px;
}

/* ===== 「← 回到搜尋結果」：文字按鈕 ===== */
.back {
  min-height: var(--tap-min);
  margin-bottom: 12px;
  padding: 0 4px;
  background: none;
  border: none;
  color: var(--color-text-muted);
  font: inherit;
  cursor: pointer;
}

.back:hover {
  color: var(--color-text);
  text-decoration: underline;
}

/* ===== 查詢列：輸入框約 65%＋「查詢」「清除」兩個按鈕約 35%，同一列 ===== */
.search {
  display: flex;
  align-items: flex-end; /* 按鈕對齊輸入框底部（輸入框上方有標籤） */
  gap: 32px;
  margin-bottom: 48px;
}

.search__input {
  flex: 13;
}

.search__actions {
  flex: 7;
  display: flex;
  gap: 12px;
}

.search__button {
  flex: 1;
  padding: 0 12px; /* 兩個按鈕並排，左右內距縮小，避免文字被擠到換行 */
}

/* ===== 結果卡片：左封面（120×180）、右資訊（DESIGN.md 5.1-b、4.10） ===== */
.result {
  display: flex;
  align-items: flex-start;
  gap: 32px;
}

.result__info {
  flex: 1;
  min-width: 0; /* 讓長書名可以換行 */
}

.result__caption {
  margin: 0 0 24px;
  color: var(--color-text-muted);
}

.result__title {
  margin: 0 0 20px;
  font-size: 1.3em;
  font-weight: 700;
}

.result__line {
  margin: 0 0 16px;
}

.result__isbn {
  margin: 0;
  color: var(--color-text-muted);
  font-size: 0.9em;
}

/* 「+ 加入收藏」：靠左、約卡片寬 35%；與 ISBN 行至少隔 16px（DESIGN.md 5.1-b）
   按鈕現在放在封面右側的資訊欄裡，資訊欄比整張卡片窄，所以用 40% 換算回來約等於卡片寬的 35% */
.result__add {
  width: 40%;
  margin-top: 24px;
}

/* 平板：按鈕約卡片寬 50% */
@media (max-width: 1023px) {
  .search {
    gap: 24px;
  }

  /* 平板：約卡片寬 50%（資訊欄較窄，換算成 65%） */
  .result__add {
    width: 65%;
  }
}

/* 手機：輸入框與按鈕上下排列、各自滿寬；加入收藏按鈕滿寬 */
@media (max-width: 767px) {
  .search {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
    margin-bottom: 32px;
  }

  /* 封面置中放在上方，資訊在下方 */
  .result {
    flex-direction: column;
    align-items: stretch;
    gap: 24px;
  }

  .result__cover {
    align-self: center;
  }

  .result__add {
    width: 100%;
  }
}
</style>
```

### 白話說明（19-3）
- **`MODES` 物件**：三種查詢方式只有「文字」不一樣（標籤、placeholder、空狀態、錯誤訊息），所以把它們集中在一個物件，template 寫 `currentMode.placeholder`，就會自動顯示目前方式的文字。和後端的 `SearchType` 是同一個想法。
- **`watch(mode, …)`**：`watch` 是「盯著某個值，一改變就做事」。這裡盯著查詢方式，一切換就清空輸入框和結果。`nextTick` 是「等 Vue 把畫面更新完」，之後再把游標移到輸入框。
- **兩條路**：`search()` 依照查詢方式分成 `searchByIsbn()`（原本的流程）和 `searchByKeyword()`（呼叫新的搜尋 API）。兩條路最後都用 `loadBook(isbn)` 查詳細資料，所以「點選候選書」和「直接輸入 ISBN」看到的結果卡片完全一樣，加入收藏也一樣。
- **`candidates` 和 `detailOpen`**：候選書清單一直留在 `candidates` 裡；`detailOpen` 只決定「現在看清單還是看某一本」。所以「← 回到搜尋結果」只要把 `detailOpen` 改回 `false`，不用重新呼叫 API。
- **`emit('select', book)`**：子元件（候選書清單）不自己查詳細資料，只「通知」父元件「使用者選了這本」，由首頁決定接下來做什麼。元件只負責顯示，比較好重複使用。
- **`encodeURIComponent`**：書名可能有中文、空白、`&`。`&` 在網址裡是「下一個參數」的意思，不編碼的話，`q=A&B` 會被誤認成兩個參數。
- **查詢中停用三個按鈕**：避免「搜尋村上春樹 → 馬上切到書名」時，舊的搜尋結果晚一步回來，出現在書名模式的畫面上。

### 對應的 Scenario（BDD v1.7.0，前端部分）
| Scenario | 驗證方式 |
|---|---|
| 首頁預設為 ISBN 查詢 | 瀏覽器 |
| 切換查詢方式會清空輸入與結果（書名、作者） | 瀏覽器 |
| 用書名搜尋，列出候選書（畫面顯示「找到 N 本」） | 瀏覽器 |
| 用作者搜尋，列出候選書 | 瀏覽器 |
| 點選候選書後顯示書籍詳細資訊 | 瀏覽器 |
| 從書籍詳細資訊回到搜尋結果（不重新呼叫 API） | 瀏覽器（看 Network 分頁沒有新的 `/api/books/search` 請求） |
| 書名或作者搜尋顯示錯誤訊息（空白由前端提示） | 瀏覽器 |

### 怎麼驗證成功（19-3）
**驗證 1：前端建置**
```bash
cd ~/Projects/Library_WabiSabi/frontend
```
```bash
npm run build
```
出現 `✓ built` 就代表沒有語法錯誤。

**驗證 2：瀏覽器**（後端要重新啟動過；前端 `npm run dev` 會自動更新）
1. 打開 `http://localhost:5173/`，「ISBN」是深色（選取狀態）。
2. 輸入 `9789861343722` 查詢，出現結果後點「書名」：輸入框和結果都被清空，提示文字變成「請輸入書名關鍵字...」。
3. 直接按「查詢」：顯示「請輸入書名」，而且開發者工具的 Network 分頁沒有送出請求。
4. 輸入 `深度工作力` 查詢：出現「找到 3 本」的清單。
5. 點第一本：出現詳細資料、「+ 加入收藏」和「← 回到搜尋結果」。
6. 點「← 回到搜尋結果」：回到同一份清單，Network 分頁沒有新的 `/api/books/search`。
7. 點「作者」，輸入 `村上春樹` 後按 Enter：出現候選書清單。
8. 點「清除」：回到初始的空狀態框，「清除」變成停用。
9. 分別在 375px、768px、1280px 寬度重做一次第 4 步，確認沒有水平捲軸、按鈕不換行。

2026-12-02 用 Chrome 無頭模式（playwright-core）自動跑過以上步驟，13 項全部通過；三種寬度都沒有水平捲軸。

### 19-4 文件
- `MANUAL_TEST.md` 新增**第 8 輪**（8.1～8.10）與 BDD Scenario 對照；測試紀錄加上 2026-12-02 的自動驗證結果。
- `DESIGN.md`：實作時把切換按鈕放在輸入框上方、縮圖沿用收藏卡片尺寸（版本號仍為 v1.7.0，因為這個階段還沒合併進 main）。

### 19-5 在本機合併進 main
和步驟 15-7 相同，把分支名稱換成 `feature/book-title-search`：
```bash
git switch main
```
```bash
git pull --ff-only
```
```bash
git merge --no-ff feature/book-title-search
```
合併後先在 main 上跑一次後端測試，全部通過才 push：
```bash
cd backend && ./mvnw test && cd ..
```
```bash
git push origin main
```
```bash
git branch -d feature/book-title-search
```

---

## 如何快速上手

這一節不是考前複習清單，而是「**下次自己從零重做一遍時，該怎麼開始、怎麼前進、卡住怎麼辦**」的實戰指南。

### 一、先把整個專案「跑起來」看一次（約 10 分鐘）

在動手重做之前，先用完成品建立一個「做完應該長這樣」的印象。

1. **準備環境**（只需要做一次）
   - JDK 21、Node.js 24、MySQL 8.0、Eclipse（2023-12 以上）。
   - 照步驟 1-5 建好 `library` 資料庫和專用帳號，再把 `application-local.properties.example` 複製成 `application-local.properties` 並填好（包含步驟 12 的 Google Books API 金鑰）。
2. **每天開工的兩個指令**（兩個終端機視窗）
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   `npm install` 只有第一次、或 `package.json` 有變動時才需要。
3. 打開 <http://localhost:5173>，照 11-2 的手動測試清單把每個功能點一遍。
4. 確認後端測試全過：
   ```bash
   cd backend
   ./mvnw test
   ```

### 二、重做的順序：由內而外、一次只做一層

這個專案是照「**資料 → 規則 → API → 畫面**」的順序蓋起來的，就像蓋房子先打地基、再立柱子、最後裝潢。重做時照同樣的順序走，每一層做完都能單獨驗證，出錯時很容易知道是哪一層的問題。

| 順序 | 做什麼 | 對應步驟 | 做完怎麼確認 |
|---|---|---|---|
| 1 | 專案骨架、連上資料庫 | 步驟 0、1 | `./mvnw test` 通過；`./mvnw spring-boot:run` 看到 `Started` |
| 2 | Entity、Repository、種子資料 | 步驟 2 | 啟動後 MySQL 有 3 張表和種子資料 |
| 3 | 一支最簡單的 API（查書）＋全域例外處理 | 步驟 3 | 用 `curl` 或瀏覽器打 `/api/books/9789861343722` 拿到 JSON |
| 4 | 登入、Session、攔截器 | 步驟 4 | `curl -c/-b cookies.txt` 能登入、能 `/me`、能登出 |
| 5 | 收藏 API | 步驟 5 | 未登入 401、登入後能加入/查詢/刪除 |
| 6 | 前端骨架、共用元件、路由守衛 | 步驟 6 | 導覽列正常、未登入進收藏頁會被擋 |
| 7 | 一頁一頁做畫面 | 步驟 7～10 | 每頁做完就在 375／768／1280 寬度檢查 |

**建議做法**
- **一次只做一個步驟，做完就驗證、就 commit。** 不要一口氣寫完三個步驟才第一次執行。錯誤會疊在一起，很難找出是哪裡壞掉。
- **先讓它動，再讓它漂亮。** 例如步驟 7，先讓查詢能顯示結果（樣式很醜也沒關係），確認資料對了，再調整 CSS。
- **後端先用 curl 測，不要等前端。** 後端 API 用 curl 驗證過，之後前端出問題時，就能確定是前端的錯。
- **照著 STEPS.md 打字，不要整段複製貼上。** 自己打過一次，才會注意到每個註解（`@Entity`、`@Id`）和每一行在做什麼。

### 三、每一層的「最小可行版本」

重做時如果覺得一個步驟太大，可以先做出最小版本，再慢慢補齊：

- **後端一支 API 的最小版本**：`Controller` 方法直接 `return` 一個寫死的 DTO → 能用 curl 拿到 JSON → 再改成呼叫 `Service` → 再讓 `Service` 呼叫 `Repository`。
- **驗證的最小版本**：先只檢查「空白」一種錯誤 → 測試通過 → 再一條一條加上其他規則，每加一條就跑一次測試。
- **前端一頁的最小版本**：`<template>` 先只放一個按鈕和 `{{ result }}` → 按下去呼叫 API，把回傳的 JSON 整個印在畫面上 → 確認資料對了 → 再換成卡片、錯誤框這些元件。

### 四、卡住時的除錯順序

出問題時，照「**資料流的方向**」一段一段往回查，比亂猜有效率得多：

```
瀏覽器畫面 → 瀏覽器 Network 分頁 → 後端主控台 → 資料庫
```

1. **瀏覽器開發者工具 → Console 分頁**：有紅字嗎？通常是前端程式寫錯（拼錯變數名稱、忘了 import）。
2. **Network 分頁**：點那一筆 `/api/...` 請求，看三件事：
   - **狀態碼**：401（沒登入）、400（資料格式錯）、404（網址錯或找不到資料）、500（後端程式出錯）。
   - **Payload（送出去的內容）**：前端送的資料對不對？
   - **Response（回應內容）**：後端回了什麼 `message`？
3. **後端主控台**（跑 `./mvnw spring-boot:run` 的視窗）：狀態碼是 500 時，這裡一定有一大段紅色錯誤。**從上往下找第一個 `Caused by:`**，通常就是真正的原因。
4. **想看 JPA 送了什麼 SQL**：啟動時加上 `--spring.jpa.show-sql=true`（見步驟 2）。
5. **資料庫**：用 MySQL Workbench 直接 `SELECT` 看資料到底有沒有存進去。

**常見狀況速查**

| 症狀 | 先檢查 |
|---|---|
| 後端啟動就失敗：`Failed to configure a DataSource` | `application-local.properties` 是否存在、檔名是否正確（見步驟 1 常見錯誤） |
| 前端呼叫 API 全部失敗 | 後端有沒有啟動？`vite.config.js` 的 proxy 有沒有設？ |
| 登入成功，但下一個請求又變成未登入 | 是不是直接打 `localhost:8080`？要透過 `localhost:5173`，Cookie 才會共用 |
| 網路教學的程式碼貼上後「找不到類別」 | 對照開頭的「Spring Boot 4.x 與網路教學（3.x）的差異」表 |
| 查書一直「查詢失敗，請稍後再試」 | 後端主控台若有 `429 Too Many Requests`：檢查 `application-local.properties` 有沒有填 `google.books.api-key`（見步驟 12），填了之後要重新啟動後端 |
| 改了 Java 程式但沒效果 | 後端要重新啟動（`Ctrl + C` 後再 `./mvnw spring-boot:run`）；前端存檔會自動更新 |

### 五、做完一遍之後，可以試試的小練習

照著重做一遍之後，可以用下面的小練習確認自己真的懂了。每一題都只會動到少數幾個檔案：

1. **在收藏清單顯示出版日期**：後端 `FavoriteResponse` 已經有 `publishDate`，只要改前端 `FavoritesView.vue`。（練習：讀懂 API 回傳的資料、改 template）
2. **把錯誤訊息「找不到此書籍」改成「查無此書」**：只改 `Messages.java`，再看看哪個測試會失敗、為什麼。（練習：體會「訊息集中管理」和「測試保護」的好處）
3. **收藏清單改成「最新收藏的排最前面」**：只改 `FavoriteRepository` 的方法名稱（`Asc` → `Desc`），並修正對應的測試。（練習：Spring Data JPA 的方法命名規則）
4. **個人頁多顯示「加入會員日期」**：`users.created_at` 已經存在，需要改 `UserResponse`、`LoginResponse`、`auth.js`、`ProfileView.vue`。（練習：一個欄位從資料庫一路走到畫面的完整路徑）
5. **加一個 API：`GET /api/favorites/count` 回傳收藏數量**：Repository → Service → Controller → 測試，全部自己來，別忘了它也要被攔截器保護。（練習：完整走一次後端分層，也想想為什麼路徑會被既有的 `/api/favorites/**` 規則自動保護）

每做完一題，就跑一次 `./mvnw test`，並在瀏覽器確認畫面。
