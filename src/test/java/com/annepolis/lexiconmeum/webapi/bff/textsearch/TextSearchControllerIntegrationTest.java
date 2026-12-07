package com.annepolis.lexiconmeum.webapi.bff.textsearch;

import com.annepolis.lexiconmeum.shared.model.LexemeBuilder;
import com.annepolis.lexiconmeum.shared.model.grammar.partofspeech.PartOfSpeech;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.annepolis.lexiconmeum.webapi.ApiRoutes.PREFIX;
import static com.annepolis.lexiconmeum.webapi.ApiRoutes.ROLLUP_PREFIX;
import static com.annepolis.lexiconmeum.webapi.ApiRoutes.ROLLUP_SUFFIX;
import static com.annepolis.lexiconmeum.webapi.ApiRoutes.SUFFIX;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.text-search.default-limit=50",
                "app.text-search.result-limit-max=15",
                "app.text-search.default-lexeme-limit=7"
        }
)
@ActiveProfiles("test")
class TextSearchControllerIntegrationTest {

    static final Logger logger = LogManager.getLogger(TextSearchControllerIntegrationTest.class);

    @Value("${test.base-url}")
    private String baseUrl;

    @Value("${api.base-path}")
    private String path;

    @LocalServerPort
    private int port;

    @Autowired
    private RestClient restClient;

    @Autowired
    private ObjectMapper objectMapper;

    String getFullBaseUrl(){
        return baseUrl + ":" + port + path;
    }

    @Test
    void testPrefixSearchEndpoint() {
        String url = getFullBaseUrl() + PREFIX + "?prefix=ama";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        logger.info(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void reflexivePronounFormResolvesToSuiLexeme() {
        UUID suiId = new LexemeBuilder("sui", PartOfSpeech.PRONOUN, "1").build().getId();
        String url = getFullBaseUrl() + PREFIX + "?prefix=sib&limit=50";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        JsonNode root = objectMapper.readTree(response.getBody());
        boolean found = false;
        for (JsonNode suggestion : root) {
            if (suiId.toString().equals(suggestion.path("lexemeId").asText())) {
                found = true;
                break;
            }
        }
        assertTrue(found, "reflexive form 'sibī̆' should resolve to the sui lexeme");
    }

    @Test
    void testSuffixSearchEndpoint() {
        String url = getFullBaseUrl() + SUFFIX + "?suffix=re";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        logger.info(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void testTextSuggestionResultClientLimit() {
        String url = getFullBaseUrl() + PREFIX + "?prefix=ama" + "&limit=12";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        String result = response.getBody();
        assertNotNull(result);

        JsonNode root = objectMapper.readTree(result);

        // Make sure it's an array and check its size
        assertTrue(root.isArray(), "Response should be a JSON array");
        assertTrue(root.size() <= 12, "Should return no more than 12 suggestions");
    }

    @Test
    void testTextSuggestionResultClientLimitMax() {
        String url = getFullBaseUrl() + PREFIX + "?prefix=ama" + "&limit=100";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        String result = response.getBody();
        assertNotNull(result);

        JsonNode root = objectMapper.readTree(result);

        // Make sure it's an array and check its size
        assertTrue(root.isArray(), "Response should be a JSON array");
        assertEquals(15, root.size(), "Client limit above the max should be capped to the max");
    }

    @Test
    void testTextSuggestionResultLimitDefault() {
        String url = getFullBaseUrl() + PREFIX + "?prefix=am";

        ResponseEntity<String> response = restClient.get().uri(url).retrieve().toEntity(String.class);
        String result = response.getBody();
        assertNotNull(result);

        JsonNode root = objectMapper.readTree(result);

        // Make sure it's an array and check its size
        assertTrue(root.isArray(), "Response should be a JSON array");
        logger.info(root.size());
        assertTrue(root.size() <= 50, "Should return no more than 8 suggestions");
    }

    @Test
    void rollupPrefixReturnsOneSuggestionPerLexemeUpToLimit() {
        assertOneSuggestionPerLexeme(getJsonArray(ROLLUP_PREFIX + "?prefix=c&limit=5"), 5);
    }

    @Test
    void rollupSuffixReturnsOneSuggestionPerLexemeUpToLimit() {
        assertOneSuggestionPerLexeme(getJsonArray(ROLLUP_SUFFIX + "?suffix=is&limit=5"), 5);
    }

    @Test
    void rollupWithoutClientLimitUsesDefaultLexemeLimit() {
        assertOneSuggestionPerLexeme(getJsonArray(ROLLUP_PREFIX + "?prefix=c"), 7);
    }

    private JsonNode getJsonArray(String pathAndQuery) {
        ResponseEntity<String> response = restClient.get().uri(getFullBaseUrl() + pathAndQuery).retrieve().toEntity(String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode root = objectMapper.readTree(response.getBody());
        assertTrue(root.isArray(), "Response should be a JSON array");
        return root;
    }

    private void assertOneSuggestionPerLexeme(JsonNode root, int expectedLexemes) {
        Set<String> lexemeIds = new HashSet<>();
        root.forEach(item -> lexemeIds.add(item.get("lexemeId").asString()));
        assertEquals(expectedLexemes, root.size());
        assertEquals(root.size(), lexemeIds.size(), "Each lexeme should appear only once");
    }
}
