package vn.thiep_tet_cung_vanh;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("preview")
class ThiepTetCungVanhApplicationTests {

	@LocalServerPort
	int port;

	@Test
	void servesTheStaticHomePageAndItsAssets() throws Exception {
		try (var client = HttpClient.newHttpClient()) {
			var home = client.send(request("/"), HttpResponse.BodyHandlers.ofString());
			assertThat(home.statusCode()).isEqualTo(200);
			assertThat(home.body())
					.contains("Thiệp Tết cùng Vanh", "Ai yêu quý Vanh nhất", "Quà khi gom đủ bộ",
							"Cách nhận thiệp", "/assets/home.css", "/assets/home.js")
					.doesNotContain("admin.html", "Bản demo", "th:each");

			for (var asset : new String[]{"/assets/bn-vanh.jpg", "/assets/home.css", "/assets/home.js"}) {
				var response = client.send(request(asset), HttpResponse.BodyHandlers.ofByteArray());
				assertThat(response.statusCode()).as(asset).isEqualTo(200);
				assertThat(response.body()).as(asset).isNotEmpty();
			}
		}
	}

	@Test
	void exposesHomeContentAndCatalogAsJson() throws Exception {
		try (var client = HttpClient.newHttpClient()) {
			var response = client.send(request("/api/home"), HttpResponse.BodyHandlers.ofString());
			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");

			var home = JsonMapper.builder().build().readTree(response.body());
			assertThat(home.at("/content/title").asString()).isEqualTo("Thiệp Tết cùng Vanh");
			assertThat(home.at("/content/banners/0/image").asString()).isEqualTo("/assets/bn-vanh.jpg");
			assertThat(home.at("/content/popupEnabled").asBoolean()).isTrue();
			assertThat(home.at("/catalog").size()).isEqualTo(3);
			assertThat(home.at("/catalog/0/items/0/title").asString()).isEqualTo("Cùng gói bánh chưng");
			assertThat(home.at("/catalog/0/items/0/imageUrl").asString()).isEqualTo("/assets/the/vanh-v1-49.jpg");
			assertThat(home.at("/catalog/0/items/1/packageCode").asInt()).isEqualTo(29);
			assertThat(home.at("/catalog/0/items/1/sceneCode").asString()).isEqualTo("V2");
			assertThat(home.at("/catalog/2/items/1/packageCode").asInt()).isEqualTo(49);
			assertThat(home.at("/catalog/2/items/1/sceneCode").isNull()).isTrue();
		}
	}

	private HttpRequest request(String path) {
		return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).build();
	}

	@Test
	void exposesCardPackagesAndScenesAsJson() throws Exception {
		try (var client = HttpClient.newHttpClient()) {
			var response = client.send(request("/api/catalog"), HttpResponse.BodyHandlers.ofString());
			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
			var catalog = JsonMapper.builder().build().readTree(response.body());
			assertThat(catalog.at("/packages").size()).isEqualTo(3);
			assertThat(catalog.at("/packages/0/priceVnd").asInt()).isEqualTo(29000);
			assertThat(catalog.at("/packages/0/randomDraw").asBoolean()).isFalse();
			assertThat(catalog.at("/packages/2/minStars").asInt()).isEqualTo(5);
			assertThat(catalog.at("/scenes").size()).isEqualTo(10);
			assertThat(catalog.at("/scenes/6/title").asString()).isEqualTo("Mở rương may mắn");
			assertThat(catalog.at("/scenes/6/rare").asBoolean()).isTrue();
			assertThat(catalog.at("/everydayPercent").asInt()).isEqualTo(65);
		}
	}
}
